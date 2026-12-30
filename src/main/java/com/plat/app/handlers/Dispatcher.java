package com.plat.app.handlers;

import com.plat.app.server.RtmpServer;
import com.plat.app.types.AmfOType;
import com.plat.app.types.AmfObject;
import com.plat.app.types.CommandMsg;
import com.plat.app.types.chunk.RTMPMessage;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;
import java.net.ProtocolException;
import java.util.*;

import static com.plat.app.constants.RtmpConstants.*;
import static com.plat.app.handlers.ControlMessageHandler.createMsgBufferWithStreamId;

@Slf4j
public class Dispatcher {

    private static final String RESULT_CMD_NAME = "_result";

    private final ServerIO io;
    private final FlvWriter flvWriter;
    private final StreamHandler streamHandler;

    public Dispatcher(final ServerIO io, StreamHandler streamHandler) {
        this.io = io;
        this.flvWriter = new FlvWriter();
        this.streamHandler = streamHandler;
    }

    public void dispatch(final RTMPMessage msg) throws IOException {
        val type = msg.getMh().typeId;

        switch (type) {
            case T_SET_CHUNK_SIZE -> onSetChunkSize(msg);
            case T_WINDOW_ACK_SIZE -> onWindowAck(msg);
            case T_COMMAND_AMF0 -> onCommandAMF0(msg);
            case T_DATA_MESSAGE -> onDataMessage(msg);
            case T_ABORT_MSG -> onAbortMessage(msg);
            case T_AUDIO -> onAudio(msg);
            case T_VIDEO -> onVideo(msg);
            default -> throw new ProtocolException("Unexpected message type: " + type);
        }
    }

    private void onAbortMessage(final RTMPMessage msg) throws IOException {
        if (msg.getPayload().length < 4) {
            throw new ProtocolException("Invalid abort message");
        }
        ByteCursor cur = new ByteCursor(msg.getPayload());
        int csid = Math.toIntExact(cur.readU32BE());
        streamHandler.abortMessage(csid);
    }

    private void onVideo(final RTMPMessage msg) throws ProtocolException {
        val mh = msg.getMh();
         val stream = streamHandler.getMediaStream(mh.streamId);
         val name = (stream.getName() == null) ? "video" : stream.getName();

        flvWriter.write(name, T_VIDEO, mh.timestamp, msg.getPayload(), msg.getMh().streamId);
    }

    private void onWindowAck(final RTMPMessage msg) {
        log.info("Got a window ack");
    }

    private void onAudio(final RTMPMessage msg) throws ProtocolException {
        val mh = msg.getMh();
        val stream = streamHandler.getMediaStream(mh.streamId);
        val name = (stream.getName() == null) ? "audio" : stream.getName();

        flvWriter.write(name, T_AUDIO, mh.timestamp, msg.getPayload(), msg.getMh().streamId);
    }

    private void onDataMessage(final RTMPMessage msg) throws ProtocolException {
        val wrapper = "@setDataFrame";

        val mh = msg.getMh();
        val stream = streamHandler.getMediaStream(mh.streamId);
        byte[] metadata = msg.getPayload();

        val data = MessageParser.decodeData(metadata);
        if (data.size() > 1 && wrapper.equals(data.get(0))) {
            metadata = Arrays.copyOfRange(metadata, 16, metadata.length);
        }
        stream.setMetadata(metadata);

        flvWriter.write(stream.getName(), T_DATA_MESSAGE, mh.timestamp, metadata, msg.getMh().streamId);
    }

    public void onCommandAMF0(final RTMPMessage msg) throws IOException {
        val streamId =  msg.getMh().streamId;
        val cmdMsg = MessageParser.decode(msg.getPayload());
        val cmd = cmdMsg.getCmd();
        log.debug("execute: {}", cmd);

        switch (cmd) {
            case "connect" -> processConnectCmd(cmdMsg, streamId);
            case "createStream" -> processCreateStream(cmdMsg, streamId);
            case "releaseStream", "FCPublish" -> processReleaseStream(cmdMsg);
            case "publish" -> processPublish(cmdMsg, streamId);
            case "FCUnpublish" -> processPublishEnd(cmdMsg, streamId);
            case "deleteStream" -> processDeleteStream(cmdMsg);
            default -> throw new ProtocolException("Unexpected command: " + cmd);
        }
    }

    private void processDeleteStream(final CommandMsg cmdMsg) throws IOException {
        val data = cmdMsg.getData();
        if (data.isEmpty() || data.get(0) == null) {
            throw new ProtocolException("Invalid deleteStream request");
        }
        int streamId = (int) Math.round((double) data.get(0));
        streamHandler.deleteMediaStream(streamId);
        RtmpServer.setRunning(false);
    }

    private void processPublishEnd(final CommandMsg cmdMsg, final int streamId) throws IOException {
        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.CloseStream.Notify"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Net stream end"));

        val res = MessageParser.encode(List.of(
                new AmfObject(AmfOType.STRING, "onStatus"), // cmd
                new AmfObject(AmfOType.NUMBER, cmdMsg.getTxn()), // transaction id
                new AmfObject(AmfOType.NULL, null), //cmd object
                new AmfObject(AmfOType.OBJECT, statusInfo)));
        io.writeBytes(sendCommand(res, streamId));
    }

    private void processPublish(final CommandMsg cmdMsg, final int streamId) throws IOException {
       val publishingName = cmdMsg.getData().getFirst();
       val stream = streamHandler.getMediaStream(streamId);
       stream.setName(String.valueOf(publishingName));

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.Publish.Start"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Publish start"));

        val res = MessageParser.encode(List.of(
                new AmfObject(AmfOType.STRING, "onStatus"), // cmd
                new AmfObject(AmfOType.NUMBER, cmdMsg.getTxn()), // transaction id
                new AmfObject(AmfOType.NULL, null), // cmd object
                new AmfObject(AmfOType.OBJECT, statusInfo)));
        io.writeBytes(sendCommand(res, streamId));
    }

    private void processCreateStream(final CommandMsg msg, final int reqStream) throws IOException {
        val streamId = streamHandler.createMediaStream();

        val response = MessageParser.encode(List.of(
                new AmfObject(AmfOType.STRING, RESULT_CMD_NAME), // cmd name
                new AmfObject(AmfOType.NUMBER, msg.getTxn()), // transaction ID
                new AmfObject(AmfOType.NULL, null), // cmd object
                new AmfObject(AmfOType.NUMBER, (double) streamId))); //stream id

        io.writeBytes(sendCommand(response, reqStream));
    }

    private void processConnectCmd(final CommandMsg msg, final int streamId) throws IOException {
        io.writeBytes(ControlMessageHandler.generateSetChunkSizeMsg());
        io.writeBytes(ControlMessageHandler.generateWindowAckMsg());
        io.writeBytes(ControlMessageHandler.generateSetPeerBandwidthMsg());
        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg(streamId));
        sendConnectRes(msg, streamId);
    }

    private void processReleaseStream(final CommandMsg msg) throws IOException {
        //log.info("Send release stream");
    }


    private void onSetChunkSize(final RTMPMessage msg) throws IOException {
        val cur = new ByteCursor(msg.getPayload());
        val size = cur.readU32BE();
        if (size < 1 || size > 0x7FFFFFFFL) {
            throw new ProtocolException("Invalid chunk size {}" + size);
        }
        log.debug("Updating incoming chunk size to {}", size);
        streamHandler.setIncomingChunkSize(size);
    }

    void sendConnectRes(final CommandMsg msg, int streamId) throws IOException {
        val resultInfo = new HashMap<String, AmfObject>();
        resultInfo.put("fmsVer", new AmfObject(AmfOType.STRING, "FMS/3,5,7,7009"));
        resultInfo.put("capabilities", new AmfObject(AmfOType.STRING, "31.0"));

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetConnection.Connect.Success"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Connection succeeded."));
        statusInfo.put("objectEncoding", new AmfObject(AmfOType.STRING, "0.0"));

        val connectRes = MessageParser.encode(List.of(
                new AmfObject(AmfOType.STRING, RESULT_CMD_NAME),
                new AmfObject(AmfOType.NUMBER, msg.getTxn()),
                new AmfObject(AmfOType.OBJECT, resultInfo),
                new AmfObject(AmfOType.OBJECT, statusInfo)));

        io.writeBytes(sendCommand(connectRes, streamId));
    }


    static byte[] sendCommand(byte[] res, int msgStreamId) {
        val buf = createMsgBufferWithStreamId(res.length, T_COMMAND_AMF0, msgStreamId);

        // payload
        buf.put(res);
        return buf.array();
    }
}

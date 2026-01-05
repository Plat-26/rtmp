package com.plat.app.handlers;

import com.plat.app.chunks.BasicHeader;
import com.plat.app.chunks.MsgHeader;
import com.plat.app.types.AmfOType;
import com.plat.app.types.AmfObject;
import com.plat.app.types.CommandMsg;
import com.plat.app.types.RTMPMessage;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;

import static com.plat.app.constants.RtmpConstants.T_AUDIO;
import static com.plat.app.constants.RtmpConstants.T_COMMAND_AMF0;
import static com.plat.app.constants.RtmpConstants.T_DATA_MESSAGE;
import static com.plat.app.constants.RtmpConstants.T_SET_CHUNK_SIZE;
import static com.plat.app.constants.RtmpConstants.T_WINDOW_ACK_SIZE;
import static com.plat.app.handlers.ControlMessageHandler.createMsgBufferWithStreamId;

@Slf4j
public class Dispatcher {

    private final ServerIO io;
    private final StreamHandler streamHandler;

    public Dispatcher(final ServerIO io, StreamHandler streamHandler) {
        this.io = io;
        this.streamHandler = streamHandler;
    }

    public void dispatch(final RTMPMessage msg) throws IOException {
        val type = msg.getMh().typeId;

        switch (type) {
            case T_SET_CHUNK_SIZE: onSetChunkSize(msg); return;
            case T_WINDOW_ACK_SIZE: onWindowAck(msg); return;
            case T_COMMAND_AMF0: onCommandAMF0(msg); return;
            case T_DATA_MESSAGE: onDataMessage(msg); return;
            case T_AUDIO: onAudio(msg); return;
            default:
                throw new UnsupportedOperationException("Unexpected message type: " + type);
        }
    }

    private void onWindowAck(RTMPMessage msg) throws IOException {
        log.info("Got a window ack");

        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg(1));

        val resultInfo = new HashMap<String, AmfObject>();
        resultInfo.put("fmsVer", new AmfObject(AmfOType.STRING, "FMS/3,5,7,7009"));
        resultInfo.put("capabilities", new AmfObject(AmfOType.STRING, "31.0"));

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetConnection.Connect.Success"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Connection succeeded."));
        statusInfo.put("objectEncoding", new AmfObject(AmfOType.STRING, "0.0"));

        val connectRes = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "_result"),
                new AmfObject(AmfOType.NUMBER, 1.0),
                new AmfObject(AmfOType.OBJECT, resultInfo),
                new AmfObject(AmfOType.OBJECT, statusInfo)));

        io.writeBytes(sendCommand(connectRes, 0));
    }

    private void onAudio(final RTMPMessage msg) throws IOException {
        log.info("Got audio data");
        //FlvWriter.write(); //write to disk

        io.writeBytes(ControlMessageHandler.generateStreamEOF(1));
        //io.closeSocket();

//        val statusInfo = new HashMap<String, AmfObject>();
//        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
//        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.Publish.Stop"));
//        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Publish start"));
//
//        val res = Amf0.encode(List.of(
//                new AmfObject(AmfOType.STRING, "onStatus"), //cmd
//                new AmfObject(AmfOType.NUMBER, 1.0), //transaction_id
//                new AmfObject(AmfOType.NULL, null), //cmd object
//                new AmfObject(AmfOType.OBJECT, statusInfo)));
//        io.writeBytes(sendCommand(res, 1));
    }

    private void onDataMessage(final RTMPMessage msg) {
        log.info("Got a data message");

        Amf0.decodeData(msg.getPayload());
    }

    public void onCommandAMF0(final RTMPMessage msg) throws IOException {
        val cmdMsg = Amf0.decode(msg.getPayload());
        val cmd = cmdMsg.getCmd();
        log.debug("place command:{}", cmd);

        switch (cmd) {
            case "connect": processConnectCmd(cmdMsg); return;
            case "createStream": processCreateStream(cmdMsg); return;
            case "releaseStream":
            case "FCPublish": processReleaseStream(cmdMsg); return;
            case "publish": processPublish(cmdMsg); return;
            case "FCUnpublish": processPublishEnd(cmdMsg); return;
            default:
                throw new UnsupportedOperationException("Unexpected command: " + cmdMsg.getCmd());
        }
    }

    private void processPublishEnd(final CommandMsg cmdMsg) throws IOException {
        log.info("Send close stream");

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.CloseStream.Notify"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Net stream end"));

        val res = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "onStatus"), //cmd
                new AmfObject(AmfOType.NUMBER, cmdMsg.getTxn()), //transaction_id
                new AmfObject(AmfOType.NULL, null), //cmd object
                new AmfObject(AmfOType.OBJECT, statusInfo)));
        io.writeBytes(sendCommand(res, 1));
    }

    private void processPublish(final CommandMsg cmdMsg) throws IOException {
        log.info("Send publish");

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.Publish.Start"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Publish start"));

        val res = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "onStatus"), //cmd
                new AmfObject(AmfOType.NUMBER, cmdMsg.getTxn()), //transaction_id
                new AmfObject(AmfOType.NULL, null), //cmd object
                new AmfObject(AmfOType.OBJECT, statusInfo)));
        io.writeBytes(sendCommand(res, 1));
        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg(1));
    }

    private void processCreateStream(final CommandMsg msg) throws IOException {
        val createStreamRes = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "_result"),
                new AmfObject(AmfOType.NUMBER, msg.getTxn()),
                new AmfObject(AmfOType.NULL, null),
                new AmfObject(AmfOType.NUMBER, Double.valueOf(1.0))));

        io.writeBytes(sendCommand(createStreamRes, 1));
    }

    private void processConnectCmd(CommandMsg cmdMsg) throws IOException {
        log.info("connect init");
        io.writeBytes(ControlMessageHandler.generateSetChunkSizeMsg());
        io.writeBytes(ControlMessageHandler.generateWindowAckMsg());
        io.writeBytes(ControlMessageHandler.generateSetPeerBandwidthMsg());
    }

    private void processReleaseStream(final CommandMsg msg) throws IOException {
        log.info("Send release stream");
        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetStream.Play.Start"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Stream start"));

        val res = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "onStatus"),
                new AmfObject(AmfOType.NUMBER, msg.getTxn()),
                new AmfObject(AmfOType.NULL, null),
                new AmfObject(AmfOType.OBJECT, statusInfo)));
        io.writeBytes(sendCommand(res, 0));
    }


    private void onSetChunkSize(final RTMPMessage msg) throws IOException {
        val cur = new ByteCursor(msg.getPayload());
        val size = cur.readU32BE();
        streamHandler.setChunkSize(size);
        log.debug("Updated chunk size to {}", size);

        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg(1));

        val resultInfo = new HashMap<String, AmfObject>();
        resultInfo.put("fmsVer", new AmfObject(AmfOType.STRING, "FMS/3,5,7,7009"));
        resultInfo.put("capabilities", new AmfObject(AmfOType.STRING, "31.0"));

        val statusInfo = new HashMap<String, AmfObject>();
        statusInfo.put("level", new AmfObject(AmfOType.STRING, "status"));
        statusInfo.put("code", new AmfObject(AmfOType.STRING, "NetConnection.Connect.Success"));
        statusInfo.put("description", new AmfObject(AmfOType.STRING, "Connection succeeded."));
        statusInfo.put("objectEncoding", new AmfObject(AmfOType.STRING, "0.0"));

        val connectRes = Amf0.encode(List.of(
               new AmfObject(AmfOType.STRING, "_result"),
               new AmfObject(AmfOType.NUMBER, 1.0),
               new AmfObject(AmfOType.OBJECT, resultInfo),
               new AmfObject(AmfOType.OBJECT, statusInfo)));

        io.writeBytes(sendCommand(connectRes, 1));
    }

    static byte[] sendCommand(byte[] res, int streamId) {
        val buf = createMsgBufferWithStreamId(res.length, T_COMMAND_AMF0, streamId);

        //payload
        buf.put(res);
        return buf.array();
    }

    private void parseStream() throws IOException {
        val bh = BasicHeader.read(io);
        log.debug("Parsed basic header → fmt={} csid={}", bh.fmt, bh.csid);

        val stream = streamHandler.get(bh);
        stream.getMsg().setBh(bh); //why is this needed? incase the bh was for an existing message

        val mh = MsgHeader.read(io, stream.getMsg());
        log.debug("Parsed message header → time={} typeId={} msgLength={} streamId={}",
                mh.timestamp, mh.typeId, mh.msgLength, mh.streamId);

        if (bh.fmt <= 1) {
            stream.setBuf(ByteBuffer.allocate(mh.msgLength));
        }

        int toRead = stream.remainingBytes();
        if (toRead <= 0) return;
        byte[] chunk = io.readBytes(new byte[toRead]);
        stream.append(chunk);
        stream.getMsg().setPayload(stream.getMessage()); //do we need to fetch all the message first?
        this.dispatch(stream.getMsg());
    }
}

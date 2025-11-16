package com.plat.app.handlers;

import com.plat.app.types.AmfOType;
import com.plat.app.types.AmfObject;
import com.plat.app.types.CommandMsg;
import com.plat.app.types.RTMPMessage;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

import static com.plat.app.constants.RtmpConstants.T_COMMAND_AMF0;
import static com.plat.app.constants.RtmpConstants.T_SET_CHUNK_SIZE;
import static com.plat.app.handlers.ControlMessageHandler.createMsgBuffer;

@Slf4j
public class Dispatcher {

    private final ServerIO io;

    public Dispatcher(ServerIO io) {
        this.io = io;
    }

    public void dispatch(final RTMPMessage msg) throws IOException {
        val type = msg.getMh().typeId;

        switch (type) {
            case T_SET_CHUNK_SIZE: onSetChunkSize(msg); return;
            case T_COMMAND_AMF0: onCommandAMF0(msg); return;
            default:
                throw new UnsupportedOperationException("Unexpected message type: " + type);
        }
    }

    public void onCommandAMF0(final RTMPMessage msg) throws IOException {
        val cmdMsg = Amf0.decode(msg.getPayload());
        val cmd = cmdMsg.getCmd();
        log.debug("place command:{}", cmd);

        switch (cmd) {
            case "connect": processConnectCmd(); return;
            case "createStream": processCreateStream(cmdMsg);
        }
    }

    private void processCreateStream(CommandMsg msg) throws IOException {
        val createStreamRes = Amf0.encode(List.of(
                new AmfObject(AmfOType.STRING, "_result"),
                new AmfObject(AmfOType.NUMBER, msg.getTxn()),
                new AmfObject(AmfOType.NULL, null),
                new AmfObject(AmfOType.NUMBER, Double.valueOf(1))));

        io.writeBytes(sendCommand(createStreamRes));
    }

    private void processConnectCmd() throws IOException {
        log.info("connect init");
        io.writeBytes(ControlMessageHandler.generateSetChunkSizeMsg());
        io.writeBytes(ControlMessageHandler.generateWindowAckMsg());
        io.writeBytes(ControlMessageHandler.generateSetPeerBandwidthMsg());
    }

    private void onSetChunkSize(final RTMPMessage msg) throws IOException {
        log.info("Received set chunk: {}, size {}", msg.getPayload(), msg.getMh().msgLength);
        val cur = new ByteCursor(msg.getPayload());
        val size = cur.readU32BE();
        log.info("Got chunk size as {}", size); // todo: handle globally

        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg());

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

        io.writeBytes(sendCommand(connectRes));
    }

    static byte[] sendCommand(byte[] res) {
        log.info("command");
        val buf = createMsgBuffer(res.length, T_COMMAND_AMF0);

        //payload
        buf.put(res);
        return buf.array();
    }
}

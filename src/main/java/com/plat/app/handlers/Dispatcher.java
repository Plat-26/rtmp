package com.plat.app.handlers;

import com.plat.app.types.RTMPMessage;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;

import static com.plat.app.constants.RtmpConstants.T_COMMAND_AMF0;
import static com.plat.app.constants.RtmpConstants.T_SET_CHUNK_SIZE;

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
        val cmdMsg = AMF0Decoder.decode(msg.getPayload());
        val cmd = cmdMsg.getCmd();

        switch (cmd) {
            case "connect": processConnectCmd();
        }
    }

    private void processConnectCmd() throws IOException {
        io.writeBytes(ControlMessageHandler.generateSetChunkSizeMsg());
        io.writeBytes(ControlMessageHandler.generateWindowAckMsg());
        io.writeBytes(ControlMessageHandler.generateSetPeerBandwidthMsg());
        io.writeBytes(ControlMessageHandler.generateStreamBeginMsg());
    }

    private void onSetChunkSize(final RTMPMessage msg) {
    }


}

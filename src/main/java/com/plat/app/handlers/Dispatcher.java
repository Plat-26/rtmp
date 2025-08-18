package com.plat.app.handlers;

import com.plat.app.types.RTMPMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Dispatcher {

    static final int T_COMMAND_AMF0 = 0x14;

    public static void dispatch(RTMPMessage msg) {
        int type = msg.getMh().typeId;

        switch (type) {
            case T_COMMAND_AMF0: onCommandAMF0(msg); return;
            default:
                throw new UnsupportedOperationException("Unexpected message type: " + type);
        }
    }

    private static void onCommandAMF0(RTMPMessage msg) {
        log.info("I've got a command here");
        AMF0Decoder.decode(msg.getPayload());
    }
}

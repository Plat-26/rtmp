package com.plat.app.handlers;

import lombok.extern.slf4j.Slf4j;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;

import static com.plat.app.constants.RtmpConstants.HANDSHAKE_PACKET_SIZE;
import static com.plat.app.constants.RtmpConstants.RTMP_VERSION;

@Slf4j
public class HandshakeHandler {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ServerIO io;

    public HandshakeHandler(final ServerIO io) {
        this.io = io;
    }

    public boolean performHandshake() throws IOException {
        // C0
        byte clientVer = io.readVersion();
        if (clientVer != RTMP_VERSION) {
            log.error("Unsupported version received for C0");
            return false;
        }

        // C1
        byte[] c1 = io.readHandshake();
        long c1ReadTime = System.nanoTime() / 1_000_000;

        //S0
        io.writeVersion();

        //S1
        byte[] s1 = buildS1();
        io.writeBytes(s1);

        //S2
        byte[] s2 = buildS2(c1, c1ReadTime);
        io.writeBytes(s2);

        //C2
        byte[] c2 = io.readHandshake();
        return isValidC2(s1, c2);
    }

    private byte[] buildS1() {
        ByteBuffer buf = ByteBuffer.allocate(HANDSHAKE_PACKET_SIZE);
        // time
        buf.putInt((int)(System.nanoTime() / 1_000_000));
        // zero
        buf.putInt(0);
        // random
        byte[] rnd = new byte[HANDSHAKE_PACKET_SIZE - 8];
        RANDOM.nextBytes(rnd);
        buf.put(rnd);

        return buf.array();
    }

    private byte[] buildS2(byte[] c1, long time2) {
        ByteBuffer buf = ByteBuffer.allocate(HANDSHAKE_PACKET_SIZE);
        ByteBuffer c1Buf = ByteBuffer.wrap(c1);

        //time - timestamp in C1
        buf.putInt(c1Buf.getInt());

        // discard zeros
        c1Buf.position(8);

        //time2 - timestamp that C1 was read
        buf.putInt((int)time2);

        //random echo from c1
        byte[] rnd = new byte[HANDSHAKE_PACKET_SIZE - 8];
        c1Buf.get(rnd);
        buf.put(rnd);
        return buf.array();
    }

    private boolean isValidC2(byte[] s1, byte[] c2) {
        if (c2.length != HANDSHAKE_PACKET_SIZE) {
            return false;
        }
        boolean isSameTime = Arrays.equals(s1, 0, 4, c2, 0, 4);
        boolean isSameRandomData = Arrays.equals(s1, 8, s1.length, c2, 8, c2.length);
        return isSameTime && isSameRandomData;
    }
}

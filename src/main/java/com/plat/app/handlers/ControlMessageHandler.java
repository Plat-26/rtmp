package com.plat.app.handlers;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static com.plat.app.constants.RtmpConstants.*;

@Slf4j
public class ControlMessageHandler {

    public static byte[] generateSetChunkSizeMsg() throws IOException {
        log.info("chunk size sent");
        val buf = createMsgBuffer(16, 4, T_SET_CHUNK_SIZE);

        buf.putInt(4096);
        return buf.array();
    }

    static byte[] generateWindowAckMsg() throws IOException {
        log.info("window ack sent");
        val buf = createMsgBuffer(16, 4, T_WINDOW_ACK_SIZE);

        buf.putInt(500000000);
        return buf.array();
    }

    static byte[] generateAckBytes(int received) throws IOException {
        log.info("send ack message for received: {}", received);
        val buf = createMsgBuffer(16, 4, T_ACK);

        buf.putInt(received);
        return buf.array();
    }

    static byte[] generateSetPeerBandwidthMsg() throws IOException {
        log.info("peer bandwidth sent");
        val buf = createMsgBuffer(17, 5, T_SET_PEER_BANDWIDTH);

        //this.io.writeBytes(ackMsg.array());

        //ByteBuffer payload = ByteBuffer.allocate(4);
        buf.putInt(500000000);
        buf.put((byte) 0x00);
        return buf.array();
    }

    static byte[] generateStreamBeginMsg(int streamId) throws IOException {
        log.info("stream begin");
        val buf = createMsgBuffer(18, 6, T_USER_CONTROL);

        //payload
        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.putInt(streamId);
        return buf.array();
    }

    static byte[] generateStreamEOF(int streamId) throws IOException {
        log.info("stream EOF");
        val buf = createMsgBuffer(18, 6, T_USER_CONTROL);

        //payload
        buf.put((byte) 0x00);
        buf.put((byte) 0x01);
        buf.putInt(streamId);
        return buf.array();
    }

    static ByteBuffer createMsgBuffer(int capacity, int length, int type) {
        byte basicHeader = (byte) (0x02);

        val buf = ByteBuffer.allocate(capacity).order(ByteOrder.BIG_ENDIAN);
        buf.put(basicHeader);

        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) ((length >> 16) & 0xFF));
        buf.put((byte) ((length >> 8) & 0xFF));
        buf.put((byte) (length & 0xFF));
        buf.put((byte) type);
        buf.putInt((Integer.reverseBytes(0)));
        return buf;
    }

    static ByteBuffer createMsgBuffer(int length, int type) {
        byte basicHeader = (byte) (0x03);

        val cap = length + 12;
        val buf = ByteBuffer.allocate(cap).order(ByteOrder.BIG_ENDIAN);
        buf.put(basicHeader);

        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) ((length >> 16) & 0xFF));
        buf.put((byte) ((length >> 8) & 0xFF));
        buf.put((byte) (length & 0xFF));
        buf.put((byte) type);
        buf.putInt((Integer.reverseBytes(0)));
        return buf;
    }

    static ByteBuffer createMsgBufferWithStreamId(int length, int type, int streamId) {
        byte basicHeader = (byte) (0x03);

        val cap = length + 12;
        val buf = ByteBuffer.allocate(cap).order(ByteOrder.BIG_ENDIAN);
        buf.put(basicHeader);

        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) 0x00);
        buf.put((byte) ((length >> 16) & 0xFF));
        buf.put((byte) ((length >> 8) & 0xFF));
        buf.put((byte) (length & 0xFF));
        buf.put((byte) type);
        buf.putInt((Integer.reverseBytes(streamId)));
        return buf;
    }
}

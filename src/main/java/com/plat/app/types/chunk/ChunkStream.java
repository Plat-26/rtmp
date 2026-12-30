package com.plat.app.types.chunk;

import lombok.Getter;
import lombok.Setter;

import java.nio.ByteBuffer;

public class ChunkStream {

    @Getter
    @Setter
    public MsgHeader mh;

    @Setter
    private ByteBuffer buf;

    public ChunkStream(MsgHeader mh, int size) {
        this.mh = mh;
        this.buf = ByteBuffer.allocate(size);
    }

    public void append(byte[] bytes) {
        this.buf.put(bytes);
    }

    public boolean isComplete() {
        return !buf.hasRemaining();
    }

    public int remainingBytes() {
        return buf.remaining();
    }

    public boolean isInProgress() {
        return buf.position() > 0 && buf.hasRemaining();
    }

    public byte[] getMessage() {
        return buf.array();
    }

    public void clearMessage() {
        this.buf.clear();
    }
}

package com.plat.app.chunks;

import com.plat.app.types.RTMPMessage;
import lombok.Getter;
import lombok.Setter;

import java.nio.ByteBuffer;

public class ChunkStream {

    @Getter
    private final RTMPMessage msg;
    @Setter
    private ByteBuffer buf;

    public ChunkStream (RTMPMessage msg, int size) {
        this.msg = msg;
        this.buf = ByteBuffer.allocate(size);
    }

    public void append(byte[] bytes) {
        this.buf.put(bytes);
    }

    public boolean isComplete() {
        return buf.position() == buf.capacity();
    }

    public int remainingBytes() {
        return this.buf.capacity() - buf.position();
    }

    public byte[] getMessage() {
        return buf.array();
    }

    public void reset(int newLength) {
        buf.clear();
        buf.limit(newLength);
    }

    public int getSize() {
        return this.buf.capacity();
    }

}

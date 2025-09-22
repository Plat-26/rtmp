package com.plat.app.chunks;

import com.plat.app.handlers.ServerIO;
import com.plat.app.types.RTMPMessage;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;

@Slf4j
@NoArgsConstructor
@AllArgsConstructor
public class MsgHeader {

    public long timestamp;
    public int msgLength;
    public int typeId;
    public int streamId;
    public boolean exT;


    public static MsgHeader read(ServerIO io, RTMPMessage msg) throws IOException {
        val fmt = msg.getBh().fmt;
        val mh = msg.getMh();

        long time = 0;
        if (fmt <= 2) {
           time = readTimestamp(io);
           mh.exT = time == 0xFFFFFF;
        }
        if (fmt == 0) {
            mh.msgLength = readUInt24(io);
            mh.typeId = io.readByte() & 0xFF;
            mh.streamId = Integer.reverseBytes(readUIntBE(4, io)); // little endian
            setTimeStamp(fmt, mh, time, io);
        }
        if (fmt == 1) {
            mh.msgLength = readUInt24(io);
            mh.typeId = io.readByte() & 0xFF;
            setTimeStamp(fmt, mh, time, io);
        }
        if (fmt == 2) {
            setTimeStamp(fmt, mh, time, io);
        }
        if (fmt == 3 && mh.exT) {
           setTimeStamp(fmt, mh, time, io);
        }
        return mh;
    }

    private static void setTimeStamp(int fmt, MsgHeader mh, long time, ServerIO io) throws IOException {
        val exT = mh.exT ? readUInt32BE(io) : time;
        switch (fmt) {
            case 0 : mh.timestamp = exT; return;
            case 1 :
            case 2 :
                mh.timestamp = mh.timestamp + exT; return;
            case 3 :
                log.debug("Skipped timestamp compute for fmt={}", fmt);
        }
    }

    private static long readTimestamp(ServerIO io) throws IOException {
        return readUInt24(io);
    }

    private static int readUInt24(ServerIO io) throws IOException {
        int b1 = io.readByte() & 0xFF;
        int b2 = io.readByte() & 0xFF;
        int b3 = io.readByte() & 0xFF;
        return (b1 << 16) | (b2 << 8) | b3;
    }

    private static long readUInt32BE(ServerIO io) throws IOException {
        long b1 = io.readByte() & 0xFFL;
        long b2 = io.readByte() & 0xFFL;
        long b3 = io.readByte() & 0xFFL;
        long b4 = io.readByte() & 0xFFL;
        return (b1 << 24) | (b2 << 16) | (b3 << 8) | b4;
    }

    public static int readUIntBE(int size, ServerIO io) throws IOException {
        int value = 0;
        for (int i = 0; i < size; i++) {
            value = (value << 8) | (io.readByte() & 0xFF);
        }
        return value;
    }
}

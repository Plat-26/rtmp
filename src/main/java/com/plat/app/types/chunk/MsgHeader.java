package com.plat.app.types.chunk;

import com.plat.app.handlers.ServerIO;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.io.IOException;
import java.net.ProtocolException;

@Slf4j
@NoArgsConstructor
@AllArgsConstructor
public class MsgHeader {

    public long timestamp;
    public long timestampDelta;
    public int msgLength;
    public int typeId;
    public int streamId;
    public boolean hasExtendedTime;

    public static MsgHeader read(ServerIO io, int fmt, MsgHeader prevMh) throws IOException {
        val mh = new MsgHeader();

        if (fmt <= 2) {
            mh.timestampDelta = io.readUInt24();
            mh.hasExtendedTime = mh.timestampDelta >= 0xFFFFFF;
        }

        switch (fmt) {
            case 0 -> {
                mh.msgLength = io.readUInt24();
                mh.typeId = io.readByte() & 0xFF;
                mh.streamId = Integer.reverseBytes(io.readUIntBE(4)); // little endian
            }
            case 1 -> {
                mh.msgLength = io.readUInt24();
                mh.typeId = io.readByte() & 0xFF;
                mh.streamId = prevMh.streamId;
            }
            case 2 -> {
                mh.msgLength = prevMh.msgLength;
                mh.typeId = prevMh.typeId;
                mh.streamId = prevMh.streamId;
            }
            case 3 -> {
                mh.timestampDelta = prevMh.timestampDelta;
                mh.msgLength = prevMh.msgLength;
                mh.typeId = prevMh.typeId;
                mh.streamId = prevMh.streamId;
                mh.hasExtendedTime = prevMh.hasExtendedTime;
            }
            default -> throw new ProtocolException("Invalid fmt {}" + fmt);
        }

        log.debug("Message header → timestampDelta={} typeId={} msgLength={} streamId={}",
                mh.timestampDelta, mh.typeId, mh.msgLength, mh.streamId);

        return mh;
    }
}

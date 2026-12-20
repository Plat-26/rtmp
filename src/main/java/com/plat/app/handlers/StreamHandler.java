package com.plat.app.handlers;

import com.plat.app.types.chunk.RTMPMessage;
import com.plat.app.types.chunk.BasicHeader;
import com.plat.app.types.chunk.ChunkStream;
import com.plat.app.types.chunk.MsgHeader;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.IOException;
import java.net.ProtocolException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
public class StreamHandler {

    private final Map<Integer, ChunkStream> streams;

    @Getter
    @Setter
    private long outgoingChunkSize = 128;

    @Getter
    @Setter
    private long incomingChunkSize = 128;

    public StreamHandler() {
        streams = new HashMap<>();
    }

    public Optional<RTMPMessage> handle(final ServerIO io) throws IOException {
        val bh = BasicHeader.read(io);

        // what happens when there's a backward seek?
        val stream = this.get(bh);
        val prevMh = stream.getMh();

        val isContinuation = stream.isInProgress();
        if (isContinuation && bh.fmt != 3) {
            throw new ProtocolException("Unexpected fmt for a continuation message " + bh.fmt);
        }

        val mh = MsgHeader.read(io, bh.fmt, prevMh);
        setAbsTime(bh.fmt, mh, prevMh, isContinuation, io);
        stream.setMh(mh);

        if (!isContinuation) {
            stream.setBuf(ByteBuffer.allocate(mh.msgLength));
        }
        appendChunkPayload(io, stream);

        if (stream.isComplete()) {
            return Optional.of(new RTMPMessage(bh, mh, stream.getMessage()));
        }
        return Optional.empty();
    }

    private void setAbsTime(int fmt, MsgHeader mh, MsgHeader prevMh, boolean isContinuation, ServerIO io) throws IOException {
        if (mh.hasExtendedTime) {
            mh.timestampDelta = io.readUInt32BE();
        }

        switch (fmt) {
            case 0 -> mh.timestamp = mh.timestampDelta;
            case 1, 2 -> mh.timestamp = (mh.timestampDelta + prevMh.timestamp) & 0xFFFFFFFFL;
            case 3 -> mh.timestamp = isContinuation
                    ? prevMh.timestamp
                    : (mh.timestampDelta + prevMh.timestamp) & 0xFFFFFFFFL; //preserve timestamp rollover
            default -> throw new ProtocolException("Invalid fmt {}" + fmt);
        }
        log.debug("Evaluated absolute timestamp → {}", mh.timestamp);
    }

    private void appendChunkPayload(final ServerIO io, final ChunkStream stream) throws IOException {
        int toRead = Math.min(stream.remainingBytes(), (int) this.getIncomingChunkSize());
        if (toRead <= 0) return;
        byte[] chunk = io.readBytes(new byte[toRead]);
        stream.append(chunk);
    }

    public ChunkStream get(final BasicHeader bh) throws ProtocolException {
        val stream = streams.get(bh.csid);
        if (stream == null && bh.fmt > 0) {
           throw new ProtocolException("Could not find parent header for csid {}" + bh.csid);
        }
        return streams.computeIfAbsent(bh.csid, id -> new ChunkStream(new MsgHeader(), 0));
    }
}

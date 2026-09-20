package com.plat.app.handlers;

import com.plat.app.chunks.BasicHeader;
import com.plat.app.chunks.ChunkStream;
import com.plat.app.chunks.MsgHeader;
import com.plat.app.types.RTMPMessage;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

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

    public ChunkStream get(final BasicHeader bh) {
        return streams.computeIfAbsent(bh.csid, id -> new ChunkStream(new RTMPMessage(bh, new MsgHeader(), null), 0));
        //set the new bh from here
    }
}

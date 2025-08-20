package com.plat.app.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import com.plat.app.chunks.BasicHeader;
import com.plat.app.chunks.ChunkStream;
import com.plat.app.chunks.MsgHeader;
import com.plat.app.handlers.Dispatcher;
import com.plat.app.handlers.HandshakeHandler;
import com.plat.app.handlers.ServerIO;
import com.plat.app.types.RTMPMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RtmpServer {
    private static final int PORT = 1935;
    private static final int CHUNK_SIZE = 128;

    Map<Integer, ChunkStream> streams;
    private boolean running;

    public RtmpServer() {
        streams = new HashMap<>();
        running = false;
    }

    public void createTCPSocket() {
        try (ServerSocket ss = new ServerSocket(PORT);
             Socket client = ss.accept()) {
            log.debug("Server running on {}", PORT);

            ServerIO io = new ServerIO(client);
            HandshakeHandler hh = new HandshakeHandler(io);

            if (!hh.performHandshake()) {
                log.debug("Handshake failed");
            }

            running = true;
            parseDataChunks(io);

        } catch (final IOException ex) {
            log.error("TCP connection failed { }", ex);        }
    }

    public static void main(String[] args) {
        RtmpServer server = new RtmpServer();
        server.createTCPSocket();
    }

    private void parseDataChunks(ServerIO io) throws IOException {
        while (running) {
            BasicHeader bh = BasicHeader.read(io);
            log.debug("Parsed basic header → fmt={}  csid={}", bh.fmt, bh.csid);

            ChunkStream stream = streams.computeIfAbsent(bh.csid, id -> new ChunkStream(new RTMPMessage(bh, new MsgHeader(), null), 0));
            stream.getMsg().setBh(bh);

            MsgHeader mh = MsgHeader.read(io, stream.getMsg());
            log.debug("Parsed message header → time={} typeId={} msgLength={} streamId={}",
                    mh.timestamp, mh.typeId, mh.msgLength, mh.streamId);

            if(stream.getSize() == 0 && mh.msgLength > 0) {
                stream.setBuf(ByteBuffer.allocate(mh.msgLength));
            }
            appendChunkPayload(io, stream);

            if (stream.isComplete()) {
                stream.getMsg().setPayload(stream.getMessage());
                Dispatcher.dispatch(stream.getMsg());
                stream.reset(mh.msgLength);
            }

        }
    }

    private void appendChunkPayload(final ServerIO io, final ChunkStream stream) throws IOException {
        int toRead = Math.min(stream.remainingBytes(), CHUNK_SIZE);
         byte[] chunk = io.readBytes(new byte[toRead]);
         stream.append(chunk);
    }

}
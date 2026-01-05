package com.plat.app.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.ByteBuffer;
import com.plat.app.chunks.BasicHeader;
import com.plat.app.chunks.ChunkStream;
import com.plat.app.chunks.MsgHeader;
import com.plat.app.handlers.Dispatcher;
import com.plat.app.handlers.HandshakeHandler;
import com.plat.app.handlers.ServerIO;
import com.plat.app.handlers.StreamHandler;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

@Slf4j
public class RtmpServer {
    private static final int PORT = 1935;
    private static final int CHUNK_SIZE = 128;

    private boolean running;
    private final StreamHandler streamHandler;
    private Dispatcher dispatcher;

    public RtmpServer() {
        running = false;
        streamHandler = new StreamHandler();
        dispatcher = null;
    }

    public static void main(String[] args) {
        val server = new RtmpServer();
        server.createTCPSocket();
    }

    private void createTCPSocket() {
        try (ServerSocket ss = new ServerSocket(PORT);
             val client = ss.accept()) {
            log.debug("Server running on {}", PORT);

            val io = new ServerIO(client);
            dispatcher = new Dispatcher(io, streamHandler);
            val hh = new HandshakeHandler(io);

            if (!hh.performHandshake()) {
                log.info("Handshake failed");
                return;
            }

            running = true;
            parseDataChunks(io);

        } catch (final IOException ex) {
            log.error("TCP connection failed { }", ex);
        }
    }


    private void parseDataChunks(final ServerIO io) throws IOException {
        while (running) {
            //val dispatcher = new Dispatcher(io, streamHandler);
            val bh = BasicHeader.read(io);
            log.debug("Parsed basic header → fmt={} csid={}", bh.fmt, bh.csid);

            val stream = streamHandler.get(bh);
            stream.getMsg().setBh(bh); //why is this needed? incase the bh was for an existing message

            val mh = MsgHeader.read(io, stream.getMsg());
            log.debug("Parsed message header → time={} typeId={} msgLength={} streamId={}",
                    mh.timestamp, mh.typeId, mh.msgLength, mh.streamId);

            if (bh.fmt <= 1) {
                stream.setBuf(ByteBuffer.allocate(mh.msgLength));
            }
            appendChunkPayload(io, stream);

            if (stream.isComplete()) {
                stream.getMsg().setPayload(stream.getMessage()); //do we need to fetch all the message first?
                dispatcher.dispatch(stream.getMsg());
                stream.reset(mh.msgLength);
            }
        }
    }

    private void appendChunkPayload(final ServerIO io, final ChunkStream stream) throws IOException {
        int toRead = Math.min(stream.remainingBytes(), (int) streamHandler.getChunkSize());
        if (toRead <= 0) return;
        byte[] chunk = io.readBytes(new byte[toRead]);
        stream.append(chunk);
    }

}
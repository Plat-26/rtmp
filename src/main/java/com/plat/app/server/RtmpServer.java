package com.plat.app.server;

import java.io.IOException;
import java.net.ServerSocket;
import com.plat.app.handlers.Dispatcher;
import com.plat.app.handlers.HandshakeHandler;
import com.plat.app.handlers.ServerIO;
import com.plat.app.handlers.StreamHandler;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

@Slf4j
public class RtmpServer {
    private static final int PORT = 1935;

    @Setter
    public static boolean running;
    private final StreamHandler streamHandler;

    public RtmpServer() {
        running = false;
        streamHandler = new StreamHandler();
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
            val dispatcher = new Dispatcher(io, streamHandler);
            val hh = new HandshakeHandler(io);

            if (!hh.performHandshake()) {
                log.info("Handshake failed");
                return;
            }

            running = true;
            while (running) {
                val msg = streamHandler.handle(io);
                if (msg.isPresent()) {
                    dispatcher.dispatch(msg.get());
                }
            }

        } catch (final IOException ex) {
            log.error("TCP connection failed { }", ex);
        } catch (final Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
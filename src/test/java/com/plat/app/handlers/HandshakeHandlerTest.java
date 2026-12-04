package com.plat.app.handlers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.plat.app.constants.RtmpConstants.HANDSHAKE_PACKET_SIZE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HandshakeHandlerTest {
    @Mock
    private static ServerIO io;

    private static HandshakeHandler handler;

    @BeforeEach
    void setup() {
       handler = new HandshakeHandler(io);
    }

    @Test
    void performHandshake() throws IOException {
        when(io.readVersion()).thenReturn((byte) 0x03);

        byte[] c1 = constructC1();
        AtomicReference<byte[]> s1 = new AtomicReference<>();
        AtomicReference<byte[]> s2 = new AtomicReference<>();
        AtomicInteger writeCount = new AtomicInteger();

        //extract s1 and s2
        doAnswer(invocation -> {
            byte[] bytes = invocation.getArgument(0);

            if (writeCount.getAndIncrement() == 0) {
                s1.set(bytes.clone());
            } else {
                s2.set(bytes.clone());
            }

            return null;
        }).when(io).writeBytes(any(byte[].class));

        // return c1 and c2
        when(io.readHandshake())
                .thenReturn(c1)
                .thenAnswer(invocation -> {
                    byte[] c2 = s1.get().clone();
                    ByteBuffer.wrap(c2).putInt(4, 12345);

                    return c2;
                });

        assertTrue(handler.performHandshake());
        verify(io, times(2)).readHandshake();
        verify(io, times(2)).writeBytes(any(byte[].class));

        assertTrue(Arrays.equals(c1, 0, 4, s2.get(), 0, 4));
        assertTrue(Arrays.equals(c1, 8, HANDSHAKE_PACKET_SIZE, s2.get(), 8, HANDSHAKE_PACKET_SIZE));
    }

    @Test
    void performHandshake_returnsFalseForInvalidC2() throws IOException {
        when(io.readVersion()).thenReturn((byte) 0x03);

        byte[] c1 = constructC1();
        AtomicReference<byte[]> s1 = new AtomicReference<>();

        doAnswer(invocation -> {
            byte[] bytes = invocation.getArgument(0);
            if(s1.get() == null) {
                s1.set(bytes.clone());
            }
            return null;
        }).when(io).writeBytes(any(byte[].class));

        when(io.readHandshake())
                .thenReturn(c1)
                .thenAnswer(invocation -> {
                    byte[] c2 = s1.get().clone();
                    // modify time form c1 to construct invalid c2
                    c2[0]^= 0x01;

                    return c2;
                });
        assertFalse(handler.performHandshake());
    }

    @Test
    void performHandshake_returnsFalseForInvalidC2Length() throws IOException {
        when(io.readVersion()).thenReturn((byte) 0x03);

        byte[] c1 = constructC1();
        byte[] c2 = new byte[] {0x00,0x00,0x00,0x00,0x00};
        when(io.readHandshake()).thenReturn(c1, c2);

        assertFalse(handler.performHandshake());
    }

    @Test
    void performHandshake_returnsFalseForInvalidVersion() throws IOException {
        when(io.readVersion()).thenReturn((byte) 0x02);

        assertFalse(handler.performHandshake());
        verify(io, never()).readHandshake();
    }

    private byte[] constructC1() {
        ByteBuffer buf = ByteBuffer.allocate(HANDSHAKE_PACKET_SIZE);

        buf.putInt(0);
        buf.putInt(0);

        byte[] rnd = new byte[HANDSHAKE_PACKET_SIZE - 8];
        new Random().nextBytes(rnd);
        buf.put(rnd);

        return buf.array();
    }
}
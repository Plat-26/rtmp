package com.plat.app.handlers;

import lombok.val;
import org.junit.jupiter.api.Test;
import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.*;

class MessageParserTest {

    @Test
    void decodesBoolean() {
        val bool = new byte[] {0x01, 0x01, 0x1, 0x00};

        val decoded = MessageParser.decodeData(bool);

        assertNotNull(decoded);
        assertEquals(2, decoded.size());
        assertEquals(true, decoded.get(0));
        assertEquals(false, decoded.get(1));
    }

    @Test
    void decodesString() {
        val testBuf = ByteBuffer.allocate(10);
        testBuf.put((byte) 0x02);
        testBuf.putShort((short) 7);
        testBuf.put("message".getBytes());

        val decoded = MessageParser.decodeData(testBuf.array());

        assertNotNull(decoded);
        assertEquals(1, decoded.size());
        assertEquals("message", decoded.get(0));
    }

    @Test
    void decodesNumbers() {
        val testBuf = ByteBuffer.allocate(9);
        testBuf.put((byte) 0x00);
        testBuf.putDouble(11.1);

        val decoded = MessageParser.decodeData(testBuf.array());

        assertNotNull(decoded);
        assertEquals( 1, decoded.size());
        assertEquals(11.1, decoded.get(0));
    }

    @Test
    void decodesNullAndUndefined() {
        val nullValues = new byte[] {0x05, 0x06};

        val decoded = MessageParser.decodeData(nullValues);

        assertNotNull(decoded);
        assertEquals(2, decoded.size());
        assertNull(decoded.get(0));
        assertNull(decoded.get(1));
    }
}
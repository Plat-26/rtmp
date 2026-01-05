package com.plat.app.handlers;

import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

@Slf4j
public class FlvWriter {

    public static void write(String name, int tagType, int datasize, int timestamp, byte[] data, int prev) {
        log.info("Writing to disk");

        try (val fileOutputStream = new FileOutputStream(name) {

        }) {
            val length = 419;
            //tagType - 1 byte
            //3 byte - datasize
            //3 byte - timestamp
            //1 byte - ext timestamp
            // data
            // 4

            fileOutputStream.write((byte) 0x08);
            fileOutputStream.write((byte) ((length >> 16) & 0xFF));
            fileOutputStream.write((byte) ((length >> 8) & 0xFF));
            fileOutputStream.write((byte) (length & 0xFF));
            val time = 1496;
            fileOutputStream.write((byte) ((time >> 24) & 0xFF));
            fileOutputStream.write((byte) ((time >> 16) & 0xFF));
            fileOutputStream.write((byte) ((time >> 8) & 0xFF));
            fileOutputStream.write((byte) (time & 0xFF));
            fileOutputStream.write(new byte[]{0, 0, 0});
            fileOutputStream.write(data);
            fileOutputStream.write(ByteBuffer.allocate(4).putInt(430).array());
            log.info("wrote it all");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}

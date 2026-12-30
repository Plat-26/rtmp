package com.plat.app.handlers;

import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.ProtocolException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import static com.plat.app.constants.RtmpConstants.T_AUDIO;
import static com.plat.app.constants.RtmpConstants.T_DATA_MESSAGE;
import static com.plat.app.constants.RtmpConstants.T_VIDEO;

@Slf4j
public class FlvWriter {

    private final static int FLV_HEADER_SIZE = 9;
    private final static int TAG_HEADER_SIZE = 11;

    private final static byte FLV_VERSION = 0x01;
    private final static byte AUDIO_FLAG = 0x04;
    private final static byte VIDEO_FLAG = 0x01;

    private final Map<Integer, Byte> flags;

    public FlvWriter() {
        this.flags = new HashMap<>();
    }

    public void write(String name, byte dataType, long timestamp, byte[] data, int streamId) throws ProtocolException {
        val isFirst = !flags.containsKey(streamId);
        val filename = name + ".flv";
        val mediaFlag = getMediaFlag(dataType);

        try (val fileOutputStream = new FileOutputStream(filename, !isFirst)) {
            if (isFirst) {
                byte [] header = buildHeader(mediaFlag);
                fileOutputStream.write(header);

                // previousTagSize0
                fileOutputStream.write(ByteBuffer.allocate(Integer.BYTES).putInt(0).array());
                flags.put(streamId, mediaFlag);
            } else {
                byte currentFlag = flags.get(streamId);
                byte combinedFlag = (byte) (currentFlag | mediaFlag);

                if (combinedFlag != currentFlag) {
                    updateMediaFlag(filename, combinedFlag);
                    flags.put(streamId, combinedFlag);
                }
            }

            val dataSize = data.length;
            val tagSize = TAG_HEADER_SIZE + dataSize;
            val tag = ByteBuffer.allocate(tagSize);

            tag.put(dataType);

            // 24 bits size
            tag.put((byte) ((dataSize >> 16) & 0xFF));
            tag.put((byte) ((dataSize >> 8) & 0xFF));
            tag.put((byte) (dataSize & 0xFF));

            // 32 bits timestamp: lower 24 bits then upper 8 bits
            tag.put((byte) ((timestamp >> 16) & 0xFF));
            tag.put((byte) ((timestamp >> 8) & 0xFF));
            tag.put((byte) (timestamp & 0xFF));

            tag.put((byte) ((timestamp >> 24) & 0xFF));

            // streamId which is always 0
            tag.put(new byte[]{0, 0, 0});

            //payload
            tag.put(data);
            fileOutputStream.write(tag.array());

            // previousTagSize
            fileOutputStream.write(ByteBuffer.allocate(Integer.BYTES).putInt(tagSize).array());

            log.debug("FLV {} tag with size {} written for stream id {}", dataType, dataSize, streamId);
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }
    }

    private byte[] buildHeader(byte mediaFlag) throws ProtocolException {
        val header = ByteBuffer.allocate(FLV_HEADER_SIZE);

        header.put("FLV".getBytes(StandardCharsets.UTF_8));
        header.put(FLV_VERSION);
        header.put(mediaFlag);
        header.putInt(FLV_HEADER_SIZE);

        return header.array();
    }

    private byte getMediaFlag(byte dataType) throws ProtocolException {
        return switch (dataType) {
            case T_AUDIO -> AUDIO_FLAG;
            case T_VIDEO -> VIDEO_FLAG;
            case T_DATA_MESSAGE -> 0x00;
            default -> throw new ProtocolException("Unexpected type: " + dataType);
        };
    }

    private void updateMediaFlag(String filename, byte mediaFlag) {
        try (var file = new RandomAccessFile(filename, "rw")) {
            file.seek(4);
            file.writeByte(mediaFlag);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}

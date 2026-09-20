package com.plat.app.handlers;

import com.plat.app.types.AmfOType;
import com.plat.app.types.AmfObject;
import com.plat.app.types.CommandMsg;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
public class MessageParser {

    private static final byte[] OBJECT_END = { 0x00, 0x00, 0x09 };

    public static byte[] encode(List<AmfObject> objs) {
        val buf = new ByteArrayOutputStream();
        for(AmfObject obj : objs) {
            encodeAmf0Value(obj, buf);
        }
        return buf.toByteArray();
    }

    protected static List<Object> decodeData(byte[] msg) {
        List<Object> data = new ArrayList<>();
        val cur = new ByteCursor(msg);
        while (cur.remaining() > 0) {
            val decoded = readAmf0Value(cur);
            data.add(decoded);
        }
        log.info("Decoded: {}", data);
        return data;
    }
    public static CommandMsg decode(byte[] msg) {
        //do we have the full message?
        val cur = new ByteCursor(msg);
        val cmd = (String) readAmf0Value(cur);
        log.info("Got command {}", cmd);
        val txn = (double) readAmf0Value(cur);
        val args = readAmf0Value(cur);
        String streamKey = null;
        if(cur.remaining() > 0) {
            streamKey = (String) readAmf0Value(cur);
            log.info("StreamKey {}", streamKey);
        }
        if(cur.remaining() > 0) {
            log.info("Still has some left");
            val extra = (String) readAmf0Value(cur);
            log.info("Extra {}", extra);
        }
        //should read other types of values if they exist
        log.debug("cmd={}, txn={}, args={}", cmd, txn, args);
        return new CommandMsg(cmd, txn, args, streamKey);
    }

    static Map<String,Object> parseObject(ByteCursor cur){
        Map<String,Object> out = new java.util.LinkedHashMap<>();
        int keyLen;
        while (true) {
            keyLen = cur.readU16BE();
            if (keyLen == 0 || keyLen > cur.remaining()) {
                int end = cur.readU8();
                if (end != 0x09) throw new IllegalStateException("Bad object-end");
                break;
            }
            val key = cur.strN(keyLen);
            val value = readAmf0Value(cur);
            out.put(key, value);
        }
        return out;
    }

    static void encodeObject(Map<String, AmfObject> obj, ByteArrayOutputStream buf) {
        for(Map.Entry<String, AmfObject> entry : obj.entrySet()) {
            write16BELen(entry.getKey().length(), buf);
            buf.writeBytes(entry.getKey().getBytes());
            encodeAmf0Value(entry.getValue(), buf);
        }
        buf.writeBytes(OBJECT_END);
    }

    private static void encodeAmf0Value(AmfObject obj, ByteArrayOutputStream buf){
        val type = obj.getType();
        switch (type) {
            case STRING: {
                val str = (String) obj.getValue();
                buf.write(AmfOType.STRING.getMarker());
                write16BELen(str.length(), buf);
                buf.writeBytes(str.getBytes());
                return;
            }
            case LONG_STRING: {
                val str = (String) obj.getValue();
                buf.write(AmfOType.LONG_STRING.getMarker());
                write24BELen(str.length(), buf);
                buf.writeBytes(str.getBytes());
                return;
            }
            case NUMBER: {
                buf.write(AmfOType.NUMBER.getMarker());
                buf.writeBytes(ByteBuffer.allocate(8).putDouble((Double)obj.getValue()).array());
                return;
            }
            case OBJECT: {
                buf.write(AmfOType.OBJECT.getMarker());
                encodeObject((Map<String, AmfObject>) obj.getValue(), buf);
                return;
            }
            case NULL: {
                buf.write(AmfOType.NULL.getMarker());
                return;
            }
            default: throw new UnsupportedOperationException("Object type is not supported"+ obj);
        }
    }

    private static Object readAmf0Value(final ByteCursor cur){
        int marker = cur.readU8();
        switch (marker) {
            // String
            case 0x02: return cur.str16();
            // Number (double)
            case 0x00: return cur.readDoubleBE();
            // Boolean
            case 0x01: return cur.readU8() != 0;
            // Null
            case 0x05: return null;
            // Undefined → map to null
            case 0x06: return null;
            // Object
            case 0x03: return parseObject(cur);
            // ECMA Array
            case 0x08: {
                cur.readU32BE(); // count hint (ignore)
                return parseObject(cur); // same termination rule
            }
            // Strict Array
            case 0x0A: {
                long n = cur.readU32BE();
                java.util.List<Object> arr = new java.util.ArrayList<>((int)n);
                for (int i=0;i<n;i++) arr.add(readAmf0Value(cur));
                return arr;
            }
            // Long String
            case 0x0C: { int len = (int)cur.readU32BE(); return cur.strN(len); }
            default: throw new UnsupportedOperationException("AMF0 type 0x"+Integer.toHexString(marker));
        }
    }

    private static void write16BELen(int len,  ByteArrayOutputStream buf) {
        buf.write((byte) ((len >> 8) & 0xFF));
        buf.write((byte) (len & 0xFF));
    }

    private static void write24BELen(int len,  ByteArrayOutputStream buf) {
        buf.write((byte) ((len >> 16) & 0xFF));
        buf.write((byte) ((len >> 8) & 0xFF));
        buf.write((byte) (len & 0xFF));
    }
}

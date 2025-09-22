package com.plat.app.handlers;

import com.plat.app.types.CommandMsg;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.util.Map;

@Slf4j
public class AMF0Decoder {

    public static CommandMsg decode(byte[] msg) {
        val cur = new ByteCursor(msg);
        val cmd = (String) readAmf0Value(cur);
        val txn = (double) readAmf0Value(cur);
        val args = readAmf0Value(cur);
        log.debug("cmd={}, txn={}, args={}", cmd, txn, args);
        return new CommandMsg(cmd, txn, args);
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

    private static Object readAmf0Value(ByteCursor cur){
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
}

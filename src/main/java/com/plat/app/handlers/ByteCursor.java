package com.plat.app.handlers;

final class ByteCursor {

    private final byte[] buf;
    private int pos;

    ByteCursor(byte[] buf) { this.buf = buf; this.pos = 0; }

    int remaining() { return buf.length - pos; }

    int readU8() {
        if (remaining() < 1) throw new IndexOutOfBoundsException("u8");
        return buf[pos++] & 0xFF;
    }

    int readU16BE() {
        if (remaining() < 2) throw new IndexOutOfBoundsException("u16");
        int v = ((buf[pos] & 0xFF) << 8) | (buf[pos+1] & 0xFF);
        pos += 2;
        return v;
    }

    long readU32BE() {
        if (remaining() < 4) throw new IndexOutOfBoundsException("u32");
        long v = ((long)(buf[pos]   & 0xFF) << 24)
                | ((long)(buf[pos+1] & 0xFF) << 16)
                | ((long)(buf[pos+2] & 0xFF) <<  8)
                | ((long)(buf[pos+3] & 0xFF));
        pos += 4;
        return v;
    }

    double readDoubleBE() {
        if (remaining() < 8) throw new IndexOutOfBoundsException("double");
        long bits = ((long)(buf[pos]   & 0xFF) << 56)
                | ((long)(buf[pos+1] & 0xFF) << 48)
                | ((long)(buf[pos+2] & 0xFF) << 40)
                | ((long)(buf[pos+3] & 0xFF) << 32)
                | ((long)(buf[pos+4] & 0xFF) << 24)
                | ((long)(buf[pos+5] & 0xFF) << 16)
                | ((long)(buf[pos+6] & 0xFF) <<  8)
                | ((long)(buf[pos+7] & 0xFF));
        pos += 8;
        return Double.longBitsToDouble(bits);
    }

    byte[] readBytes(int n) {
        if (remaining() < n) throw new IndexOutOfBoundsException("bytes");
        byte[] out = new byte[n];
        System.arraycopy(buf, pos, out, 0, n);
        pos += n;
        return out;
    }

    String readString16() {
        int len = readU16BE();                 // AMF0 short string length (BE)
        byte[] s = readBytes(len);
        return new String(s, java.nio.charset.StandardCharsets.UTF_8);
    }

    String readString32() {
        long len = readU32BE();                // AMF0 long string length (BE)
        if (len > Integer.MAX_VALUE) throw new IllegalArgumentException("String too long");
        byte[] s = readBytes((int) len);
        return new String(s, java.nio.charset.StandardCharsets.UTF_8);
    }

    int position() { return pos; }
    void position(int newPos) { this.pos = newPos; }
    String strN(int n){
        String s = new String(buf, pos, n, java.nio.charset.StandardCharsets.UTF_8);
        pos+=n;
        return s;
    }
    String str16(){ return strN(readU16BE()); }

}

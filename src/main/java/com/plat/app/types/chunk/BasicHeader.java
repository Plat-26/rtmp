package com.plat.app.types.chunk;

import com.plat.app.handlers.ServerIO;
import lombok.extern.slf4j.Slf4j;
import java.io.IOException;

@Slf4j
public class BasicHeader {

    public int csid;
    public int fmt;

    public BasicHeader(int fmt, int csid) {
        this.fmt = fmt;
        this.csid = csid;
    }

    public static BasicHeader read(final ServerIO io) throws IOException {
        int b = io.readByte() & 0xFF;
        int fmt = (b >>> 6) & 0x03;
        int csid = b & 0x3F;

        if (csid == 0) {
            // 2nd byte + 64
            csid = (io.readByte() & 0xFF) + 64;
        } else if (csid == 1) {
            // third byte*256 + second byte + 64
            int lo = io.readByte() & 0xFF;
            int hi = io.readByte() & 0xFF;
            csid =  64 + lo + (hi << 8);
        }

        log.debug("Parsed basic header → fmt={} csid={}", fmt, csid);
        return new BasicHeader(fmt, csid);
    }
}

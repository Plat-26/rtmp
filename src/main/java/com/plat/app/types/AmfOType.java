package com.plat.app.types;

import lombok.Getter;

@Getter
public enum AmfOType {

    NUMBER((byte) (0) ),
    BOOLEAN((byte) 0x01),
    STRING((byte) (0x02 & 0xFF)),
    LONG_STRING((byte) 0x0C),
    OBJECT((byte) 0x03),
    NULL((byte) 0x05);

    private final byte marker;

    AmfOType(byte marker) {
        this.marker = marker;
    }

}

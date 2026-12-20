package com.plat.app.types.chunk;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class RTMPMessage {
    BasicHeader bh;
    MsgHeader mh;
    byte[] payload;
}

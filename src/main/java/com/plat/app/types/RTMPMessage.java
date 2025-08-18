package com.plat.app.types;

import com.plat.app.chunks.BasicHeader;
import com.plat.app.chunks.MsgHeader;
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

package com.plat.app.types;

import lombok.AllArgsConstructor;
import lombok.Generated;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class ChunkState {
    int csid;
    int msgLength;
    int prevTimeStamp;
    boolean readExtendedTimeStamp;
}

package com.plat.app.types;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CommandMsg {
    private String cmd;
    private double txn;
    private Object args;
    private String streamKey;
}

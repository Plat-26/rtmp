package com.plat.app.types;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.LinkedList;

@Getter
@AllArgsConstructor
public class CommandMsg {
    private String cmd;
    private double txn;
    private Object cmdObject;
    private LinkedList<Object> data;
}

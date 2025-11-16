package com.plat.app.types;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AmfObject {
    private AmfOType type;
    private Object value;
}

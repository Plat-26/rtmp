package com.plat.app.types;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class MediaStream {
    String name;
    String state;
    byte[] metadata;
}

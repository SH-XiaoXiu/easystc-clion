package cn.xiuxius.embedded.toolwindow.model;

import lombok.Getter;

@Getter
public enum PorResetDelayType {
    SHORT("short"), LONG("long"), DEFAULT("default");

    private final String value;


    PorResetDelayType(String value) {
        this.value = value;
    }
}

package cn.xiuxius.embedded.toolwindow.model;

import lombok.Getter;

@Getter
public enum ClockSourceType {
    EXTERNAL("external"), INTERNAL("internal"), DEFAULT("default");

    private final String value;

    ClockSourceType(String value) {
        this.value = value;
    }
}
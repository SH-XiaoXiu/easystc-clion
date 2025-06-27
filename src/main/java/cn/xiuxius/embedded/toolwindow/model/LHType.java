package cn.xiuxius.embedded.toolwindow.model;

import lombok.Getter;

@Getter
public enum LHType {
    LOW("low"),
    HIGH("high"),
    DEFAULT("default");
    private final String value;
    LHType(String value) {
        this.value = value;
    }
}

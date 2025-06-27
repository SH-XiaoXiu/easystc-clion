package cn.xiuxius.embedded.toolwindow.model;

import lombok.Getter;

@Getter
public enum LMHType {
    LOW("low"),
    MID("mid"),
    HIGH("high"),
    DEFAULT("default");
    private final String value;

    LMHType(String value) {
        this.value = value;
    }
}

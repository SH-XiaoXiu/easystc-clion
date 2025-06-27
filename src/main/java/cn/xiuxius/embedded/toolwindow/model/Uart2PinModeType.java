package cn.xiuxius.embedded.toolwindow.model;

import lombok.Getter;

@Getter
public enum Uart2PinModeType {
    DEFAULT("default"), PASSTHROUGH("passthrough"), REMAP("remap");
    private final String value;

    Uart2PinModeType(String value) {
        this.value = value;
    }
}

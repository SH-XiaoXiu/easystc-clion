package cn.xiuxius.embedded.runconfig.ui;

import cn.xiuxius.embedded.runconfig.EasySTCRunConfigurationOptions;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;

public interface TaskSettingsPanel {
    @NotNull
    JPanel getComponent();
    void resetFrom(@NotNull EasySTCRunConfigurationOptions options);
    void applyTo(@NotNull EasySTCRunConfigurationOptions options);
}


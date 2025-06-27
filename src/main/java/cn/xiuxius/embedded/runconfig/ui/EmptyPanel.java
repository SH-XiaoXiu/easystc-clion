package cn.xiuxius.embedded.runconfig.ui;

import cn.xiuxius.embedded.runconfig.EasySTCRunConfigurationOptions;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;

public class EmptyPanel implements TaskSettingsPanel {
    private final JPanel panel = new JPanel();

    @Override
    public @NotNull JPanel getComponent() {
        return panel;
    }

    @Override
    public void resetFrom(@NotNull EasySTCRunConfigurationOptions options) {}

    @Override
    public void applyTo(@NotNull EasySTCRunConfigurationOptions options) {}
}

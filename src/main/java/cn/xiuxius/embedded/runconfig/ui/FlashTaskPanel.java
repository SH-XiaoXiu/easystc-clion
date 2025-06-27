package cn.xiuxius.embedded.runconfig.ui;

import cn.xiuxius.embedded.runconfig.EasySTCRunConfigurationOptions;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;

public class FlashTaskPanel implements TaskSettingsPanel {
    private final JBTextField portField = new JBTextField("AUTO");
    private final JPanel panel;

    public FlashTaskPanel() {
        panel = FormBuilder.createFormBuilder()
                .addLabeledComponent("Port:", portField)
                .getPanel();
    }

    @Override
    public @NotNull JPanel getComponent() {
        return panel;
    }

    @Override
    public void resetFrom(@NotNull EasySTCRunConfigurationOptions options) {
        portField.setText(options.getFlushPort());
    }

    @Override
    public void applyTo(@NotNull EasySTCRunConfigurationOptions options) {
        options.setFlushPort(portField.getText().trim());
    }
}
package cn.xiuxius.embedded;

import com.intellij.openapi.options.SettingsEditor;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;

public class EasySTCSettingsEditor extends SettingsEditor<EasySTCRunConfiguration> {

    private final JComboBox<Action> actionComboBox = new ComboBox<>(Action.values());
    private final JBCheckBox buildCleanCheckbox = new JBCheckBox("Clean before build");
    private final JBTextField flushPortField = new JBTextField("AUTO");
    private final JBTextField comPortField = new JBTextField();
    private final JBTextField comRateField = new JBTextField();

    private final JPanel cardPanel = new JPanel(new CardLayout());
    private final JPanel mainPanel;

    public EasySTCSettingsEditor() {
        cardPanel.add(buildPanel(), Action.BUILD.name());
        cardPanel.add(flushPanel(), Action.FLUSH.name());
        cardPanel.add(cleanPanel(), Action.CLEAN.name());

        actionComboBox.addActionListener(e -> {
            Action selected = (Action) actionComboBox.getSelectedItem();
            ((CardLayout) cardPanel.getLayout()).show(cardPanel, selected.name());
        });

        mainPanel = FormBuilder.createFormBuilder()
                .addLabeledComponent("Action:", actionComboBox)
                .addComponent(cardPanel)
                .getPanel();
    }

    private JPanel buildPanel() {
        return FormBuilder.createFormBuilder()
                .addComponent(buildCleanCheckbox)
                .getPanel();
    }

    private JPanel flushPanel() {
        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Port:", flushPortField)
                .getPanel();
    }

    private JPanel cleanPanel() {
        return new JPanel(); // CLEAN has no options
    }


    @Override
    protected void resetEditorFrom(@NotNull EasySTCRunConfiguration config) {
        Action action = config.getAction();
        actionComboBox.setSelectedItem(action);

        buildCleanCheckbox.setSelected(config.getOptions().isBuildClean());
        flushPortField.setText(config.getOptions().getFlushPort());
        comPortField.setText(config.getOptions().getComPort());
        comRateField.setText(config.getOptions().getComRate());

        ((CardLayout) cardPanel.getLayout()).show(cardPanel, action.name());
    }

    @Override
    protected void applyEditorTo(@NotNull EasySTCRunConfiguration config) {
        Action selected = (Action) actionComboBox.getSelectedItem();
        if (selected == null) {
            selected = Action.BUILD;
        }
        config.setAction(selected);

        switch (selected) {
            case BUILD -> config.getOptions().setBuildClean(buildCleanCheckbox.isSelected());
            case FLUSH -> config.getOptions().setFlushPort(flushPortField.getText().trim());
            default -> {}
        }
    }

    @Override
    protected @NotNull JComponent createEditor() {
        return mainPanel;
    }
}

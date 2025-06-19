package cn.xiuxius.embedded.wizard;
import com.intellij.ide.util.projectWizard.SettingsStep;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.openapi.ui.ValidationInfo;
import com.intellij.platform.WebProjectGenerator;
import com.intellij.util.containers.ContainerUtil;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.List;

public class EasySTCGeneratorPeer implements WebProjectGenerator.GeneratorPeer<EasySTCSettings> {

    private final List<WebProjectGenerator.SettingsStateListener> myStateListeners = ContainerUtil.createLockFreeCopyOnWriteList();
    private final EasySTCSettingsPanel settingsPanel;
    private final EasySTCSettings settings;

    public EasySTCGeneratorPeer(EasySTCSettings settings) {
        this.settings = settings;
        settingsPanel = new EasySTCSettingsPanel();
        settingsPanel.projectNameField.setText(settings.getProjectName());
        settingsPanel.keilPathField.setText(settings.getKeilPath());
        settingsPanel.baseProjectFileField.setText(settings.getBaseProjectFile());
    }

    @Override
    public @NotNull JComponent getComponent(@NotNull TextFieldWithBrowseButton locationField, @NotNull Runnable checkValid) {
        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Project name", settingsPanel.projectNameField)
                .addLabeledComponent("Keil path", settingsPanel.keilPathField)
                .addLabeledComponent("Base project file", settingsPanel.baseProjectFileField)
                .getPanel();
    }

    @Override
    public void buildUI(@NotNull SettingsStep settingsStep) {
        settingsStep.addSettingsField("Project name", settingsPanel.projectNameField);
        settingsStep.addSettingsField("Keil path", settingsPanel.keilPathField);
        settingsStep.addSettingsField("Base project file", settingsPanel.baseProjectFileField);
    }

    @Override
    public @Nullable ValidationInfo validate() {
        String name = settingsPanel.projectNameField.getText().trim();
        String keil = settingsPanel.keilPathField.getText().trim();
        String baseFile = settingsPanel.baseProjectFileField.getText().trim();

        if (name.isEmpty()) {
            return new ValidationInfo("Project name cannot be empty.", settingsPanel.projectNameField);
        }
        if (name.contains(" ")) {
            return new ValidationInfo("Project name cannot contain spaces.", settingsPanel.projectNameField);
        }
        if (keil.isEmpty()) {
            return new ValidationInfo("Keil path cannot be empty.", settingsPanel.keilPathField);
        }
        if (baseFile.isEmpty()) {
            return new ValidationInfo("Base project file cannot be empty.", settingsPanel.baseProjectFileField);
        }
        if (!baseFile.toLowerCase().endsWith(".uvproj")) {
            return new ValidationInfo("Base project file must be a .uvproj file.", settingsPanel.baseProjectFileField);
        }
        return null;
    }

    @Override
    public boolean isBackgroundJobRunning() {
        return false;
    }

    @Override
    public void addSettingsStateListener(WebProjectGenerator.@NotNull SettingsStateListener settingsStateListener) {
        myStateListeners.add(settingsStateListener);
    }

    @Override
    public @NotNull EasySTCSettings getSettings() {
        settings.setProjectName(settingsPanel.projectNameField.getText().trim());
        settings.setKeilPath(settingsPanel.keilPathField.getText().trim());
        settings.setBaseProjectFile(settingsPanel.baseProjectFileField.getText().trim());
        return settings;
    }
}

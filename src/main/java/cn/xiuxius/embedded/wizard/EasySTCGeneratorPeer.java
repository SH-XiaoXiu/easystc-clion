package cn.xiuxius.embedded.wizard;

import com.intellij.ide.util.projectWizard.SettingsStep;
import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptor;
import com.intellij.openapi.ui.ValidationInfo;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.platform.ProjectGeneratorPeer;
import com.intellij.util.containers.ContainerUtil;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class EasySTCGeneratorPeer implements ProjectGeneratorPeer<EasySTCSettings> {

    private final JTextField projectNameField = new JTextField(20);
    private final JTextField keilPathField = new JTextField(20);
    private final JTextField baseProjectFileField = new JTextField(20);


    private final JPanel mainPanel;
    private EasySTCSettings settings;

    public JPanel getMainPanel() {
        return mainPanel;
    }

    public void setSettings(EasySTCSettings settings) {
        this.settings = settings;
    }

    public EasySTCGeneratorPeer(EasySTCSettings settings) {
        this.settings = settings;
        mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = JBUI.insets(4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Project Name Label
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        mainPanel.add(new JLabel("Project Name:"), gbc);

        // Project Name Field
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        mainPanel.add(projectNameField, gbc);

        // Keil Path Label
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        mainPanel.add(new JLabel("Keil Installation Path:"), gbc);

        // Keil Path Field + Browse Button Panel
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel keilPanel = new JPanel(new BorderLayout());
        keilPanel.add(keilPathField, BorderLayout.CENTER);
        JButton browseKeilButton = new JButton("Browse...");
        keilPanel.add(browseKeilButton, BorderLayout.EAST);
        mainPanel.add(keilPanel, gbc);

        // Base Project File Label
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        mainPanel.add(new JLabel("Base Project File:"), gbc);

        // Base Project File Field + Browse Button Panel
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel baseFilePanel = new JPanel(new BorderLayout());
        baseFilePanel.add(baseProjectFileField, BorderLayout.CENTER);
        JButton browseBaseFileButton = new JButton("Browse...");
        baseFilePanel.add(browseBaseFileButton, BorderLayout.EAST);
        mainPanel.add(baseFilePanel, gbc);

        // 初始化文本框
        projectNameField.setText(settings.getProjectName());
        keilPathField.setText(settings.getKeilPath());
        baseProjectFileField.setText(settings.getBaseProjectFile());

        // Keil Path Browse按钮事件
        browseKeilButton.addActionListener(e -> {
            FileChooserDescriptor descriptor = new FileChooserDescriptor(
                    false, true, false, false, false, false); // 只能选文件夹
            descriptor.setTitle("Select Keil Installation Folder");
            descriptor.setDescription("Please select the Keil installation folder.");
            FileChooser.chooseFile(descriptor, null, null, (VirtualFile file) -> {
                if (file != null) {
                    keilPathField.setText(file.getPath());
                }
            });
        });

        // Base Project File Browse按钮事件
        browseBaseFileButton.addActionListener(e -> {
            FileChooserDescriptor descriptor = new FileChooserDescriptor(
                    true, false, false, false, false, false); // 只能选文件
            descriptor.setTitle("Select Base Project File");
            descriptor.setDescription("Please select the base project file.");
            FileChooser.chooseFile(descriptor, null, null, (VirtualFile file) -> {
                if (file != null) {
                    baseProjectFileField.setText(file.getPath());
                }
            });
        });
    }



    @Override
    public @NotNull JComponent getComponent() {
        return mainPanel;
    }

    @Override
    public void buildUI(@NotNull SettingsStep settingsStep) {
        settingsStep.addSettingsField("Project name:", projectNameField);
        settingsStep.addSettingsField("Keil installation path:", keilPathField);
        settingsStep.addSettingsField("Base project file:", baseProjectFileField);
    }

    @Override
    public @Nullable ValidationInfo validate() {
        // 项目名必填
        String projectName = projectNameField.getText().trim();
        if (projectName.isEmpty()) {
            return new ValidationInfo("Project Name cannot be empty", projectNameField);
        }
        // Keil路径必填
        String keilPath = keilPathField.getText().trim();
        if (keilPath.isEmpty()) {
            return new ValidationInfo("Keil Installation Path cannot be empty", keilPathField);
        }
        java.io.File keilDir = new java.io.File(keilPath);
        if (!keilDir.exists() || !keilDir.isDirectory()) {
            return new ValidationInfo("Keil Installation Path must be a valid directory", keilPathField);
        }
        // 检查 UV4\UV4.exe 是否存在
        java.io.File uv4Exe = new java.io.File(keilDir, "UV4/UV4.exe");
        if (!uv4Exe.exists() || !uv4Exe.isFile()) {
            return new ValidationInfo("Keil directory must contain UV4\\UV4.exe", keilPathField);
        }

        // Base Project File 必填
        String baseProjectFile = baseProjectFileField.getText().trim();
        if (baseProjectFile.isEmpty()) {
            return new ValidationInfo("Base Project File cannot be empty", baseProjectFileField);
        }
        java.io.File baseFile = new java.io.File(baseProjectFile);
        if (!baseFile.exists() || !baseFile.isFile()) {
            return new ValidationInfo("Base Project File must exist", baseProjectFileField);
        }
        // 后缀检查
        if (!baseProjectFile.toLowerCase().endsWith(".uvproj")) {
            return new ValidationInfo("Base Project File must have .uvproj extension", baseProjectFileField);
        }

        return null; // 全部校验通过
    }


    @Override
    public boolean isBackgroundJobRunning() {
        return false;
    }

    @Override
    public @NotNull EasySTCSettings getSettings() {
        settings.setKeilPath(keilPathField.getText().trim());
        settings.setProjectName(projectNameField.getText().trim());
        settings.setBaseProjectFile(baseProjectFileField.getText().trim());
        return settings;
    }


}

package cn.xiuxius.embedded.wizard;

import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptor;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.ui.JBUI;

import javax.swing.*;
import java.awt.*;

public class EasySTCSettingsPanel extends JPanel {

    public final JTextField projectNameField = new JTextField(20);
    public final JTextField keilPathField = new JTextField(20);
    public final JTextField baseProjectFileField = new JTextField(20);

    public EasySTCSettingsPanel() {
        super(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = JBUI.insets(4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Project Name
        gbc.gridx = 0;
        gbc.gridy = 0;
        add(new JLabel("Project Name:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        add(projectNameField, gbc);

        // Keil Path
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        add(new JLabel("Keil Installation Path:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel keilPanel = new JPanel(new BorderLayout());
        keilPanel.add(keilPathField, BorderLayout.CENTER);
        JButton browseKeilButton = new JButton("Browse...");
        keilPanel.add(browseKeilButton, BorderLayout.EAST);
        add(keilPanel, gbc);

        browseKeilButton.addActionListener(e -> {
            FileChooserDescriptor descriptor = new FileChooserDescriptor(false, true, false, false, false, false);
            descriptor.setTitle("Select Keil Installation Folder");
            FileChooser.chooseFile(descriptor, null, null, (VirtualFile file) -> {
                if (file != null) {
                    keilPathField.setText(file.getPath());
                }
            });
        });

        // Base Project File
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.weightx = 0;
        add(new JLabel("Base Project File:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel baseFilePanel = new JPanel(new BorderLayout());
        baseFilePanel.add(baseProjectFileField, BorderLayout.CENTER);
        JButton browseBaseFileButton = new JButton("Browse...");
        baseFilePanel.add(browseBaseFileButton, BorderLayout.EAST);
        add(baseFilePanel, gbc);

        browseBaseFileButton.addActionListener(e -> {
            FileChooserDescriptor descriptor = new FileChooserDescriptor(true, false, false, false, false, false);
            descriptor.setTitle("Select Base Project File");
            FileChooser.chooseFile(descriptor, null, null, (VirtualFile file) -> {
                if (file != null) {
                    baseProjectFileField.setText(file.getPath());
                }
            });
        });
    }
}

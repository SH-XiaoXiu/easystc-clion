package cn.xiuxius.embedded.wizard;

import cn.xiuxius.embedded.EasySTCIcons;
import com.intellij.ide.util.projectWizard.WebProjectTemplate;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.ValidationInfo;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.platform.ProjectGeneratorPeer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.io.File;
import java.io.IOException;

public class EasySTCProjectGenerator extends WebProjectTemplate<EasySTCSettings> {

    @Override
    public String getId() {
        return "EASY_STC";
    }

    @Override
    public Icon getLogo() {
        return EasySTCIcons.LOGO_ICON;
    }


    @Override
    public @NotNull ProjectGeneratorPeer<EasySTCSettings> createPeer() {
        return new EasySTCGeneratorPeer(EasySTCSettings.getInstance());
    }


    @Override
    public void generateProject(@NotNull Project project,
                                    @NotNull VirtualFile baseDir,
                                @NotNull EasySTCSettings settings,
                                @NotNull Module module) {

        File workingDir = new File(baseDir.getPath());

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "easystc.exe",
                    "init",
                    settings.getBaseProjectFile(),
                    settings.getProjectName(),
                    "-p", workingDir.getAbsolutePath(),
                    "-k", settings.getKeilPath()
            );
            pb.directory(workingDir);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                Messages.showErrorDialog("Failed to initialize the project. Exit code: " + exitCode, "Project Initialization Failed");
            }
        } catch (IOException | InterruptedException e) {
            Messages.showErrorDialog("An error occurred while executing 'easystc.exe': " + e.getMessage(), "Project Initialization Failed");
        }
    }

    @Override
    public @NotNull String getName() {
        return "EasySTC8";
    }

    @Override
    public @Nullable ValidationInfo validateSettings() {
        return super.validateSettings();
    }


    @Override
    public String getDescription() {
        return "Embedded project for EasySTC8";
    }
}

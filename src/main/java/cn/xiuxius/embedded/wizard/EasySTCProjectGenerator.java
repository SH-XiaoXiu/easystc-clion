package cn.xiuxius.embedded.wizard;

import cn.xiuxius.embedded.EasySTCIcons;
import com.intellij.execution.ExecutionException;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.platform.ProjectGeneratorPeer;
import com.jetbrains.cidr.cpp.cmake.projectWizard.generators.CLionProjectGenerator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.io.File;
import java.io.IOException;

public class EasySTCProjectGenerator extends CLionProjectGenerator<EasySTCSettings> {

    private EasySTCGeneratorPeer peer;

    @Override
    public Icon getLogo() {
        return EasySTCIcons.LOGO_ICON;
    }

    @Override
    public @Nullable JComponent getSettingsPanel() {
        return peer.getMainPanel();
    }

    @Override
    public @NotNull ProjectGeneratorPeer<EasySTCSettings> createPeer() {
        EasySTCGeneratorPeer peer = new EasySTCGeneratorPeer(EasySTCSettings.getInstance());
        this.peer = peer;
        return peer;
    }



    @Override
    public @NotNull String getGroupName() {
        return "EasySTC";
    }

    @Override
    public int getGroupOrder() {
        return GroupOrders.EMBEDDED.order + 1;
    }

    @Override
    public @NotNull String getGroupDisplayName() {
        return "EasySTC";
    }

    @Override
    public void generateProject(@NotNull Project project,
                                @NotNull VirtualFile baseDir,
                                @NotNull EasySTCSettings settings,
                                @NotNull Module module) {

        String easyStcHome = System.getenv("EASY_STC_HOME");
        if (easyStcHome == null || easyStcHome.isBlank()) {
            Messages.showErrorDialog("Environment variable 'EASY_STC_HOME' is not set.", "Project Initialization Failed");
            return;
        }

        File exeFile = new File(easyStcHome, "easystc.exe");
        if (!exeFile.exists()) {
            Messages.showErrorDialog("'easystc.exe' not found in the specified EASY_STC_HOME directory.", "Project Initialization Failed");
            return;
        }

        File uvprojFile = new File(settings.getBaseProjectFile());
        if (!uvprojFile.exists() || !uvprojFile.getName().toLowerCase().endsWith(".uvproj")) {
            Messages.showErrorDialog("The base project file must be an existing '.uvproj' file.", "Project Initialization Failed");
            return;
        }

        String projectName = settings.getProjectName();
        if (projectName == null || projectName.isBlank()) {
            Messages.showErrorDialog("Project name cannot be empty.", "Project Initialization Failed");
            return;
        }

        File workingDir = new File(baseDir.getPath());

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    exeFile.getAbsolutePath(),
                    "init",
                    uvprojFile.getAbsolutePath(),
                    projectName
            );
            pb.directory(workingDir);
            pb.redirectErrorStream(true);
            Process process = null;
            try {
                process = pb.start();
            } catch (IOException e) {
                Messages.showErrorDialog("An error occurred while executing 'easystc.exe' : IOException ", "Project Initialization Failed");
            }
            int exitCode = 0;
            if (process != null) {
                exitCode = process.waitFor();
            }
            if (exitCode != 0) {
                Messages.showErrorDialog("Failed to initialize the project. Exit code: " + exitCode, "Project Initialization Failed");
            }
        } catch (InterruptedException e) {
            Messages.showErrorDialog("An error occurred while executing 'easystc.exe': InterruptedException", "Project Initialization Failed");
        }
    }


    @Override
    public @NotNull String getName() {
        return "EasySTC8";
    }

    @Override
    public String getDescription() {
        return "Embedded project for EasySTC8";
    }
}

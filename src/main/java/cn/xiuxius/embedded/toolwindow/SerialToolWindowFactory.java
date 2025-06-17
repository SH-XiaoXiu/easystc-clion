package cn.xiuxius.embedded.toolwindow;

import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.*;

import org.jetbrains.annotations.NotNull;

import java.io.File;

public class SerialToolWindowFactory implements ToolWindowFactory, DumbAware {

    @Override
    public boolean shouldBeAvailable(@NotNull Project project) {
        return hasEasyStcConfig(project);
    }

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        if (!hasEasyStcConfig(project)) {
            return;
        }

        // 串口工具
        SerialToolWindow serialToolWindow = new SerialToolWindow();
        Content serialContent = ContentFactory.getInstance().createContent(
                serialToolWindow.getMainPanel(), "串口工具", false);
        toolWindow.getContentManager().addContent(serialContent);

        // 烧录工具
        FlashToolWindow flashToolWindow = new FlashToolWindow();
        Content flashContent = ContentFactory.getInstance().createContent(
                flashToolWindow.getContent(), "烧录工具", false);
        toolWindow.getContentManager().addContent(flashContent);
    }

    private boolean hasEasyStcConfig(Project project) {
        String basePath = project.getBasePath();
        if (basePath == null) return false;

        File configFile = new File(basePath, "easy-stc.yml");
        return configFile.exists();
    }
}

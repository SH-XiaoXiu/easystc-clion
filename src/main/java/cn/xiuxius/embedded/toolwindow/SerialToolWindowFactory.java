package cn.xiuxius.embedded.toolwindow;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.*;

import org.jetbrains.annotations.NotNull;

public class SerialToolWindowFactory implements ToolWindowFactory {
    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        SerialToolWindow serialToolWindow = new SerialToolWindow();
        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(serialToolWindow.getContent(), "", false);
        toolWindow.getContentManager().addContent(content);
    }
}

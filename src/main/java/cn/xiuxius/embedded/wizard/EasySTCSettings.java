package cn.xiuxius.embedded.wizard;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.*;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;

@State(
        name = "EasySTCSettings",
        storages = @Storage("EasySTCSettings.xml")
)
@Service(Service.Level.APP)
public final class EasySTCSettings implements PersistentStateComponent<EasySTCSettings> {

    private String projectName = "";
    private String keilPath = "";
    private String baseProjectFile = "";

    public void setBaseProjectFile(String baseProjectFile) {
        this.baseProjectFile = baseProjectFile;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getKeilPath() {
        return keilPath;
    }

    public void setKeilPath(String keilPath) {
        this.keilPath = keilPath;
    }

    @Override
    public @NotNull EasySTCSettings getState() {
        return this;
    }

    @Override
    public void loadState(@NotNull EasySTCSettings state) {
        this.keilPath = state.keilPath;
        this.baseProjectFile = state.baseProjectFile;
    }

    public static EasySTCSettings getInstance() {
        return ApplicationManager.getApplication().getService(EasySTCSettings.class);
    }

    public String getBaseProjectFile() {
        return baseProjectFile;
    }
}

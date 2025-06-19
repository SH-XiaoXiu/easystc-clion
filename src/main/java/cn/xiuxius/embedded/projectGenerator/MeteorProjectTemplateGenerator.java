package cn.xiuxius.embedded.projectGenerator;

import cn.xiuxius.embedded.EasySTCIcons;
import com.intellij.execution.ExecutionException;

import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.execution.util.ExecUtil;
import com.intellij.ide.util.projectWizard.WebProjectTemplate;
import com.intellij.lang.javascript.boilerplate.GithubDownloadUtil;
import com.intellij.lang.javascript.boilerplate.GithubProjectGeneratorPeer;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Ref;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.platform.templates.github.ZipUtil;
import com.intellij.util.containers.ContainerUtil;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.util.List;


final class MeteorProjectTemplateGenerator extends WebProjectTemplate<MeteorProjectTemplateGenerator.MeteorProjectSettings> {
  private static final Logger LOG = Logger.getInstance(MeteorProjectTemplateGenerator.class);
  public static final String DEFAULT_TEMPLATE_NAME = "hello";

  @Override
  public String getId() {
    return "Meteor";
  }

  @Override
  public @Nls @NotNull String getName() {
    return "aa";
  }

  @Override
  public String getDescription() {
    return "aa";
  }

  private static void setHandlebarsSettings(final @NotNull Project project, MeteorProjectSettings settings) {
    if (settings.myType.contains("angular")) {
    }
  }

  @Override
  public void generateProject(final @NotNull Project project,
                              final @NotNull VirtualFile baseDir,
                              final @NotNull MeteorProjectSettings settings,
                              @NotNull Module module) {
    System.out.println("AAA");
  }

  public static void createDefaultProject(final @NotNull Project project,
                                          final @NotNull VirtualFile baseDir,
                                          final @NotNull MeteorProjectSettings settings,
                                          final Ref<Boolean> noErrorOnProjectCreating) {
    ProgressManager.getInstance().runProcessWithProgressSynchronously(() -> {

      try {

        ProgressIndicator indicator = ProgressManager.getInstance().getProgressIndicator();
        indicator.setText("C");
        executeCommandLineForDefaultProject(indicator, settings, baseDir, noErrorOnProjectCreating);
      }
      catch (Exception e) {
        LOG.warn(e);
        showErrorMessage(e.getMessage());
      }
    }, "GG", false, project);
  }

  public void createGithubProject(@NotNull Project project,
                                  @NotNull VirtualFile baseDir,
                                  @NotNull MeteorProjectSettings settings,
                                  Ref<Boolean> noErrorOnProjectCreating) {
    File zipArchiveFile = null;
    try {
      String ghUserName = settings.getOwner();
      String ghRepo = settings.getGithubRepositoryName();
      String ghBranch = settings.getGithubRepositoryBranch();
      zipArchiveFile = GithubDownloadUtil.findCacheFile(ghUserName, ghRepo, "meteor-" + ghRepo + ".zip");
      GithubDownloadUtil.downloadContentToFileWithProgressSynchronously(
        project,
        GithubProjectGeneratorPeer.getGithubZipballUrl(ghUserName, ghRepo, ghBranch),
        getName(),
        zipArchiveFile,
        ghUserName,
        ghRepo,
        false
      );

      ZipUtil.unzipWithProgressSynchronously(project,
                                             getName(),
                                             zipArchiveFile,
                                             VfsUtilCore.virtualToIoFile(baseDir),
                                             null, true);
      noErrorOnProjectCreating.set(true);
    }
    catch (Exception e) {
      if (zipArchiveFile != null) {
        FileUtil.delete(zipArchiveFile);
      }
      LOG.warn(e);
      showErrorMessage(e.getMessage());
    }
  }

  public static void executeCommandLineForDefaultProject(ProgressIndicator indicator,
                                                         @NotNull MeteorProjectSettings settings,
                                                         @NotNull VirtualFile baseDir,
                                                         Ref<Boolean> noErrorOnProjectCreating)
    throws IOException, ExecutionException {
    File tempProject = createTemp();
    List<String> params = ContainerUtil.prepend(settings.params(), settings.getCommand());
    ProcessOutput output = ExecUtil.execAndGetOutput(new GeneralCommandLine(params).withWorkDirectory(tempProject));
    if (output.getExitCode() != 0) {
      showErrorMessage(output.getStderr());
      deleteTemp(tempProject);
      return;
    }

    indicator.setText("AAA");
    File[] array = new File(tempProject.toURI()).listFiles();
    if (array != null && array.length != 0) {
      File from = array[0];
      assert from != null;

      FileUtil.copyDir(from, new File(baseDir.getPath()));
    }
    noErrorOnProjectCreating.set(true);
    deleteTemp(tempProject);
  }


  private static File createTemp() throws IOException {
    return FileUtil.createTempDirectory("intellij-meteor-generator", null, false);
  }

  private static void deleteTemp(File tempProject) {
    if (!FileUtil.delete(tempProject)) {
      LOG.warn("Cannot delete " + tempProject);
    }
    else {
      LOG.info("Successfully deleted " + tempProject);
    }
  }


  @Override
  public @NotNull MeteorProjectPeer createPeer() {
    return new MeteorProjectPeer();
  }

  @Override
  public Icon getIcon() {
    return EasySTCIcons.LOGO_ICON;
  }

  public static final class MeteorProjectSettings {
    public void setType(String type) {
      myType = type;
    }

    public void setMeteorExecutablePath(String meteorExecutablePath) {
      myMeteorExecutablePath = meteorExecutablePath;
    }

    private String myType;
    private String myMeteorExecutablePath;
    private String myName;

    public void setName(String name) {
      myName = name;
    }

    public String getCommand() {
      return myMeteorExecutablePath;
    }

    public List<String> params() {
      if (!MeteorProjectPeer.EMPTY_PROJECT_TYPE.equals(myType)) {
        return ContainerUtil.emptyList();
      }

      return List.of("create", StringUtil.isEmpty(myName) ? DEFAULT_TEMPLATE_NAME : myName);
    }

    public String getGithubRepositoryBranch() {
      MeteorProjectPeer.RepoInfo info = MeteorProjectPeer.PROJECT_TYPES.get(myType);
      return info != null ? info.myBranch : "master";
    }

    public String getGithubRepositoryName() {
      MeteorProjectPeer.RepoInfo info = MeteorProjectPeer.PROJECT_TYPES.get(myType);
      return info != null ? info.myRepo : myType;
    }

    public String getOwner() {
      MeteorProjectPeer.RepoInfo info = MeteorProjectPeer.PROJECT_TYPES.get(myType);
      return info != null ? info.myUser : MeteorProjectPeer.OWNER_NAME;
    }
  }


  private static void showErrorMessage(final @NotNull String message) {
  }
}

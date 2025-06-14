// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package cn.xiuxius.embedded;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.Executor;
import com.intellij.execution.configurations.*;
import com.intellij.execution.process.OSProcessHandler;
import com.intellij.execution.process.ProcessHandler;
import com.intellij.execution.process.ProcessHandlerFactory;
import com.intellij.execution.process.ProcessTerminatedListener;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.options.SettingsEditor;
import com.intellij.openapi.project.Project;
import com.intellij.terminal.JBTerminalPanel;
import com.intellij.terminal.ui.TerminalWidget;
import com.jediterm.terminal.Terminal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

public class EasySTCRunConfiguration extends RunConfigurationBase<EasySTCRunConfigurationOptions> {


  public Action getAction() {
    try {
      return Action.valueOf(getOptions().getAction());
    } catch (IllegalArgumentException e) {
      return Action.BUILD;
    }
  }

  public void setAction(Action action) {
    getOptions().setAction(action.name());
  }

  protected EasySTCRunConfiguration(Project project,
                                    ConfigurationFactory factory,
                                    String name) {
    super(project, factory, name);
  }

  @NotNull
  @Override
  protected EasySTCRunConfigurationOptions getOptions() {
    return (EasySTCRunConfigurationOptions) super.getOptions();
  }


  @NotNull
  @Override
  public SettingsEditor<? extends RunConfiguration> getConfigurationEditor() {
    return new EasySTCSettingsEditor();
  }

  @Nullable
  @Override
  public RunProfileState getState(@NotNull Executor executor, @NotNull ExecutionEnvironment environment) {
    return new CommandLineState(environment) {
      protected @NotNull ProcessHandler startProcess() throws ExecutionException {
        String easyStcHome = System.getenv("EASY_STC_HOME");
        if (easyStcHome == null || easyStcHome.isBlank()) {
          throw new ExecutionException("EasySTC_HOME environment variable is not set.");
        }

        File exeFile = new File(easyStcHome, "easystc.exe");
        if (!exeFile.exists()) {
          throw new ExecutionException("Cannot find easystc.exe in EasySTC_HOME.");
        }

        GeneralCommandLine commandLine = new GeneralCommandLine();
        commandLine.setExePath(exeFile.getAbsolutePath());
        switch (getAction()) {
          case RUN -> {
            commandLine.addParameters(getAction().getCommand());
            if (getOptions().isBuildClean()) {
              commandLine.addParameter("-c");
            }
            commandLine.addParameter("-all");
          }
          case BUILD -> {
            commandLine.addParameters(getAction().getCommand());
            if (getOptions().isBuildClean()) {
              commandLine.addParameter("-c");
            }
            commandLine.addParameter("-b");
          }
          case FLUSH -> {
            commandLine.addParameter(getAction().getCommand());
            if (getOptions().getFlushPort() != null && !getOptions().getFlushPort().isEmpty()) {
              commandLine.addParameter("-p");
              commandLine.addParameter(getOptions().getFlushPort());
            }
          }
          case CLEAN -> {
            commandLine.addParameter(getAction().getCommand());
          }
        }

        commandLine.setWorkDirectory(getProject().getBasePath());

        OSProcessHandler handler = ProcessHandlerFactory.getInstance()
                .createColoredProcessHandler(commandLine);
        ProcessTerminatedListener.attach(handler);
        return handler;
      }

    };
  }

}

package cn.xiuxius.embedded.projectGenerator;

import cn.xiuxius.embedded.projectGenerator.settings.MeteorSettings;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.TextFieldWithHistoryWithBrowseButton;
import com.intellij.util.ui.SwingHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class MeteorUIUtil {
  public static @NotNull TextFieldWithHistoryWithBrowseButton createTextField(final @Nullable Project project) {
    var descriptor = FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor().withTitle("hh");
    var button = SwingHelper.createTextFieldWithHistoryWithBrowseButton(project, descriptor, () -> getMeteorExecutableList());
    return button;
  }

  public static void setValue(String value, TextFieldWithHistoryWithBrowseButton button) {
    var textFieldWithHistory = button.getChildComponent();
    if (!StringUtil.isEmpty(value)) {
      textFieldWithHistory.setText(value);
      textFieldWithHistory.addCurrentTextToHistory();
    }
  }

  public static List<String> getMeteorExecutableList() {
    return MeteorSettings.detectMeteorExecutablePaths();
  }

  public static TextFieldWithBrowseButton createPackagesField(Project project) {
    var fieldWithBrowseButton = new TextFieldWithBrowseButton();
    var descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor().withTitle("HAHA");
    SwingHelper.installFileCompletionAndBrowseDialog(project, fieldWithBrowseButton, descriptor);
    return fieldWithBrowseButton;
  }
}

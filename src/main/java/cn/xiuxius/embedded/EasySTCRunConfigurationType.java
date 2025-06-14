// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package cn.xiuxius.embedded;

import com.intellij.execution.configurations.ConfigurationTypeBase;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.util.NotNullLazyValue;

final class EasySTCRunConfigurationType extends ConfigurationTypeBase {

  static final String ID = "EasySTCRunConfiguration";

  EasySTCRunConfigurationType() {
    super(ID, "EasySTC", "EasySTC run configuration type",
            NotNullLazyValue.createValue(() -> EasySTCIcons.RUN_ICON)); // 修改这行
    addFactory(new EasySTCConfigurationFactory(this));
  }

}

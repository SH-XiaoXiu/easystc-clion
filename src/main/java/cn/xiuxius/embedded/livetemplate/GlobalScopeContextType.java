package cn.xiuxius.embedded.livetemplate;

import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.TemplateContextType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

public class GlobalScopeContextType extends TemplateContextType {

    protected GlobalScopeContextType() {
        super("STC_C_CPP_GLOBAL_SCOPE");
    }

    @Override
    public boolean isInContext(@NotNull TemplateActionContext context) {
        PsiFile file = context.getFile();
        String fileName = file.getName().toLowerCase();

        if (!fileName.endsWith(".c") && !fileName.endsWith(".cpp")) {
            return false;
        }

        int offset = context.getStartOffset();
        PsiElement element = file.findElementAt(offset);

        if (element == null) return false;

        // 如果上层没有任何以 `{}` 包围的块结构，认为是全局作用域
        return !isInsideCodeBlock(element);
    }

    private boolean isInsideCodeBlock(PsiElement element) {
        while (element != null) {
            String text = element.getText();
            if ("{".equals(text) || "}".equals(text)) {
                return true;
            }
            element = element.getParent();
        }
        return false;
    }
}

package cn.xiuxius.embedded;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;
import java.awt.*;

public class EasySTCIcons {
    private static final Icon rawRunIcon = IconLoader.getIcon("/icons/logo.png", EasySTCIcons.class);
    public static final Icon RUN_ICON = new ScaledIcon(rawRunIcon, 32, 32);  // 你想要的大小

    public static class ScaledIcon implements Icon {
        private final Icon delegate;
        private final int width;
        private final int height;

        public ScaledIcon(Icon delegate, int width, int height) {
            this.delegate = delegate;
            this.width = width;
            this.height = height;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.scale((double) width / delegate.getIconWidth(), (double) height / delegate.getIconHeight());
            delegate.paintIcon(c, g2, 0, 0);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }
    }
}

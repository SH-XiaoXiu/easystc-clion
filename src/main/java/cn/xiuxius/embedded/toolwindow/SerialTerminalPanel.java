package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.Splitter;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.*;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.WrapLayout;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.charset.StandardCharsets;

public class SerialTerminalPanel {
    private final JBPanel<?> root;
    private final JTextPane recvArea;
    private final JBTextArea sendArea;
    private final JBCheckBox hexSend, hexRecv;
    private final JBCheckBox autoSend;
    private final JBTextField intervalField;
    private Timer timer;
    private SerialPort port;
    private final Splitter splitter;
    private final JBScrollPane recvSp;

    public SerialTerminalPanel(String name, int baud, int dataBits, int parity, int stopBits, Runnable onClose) {
        root = new JBPanel<>(new BorderLayout(6, 6));
        root.setBorder(JBUI.Borders.empty(10));
        root.setBackground(JBColor.PanelBackground);

        // Header
        JBPanel<?> hdr = new JBPanel<>(new BorderLayout(6, 6));
        JBLabel lbl = new JBLabel("串口：" + name);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD));
        JButton closeBtn = new JButton("关闭");
        closeBtn.addActionListener(e -> {
            closePort();
            onClose.run();
        });
        hdr.add(lbl, BorderLayout.WEST);
        hdr.add(closeBtn, BorderLayout.EAST);
        root.add(hdr, BorderLayout.NORTH);

        // 接收区
        recvArea = new JTextPane() {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                int maxHeight = recvSp != null && recvSp.getHeight() > 0 ? recvSp.getHeight() : 200;
                if (d.height > maxHeight) d.height = maxHeight;
                if (d.height < 20) d.height = 20; // 最小一行高度
                return d;
            }
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
            @Override
            public boolean getScrollableTracksViewportHeight() {
                return false;
            }
        };
        recvArea.setEditable(false);
        recvArea.setBackground(JBColor.WHITE);
        recvArea.setFont(recvArea.getFont().deriveFont(12f));

        recvSp = new JBScrollPane(recvArea);
        recvSp.setMinimumSize(JBUI.size(60, 20));

        // 发送区
        sendArea = new JBTextArea();
        sendArea.setFont(sendArea.getFont().deriveFont(12f));
        sendArea.setLineWrap(true);
        sendArea.setWrapStyleWord(true);
        JBScrollPane sendSp = new JBScrollPane(sendArea);
        sendSp.setMinimumSize(JBUI.size(60, 20));
        sendArea.setPreferredSize(new Dimension(sendArea.getPreferredSize().width,
                sendArea.getFontMetrics(sendArea.getFont()).getHeight() + 4));

        splitter = new Splitter(true, 0.7f);
        splitter.setFirstComponent(recvSp);
        splitter.setSecondComponent(sendSp);
        root.add(splitter, BorderLayout.CENTER);

        // 操作面板
        JBPanel<?> op = new JBPanel<>();
        op.setLayout(new WrapLayout(FlowLayout.LEFT, 10, 5));

        hexSend = new JBCheckBox("HEX 发");
        hexRecv = new JBCheckBox("HEX 收");
        autoSend = new JBCheckBox("自动发");
        intervalField = new JBTextField(5);
        intervalField.setText("1000");
        intervalField.setEnabled(false);

        autoSend.addActionListener(e -> intervalField.setEnabled(autoSend.isSelected()));

        JButton sendBtn = new JButton("发送");
        JButton clearBtn = new JButton("清除");
        clearBtn.addActionListener(e -> recvArea.setText(""));

        op.add(hexSend);
        op.add(hexRecv);
        op.add(autoSend);
        op.add(intervalField);
        op.add(clearBtn);
        op.add(sendBtn);

        root.add(op, BorderLayout.SOUTH);

        // Ctrl + 滚轮字体缩放
        recvSp.addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                Font f = recvArea.getFont();
                float size = f.getSize2D() + (e.getWheelRotation() < 0 ? 1 : -1);
                recvArea.setFont(f.deriveFont(Math.max(8, size)));
            }
        });
        sendSp.addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                Font f = sendArea.getFont();
                float size = f.getSize2D() + (e.getWheelRotation() < 0 ? 1 : -1);
                sendArea.setFont(f.deriveFont(Math.max(8, size)));
            }
        });

        sendBtn.addActionListener(e -> {
            send();
            if (autoSend.isSelected()) {
                handleTimer(true);
            }
        });

        sendArea.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e2) {
                if (e2.getKeyCode() == KeyEvent.VK_ENTER && !e2.isShiftDown()) {
                    send();
                    if (autoSend.isSelected()) {
                        handleTimer(true);
                    }
                    e2.consume();
                }
            }
        });

        root.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustRecvScrollPaneMaxHeight();
            }
        });

        splitter.addPropertyChangeListener("proportion", evt -> {
            SwingUtilities.invokeLater(() -> {
                float proportion = splitter.getProportion();
                float minP = 0.05f;
                float maxP = 0.95f;
                if (proportion < minP) splitter.setProportion(minP);
                else if (proportion > maxP) splitter.setProportion(maxP);
                adjustRecvScrollPaneMaxHeight();

                JScrollBar vsb = recvSp.getVerticalScrollBar();
                vsb.setValue(vsb.getMaximum());
            });
        });

        initPort(name, baud, dataBits, parity, stopBits);
        if (port != null && port.isOpen()) {
            startListening();
            if (autoSend.isSelected()) {
                handleTimer(true);
            }
        }

        SwingUtilities.invokeLater(this::adjustRecvScrollPaneMaxHeight);
    }

    private void adjustRecvScrollPaneMaxHeight() {
        SwingUtilities.invokeLater(() -> {
            int rootHeight = root.getHeight();
            if (rootHeight <= 0) return;

            int margin = JBUI.scale(40);
            int maxHeight = rootHeight - margin;
            if (maxHeight < 100) maxHeight = 100;

            int splitHeight = (int) (rootHeight * splitter.getProportion());

            int targetHeight = Math.min(splitHeight, maxHeight);

            recvSp.setMaximumSize(new Dimension(Integer.MAX_VALUE, targetHeight));
            recvSp.setPreferredSize(new Dimension(0, targetHeight)); // 宽度 0 表示随容器宽度撑开
            recvSp.setMinimumSize(new Dimension(50, 20));

            recvSp.revalidate();
            recvSp.repaint();
        });
    }

    private void initPort(String name, int baud, int db, int pr, int sb) {
        port = SerialPort.getCommPort(name);
        port.setComPortParameters(baud, db, sb, pr);
        port.setComPortTimeouts(SerialPort.TIMEOUT_NONBLOCKING, 0, 0);
        if (!port.openPort()) {
            Messages.showErrorDialog("打开失败：" + name, "错误");
            port = null;
        }
    }

    private void startListening() {
        port.addDataListener(new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_AVAILABLE;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) return;
                int available = port.bytesAvailable();
                if (available <= 0) return;
                byte[] buf = new byte[available];
                int read = port.readBytes(buf, buf.length);
                if (read > 0) {
                    String txt = hexRecv.isSelected() ? toHex(buf) : new String(buf, 0, read, StandardCharsets.UTF_8);
                    append("-> " + txt + "\n", JBColor.GREEN);
                }
            }
        });
    }

    private void send() {
        if (port == null || !port.isOpen()) return;
        String t = sendArea.getText().trim();
        if (t.isEmpty()) return;
        byte[] d;
        try {
            d = hexSend.isSelected() ? hexToBytes(t.replaceAll("\\s", "")) : t.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            Messages.showErrorDialog("发送数据格式错误", "错误");
            return;
        }
        port.writeBytes(d, d.length);
        append("<- " + (hexSend.isSelected() ? toHex(d) : t) + "\n", JBColor.BLUE);
    }

    private void append(String text, Color color) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument doc = recvArea.getStyledDocument();
            Style style = recvArea.addStyle("ColorStyle", null);
            StyleConstants.setForeground(style, color);
            try {
                doc.insertString(doc.getLength(), text, style);
                recvArea.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                e.printStackTrace();
            }
        });
    }

    private void handleTimer(boolean start) {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        if (start) {
            int interval;
            try {
                interval = Integer.parseInt(intervalField.getText());
                if (interval < 50) interval = 50;
            } catch (NumberFormatException e) {
                interval = 1000;
            }
            timer = new Timer(interval, e -> send());
            timer.start();
        }
    }

    private void closePort() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        if (port != null && port.isOpen()) {
            port.closePort();
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X ", b));
        return sb.toString().trim();
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        if (len % 2 != 0) throw new IllegalArgumentException("hex string length must be even");
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    public JBPanel<?> getPanel() {
        return root;
    }

    public boolean isOpen() {
        return port != null && port.isOpen();
    }

}

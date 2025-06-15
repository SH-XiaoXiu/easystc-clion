package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.Splitter;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.*;
import com.intellij.util.ui.JBUI;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class SerialTerminalPanel {
    private final JBPanel<?> root;
    private final JTextPane recvArea;
    private final JBTextArea sendArea;
    private final JBCheckBox hexSend, hexRecv;
    private final JBCheckBox autoSend;
    private final JBTextField intervalField;
    private Timer timer;
    private SerialPort port;

    public SerialTerminalPanel(String name, int baud, int dataBits, int parity, int stopBits, boolean auto, int interval, Runnable onClose) {
        root = new JBPanel<>(new BorderLayout(6, 6));
        root.setBorder(JBUI.Borders.empty(10, 10, 10, 10));
        root.setBackground(JBColor.PanelBackground);

        // Header
        JBPanel<?> hdr = new JBPanel<>(new BorderLayout());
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

        // Receive area
        recvArea = new JTextPane();
        recvArea.setEditable(false);
        recvArea.setBackground(JBColor.WHITE);
        recvArea.setFont(recvArea.getFont().deriveFont(12f));
        JBScrollPane recvSp = new JBScrollPane(recvArea);
        recvSp.setPreferredSize(JBUI.size(0, 200));

        // Send area
        sendArea = new JBTextArea();
        sendArea.setFont(sendArea.getFont().deriveFont(12f));
        JBScrollPane sendSp = new JBScrollPane(sendArea);
        sendSp.setPreferredSize(JBUI.size(0, 100));

        // Splitter
        Splitter splitter = new Splitter(true, 0.7f);
        splitter.setFirstComponent(recvSp);
        splitter.setSecondComponent(sendSp);
        root.add(splitter, BorderLayout.CENTER);

        // Options panel
        JBPanel<?> op = new JBPanel<>(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        hexSend = new JBCheckBox("HEX 发");
        hexRecv = new JBCheckBox("HEX 收");
        autoSend = new JBCheckBox("自动发");
        autoSend.setSelected(auto);
        intervalField = new JBTextField(String.valueOf(interval), 4);
        intervalField.setEnabled(auto);
        autoSend.addActionListener(e -> {
            boolean enabled = autoSend.isSelected();
            intervalField.setEnabled(enabled);
            handleTimer(enabled);
        });
        JButton sendBtn = new JButton("发送");
        JButton clearBtn = new JButton("清除");
        clearBtn.addActionListener(e -> recvArea.setText(""));  // 清空接收区域内容
        op.add(hexSend);
        op.add(hexRecv);
        op.add(autoSend);
        op.add(intervalField);
        op.add(clearBtn);
        op.add(sendBtn);
        root.add(op, BorderLayout.SOUTH);

        // Font zoom with Ctrl + MouseWheel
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

        // Send button action
        sendBtn.addActionListener(e -> {
            send();
            if (autoSend.isSelected()) {
                handleTimer(true);
            }
        });

        // Enter key to send (without Shift)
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

        initPort(name, baud, dataBits, parity, stopBits);

        if (port != null && port.isOpen()) {
            startListening();
            if (auto) {
                handleTimer(true);
            }
        }
    }

    public JBPanel<?> getPanel() {
        return root;
    }

    private void initPort(String name, int baud, int db, int pr, int sb) {
        port = SerialPort.getCommPort(name);
        port.setComPortParameters(baud, db, sb, pr);
        port.setComPortTimeouts(SerialPort.TIMEOUT_NONBLOCKING, 0, 0); // 非阻塞，事件驱动用
        if (!port.openPort()) {
            Messages.showErrorDialog("打开失败：" + name, "错误");
            port = null;
            return;
        }
    }

    // 监听器注册，事件驱动方式接收数据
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
                    String txt;
                    if (hexRecv.isSelected()) {
                        txt = toHex(buf);
                    } else {
                        txt = new String(buf, 0, read, StandardCharsets.UTF_8);
                    }
                    append("← " + txt + "\n", JBColor.GREEN);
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
            if (hexSend.isSelected()) {
                d = hexToBytes(t.replaceAll("\\s", ""));
            } else {
                d = t.getBytes(StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            Messages.showErrorDialog("发送数据格式错误", "错误");
            return;
        }
        port.writeBytes(d, d.length);
        append("→ " + (hexSend.isSelected() ? toHex(d) : t) + "\n", JBColor.BLUE);
    }

    private void append(String text, Color color) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument doc = recvArea.getStyledDocument();
            Style style = recvArea.addStyle("ColorStyle", null);
            StyleConstants.setForeground(style, color);
            try {
                doc.insertString(doc.getLength(), text, style);
                recvArea.setCaretPosition(doc.getLength());
            } catch (BadLocationException ex) {
                ex.printStackTrace();
            }
        });
    }

    private void handleTimer(boolean start) {
        if (start) {
            if (timer != null) timer.stop();
            try {
                int interval = Integer.parseInt(intervalField.getText().trim());
                timer = new Timer(interval, e -> send());
                timer.start();
            } catch (NumberFormatException e) {
                Messages.showErrorDialog("定时间隔无效", "错误");
            }
        } else {
            if (timer != null) {
                timer.stop();
                timer = null;
            }
        }
    }

    public void closePort() {
        if (timer != null) timer.stop();
        if (port != null && port.isOpen()) {
            port.removeDataListener();
            port.closePort();
        }
    }

    private String toHex(byte[] bs) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bs) sb.append(String.format("%02X ", b));
        return sb.toString().trim();
    }

    private byte[] hexToBytes(String s) {
        int len = s.length();
        byte[] r = new byte[len / 2];
        for (int i = 0; i < len; i += 2)
            r[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        return r;
    }

    public boolean openPort() {
        return port != null && port.isOpen();
    }

}

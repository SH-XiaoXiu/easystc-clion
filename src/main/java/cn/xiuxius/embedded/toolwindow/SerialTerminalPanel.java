package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import java.awt.*;
import java.awt.event.*;
import java.nio.charset.StandardCharsets;

public class SerialTerminalPanel {
    private final String portName;
    private final int baudRate;
    private final int dataBits;
    private final int parity;
    private final int stopBits;
    private final boolean autoSendEnabled;
    private final int autoSendInterval;

    private Runnable onClose;

    private SerialPort serialPort;

    private final JBPanel panel;
    private final JBTextArea receiveArea;
    private final JBTextArea sendArea;
    private final JBCheckBox hexSendCheckBox;
    private final JBCheckBox hexReceiveCheckBox;
    private final JButton sendButton;
    private final JButton closeButton;
    private Timer autoSendTimer;

    public SerialTerminalPanel(String portName, int baudRate, int dataBits, int parity, int stopBits,
                               boolean autoSendEnabled, int autoSendInterval, Runnable onClose) {
        this.portName = portName;
        this.baudRate = baudRate;
        this.dataBits = dataBits;
        this.parity = parity;
        this.stopBits = stopBits;
        this.autoSendEnabled = autoSendEnabled;
        this.autoSendInterval = autoSendInterval;
        this.onClose = onClose;

        panel = new JBPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // 顶部信息栏
        JBPanel topPanel = new JBPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JBLabel("串口: " + portName));
        hexSendCheckBox = new JBCheckBox("HEX发送");
        hexReceiveCheckBox = new JBCheckBox("HEX接收");
        closeButton = new JButton("关闭");

        topPanel.add(hexSendCheckBox);
        topPanel.add(hexReceiveCheckBox);
        topPanel.add(closeButton);
        panel.add(topPanel, BorderLayout.NORTH);

        // 接收区
        receiveArea = new JBTextArea();
        receiveArea.setEditable(false);
        receiveArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        receiveArea.setLineWrap(true);
        receiveArea.setWrapStyleWord(true);
        JBScrollPane receiveScroll = new JBScrollPane(receiveArea);
        receiveScroll.setBorder(new RoundedLineBorder(JBColor.border(), 8));

        // 发送区（带 placeholder 的 JBTextArea）
        sendArea = new JBTextArea("发送数据");
        sendArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        sendArea.setForeground(JBColor.GRAY);
        sendArea.setLineWrap(true);
        sendArea.setWrapStyleWord(true);
        JBScrollPane sendScroll = new JBScrollPane(sendArea);
        sendScroll.setPreferredSize(new Dimension(0, 60));
        sendScroll.setBorder(new RoundedLineBorder(JBColor.border(), 8));

        // 监听 placeholder 行为
        sendArea.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (sendArea.getText().equals("发送数据")) {
                    sendArea.setText("");
                    sendArea.setForeground(JBColor.foreground());
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (sendArea.getText().isEmpty()) {
                    sendArea.setText("发送数据");
                    sendArea.setForeground(JBColor.GRAY);
                }
            }
        });

        // 发送按钮
        sendButton = new JButton("发送");
        sendButton.setPreferredSize(new Dimension(70, 30));
        JBPanel buttonPanel = new JBPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonPanel.add(sendButton);

        JBPanel sendPanel = new JBPanel(new BorderLayout(5, 5));
        sendPanel.add(sendScroll, BorderLayout.CENTER);
        sendPanel.add(buttonPanel, BorderLayout.SOUTH);

        // 用卡片面板包裹接收区和发送区
        CardPanel receiveCard = new CardPanel(new BorderLayout());
        receiveCard.add(receiveScroll, BorderLayout.CENTER);

        CardPanel sendCard = new CardPanel(new BorderLayout());
        sendCard.add(sendPanel, BorderLayout.CENTER);

        // 纵向分割，设置分割线细且透明，风格简约优雅
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, receiveCard, sendCard);
        splitPane.setResizeWeight(0.85);
        splitPane.setDividerSize(4);
        splitPane.setBorder(null);
        splitPane.setBackground(JBColor.background());
        splitPane.setForeground(JBColor.background());
        // 让分割线颜色与背景相近，隐形但可拖动
        splitPane.setDividerLocation((int) (panel.getHeight() * 0.85));
        // 自定义分割线组件
        splitPane.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        // 只画一条细线，颜色取自主题边框色，更简洁
                        g.setColor(JBColor.border());
                        int w = getWidth();
                        int h = getHeight();
                        g.fillRect(0, h / 2 - 1, w, 2);
                    }

                    @Override
                    public Dimension getPreferredSize() {
                        // 控制分割条高度
                        return new Dimension(super.getPreferredSize().width, 8);
                    }
                };
            }
        });

        panel.add(splitPane, BorderLayout.CENTER);

        initListeners();
    }

    public JBPanel getPanel() {
        return panel;
    }

    public boolean openPort() {
        serialPort = SerialPort.getCommPort(portName);
        serialPort.setComPortParameters(baudRate, dataBits, stopBits, parity);
        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);

        if (!serialPort.openPort()) {
            Messages.showErrorDialog("打开串口失败: " + portName, "错误");
            return false;
        }

        startReading();

        if (autoSendEnabled) {
            startAutoSendTimer();
        }

        return true;
    }

    private void startAutoSendTimer() {
        autoSendTimer = new Timer(autoSendInterval, e -> sendMessage());
        autoSendTimer.start();
    }

    private void stopAutoSendTimer() {
        if (autoSendTimer != null) {
            autoSendTimer.stop();
            autoSendTimer = null;
        }
    }

    private void startReading() {
        new Thread(() -> {
            byte[] buffer = new byte[1024];
            while (serialPort.isOpen()) {
                int bytesRead = serialPort.readBytes(buffer, buffer.length);
                if (bytesRead > 0) {
                    byte[] data = new byte[bytesRead];
                    System.arraycopy(buffer, 0, data, 0, bytesRead);
                    String text;
                    if (hexReceiveCheckBox.isSelected()) {
                        text = bytesToHex(data) + "\n";
                    } else {
                        text = new String(data, StandardCharsets.UTF_8);
                    }
                    appendText(receiveArea, text, false);
                }
            }
        }).start();
    }

    private void initListeners() {
        sendButton.addActionListener(e -> sendMessage());

        sendArea.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    sendMessage();
                    e.consume();
                }
            }
        });

        closeButton.addActionListener(e -> {
            closePort();
            if (onClose != null) onClose.run();
        });

        hexReceiveCheckBox.addActionListener(e -> SwingUtilities.invokeLater(() -> receiveArea.setText("")));
    }

    private void sendMessage() {
        if (serialPort == null || !serialPort.isOpen()) return;

        String text = sendArea.getText().trim();
        if (text.isEmpty() || text.equals("发送数据")) return;

        byte[] bytesToSend;
        try {
            if (hexSendCheckBox.isSelected()) {
                bytesToSend = hexStringToByteArray(text.replaceAll("\\s+", ""));
            } else {
                bytesToSend = text.getBytes(StandardCharsets.UTF_8);
            }
            serialPort.writeBytes(bytesToSend, bytesToSend.length);

            String sendDisplay = (hexSendCheckBox.isSelected() ? bytesToHex(bytesToSend) : text);
            appendText(receiveArea, "→ " + sendDisplay + "\n", true);

            sendArea.setText("");
        } catch (Exception ex) {
            appendText(receiveArea, "[发送异常] " + ex.getMessage() + "\n", true);
        }
    }

    private void appendText(JTextArea textArea, String text, boolean isSend) {
        SwingUtilities.invokeLater(() -> {
            textArea.append(text);
            textArea.setCaretPosition(textArea.getDocument().getLength());
        });
    }

    public void closePort() {
        stopAutoSendTimer();
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
        }
    }

    public static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    public static byte[] hexStringToByteArray(String s) {
        int len = s.length();
        if (len % 2 != 0) throw new IllegalArgumentException("十六进制字符串长度必须为偶数");
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    // 圆角边框
    private static class RoundedLineBorder extends LineBorder {
        private final int radius;

        public RoundedLineBorder(Color color, int radius) {
            super(color, 1, true);
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(lineColor);
            g2.setStroke(new BasicStroke(thickness));
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }
    }

    // 卡片面板，圆角阴影背景，简约风格
    private static class CardPanel extends JBPanel {
        private final int arc = 16;
        private final Color backgroundColor = new JBColor(new Color(0xFAFAFA), new Color(0x2B2B2B));
        private final Color shadowColor = new Color(0, 0, 0, 30);

        public CardPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(10, 10, 10, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int width = getWidth();
            int height = getHeight();

            // 阴影
            g2.setColor(shadowColor);
            g2.fillRoundRect(4, 4, width - 8, height - 8, arc, arc);

            // 背景
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, width - 8, height - 8, arc, arc);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}

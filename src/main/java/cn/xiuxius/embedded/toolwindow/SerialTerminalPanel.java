package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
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

        // 分隔接收/发送区域（纵向分割条，细腻优雅仿IDEA）
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, receiveScroll, sendPanel);
        splitPane.setResizeWeight(0.85);
        splitPane.setDividerSize(8);  // 给拖拽预留空间，绘制线条只有2px宽度

        // 自定义分割条UI，模仿IntelliJ纵向分割条风格
        splitPane.setUI(new BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    private final Color normalColor = new JBColor(new Color(0xE0E0E0), new Color(0x3C3F41));
                    private final Color hoverColor = new JBColor(new Color(0xA0A0A0), new Color(0x606366));
                    private boolean isHover = false;
                    private boolean isDragging = false;

                    {
                        setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR));
                        addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseEntered(MouseEvent e) {
                                isHover = true;
                                repaint();
                            }
                            @Override
                            public void mouseExited(MouseEvent e) {
                                isHover = false;
                                repaint();
                            }
                            @Override
                            public void mouseReleased(MouseEvent e) {
                                isDragging = false;
                                repaint();
                            }
                        });
                        addMouseMotionListener(new MouseMotionAdapter() {
                            @Override
                            public void mouseDragged(MouseEvent e) {
                                isDragging = true;
                                repaint();
                            }
                        });
                    }

                    @Override
                    public void paint(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        int w = getWidth();
                        int h = getHeight();

                        // 透明背景
                        g2.setComposite(AlphaComposite.Clear);
                        g2.fillRect(0, 0, w, h);
                        g2.setComposite(AlphaComposite.SrcOver);

                        int lineX = w / 2 - 1; // 2px主线，居中绘制

                        Color baseColor = isDragging ? hoverColor.darker() : (isHover ? hoverColor : normalColor);

                        // 阴影渐变（右侧）
                        GradientPaint shadow = new GradientPaint(lineX + 2, 0, new Color(0, 0, 0, 50),
                                lineX + 6, 0, new Color(0, 0, 0, 0));
                        g2.setPaint(shadow);
                        g2.fillRect(lineX + 2, 0, 4, h);

                        // 主线条
                        g2.setColor(baseColor);
                        g2.fillRect(lineX, 0, 2, h);

                        // 右侧白色高光1px
                        g2.setColor(new Color(255, 255, 255, 80));
                        g2.fillRect(lineX + 2, 0, 1, h);

                        g2.dispose();
                    }

                    @Override
                    public Dimension getPreferredSize() {
                        return new Dimension(8, super.getPreferredSize().height);
                    }
                };
            }
        });

        splitPane.setBorder(null);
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
}

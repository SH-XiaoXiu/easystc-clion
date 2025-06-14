package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.*;

import javax.swing.*;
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

    private final JPanel panel;
    private final JTextArea receiveArea;
    private final JBTextField sendField;
    private final JCheckBox hexSendCheckBox;
    private final JCheckBox hexReceiveCheckBox;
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

        panel = new JPanel(new BorderLayout(5, 5));

        // 顶部操作区：串口名 + HEX发送 + HEX接收 + 关闭
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JBLabel("串口: " + portName));
        hexSendCheckBox = new JBCheckBox("HEX发送");
        hexReceiveCheckBox = new JBCheckBox("HEX接收");
        closeButton = new JButton ("关闭");

        topPanel.add(hexSendCheckBox);
        topPanel.add(hexReceiveCheckBox);
        topPanel.add(closeButton);

        panel.add(topPanel, BorderLayout.NORTH);

        // 接收文本区
        receiveArea = new JTextArea();
        receiveArea.setEditable(false);
        receiveArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JBScrollPane receiveScroll = new JBScrollPane(receiveArea);

        // 发送区域
        JPanel sendPanel = new JPanel(new BorderLayout(5, 5));
        sendField = new JBTextField();
        sendButton = new JButton ("发送");
        sendPanel.add(sendField, BorderLayout.CENTER);
        sendPanel.add(sendButton, BorderLayout.EAST);

        // 纵向分割接收和发送区
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, receiveScroll, sendPanel);
        splitPane.setResizeWeight(0.8);
        panel.add(splitPane, BorderLayout.CENTER);

        initListeners();
    }

    public JPanel getPanel() {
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

        sendField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // 回车发送
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendMessage();
                    e.consume();
                }
            }
        });

        closeButton.addActionListener(e -> {
            closePort();
            if (onClose != null) onClose.run();
        });

        hexReceiveCheckBox.addActionListener(e -> {
            // 清空接收区以避免混乱
            SwingUtilities.invokeLater(() -> receiveArea.setText(""));
        });

        hexSendCheckBox.addActionListener(e -> {
            // 无特别操作，发送时读取状态
        });
    }

    private void sendMessage() {
        if (!serialPort.isOpen()) return;

        String text = sendField.getText();
        if (text.isEmpty()) return;

        byte[] bytesToSend;
        try {
            if (hexSendCheckBox.isSelected()) {
                bytesToSend = hexStringToByteArray(text.replaceAll("\\s+", ""));
            } else {
                bytesToSend = text.getBytes(StandardCharsets.UTF_8);
            }
            serialPort.writeBytes(bytesToSend, bytesToSend.length);

            // 显示自己发送的文本，带方向符号和颜色区分
            String sendDisplay = (hexSendCheckBox.isSelected() ? bytesToHex(bytesToSend) : text);
            appendText(receiveArea, "→ " + sendDisplay + "\n", true);

        } catch (Exception ex) {
            appendText(receiveArea, "[发送异常] " + ex.getMessage() + "\n", true);
        }
    }

    private void appendText(JTextArea textArea, String text, boolean isSend) {
        // 简单区分颜色（发送绿色，接收蓝色）
        // JTextArea不支持颜色，保持原逻辑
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

    // 工具方法：字节数组转十六进制字符串
    public static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    // 工具方法：十六进制字符串转字节数组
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
}

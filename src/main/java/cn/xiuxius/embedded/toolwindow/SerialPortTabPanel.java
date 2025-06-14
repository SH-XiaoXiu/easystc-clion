package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.intellij.ui.components.*;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;


public class SerialPortTabPanel {
    private final String portName;
    private final Runnable onClose;

    private final JBPanel<?> panel;
    private final JBTextArea messageArea;
    private final JBTextField inputField;
    private final JButton sendButton;
    private final JButton closeButton;
    private final JBCheckBox hexSendCheckbox;
    private final JBCheckBox hexReceiveCheckbox;

    private SerialPort port;

    public SerialPortTabPanel(String portName, Runnable onClose) {
        this.portName = portName;
        this.onClose = onClose;

        panel = new JBPanel<>(new BorderLayout());
        messageArea = new JBTextArea();
        inputField = new JBTextField();
        sendButton = new JButton("发送");
        closeButton = new JButton("关闭");
        hexSendCheckbox = new JBCheckBox("Hex 发送");
        hexReceiveCheckbox = new JBCheckBox("Hex 接收");

        setupUI();
        setupListeners();
    }

    private void setupUI() {
        messageArea.setEditable(false);
        panel.add(new JBScrollPane(messageArea), BorderLayout.CENTER);

        JBPanel<?> bottom = new JBPanel<>(new BorderLayout());
        JBPanel<?> right = new JBPanel<>(new FlowLayout(FlowLayout.RIGHT));
        right.add(hexSendCheckbox);
        right.add(hexReceiveCheckbox);
        right.add(sendButton);
        right.add(closeButton);

        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(right, BorderLayout.EAST);
        panel.add(bottom, BorderLayout.SOUTH);
    }

    public boolean initPort() {
        port = SerialPort.getCommPort(portName);
        port.setBaudRate(9600);
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 1000, 1000);

        if (!port.openPort()) {
            JOptionPane.showMessageDialog(panel, "无法打开串口 " + portName);
            return false;
        }

        port.addDataListener(new SerialPortDataListener() {
            @Override public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_AVAILABLE;
            }

            @Override public void serialEvent(SerialPortEvent event) {
                if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) return;
                byte[] buffer = new byte[port.bytesAvailable()];
                int read = port.readBytes(buffer, buffer.length);
                String msg = hexReceiveCheckbox.isSelected()
                        ? bytesToHex(buffer, read)
                        : new String(buffer, 0, read, StandardCharsets.UTF_8);
                SwingUtilities.invokeLater(() -> {
                    messageArea.append("<< " + msg + "\n");
                    messageArea.setCaretPosition(messageArea.getDocument().getLength());
                });
            }
        });

        return true;
    }

    public JBPanel<?> getPanel() {
        return panel;
    }

    public void dispose() {
        if (port != null && port.isOpen()) {
            port.closePort();
        }
    }

    private void setupListeners() {
        sendButton.addActionListener(e -> {
            if (port == null || !port.isOpen()) return;

            String text = inputField.getText();
            byte[] bytes;
            if (hexSendCheckbox.isSelected()) {
                try {
                    bytes = hexStringToByteArray(text);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "Hex 输入非法");
                    return;
                }
            } else {
                bytes = text.getBytes(StandardCharsets.UTF_8);
            }

            port.writeBytes(bytes, bytes.length);
            messageArea.append(">> " + (hexSendCheckbox.isSelected() ? bytesToHex(bytes, bytes.length) : text) + "\n");
            inputField.setText("");
        });

        closeButton.addActionListener(e -> {
            dispose();
            onClose.run(); // 通知父组件删除Tab
        });
    }

    public static String bytesToHex(byte[] bytes, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(String.format("%02X ", bytes[i]));
        }
        return sb.toString().trim();
    }

    public static byte[] hexStringToByteArray(String hex) {
        hex = hex.replaceAll("[^0-9A-Fa-f]", ""); // 去掉所有非hex字符（比如空格）
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Hex字符串长度必须为偶数");
        }

        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i+1), 16));
        }
        return data;
    }

    public static String formatHexString(String hex, int groupSize) {
        String clean = hex.replaceAll("[^0-9A-Fa-f]", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clean.length(); i += groupSize * 2) {
            for (int j = 0; j < groupSize * 2 && i + j < clean.length(); j += 2) {
                sb.append(clean, i + j, i + j + 2).append(" ");
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }
}

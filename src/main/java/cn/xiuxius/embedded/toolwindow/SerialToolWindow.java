package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.components.*;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;

public class SerialToolWindow {
    private JBPanel<?> mainPanel;
    private ComboBox<String> portComboBox;
    private JButton refreshButton;
    private JBTextArea messageArea;
    private JBTextField inputField;
    private JButton sendButton;
    private JBCheckBox hexSendCheckbox;
    private JBCheckBox hexReceiveCheckbox;

    private SerialPort currentPort;

    public SerialToolWindow() {
        setupUI();
        setupListeners();
        refreshPorts();
    }

    public JComponent getContent() {
        return mainPanel;
    }

    private void setupUI() {
        mainPanel = new JBPanel<>(new BorderLayout());

        // Top panel
        JBPanel<?> topPanel = new JBPanel<>(new FlowLayout(FlowLayout.LEFT));
        portComboBox = new ComboBox<>();
        refreshButton = new JButton("Refresh");
        topPanel.add(new JBLabel("Port:"));
        topPanel.add(portComboBox);
        topPanel.add(refreshButton);

        // Message area (center)
        messageArea = new JBTextArea();
        messageArea.setEditable(false);
        JBScrollPane scrollPane = new JBScrollPane(messageArea);

        // Bottom input panel
        JBPanel<?> bottomPanel = new JBPanel<>(new BorderLayout());
        inputField = new JBTextField();
        sendButton = new JButton("Send");

        JBPanel<?> bottomRight = new JBPanel<>(new FlowLayout(FlowLayout.RIGHT));
        hexSendCheckbox = new JBCheckBox("Hex Send");
        hexReceiveCheckbox = new JBCheckBox("Hex Receive");

        bottomRight.add(hexSendCheckbox);
        bottomRight.add(hexReceiveCheckbox);
        bottomRight.add(sendButton);

        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(bottomRight, BorderLayout.EAST);

        // Layout
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
    }

    private void setupListeners() {
        refreshButton.addActionListener(e -> refreshPorts());

        sendButton.addActionListener(e -> {
            if (currentPort != null && currentPort.isOpen()) {
                String text = inputField.getText();
                byte[] bytesToSend;

                if (hexSendCheckbox.isSelected()) {
                    try {
                        bytesToSend = hexStringToByteArray(text);
                    } catch (Exception ex) {
                        showError("Invalid hex input.");
                        return;
                    }
                } else {
                    bytesToSend = text.getBytes(StandardCharsets.UTF_8);
                }

                currentPort.writeBytes(bytesToSend, bytesToSend.length);
                appendMessage(">> " + (hexSendCheckbox.isSelected() ? bytesToHex(bytesToSend, bytesToSend.length) : text));
                inputField.setText("");
            }
        });

        portComboBox.addActionListener(e -> {
            String selected = (String) portComboBox.getSelectedItem();
            if (selected != null) {
                switchPort(selected);
            }
        });
    }

    private void refreshPorts() {
        portComboBox.removeAllItems();
        SerialPort[] ports = SerialPort.getCommPorts();
        for (SerialPort port : ports) {
            portComboBox.addItem(port.getSystemPortName());
        }
    }

    private void switchPort(String portName) {
        if (currentPort != null && currentPort.isOpen()) {
            currentPort.closePort();
        }
        currentPort = SerialPort.getCommPort(portName);
        currentPort.setBaudRate(9600);
        currentPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_BLOCKING, 1000, 1000);

        if (currentPort.openPort()) {
            appendMessage("✅ Opened port: " + portName);

            currentPort.addDataListener(new SerialPortDataListener() {
                @Override
                public int getListeningEvents() {
                    return SerialPort.LISTENING_EVENT_DATA_AVAILABLE;
                }

                @Override
                public void serialEvent(SerialPortEvent event) {
                    if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) return;

                    byte[] buffer = new byte[currentPort.bytesAvailable()];
                    int numRead = currentPort.readBytes(buffer, buffer.length);

                    String message = hexReceiveCheckbox.isSelected()
                            ? bytesToHex(buffer, numRead)
                            : new String(buffer, 0, numRead, StandardCharsets.UTF_8);

                    SwingUtilities.invokeLater(() -> appendMessage("<< " + message));
                }
            });
        } else {
            showError("Failed to open port: " + portName);
        }
    }

    private void appendMessage(String msg) {
        messageArea.append(msg + "\n");
        messageArea.setCaretPosition(messageArea.getDocument().getLength());
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(mainPanel, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private byte[] hexStringToByteArray(String s) {
        s = s.replaceAll("\\s+", "");
        int len = s.length();
        if (len % 2 != 0) throw new IllegalArgumentException("Odd length hex string.");
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    private String bytesToHex(byte[] bytes, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(String.format("%02X ", bytes[i]));
        }
        return sb.toString().trim();
    }
}

package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.components.*;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class SerialToolWindow {
    private JBPanel<?> mainPanel;
    private ComboBox<String> portComboBox;
    private JButton openPortButton;
    private JBTabbedPane tabbedPane;

    private final Map<String, SerialPortTabPanel> openPorts = new HashMap<>();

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

        // 顶部面板
        JBPanel<?> topPanel = new JBPanel<>(new FlowLayout(FlowLayout.LEFT));
        portComboBox = new ComboBox<>();
        openPortButton = new JButton("打开串口");
        JButton refreshButton = new JButton("刷新");

        topPanel.add(new JBLabel("串口:"));
        topPanel.add(portComboBox);
        topPanel.add(openPortButton);
        topPanel.add(refreshButton);

        // Tab 多串口区域
        tabbedPane = new JBTabbedPane();

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        refreshButton.addActionListener(e -> refreshPorts());
    }

    private void setupListeners() {
        openPortButton.addActionListener(e -> {
            String selectedPort = (String) portComboBox.getSelectedItem();
            if (selectedPort == null || openPorts.containsKey(selectedPort)) {
                return;
            }

            SerialPortTabPanel panel = new SerialPortTabPanel(selectedPort, () -> closeTab(selectedPort));
            if (panel.initPort()) {
                openPorts.put(selectedPort, panel);
                tabbedPane.addTab(selectedPort, panel.getPanel());
                tabbedPane.setSelectedComponent(panel.getPanel());
            }
        });
    }

    private void closeTab(String portName) {
        SerialPortTabPanel panel = openPorts.remove(portName);
        if (panel != null) {
            panel.dispose();
            tabbedPane.remove(panel.getPanel());
        }
    }

    private void refreshPorts() {
        portComboBox.removeAllItems();
        SerialPort[] ports = SerialPort.getCommPorts();
        for (SerialPort port : ports) {
            portComboBox.addItem(port.getSystemPortName());
        }
    }
}

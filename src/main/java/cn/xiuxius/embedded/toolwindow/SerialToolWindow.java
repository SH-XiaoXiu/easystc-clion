package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class SerialToolWindow {

    private final JPanel mainPanel;
    private final JPanel portPanel;
    private final JComboBox<String> portComboBox;
    private final JButton openButton;
    private final JButton refreshButton;
    private final JPanel terminalContainer;

    // 串口参数设置控件
    private final JComboBox<String> baudRateCombo;
    private final JComboBox<String> dataBitsCombo;
    private final JComboBox<String> parityCombo;
    private final JComboBox<String> stopBitsCombo;
    private final JCheckBox autoSendCheckBox;
    private final JBTextField autoSendIntervalField;

    private final List<SerialTerminalPanel> terminals = new ArrayList<>();

    public SerialToolWindow() {
        mainPanel = new JPanel(new BorderLayout());

        // --- 串口参数配置面板 ---
        JPanel configPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        baudRateCombo = new ComboBox<>(new String[]{
                "1200", "2400", "4800", "9600", "19200", "38400", "57600", "115200", "自定义"
        });
        baudRateCombo.setSelectedItem("115200");

        dataBitsCombo = new ComboBox<>(new String[]{"5", "6", "7", "8"});
        dataBitsCombo.setSelectedItem("8");

        parityCombo = new ComboBox<>(new String[]{"无", "奇校验", "偶校验", "标记校验", "空校验"});
        parityCombo.setSelectedIndex(0);

        stopBitsCombo = new ComboBox<>(new String[]{"1", "1.5", "2"});
        stopBitsCombo.setSelectedItem("1");

        autoSendCheckBox = new JBCheckBox("自动发送(间隔ms):");
        autoSendIntervalField = new JBTextField("1000", 6);
        autoSendIntervalField.setEnabled(false);
        autoSendCheckBox.addActionListener(e -> autoSendIntervalField.setEnabled(autoSendCheckBox.isSelected()));

        configPanel.add(new JBLabel("波特率:"));
        configPanel.add(baudRateCombo);
        configPanel.add(new JBLabel("数据位:"));
        configPanel.add(dataBitsCombo);
        configPanel.add(new JBLabel("校验位:"));
        configPanel.add(parityCombo);
        configPanel.add(new JBLabel("停止位:"));
        configPanel.add(stopBitsCombo);
        configPanel.add(autoSendCheckBox);
        configPanel.add(autoSendIntervalField);

        // --- 串口选择和操作面板 ---
        portPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        portComboBox = new ComboBox<>();
        openButton = new JButton ("打开串口");
        refreshButton = new JButton ("刷新串口");

        portPanel.add(new JBLabel("串口:"));
        portPanel.add(portComboBox);
        portPanel.add(openButton);
        portPanel.add(refreshButton);

        // 把配置面板和串口面板放上面，配置在上，串口选择在下
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(configPanel, BorderLayout.NORTH);
        topPanel.add(portPanel, BorderLayout.SOUTH);

        mainPanel.add(topPanel, BorderLayout.NORTH);

        // --- 终端显示容器，使用水平拆分多串口分屏 ---
        terminalContainer = new JPanel(new GridLayout(1, 1, 5, 5));
        JBScrollPane scrollPane = new JBScrollPane(terminalContainer);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        refreshPorts();

        refreshButton.addActionListener(e -> refreshPorts());
        openButton.addActionListener(e -> openSerialTerminal());
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }

    private void refreshPorts() {
        portComboBox.removeAllItems();
        for (SerialPort port : SerialPort.getCommPorts()) {
            portComboBox.addItem(port.getSystemPortName());
        }
    }

    private void openSerialTerminal() {
        String portName = (String) portComboBox.getSelectedItem();
        if (portName == null || portName.isEmpty()) {
            Messages.showWarningDialog("请选择串口", "提示");
            return;
        }

        int baudRate = 115200;
        try {
            String brStr = (String) baudRateCombo.getSelectedItem();
            if ("自定义".equals(brStr)) {
                String input = Messages.showInputDialog("请输入自定义波特率:", "自定义波特率", null);
                if (input == null || input.isEmpty()) return;
                baudRate = Integer.parseInt(input);
            } else {
                baudRate = Integer.parseInt(brStr);
            }
        } catch (Exception ex) {
            Messages.showErrorDialog("波特率设置无效", "错误");
            return;
        }

        int dataBits = Integer.parseInt((String) dataBitsCombo.getSelectedItem());

        int parity = SerialPort.NO_PARITY;
        switch (parityCombo.getSelectedIndex()) {
            case 1 -> parity = SerialPort.ODD_PARITY;
            case 2 -> parity = SerialPort.EVEN_PARITY;
            case 3 -> parity = SerialPort.MARK_PARITY;
            case 4 -> parity = SerialPort.SPACE_PARITY;
        }

        int stopBits = SerialPort.ONE_STOP_BIT;
        switch (stopBitsCombo.getSelectedIndex()) {
            case 1 -> stopBits = SerialPort.ONE_POINT_FIVE_STOP_BITS;
            case 2 -> stopBits = SerialPort.TWO_STOP_BITS;
        }

        boolean autoSend = autoSendCheckBox.isSelected();
        int autoSendInterval = 1000;
        if (autoSend) {
            try {
                autoSendInterval = Integer.parseInt(autoSendIntervalField.getText());
            } catch (Exception ignored) {
            }
        }

        SerialTerminalPanel terminal = new SerialTerminalPanel(
                portName, baudRate, dataBits, parity, stopBits,
                autoSend, autoSendInterval,
                null  // 先传null，后面再设置回调
        );

        terminal.setOnClose(() -> {
            terminals.remove(terminal);
            terminalContainer.remove(terminal.getPanel());
            updateTerminalLayout();
            terminalContainer.revalidate();
            terminalContainer.repaint();
        });

        if (terminal.openPort()) {
            terminals.add(terminal);
            terminalContainer.add(terminal.getPanel());
            updateTerminalLayout();
            terminalContainer.revalidate();
            terminalContainer.repaint();
        }
    }

    private void updateTerminalLayout() {
        // 动态调整GridLayout的列数，让多个串口面板横向分屏显示
        int count = terminals.size();
        if (count == 0) count = 1;
        terminalContainer.setLayout(new GridLayout(1, count, 5, 5));
    }
}

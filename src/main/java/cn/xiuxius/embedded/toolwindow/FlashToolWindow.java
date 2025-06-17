package cn.xiuxius.embedded.toolwindow;

import com.fazecast.jSerialComm.SerialPort;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.process.*;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.Key;
import com.intellij.ui.JBColor;
import com.intellij.ui.OnePixelSplitter;
import com.intellij.ui.components.*;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.text.DecimalFormat;
import java.util.List;

public class FlashToolWindow {
    private static final DecimalFormat FREQ_FORMAT = new DecimalFormat("#0.000");
    private static final String CUSTOM_PREFIX = "自定义: ";

    private final JBPanel<?> mainPanel = new JBPanel<>(new BorderLayout());
    private final ComboBox<String> portComboBox = new ComboBox<>();
    private final ComboBox<OptionItem<Integer>> baudRateCombo = new ComboBox<>();
    private final ComboBox<OptionItem<Double>> freqCombo = new ComboBox<>();
    private final ComboBox<String> protocolCombo = new ComboBox<>();
    private final JBTextField handshakeRateField = new JBTextField("2400");

    private final JBTextField hexFilePathField = new JBTextField();
    private final JBPanel<?> fileSelectPanel = new JBPanel<>(new BorderLayout());
    private final JBLabel fileSelectLabel = new JBLabel("拖拽 HEX 文件或双击选择");

    private final JButton refreshButton = new JButton("刷新串口");
    private final JButton flashButton = new JButton("烧录");
    private final JButton cancelButton = new JButton("取消");

    private final JBTextArea logArea = new JBTextArea();

    private OSProcessHandler currentProcessHandler = null;

    public FlashToolWindow() {
        mainPanel.setBorder(JBUI.Borders.empty(12));

        // HEX 文件路径输入框（不可编辑）
        hexFilePathField.setEditable(false);
        hexFilePathField.setBackground(JBColor.PanelBackground);
        hexFilePathField.setBorder(JBUI.Borders.empty(4, 6));

        // 文件拖拽区
        fileSelectLabel.setFont(JBUI.Fonts.label().deriveFont(Font.BOLD, 12f));
        fileSelectLabel.setHorizontalAlignment(SwingConstants.CENTER);
        fileSelectPanel.setPreferredSize(JBUI.size(300, 100));
        fileSelectPanel.add(fileSelectLabel, BorderLayout.CENTER);
        fileSelectPanel.setBackground(JBColor.PanelBackground);
        fileSelectPanel.setBorder(JBUI.Borders.customLine(JBColor.border(), 1));

        setupDragDrop();
        setupDoubleClick();
        populateComboBoxes();

        // 协议下拉框
        protocolCombo.setModel(new DefaultComboBoxModel<>(new String[]{
                "stc8g", "stc8d", "stc8", "stc15a", "stc15", "stc12a", "stc12b", "stc12", "stc89", "usb15", "auto"
        }));
        protocolCombo.setSelectedItem("stc8g");

        // 顶部选项面板 (2列网格布局)
        JPanel topOptionsPanel = new JPanel(new GridLayout(0, 2, JBUI.scale(10), JBUI.scale(8)));
        topOptionsPanel.setBorder(JBUI.Borders.emptyBottom(8));
        topOptionsPanel.add(labeled("串口:", portComboBox));
        topOptionsPanel.add(labeled("芯片类型:", protocolCombo));
        topOptionsPanel.add(labeled("传输波特率:", baudRateCombo));
        topOptionsPanel.add(labeled("主频频率 (MHz):", freqCombo));
        topOptionsPanel.add(labeled("握手波特率:", handshakeRateField));
        topOptionsPanel.add(refreshButton);

        // 文件拖拽 + 按钮区域
        JPanel fileAndButtonPanel = new JPanel(new BorderLayout(JBUI.scale(8), 0));
        fileAndButtonPanel.add(fileSelectPanel, BorderLayout.CENTER);

        JPanel buttonsPanel = new JPanel(new GridLayout(2, 1, 0, JBUI.scale(6)));
        buttonsPanel.add(flashButton);
        buttonsPanel.add(cancelButton);
        cancelButton.setEnabled(false);
        fileAndButtonPanel.add(buttonsPanel, BorderLayout.EAST);

        // 上半部分整体区域，选项面板在北，文件拖拽+按钮占中间，自动填满
        JPanel upperPanel = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        upperPanel.add(topOptionsPanel, BorderLayout.NORTH);
        upperPanel.add(fileAndButtonPanel, BorderLayout.CENTER);

        // 日志区，带标题边框
        JPanel logWrapper = new JPanel(new BorderLayout());
        logWrapper.setBorder(BorderFactory.createTitledBorder(
                JBUI.Borders.customLine(JBColor.border(), 1),
                "日志输出"
        ));
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JBScrollPane logScrollPane = new JBScrollPane(logArea);
        logWrapper.add(logScrollPane, BorderLayout.CENTER);

        logScrollPane.addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                Font f = logArea.getFont();
                float newSize = f.getSize2D() + (e.getWheelRotation() < 0 ? 1 : -1);
                newSize = Math.max(8, Math.min(newSize, 48));
                logArea.setFont(f.deriveFont(newSize));
                e.consume();  // 阻止默认滚动，只在Ctrl+滚轮调整字体大小时阻止滚动
            }
            // 不按Ctrl时不调用consume，默认滚动生效
        });

        // 使用 OnePixelSplitter 垂直分割上下区域，初始比例 0.5
        OnePixelSplitter splitter = new OnePixelSplitter(true, 0.5f);
        splitter.setFirstComponent(upperPanel);
        splitter.setSecondComponent(logWrapper);

        mainPanel.add(splitter, BorderLayout.CENTER);


        // Ctrl + 滚轮改变日志字体大小
//        logArea.addMouseWheelListener(e -> {
//            if (e.isControlDown()) {
//                Font f = logArea.getFont();
//                float newSize = f.getSize2D() + (e.getWheelRotation() < 0 ? 1 : -1);
//                newSize = Math.max(8, Math.min(newSize, 48));
//                logArea.setFont(f.deriveFont(newSize));
//                e.consume();  // 阻止默认滚动
//            }
//            // else 不做任何操作，也不会阻止事件
//        });

        // 事件绑定
        refreshPorts();
        refreshButton.addActionListener(e -> refreshPorts());
        flashButton.addActionListener(e -> flashChip());

        baudRateCombo.addActionListener(e -> handleCustomBaud());
        freqCombo.addActionListener(e -> handleCustomFreq());


        cancelButton.addActionListener(e -> {
            if (currentProcessHandler != null && !currentProcessHandler.isProcessTerminated()) {
                currentProcessHandler.destroyProcess();
                logArea.append("\n[INFO] 烧录已被用户取消。\n");
            } else {
                Messages.showInfoMessage(mainPanel, "当前没有正在进行的烧录进程。", "无进程");
            }
        });
    }

    private JBPanel<?> labeled(String text, JComponent field) {
        JBPanel<?> panel = new JBPanel<>(new BorderLayout());
        panel.add(new JBLabel(text), BorderLayout.WEST);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void populateComboBoxes() {
        baudRateCombo.removeAllItems();
        for (int rate : new int[]{4800, 9600, 19200, 38400, 57600, 115200, 230400, 460800, 921600}) {
            baudRateCombo.addItem(new OptionItem<>(rate, String.valueOf(rate)));
        }
        baudRateCombo.addItem(new OptionItem<>(null, "自定义"));
        baudRateCombo.setSelectedIndex(5);

        freqCombo.removeAllItems();
        for (double f : new double[]{6.0, 12.0, 16.0, 18.0, 20.0, 22.0, 24.0}) {
            freqCombo.addItem(new OptionItem<>(f, FREQ_FORMAT.format(f)));
        }
        freqCombo.addItem(new OptionItem<>(null, "自定义"));
        freqCombo.setSelectedIndex(6);
    }

    private void handleCustomBaud() {
        OptionItem<Integer> selected = (OptionItem<Integer>) baudRateCombo.getSelectedItem();
        if (selected != null && selected.getValue() == null) {
            String input = Messages.showInputDialog(mainPanel, "请输入自定义波特率 (正整数)：", "自定义波特率", null);
            if (input == null || !input.matches("\\d+")) {
                selectBaud(115200);
                return;
            }
            int val = Integer.parseInt(input);
            OptionItem<Integer> customItem = new OptionItem<>(val, CUSTOM_PREFIX + val);
            replaceLastCustom(baudRateCombo, customItem);
            selectBaud(val);
        }
    }

    private void handleCustomFreq() {
        OptionItem<Double> selected = (OptionItem<Double>) freqCombo.getSelectedItem();
        if (selected != null && selected.getValue() == null) {
            String input = Messages.showInputDialog(mainPanel, "请输入自定义频率 (单位 MHz)：", "自定义频率", null);
            if (input == null || !input.matches("\\d+(\\.\\d+)?")) {
                selectFreq(24.0);
                return;
            }
            double val = Double.parseDouble(input);
            OptionItem<Double> customItem = new OptionItem<>(val, CUSTOM_PREFIX + FREQ_FORMAT.format(val));
            replaceLastCustom(freqCombo, customItem);
            selectFreq(val);
        }
    }

    private <T> void replaceLastCustom(ComboBox<OptionItem<T>> combo, OptionItem<T> newItem) {
        int last = combo.getItemCount() - 1;
        if (last >= 0) combo.removeItemAt(last);
        combo.addItem(newItem);
    }

    private void selectBaud(int value) {
        for (int i = 0; i < baudRateCombo.getItemCount(); i++) {
            if (baudRateCombo.getItemAt(i).getValue() != null &&
                    baudRateCombo.getItemAt(i).getValue() == value) {
                baudRateCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectFreq(double value) {
        for (int i = 0; i < freqCombo.getItemCount(); i++) {
            if (freqCombo.getItemAt(i).getValue() != null &&
                    freqCombo.getItemAt(i).getValue().doubleValue() == value) {
                freqCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void setupDragDrop() {
        new DropTarget(fileSelectPanel, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent dtde) {
                try {
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    List<File> files = (List<File>) dtde.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    for (File file : files) {
                        if (file.getName().toLowerCase().endsWith(".hex")) {
                            setHexPath(file.getAbsolutePath());
                            return;
                        }
                    }
                    Messages.showWarningDialog(mainPanel, "请选择 .hex 文件", "无效文件");
                } catch (Exception e) {
                    Messages.showErrorDialog(mainPanel, "拖拽失败: " + e.getMessage(), "错误");
                }
            }
        });
    }

    private void setupDoubleClick() {
        fileSelectPanel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    chooseHexFile();
                }
            }
        });
    }

    private void chooseHexFile() {
        FileDialog dialog = new FileDialog((Frame) null, "选择 HEX 文件", FileDialog.LOAD);
        dialog.setFilenameFilter((dir, name) -> name.toLowerCase().endsWith(".hex"));
        dialog.setVisible(true);
        if (dialog.getFile() != null) {
            setHexPath(new File(dialog.getDirectory(), dialog.getFile()).getAbsolutePath());
        }
    }

    private void setHexPath(String path) {
        hexFilePathField.setText(path);
        fileSelectLabel.setText("HEX 文件已选: " + new File(path).getName());
    }

    private void refreshPorts() {
        portComboBox.removeAllItems();
        for (SerialPort port : SerialPort.getCommPorts()) {
            portComboBox.addItem(port.getSystemPortName());
        }
        if (portComboBox.getItemCount() > 0) portComboBox.setSelectedIndex(0);
    }

    private void flashChip() {
        String home = System.getenv("EASY_STC_HOME");
        if (home == null || home.isEmpty()) {
            Messages.showErrorDialog(mainPanel, "未设置 EASY_STC_HOME 环境变量", "错误");
            return;
        }

        File exe = new File(home, "stcgal.exe");
        if (!exe.exists()) {
            Messages.showErrorDialog(mainPanel, "stcgal.exe 不存在: " + exe.getAbsolutePath(), "错误");
            return;
        }

        String port = (String) portComboBox.getSelectedItem();
        if (port == null || port.isEmpty()) {
            Messages.showErrorDialog(mainPanel, "请选择串口", "错误");
            return;
        }

        String baud = ((OptionItem<Integer>) baudRateCombo.getSelectedItem()).getValueAsString();
        double freqDouble = ((OptionItem<Double>) freqCombo.getSelectedItem()).getValue() * 1_000_000L;
        long freqLong = (long) freqDouble;
        String protocol = (String) protocolCombo.getSelectedItem();
        String handshake = handshakeRateField.getText().trim();

        if (!handshake.matches("\\d+")) {
            Messages.showErrorDialog(mainPanel, "握手波特率应为正整数", "错误");
            return;
        }

        String hexPath = hexFilePathField.getText().trim();
        if (hexPath.isEmpty() || !(new File(hexPath).exists())) {
            Messages.showErrorDialog(mainPanel, "HEX 文件路径无效", "错误");
            return;
        }

        GeneralCommandLine commandLine = new GeneralCommandLine();
        commandLine.setExePath(exe.getAbsolutePath());
        commandLine.addParameter("-P");
        if (protocol == null) {
            commandLine.addParameter("auto");
        }else {
            commandLine.addParameter(protocol); // e.g., "auto"
        }
        commandLine.addParameter("-p");
        commandLine.addParameter(port);
        commandLine.addParameter("-b");
        commandLine.addParameter(baud);
//        commandLine.addParameter("-t");
//        commandLine.addParameter(String.valueOf(freqLong)); // 24000000 (long)
        commandLine.addParameter("-l");
        commandLine.addParameter(handshake);
            // HEX 文件路径作为最后一个参数
        commandLine.addParameter(hexPath);
        flashButton.setEnabled(false);
        cancelButton.setEnabled(true);
        logArea.setText(""); // 清空日志

        OSProcessHandler handler;
        try {
            currentProcessHandler = ProcessHandlerFactory.getInstance().createColoredProcessHandler(commandLine);
            handler = currentProcessHandler;
        } catch (ExecutionException e) {
            Messages.showErrorDialog(mainPanel, "启动烧录进程失败: " + e.getMessage(), "错误");
            flashButton.setEnabled(true);
            return;
        }

        handler.addProcessListener(new ProcessAdapter() {
            private final StringBuilder outputBuffer = new StringBuilder();

            @Override
            public void onTextAvailable(@NotNull ProcessEvent event, @NotNull Key outputType) {
                String text = event.getText();
                outputBuffer.append(text);
                // 追加日志到文本区，放到 EDT 线程
                SwingUtilities.invokeLater(() -> {
                    logArea.append(text);
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                });
            }

            @Override
            public void processTerminated(ProcessEvent event) {
                int exitCode = event.getExitCode();
                SwingUtilities.invokeLater(() -> {
                    flashButton.setEnabled(true);
                    if (exitCode == 0) {
                        Messages.showInfoMessage(mainPanel, "烧录成功！", "成功");
                    } else {
                        Messages.showErrorDialog(mainPanel, "烧录失败，退出码: " + exitCode, "失败");
                    }
                });
                currentProcessHandler = null; // 清空
                cancelButton.setEnabled(false);
            }
        });

        handler.startNotify();
    }

    public JComponent getContent() {
        return mainPanel;
    }
}

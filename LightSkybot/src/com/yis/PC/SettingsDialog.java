package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import com.yis.BotAdmin;
import com.yis.BotConfig;
import com.yis.Logger;
import com.yis.ModelManager;

/**
 * 初始化信息录入窗口。
 *
 * <p>首次运行（或配置不完整）时由 {@link GuiSetup} 以模态对话框打开，必须填写机器人 QQ、
 * 主人 QQ、名字、端口、文件目录，并至少准备一个可用模型；之后可从“管理”页或菜单再次打开。</p>
 */
public final class SettingsDialog extends JDialog {
    private static final String GROUP_FOLLOW = "（跟随默认模型）";

    private final BotConfig target;
    private final boolean firstRun;
    private final int oldPort;
    private boolean saved;

    private final JTextField botQQField = new JTextField(18);
    private final JTextField masterQQField = new JTextField(18);
    private final JTextField botNameField = new JTextField(18);
    private final JTextField portField = new JTextField(8);
    private final JTextField filePathField = new JTextField(32);
    private final JTextField groupFilePathField = new JTextField(32);
    private final JTextField espIpField = new JTextField(18);

    private final JTextField modelsFileField = new JTextField(26);
    private final DefaultListModel<String> modelListModel = new DefaultListModel<>();
    private final JList<String> modelList = new JList<>(modelListModel);
    private final JComboBox<String> defaultModelBox = new JComboBox<>();
    private final JComboBox<String> groupModelBox = new JComboBox<>();
    private final List<String> shownModels = new ArrayList<>();

    private ModelManager models;

    public SettingsDialog(Window owner, BotConfig config, boolean firstRun) {
        super(owner, firstRun ? "NapcatBot 首次运行配置" : "NapcatBot 设置",
                ModalityType.APPLICATION_MODAL);
        this.target = config;
        this.firstRun = firstRun;
        this.oldPort = config.wsPort;
        buildUi();
        fillFields();
        reloadModels(config.defaultModelName, config.groupModelName);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(760, 580));
        pack();
        setLocationRelativeTo(owner);
    }

    public boolean showDialog() {
        setVisible(true);
        return saved;
    }

    // ───────────────────────── 界面 ─────────────────────────

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(Ui.BG);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel hint = new JLabel("<html><div style='width:680px'>"
                + (firstRun
                        ? "第一次运行需要先完成初始化：下面这些信息以前写死在程序里，现在改为由你填写。"
                        : "修改后点击“保存”；端口变化会自动重启 OneBot 服务。")
                + " 带 * 的为必填；ESP32 IP 可以留空；模型页至少要有一个模型。</div></html>");
        hint.setFont(Ui.SMALL);
        hint.setForeground(Ui.MUTED);
        root.add(hint, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Ui.BODY);
        tabs.addTab("基本", buildBasicTab());
        tabs.addTab("模型", buildModelTab());
        root.add(tabs, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(10, 0));
        south.setOpaque(false);
        JLabel note = new JLabel(firstRun
                ? "保存后会写入 DataBridgeinit.ini 并继续启动程序。"
                : "当前端口：" + oldPort);
        note.setFont(Ui.SMALL);
        note.setForeground(Ui.MUTED);
        south.add(note, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton cancel = new JButton(firstRun ? "退出程序" : "取消");
        cancel.setFont(Ui.BODY);
        cancel.addActionListener(e -> dispose());
        JButton save = new JButton(firstRun ? "保存并启动" : "保存");
        save.setFont(Ui.BODY);
        save.setFocusPainted(false);
        save.addActionListener(e -> doSave());
        buttons.add(cancel);
        buttons.add(save);
        south.add(buttons, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JComponent buildBasicTab() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Ui.CARD);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Ui.CARD);
        form.setBorder(new EmptyBorder(12, 14, 12, 14));

        addField(form, 0, "机器人 QQ 号 *", botQQField, null);
        addField(form, 1, "主人 QQ 号 *", masterQQField, null);
        addField(form, 2, "机器人名字 *", botNameField, null);
        addField(form, 3, "反向 WS 端口 *", portField, null);
        addField(form, 4, "私聊文件目录 *", filePathField, browseButton(() -> chooseDir(filePathField)));
        addField(form, 5, "群文件目录 *", groupFilePathField, browseButton(() -> chooseDir(groupFilePathField)));
        addField(form, 6, "ESP32 IP（可空）", espIpField, null);

        JLabel tip = new JLabel("<html><div style='width:650px'>提示：私聊目录用于保存好友发来的图片/文件，"
                + "群文件目录用于保存群聊文件；两者都必须可写。若沿用旧版目录，请填写原来的根目录，"
                + "群目录会自动填成根目录下的 Group 子目录。</div></html>");
        tip.setFont(Ui.SMALL);
        tip.setForeground(Ui.MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 7;
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(14, 0, 0, 0);
        form.add(tip, c);

        wrapper.add(form, BorderLayout.NORTH);
        return new JScrollPane(wrapper);
    }

    private JComponent buildModelTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(Ui.CARD);
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        JLabel label = new JLabel("模型表文件：");
        label.setFont(Ui.BODY);
        modelsFileField.setFont(Ui.BODY);
        top.add(label);
        top.add(modelsFileField);
        top.add(browseButton(() -> chooseModelFile()));
        JButton reload = new JButton("重新读取");
        reload.setFont(Ui.BODY);
        reload.addActionListener(e -> reloadModels(selectedModel(defaultModelBox),
                selectedGroup(groupModelBox)));
        top.add(reload);
        panel.add(top, BorderLayout.NORTH);

        modelList.setFont(Ui.BODY);
        modelList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(modelList);
        scroll.setBorder(BorderFactory.createLineBorder(new java.awt.Color(0xD5D8DE)));
        panel.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);

        JPanel modelButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        modelButtons.setOpaque(false);
        JButton add = new JButton("添加模型");
        add.setFont(Ui.BODY);
        add.addActionListener(e -> addModel());
        JButton remove = new JButton("删除选中模型");
        remove.setFont(Ui.BODY);
        remove.addActionListener(e -> removeModel());
        modelButtons.add(add);
        modelButtons.add(remove);
        bottom.add(modelButtons, BorderLayout.NORTH);

        JPanel comboRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        comboRow.setOpaque(false);
        JLabel d = new JLabel("默认模型：");
        d.setFont(Ui.BODY);
        JLabel g = new JLabel("群聊模型：");
        g.setFont(Ui.BODY);
        defaultModelBox.setFont(Ui.BODY);
        groupModelBox.setFont(Ui.BODY);
        defaultModelBox.setPreferredSize(new Dimension(190, 28));
        groupModelBox.setPreferredSize(new Dimension(190, 28));
        comboRow.add(d);
        comboRow.add(defaultModelBox);
        comboRow.add(g);
        comboRow.add(groupModelBox);
        bottom.add(comboRow, BorderLayout.SOUTH);

        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JButton browseButton(Runnable action) {
        JButton button = new JButton("浏览…");
        button.setFont(Ui.BODY);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void addField(JPanel form, int row, String label, JTextField field, JButton extra) {
        field.setFont(Ui.BODY);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 0, 6, 12);
        JLabel text = new JLabel(label);
        text.setFont(Ui.BODY);
        form.add(text, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, extra == null ? 0 : 8);
        form.add(field, c);

        if (extra != null) {
            c.gridx = 2;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            c.insets = new Insets(6, 0, 6, 0);
            form.add(extra, c);
        }
    }

    // ───────────────────────── 数据 ─────────────────────────

    private void fillFields() {
        botQQField.setText(target.botQQ);
        masterQQField.setText(target.masterQQ);
        botNameField.setText(target.botName);
        portField.setText(Integer.toString(target.wsPort));
        filePathField.setText(target.filePath);
        groupFilePathField.setText(target.groupFilePath);
        espIpField.setText(target.espIP);
        modelsFileField.setText(target.modelsFile);
    }

    private void reloadModels(String preferDefault, String preferGroup) {
        String file = modelsFileField.getText().trim();
        if (file.isEmpty()) {
            file = BotConfig.DEFAULT_MODELS_FILE;
            modelsFileField.setText(file);
        }
        try {
            models = new ModelManager(file);
        } catch (Exception e) {
            Logger.log("读取模型表失败：" + e);
            models = null;
        }
        shownModels.clear();
        modelListModel.clear();
        defaultModelBox.removeAllItems();
        groupModelBox.removeAllItems();
        groupModelBox.addItem(GROUP_FOLLOW);
        if (models != null) {
            for (String name : models.modelNames()) {
                shownModels.add(name);
                modelListModel.addElement(models.describe(name));
                defaultModelBox.addItem(name);
                groupModelBox.addItem(name);
            }
        }
        select(defaultModelBox, preferDefault);
        if (preferGroup == null || preferGroup.isEmpty()) {
            groupModelBox.setSelectedItem(GROUP_FOLLOW);
        } else {
            select(groupModelBox, preferGroup);
        }
    }

    private void select(JComboBox<String> box, String value) {
        if (box.getItemCount() == 0) {
            return;
        }
        if (value != null) {
            for (int i = 0; i < box.getItemCount(); i++) {
                if (value.equals(box.getItemAt(i))) {
                    box.setSelectedIndex(i);
                    return;
                }
            }
        }
        box.setSelectedIndex(0);
    }

    private String selectedModel(JComboBox<String> box) {
        Object value = box.getSelectedItem();
        if (value == null || GROUP_FOLLOW.equals(value)) {
            return null;
        }
        return value.toString();
    }

    private String selectedGroup(JComboBox<String> box) {
        return selectedModel(box);
    }

    private void addModel() {
        syncModelsFile();
        if (models == null) {
            JOptionPane.showMessageDialog(this, "模型表读取失败，请检查文件路径。",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ModelEditorDialog dialog = new ModelEditorDialog(this, models);
        if (dialog.showDialog()) {
            String keepDefault = selectedModel(defaultModelBox);
            String keepGroup = selectedGroup(groupModelBox);
            reloadModels(keepDefault, keepGroup);
        }
    }

    private void removeModel() {
        syncModelsFile();
        int index = modelList.getSelectedIndex();
        if (index < 0 || index >= shownModels.size() || models == null) {
            JOptionPane.showMessageDialog(this, "请先在列表里选择一个模型。",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = shownModels.get(index);
        if (JOptionPane.showConfirmDialog(this, "删除模型 " + name + "？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        models.removeModel(name);
        models.SaveModels();
        reloadModels(selectedModel(defaultModelBox), selectedGroup(groupModelBox));
    }

    private void syncModelsFile() {
        String file = modelsFileField.getText().trim();
        if (file.isEmpty()) {
            file = BotConfig.DEFAULT_MODELS_FILE;
            modelsFileField.setText(file);
        }
        File current = models == null ? null : models.file();
        File wanted = new File(file);
        if (current == null || !current.getAbsoluteFile().equals(wanted.getAbsoluteFile())) {
            models = new ModelManager(file);
        }
    }

    private void chooseDir(JTextField field) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        File current = new File(field.getText().trim());
        if (current.isDirectory()) {
            chooser.setCurrentDirectory(current);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseModelFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("模型表 (*.ini, *.txt)", "ini", "txt"));
        File current = new File(modelsFileField.getText().trim());
        if (current.getParentFile() != null && current.getParentFile().isDirectory()) {
            chooser.setCurrentDirectory(current.getParentFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            modelsFileField.setText(chooser.getSelectedFile().getAbsolutePath());
            reloadModels(selectedModel(defaultModelBox), selectedGroup(groupModelBox));
        }
    }

    // ───────────────────────── 保存 ─────────────────────────

    private void doSave() {
        BotConfig candidate = target.copy();
        candidate.botQQ = botQQField.getText();
        candidate.masterQQ = masterQQField.getText();
        candidate.botName = botNameField.getText();
        candidate.filePath = filePathField.getText();
        candidate.groupFilePath = groupFilePathField.getText();
        candidate.espIP = espIpField.getText();
        candidate.modelsFile = modelsFileField.getText();
        String defaultModel = selectedModel(defaultModelBox);
        candidate.defaultModelName = defaultModel == null ? "" : defaultModel;
        String groupModel = selectedGroup(groupModelBox);
        candidate.groupModelName = groupModel == null ? "" : groupModel;
        try {
            candidate.wsPort = Integer.parseInt(portField.getText().trim());
        } catch (Exception e) {
            candidate.wsPort = -1;
        }
        candidate.normalize();

        List<String> errors = candidate.validate();
        if (!errors.isEmpty()) {
            StringBuilder sb = new StringBuilder("请先修正以下问题：\n");
            for (String error : errors) {
                sb.append("• ").append(error).append('\n');
            }
            JOptionPane.showMessageDialog(this, sb.toString(), "配置不完整", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            candidate.save();
        } catch (Exception e) {
            Logger.log("保存初始化配置失败：" + e);
            JOptionPane.showMessageDialog(this, "保存配置失败：" + e, "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        target.copyFrom(candidate);
        if (!firstRun) {
            BotAdmin.applyConfig(target, oldPort);
            JOptionPane.showMessageDialog(this, "设置已保存。", "完成", JOptionPane.INFORMATION_MESSAGE);
        }
        saved = true;
        dispose();
    }
}

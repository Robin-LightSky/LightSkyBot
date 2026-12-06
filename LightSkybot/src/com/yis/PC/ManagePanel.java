package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.yis.BotAdmin;

/** 管理页：用户（私聊）、群、模型的增删改查，以及设置/记忆/传感器入口。 */
public class ManagePanel extends JPanel {
    private final DefaultTableModel userModel = readOnlyModel("QQ号", "昵称", "等级", "模型", "上下文条数");
    private final DefaultTableModel groupModel = readOnlyModel("群号", "群名", "等级", "上下文条数");
    private final JTable userTable = new JTable(userModel);
    private final JTable groupTable = new JTable(groupModel);
    private final JComboBox<String> defaultModelBox = new JComboBox<>();
    private final JComboBox<String> groupModelBox = new JComboBox<>();
    private final JLabel infoLabel = new JLabel(" ");
    private final JLabel connectionLabel = new JLabel(" ");

    private List<BotAdmin.UserRow> currentUsers = new ArrayList<>();
    private List<BotAdmin.GroupRow> currentGroups = new ArrayList<>();

    public ManagePanel() {
        super(new BorderLayout(8, 8));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        add(buildInfoBar(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildUserSection(), buildGroupSection());
        split.setResizeWeight(0.55);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        add(buildModelSection(), BorderLayout.SOUTH);

        BotAdmin.addChangeListener(() -> SwingUtilities.invokeLater(this::refreshAll));
        refreshAll();
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JComponent buildInfoBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(Ui.CARD);
        bar.setBorder(new EmptyBorder(8, 12, 8, 12));

        infoLabel.setFont(Ui.BODY);
        infoLabel.setForeground(Ui.TEXT);
        connectionLabel.setFont(Ui.SMALL);
        connectionLabel.setForeground(Ui.MUTED);

        JButton settings = button("设置", e -> openSettings());
        JButton memory = button("全局记忆", e -> showMemories());
        JButton esp = button("ESP 数据", e -> showEsp());
        JButton commands = button("命令面板", e -> showCommands());
        JButton refresh = button("刷新", e -> refreshAll());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(connectionLabel);
        right.add(commands);
        right.add(memory);
        right.add(esp);
        right.add(settings);
        right.add(refresh);

        bar.add(infoLabel, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildUserSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Ui.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE1E4E8)),
                new EmptyBorder(8, 10, 10, 10)));

        JLabel title = new JLabel("用户（私聊）");
        title.setFont(Ui.BOLD);
        title.setForeground(Ui.TEXT);

        styleTable(userTable);
        JScrollPane scroll = new JScrollPane(userTable);
        scroll.setBorder(null);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(button("添加用户", e -> addUser()));
        buttons.add(button("删除", e -> removeUser()));
        buttons.add(button("改等级", e -> changeUserLevel()));
        buttons.add(button("改模型", e -> changeUserModel()));
        buttons.add(button("改昵称", e -> renameUser()));
        buttons.add(button("改人设", e -> changeUserSetting()));
        buttons.add(button("清空上下文", e -> clearUserContext()));
        buttons.add(button("清空全部", e -> clearUserAll()));
        buttons.add(button("别名", e -> manageAliases()));
        buttons.add(button("资料", e -> showUserInfo()));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title, BorderLayout.WEST);
        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildGroupSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Ui.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE1E4E8)),
                new EmptyBorder(8, 10, 10, 10)));

        JLabel title = new JLabel("群聊");
        title.setFont(Ui.BOLD);
        title.setForeground(Ui.TEXT);

        styleTable(groupTable);
        JScrollPane scroll = new JScrollPane(groupTable);
        scroll.setBorder(null);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(button("添加群", e -> addGroup()));
        buttons.add(button("删除", e -> removeGroup()));
        buttons.add(button("改等级", e -> changeGroupLevel()));
        buttons.add(button("清空上下文", e -> clearGroupContext()));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title, BorderLayout.WEST);
        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildModelSection() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        panel.setBackground(Ui.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE1E4E8)),
                new EmptyBorder(4, 8, 4, 8)));

        JLabel label = new JLabel("模型：");
        label.setFont(Ui.BOLD);
        JLabel d = new JLabel("默认");
        d.setFont(Ui.BODY);
        JLabel g = new JLabel("群聊");
        g.setFont(Ui.BODY);

        defaultModelBox.setFont(Ui.BODY);
        groupModelBox.setFont(Ui.BODY);

        JButton apply = button("应用", e -> applyModels());
        JButton addModel = button("添加模型", e -> addModel());
        JButton removeModel = button("删除模型", e -> removeModel());
        JButton reload = button("重载模型表", e -> {
            BotAdmin.reloadModels();
            refreshModelBoxes();
        });

        panel.add(label);
        panel.add(d);
        panel.add(defaultModelBox);
        panel.add(g);
        panel.add(groupModelBox);
        panel.add(apply);
        panel.add(addModel);
        panel.add(removeModel);
        panel.add(reload);
        panel.add(Box.createHorizontalStrut(12));
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(Ui.BODY);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Ui.BOLD);
    }

    private JButton button(String text, java.awt.event.ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(Ui.BODY);
        button.setFocusPainted(false);
        button.addActionListener(action);
        return button;
    }

    // ───────────────────────── 刷新 ─────────────────────────

    private void refreshAll() {
        refreshUsers();
        refreshGroups();
        refreshModelBoxes();
        updateInfo();
    }

    private void refreshUsers() {
        currentUsers = BotAdmin.users();
        userModel.setRowCount(0);
        for (BotAdmin.UserRow row : currentUsers) {
            userModel.addRow(new Object[]{row.id, row.nickname, row.level, row.model, row.contextSize});
        }
    }

    private void refreshGroups() {
        currentGroups = BotAdmin.groups();
        groupModel.setRowCount(0);
        for (BotAdmin.GroupRow row : currentGroups) {
            groupModel.addRow(new Object[]{row.id, row.name, row.level, row.contextSize});
        }
    }

    private void refreshModelBoxes() {
        List<BotAdmin.ModelRow> models = BotAdmin.models();
        defaultModelBox.removeAllItems();
        groupModelBox.removeAllItems();
        for (BotAdmin.ModelRow row : models) {
            String text = row.name + " (Lv" + row.minLevel + (row.imageable ? ", 图片" : "") + ")";
            defaultModelBox.addItem(text);
            groupModelBox.addItem(text);
        }
        selectModel(defaultModelBox, BotAdmin.defaultModelName());
        selectModel(groupModelBox, BotAdmin.groupModelName());
        updateInfo();
    }

    private void selectModel(JComboBox<String> box, String name) {
        if (name == null) {
            return;
        }
        for (int i = 0; i < box.getItemCount(); i++) {
            String item = box.getItemAt(i);
            if (item != null && item.startsWith(name + " (")) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private String selectedModelName(JComboBox<String> box) {
        String item = (String) box.getSelectedItem();
        if (item == null) {
            return null;
        }
        int mark = item.indexOf(" (");
        return mark > 0 ? item.substring(0, mark) : item;
    }

    private void updateInfo() {
        infoLabel.setText("机器人 " + BotAdmin.botName() + " (" + BotAdmin.botId() + ")   ·   主人 "
                + BotAdmin.masterId() + "   ·   电脑 QQ " + PcBridge.PC_ID
                + "   ·   模型表 " + BotAdmin.modelsFile());
        boolean connected = BotAdmin.connected();
        connectionLabel.setText(connected ? "SnowLuma 已连接" : "SnowLuma 未连接");
        connectionLabel.setForeground(connected ? Ui.OK : Ui.BAD);
    }

    private void applyModels() {
        String defaultModel = selectedModelName(defaultModelBox);
        String groupModel = selectedModelName(groupModelBox);
        if (defaultModel != null) {
            BotAdmin.setDefaultModel(defaultModel);
        }
        if (groupModel != null) {
            BotAdmin.setGroupModel(groupModel);
        }
        updateInfo();
        JOptionPane.showMessageDialog(this,
                "已保存：默认模型 " + BotAdmin.defaultModelName() + "，群聊模型 " + BotAdmin.groupModelName(),
                "模型设置", JOptionPane.INFORMATION_MESSAGE);
    }

    // ───────────────────────── 选择 ─────────────────────────

    private BotAdmin.UserRow selectedUser() {
        int viewRow = userTable.getSelectedRow();
        if (viewRow < 0) {
            warn("请先在用户表里选一行");
            return null;
        }
        int row = userTable.convertRowIndexToModel(viewRow);
        return row >= 0 && row < currentUsers.size() ? currentUsers.get(row) : null;
    }

    private BotAdmin.GroupRow selectedGroup() {
        int viewRow = groupTable.getSelectedRow();
        if (viewRow < 0) {
            warn("请先在群表里选一行");
            return null;
        }
        int row = groupTable.convertRowIndexToModel(viewRow);
        return row >= 0 && row < currentGroups.size() ? currentGroups.get(row) : null;
    }

    // ───────────────────────── 用户操作 ─────────────────────────

    private void addUser() {
        String id = ask("添加用户", "QQ 号：", "");
        if (blank(id)) {
            return;
        }
        if (BotAdmin.user(id.trim()) != null) {
            warn("该 QQ 号已存在");
            return;
        }
        String nickname = ask("添加用户", "昵称：", id.trim());
        Integer level = askInt("添加用户", "等级（0-5，主人一般是 3 以上）：", 2);
        if (level == null) {
            return;
        }
        String model = chooseModel("新用户的模型", BotAdmin.defaultModelName());
        if (model == null) {
            return;
        }
        BotAdmin.addUser(id, nickname == null ? id.trim() : nickname.trim(), level, model);
        refreshUsers();
    }

    private void removeUser() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        if (row.id.equals(PcBridge.PC_ID)) {
            warn("QQ " + PcBridge.PC_ID + " 是电脑本地会话，不能删除（它就是聊天页那个用户）。");
            return;
        }
        if (row.id.equals(BotAdmin.masterId())) {
            if (JOptionPane.showConfirmDialog(this, "这是主人自己的记录，确定删除？",
                    "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
        } else if (JOptionPane.showConfirmDialog(this, "删除用户 " + row.id + "（" + row.nickname + "）？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BotAdmin.removeUser(row.id);
        refreshUsers();
    }

    private void changeUserLevel() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        Integer level = askInt("修改等级", "用户 " + row.id + " 的新等级：", row.level);
        if (level == null) {
            return;
        }
        BotAdmin.setUserLevel(row.id, level);
        refreshUsers();
    }

    private void changeUserModel() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        String model = chooseModel("用户 " + row.id + " 的模型", row.model);
        if (model == null) {
            return;
        }
        BotAdmin.setUserModel(row.id, model);
        refreshUsers();
    }

    private void renameUser() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        String nickname = ask("修改昵称", "新昵称：", row.nickname);
        if (blank(nickname)) {
            return;
        }
        BotAdmin.renameUser(row.id, nickname.trim());
        refreshUsers();
    }

    private void clearUserContext() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "清空用户 " + row.id + " 的上下文（" + row.contextSize + " 条）？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BotAdmin.clearUserContext(row.id);
        refreshUsers();
    }

    private void changeUserSetting() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        String setting = ask("修改人设", "用户 " + row.id + " 的 Setting（留空表示清除）：",
                BotAdmin.userSetting(row.id));
        if (setting == null) {
            return;
        }
        BotAdmin.setUserSetting(row.id, setting.trim());
    }

    private void clearUserAll() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "清空用户 " + row.id + " 的上下文、总结和印象？（等同 /Clear）",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BotAdmin.clearUserAll(row.id);
        refreshUsers();
    }

    private void manageAliases() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        List<String> aliases = BotAdmin.aliases(row.id);
        StringBuilder current = new StringBuilder();
        for (String alias : aliases) {
            if (current.length() > 0) {
                current.append("、");
            }
            current.append(alias);
        }
        String input = ask("别名管理", "用户 " + row.id + " 当前别名："
                + (current.length() == 0 ? "（无）" : current)
                + "\n输入新别名添加；输入 -别名 删除；留空取消：", "");
        if (blank(input)) {
            return;
        }
        String text = input.trim();
        if (text.startsWith("-")) {
            BotAdmin.removeAlias(row.id, text.substring(1).trim());
        } else {
            BotAdmin.addAlias(row.id, text);
        }
        JOptionPane.showMessageDialog(this, "别名已更新。", "完成", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showUserInfo() {
        BotAdmin.UserRow row = selectedUser();
        if (row == null) {
            return;
        }
        JTextArea area = new JTextArea(BotAdmin.userInfo(row.id));
        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setRows(22);
        area.setColumns(70);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "用户资料 " + row.id, JOptionPane.PLAIN_MESSAGE);
    }

    // ───────────────────────── 设置 / 全局入口 ─────────────────────────

    private void openSettings() {
        boolean saved = GuiSetup.openSettings(SwingUtilities.getWindowAncestor(this));
        if (saved) {
            refreshAll();
        }
    }

    private void showCommands() {
        ChatWindow window = GUIManager.window();
        if (window != null) {
            window.showCommandTab();
        }
    }

    private void showMemories() {
        List<String> memories = BotAdmin.memories();
        if (memories.isEmpty()) {
            JOptionPane.showMessageDialog(this, "全局记忆为空。", "全局记忆", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < memories.size(); i++) {
            sb.append(i + 1).append(". ").append(memories.get(i)).append('\n');
        }
        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setRows(22);
        area.setColumns(60);
        Object[] options = {"清空全部", "删除某条", "关闭"};
        int choice = JOptionPane.showOptionDialog(this, new JScrollPane(area), "全局记忆（" + memories.size() + " 条）",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[2]);
        if (choice == 0) {
            if (JOptionPane.showConfirmDialog(this, "清空全部全局记忆？",
                    "确认", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                BotAdmin.clearMemories();
            }
        } else if (choice == 1) {
            String index = ask("删除记忆", "输入要删除的序号（1-" + memories.size() + "）：", "1");
            try {
                int i = Integer.parseInt(index.trim()) - 1;
                if (i >= 0 && i < memories.size()) {
                    BotAdmin.removeMemory(i);
                } else {
                    warn("序号超出范围");
                }
            } catch (Exception e) {
                warn("请输入数字序号");
            }
        }
    }

    private void showEsp() {
        JTextArea area = new JTextArea("ESP32 IP：" + BotAdmin.espIp() + "\n\n" + BotAdmin.readEsp());
        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setRows(6);
        area.setColumns(50);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "ESP32 传感器", JOptionPane.PLAIN_MESSAGE);
    }

    private void addModel() {
        if (BotAdmin.modelManager() == null) {
            warn("模型管理器未初始化");
            return;
        }
        ModelEditorDialog dialog = new ModelEditorDialog(SwingUtilities.getWindowAncestor(this),
                BotAdmin.modelManager());
        if (dialog.showDialog()) {
            BotAdmin.reloadModels();
            refreshModelBoxes();
        }
    }

    private void removeModel() {
        List<BotAdmin.ModelDetail> details = BotAdmin.modelDetails();
        if (details.isEmpty()) {
            warn("模型表里没有模型");
            return;
        }
        String[] names = new String[details.size()];
        for (int i = 0; i < details.size(); i++) {
            names[i] = details.get(i).display();
        }
        String choice = (String) JOptionPane.showInputDialog(this, "选择要删除的模型：", "删除模型",
                JOptionPane.PLAIN_MESSAGE, null, names, names[0]);
        if (choice == null) {
            return;
        }
        String name = choice;
        int space = choice.indexOf(" (");
        if (space > 0) {
            name = choice.substring(0, space);
        }
        if (JOptionPane.showConfirmDialog(this, "删除模型 " + name + "？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        String result = BotAdmin.removeModel(name);
        if (!"Succeed".equals(result)) {
            warn(result);
        }
        refreshModelBoxes();
    }

    // ───────────────────────── 群操作 ─────────────────────────

    private void addGroup() {
        String id = ask("添加群", "群号：", "");
        if (blank(id)) {
            return;
        }
        if (BotAdmin.group(id.trim()) != null) {
            warn("该群已存在");
            return;
        }
        String name = ask("添加群", "群名：", "");
        Integer level = askInt("添加群", "等级（0-5）：", 1);
        if (level == null) {
            return;
        }
        String intro = ask("添加群", "群简介（可留空）：", "");
        BotAdmin.addGroup(id, name == null ? "" : name.trim(), level, intro);
        refreshGroups();
    }

    private void removeGroup() {
        BotAdmin.GroupRow row = selectedGroup();
        if (row == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "删除群 " + row.id + "（" + row.name + "）？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BotAdmin.removeGroup(row.id);
        refreshGroups();
    }

    private void changeGroupLevel() {
        BotAdmin.GroupRow row = selectedGroup();
        if (row == null) {
            return;
        }
        Integer level = askInt("修改群等级", "群 " + row.id + " 的新等级：", row.level);
        if (level == null) {
            return;
        }
        BotAdmin.setGroupLevel(row.id, level);
        refreshGroups();
    }

    private void clearGroupContext() {
        BotAdmin.GroupRow row = selectedGroup();
        if (row == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "清空群 " + row.id + " 的上下文（" + row.contextSize + " 条）？",
                "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        BotAdmin.clearGroupContext(row.id);
        refreshGroups();
    }

    // ───────────────────────── 小工具 ─────────────────────────

    private String ask(String title, String message, String initial) {
        Object result = JOptionPane.showInputDialog(this, message, title,
                JOptionPane.PLAIN_MESSAGE, null, null, initial);
        return result == null ? null : result.toString();
    }

    private Integer askInt(String title, String message, int initial) {
        String text = ask(title, message, String.valueOf(initial));
        if (blank(text)) {
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            warn("请输入数字");
            return null;
        }
    }

    private String chooseModel(String title, String current) {
        List<BotAdmin.ModelRow> models = BotAdmin.models();
        if (models.isEmpty()) {
            warn("Models.ini 里没有可用模型");
            return null;
        }
        String[] names = new String[models.size()];
        for (int i = 0; i < models.size(); i++) {
            BotAdmin.ModelRow row = models.get(i);
            names[i] = row.name + " (Lv" + row.minLevel + (row.imageable ? ", 图片" : "") + ")";
        }
        String choice = (String) JOptionPane.showInputDialog(this, "选择模型：", title,
                JOptionPane.PLAIN_MESSAGE, null, names, null);
        if (choice == null) {
            return null;
        }
        int mark = choice.indexOf(" (");
        return mark > 0 ? choice.substring(0, mark) : choice;
    }

    private boolean blank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "提示", JOptionPane.WARNING_MESSAGE);
    }
}

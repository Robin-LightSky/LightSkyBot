package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionEvent;

import com.yis.BotAdmin;
import com.yis.BotCommands;

/**
 * 命令页：把 QQ 里能用的所有用户命令做成可视化表单，同时保留一个原始命令输入框。
 *
 * <p>命令列表、参数控件、权限说明和 /help 文本都来自 {@link BotCommands}，以后新增命令
 * 只需要改命令注册表，GUI 会自动出现对应的输入项。</p>
 */
public class CommandPanel extends JPanel {
    private final JComboBox<SourceItem> sourceBox = new JComboBox<>();
    private final DefaultListModel<BotCommands.Command> commandModel = new DefaultListModel<>();
    private final JList<BotCommands.Command> commandList = new JList<>(commandModel);
    private final JPanel formPanel = new JPanel(new GridBagLayout());
    private final JTextArea output = new JTextArea();
    private final JTextField rawField = new JTextField();
    private final List<JComponent> editors = new ArrayList<>();
    private BotCommands.Command current;

    public CommandPanel() {
        super(new BorderLayout(8, 8));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildRawBar(), BorderLayout.SOUTH);

        refreshSources();
        refreshCommands();
        BotAdmin.addChangeListener(() -> javax.swing.SwingUtilities.invokeLater(() -> {
            refreshSources();
            refreshCommands();
        }));
    }

    private JComponent buildHeader() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        bar.setBackground(Ui.CARD);
        bar.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel label = new JLabel("执行身份：");
        label.setFont(Ui.BODY);
        sourceBox.setFont(Ui.BODY);
        sourceBox.setPreferredSize(new Dimension(220, 28));

        JButton reload = button("刷新", e -> {
            refreshSources();
            refreshCommands();
        });
        JButton help = button("查看帮助", e -> showHelp());
        JButton sendHelp = button("把帮助发到我的 QQ", e -> sendHelpToMe());

        bar.add(label);
        bar.add(sourceBox);
        bar.add(reload);
        bar.add(help);
        bar.add(sendHelp);
        return bar;
    }

    private JComponent buildCenter() {
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.setBackground(Ui.CARD);
        left.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel title = new JLabel("用户命令");
        title.setFont(Ui.BOLD);
        commandList.setFont(Ui.BODY);
        commandList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        commandList.addListSelectionListener(this::onCommandSelected);
        JScrollPane listScroll = new JScrollPane(commandList);
        listScroll.setBorder(null);
        left.add(title, BorderLayout.NORTH);
        left.add(listScroll, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(380, 500));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setBackground(Ui.BG);

        formPanel.setBackground(Ui.CARD);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE1E4E8)),
                new EmptyBorder(10, 12, 10, 12)));
        JScrollPane formScroll = new JScrollPane(formPanel);
        formScroll.setBorder(null);
        formScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setPreferredSize(new Dimension(600, 260));

        output.setEditable(false);
        output.setFont(Ui.MONO);
        output.setBackground(new Color(0x1E1E1E));
        output.setForeground(new Color(0xD4D4D4));
        output.setCaretColor(Color.WHITE);
        JScrollPane outputScroll = new JScrollPane(output);
        outputScroll.setBorder(null);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, formScroll, outputScroll);
        split.setResizeWeight(0.48);
        split.setBorder(null);
        right.add(split, BorderLayout.CENTER);

        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        main.setResizeWeight(0.32);
        main.setBorder(null);
        return main;
    }

    private JComponent buildRawBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(Ui.CARD);
        bar.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel label = new JLabel("原始命令：");
        label.setFont(Ui.BODY);
        rawField.setFont(Ui.BODY);
        rawField.setToolTipText("例如 /level 123456789 3，按回车执行");

        JButton execute = button("执行选中命令", e -> executeSelected());
        JButton raw = button("执行原始命令", e -> executeRaw());
        rawField.addActionListener(e -> executeRaw());

        JPanel left = new JPanel(new BorderLayout(6, 0));
        left.setOpaque(false);
        left.add(label, BorderLayout.WEST);
        left.add(rawField, BorderLayout.CENTER);
        bar.add(left, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        buttons.add(execute);
        buttons.add(raw);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private JButton button(String text, java.awt.event.ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(Ui.BODY);
        button.setFocusPainted(false);
        button.addActionListener(action);
        return button;
    }

    // ───────────────────────── 数据刷新 ─────────────────────────

    private void refreshSources() {
        boolean firstFill = sourceBox.getItemCount() == 0;
        String keep = firstFill ? null : selectedSourceId();
        sourceBox.removeAllItems();
        sourceBox.addItem(new SourceItem(PcBridge.PC_ID, "电脑 (QQ " + PcBridge.PC_ID + ")"));
        String master = BotAdmin.masterId();
        if (master != null && !master.isEmpty() && !master.equals(PcBridge.PC_ID)) {
            sourceBox.addItem(new SourceItem(master, "主人 (QQ " + master + ")"));
        }
        for (BotAdmin.UserRow row : BotAdmin.users()) {
            if (row.id.equals(PcBridge.PC_ID) || row.id.equals(master)) {
                continue;
            }
            sourceBox.addItem(new SourceItem(row.id, row.nickname + " (QQ " + row.id + ")"));
        }
        if (keep != null) {
            selectSource(keep);
        } else if (master != null && !master.isEmpty()) {
            selectSource(master);
        }
        if (sourceBox.getSelectedItem() == null && sourceBox.getItemCount() > 0) {
            sourceBox.setSelectedIndex(0);
        }
    }

    private void selectSource(String id) {
        for (int i = 0; i < sourceBox.getItemCount(); i++) {
            SourceItem item = sourceBox.getItemAt(i);
            if (item.id.equals(id)) {
                sourceBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private String selectedSourceId() {
        Object item = sourceBox.getSelectedItem();
        return item instanceof SourceItem ? ((SourceItem) item).id : PcBridge.PC_ID;
    }

    private void refreshCommands() {
        BotCommands.Command keep = current;
        commandModel.clear();
        for (BotCommands.Command command : BotCommands.all()) {
            commandModel.addElement(command);
        }
        if (keep != null) {
            for (int i = 0; i < commandModel.size(); i++) {
                if (commandModel.get(i).name.equals(keep.name)) {
                    commandList.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (commandModel.size() > 0) {
            commandList.setSelectedIndex(0);
        }
    }

    // ───────────────────────── 表单 ─────────────────────────

    private void onCommandSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        current = commandList.getSelectedValue();
        rebuildForm();
    }

    private void rebuildForm() {
        formPanel.removeAll();
        editors.clear();
        if (current == null) {
            formPanel.revalidate();
            formPanel.repaint();
            return;
        }

        int row = 0;
        addInfo(row++, "用法：/" + current.usage, Ui.BOLD, Ui.TEXT);
        addInfo(row++, current.description, Ui.BODY, Ui.MUTED);
        addInfo(row++, "权限：" + current.permissionText(), Ui.SMALL, Ui.MUTED);

        for (BotCommands.Param param : current.params) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row;
            c.anchor = GridBagConstraints.NORTHWEST;
            c.insets = new Insets(6, 0, 2, 10);
            JLabel label = new JLabel(param.name + (param.optional ? "（可选）" : "") + "：");
            label.setFont(Ui.BODY);
            formPanel.add(label, c);

            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(6, 0, 2, 0);
            JComponent editor = createEditor(param);
            editors.add(editor);
            formPanel.add(editor, c);

            if (param.hint != null && !param.hint.isEmpty()) {
                c.gridx = 1;
                c.gridy = row + 1;
                c.insets = new Insets(0, 0, 4, 0);
                JLabel hint = new JLabel(param.hint);
                hint.setFont(Ui.SMALL);
                hint.setForeground(Ui.MUTED);
                formPanel.add(hint, c);
                row++;
            }
            row++;
        }

        if (current.params.length == 0) {
            addInfo(row++, "该命令没有参数。", Ui.SMALL, Ui.MUTED);
        }

        formPanel.revalidate();
        formPanel.repaint();
    }

    private void addInfo(int row, String text, java.awt.Font font, Color color) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 0, 2, 0);
        JLabel label = new JLabel("<html><div style='width:480px'>" + escapeHtml(text) + "</div></html>");
        label.setFont(font);
        label.setForeground(color);
        formPanel.add(label, c);
    }

    private JComponent createEditor(BotCommands.Param param) {
        switch (param.kind) {
            case USER: {
                List<String> ids = new ArrayList<>();
                String master = BotAdmin.masterId();
                if (master != null && !master.isEmpty()) {
                    ids.add(master);
                }
                for (BotAdmin.UserRow row : BotAdmin.users()) {
                    if (!ids.contains(row.id)) {
                        ids.add(row.id);
                    }
                }
                return combo(ids, param.defaultValue, true);
            }
            case GROUP: {
                List<String> ids = new ArrayList<>();
                for (BotAdmin.GroupRow row : BotAdmin.groups()) {
                    ids.add(row.id);
                }
                return combo(ids, param.defaultValue, true);
            }
            case MODEL: {
                List<String> names = new ArrayList<>();
                for (BotAdmin.ModelRow row : BotAdmin.models()) {
                    names.add(row.name);
                }
                return combo(names, param.defaultValue, true);
            }
            case BOOL:
                return combo(java.util.Arrays.asList("false", "true"),
                        (param.defaultValue == null || param.defaultValue.isEmpty()) ? "false" : param.defaultValue,
                        false);
            case INT:
            case LONG:
            case TEXT:
            default: {
                JTextField field = new JTextField(param.defaultValue == null ? "" : param.defaultValue, 24);
                field.setFont(Ui.BODY);
                return field;
            }
        }
    }

    private JComboBox<String> combo(List<String> items, String defaultValue, boolean editable) {
        JComboBox<String> box = new JComboBox<>();
        for (String item : items) {
            box.addItem(item);
        }
        box.setFont(Ui.BODY);
        box.setEditable(editable);
        if (defaultValue != null && !defaultValue.isEmpty()) {
            box.setSelectedItem(defaultValue);
        } else if (editable) {
            box.setSelectedItem("");
        }
        return box;
    }

    private String editorText(JComponent editor) {
        if (editor instanceof JComboBox) {
            JComboBox<?> box = (JComboBox<?>) editor;
            Object value = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
            return value == null ? "" : value.toString().trim();
        }
        if (editor instanceof JTextField) {
            return ((JTextField) editor).getText().trim();
        }
        return "";
    }

    // ───────────────────────── 执行 ─────────────────────────

    private void executeSelected() {
        if (current == null) {
            JOptionPane.showMessageDialog(this, "请先在左边选择一条命令。",
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String[] args = new String[editors.size()];
        for (int i = 0; i < args.length; i++) {
            args[i] = editorText(editors.get(i));
        }
        String source = selectedSourceId();
        String result = BotAdmin.executeCommandArgs(source, current.name, args);
        append("> /" + current.usage + "  [执行身份 " + source + "]\n" + result);
    }

    private void executeRaw() {
        String line = rawField.getText();
        if (line == null || line.trim().isEmpty()) {
            return;
        }
        String source = selectedSourceId();
        String result = BotAdmin.executeCommand(source, line);
        append("> " + line.trim() + "  [执行身份 " + source + "]\n" + result);
        rawField.setText("");
    }

    private void append(String text) {
        if (text == null) {
            return;
        }
        output.append(text);
        if (!text.endsWith("\n")) {
            output.append("\n");
        }
        output.append("\n");
        output.setCaretPosition(output.getDocument().getLength());
    }

    private void showHelp() {
        JTextArea area = new JTextArea(BotAdmin.helpText());
        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setRows(24);
        area.setColumns(64);
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "用户命令帮助", JOptionPane.PLAIN_MESSAGE);
    }

    private void sendHelpToMe() {
        String source = selectedSourceId();
        BotAdmin.sendTextToUser(source, BotAdmin.helpText());
        append("已把 /help 文本发送到 QQ " + source + "（电脑会话会显示在“聊天”页）。");
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    private static final class SourceItem {
        final String id;
        final String label;

        SourceItem(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}

package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import com.yis.Logger;
import com.yis.ModelManager;

/** 添加/覆盖一个 API 模型（写入模型表文件，不修改任何 Java 源码）。 */
public final class ModelEditorDialog extends JDialog {
    private final ModelManager manager;
    private final JTextField nameField = new JTextField(18);
    private final JTextField providerField = new JTextField(30);
    private final JTextField modelField = new JTextField(22);
    private final JTextField keyField = new JTextField(30);
    private final JTextField levelField = new JTextField("3", 5);
    private final JCheckBox imageableBox = new JCheckBox("支持图片输入");
    private boolean saved;

    public ModelEditorDialog(Window owner, ModelManager manager) {
        super(owner, "添加模型", ModalityType.APPLICATION_MODAL);
        this.manager = manager;
        buildUi();
        pack();
        setMinimumSize(new Dimension(560, 300));
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(14, 16, 14, 16));
        root.setBackground(Ui.BG);

        JLabel hint = new JLabel("<html><div style='width:500px'>模型会写入模型表文件。"
                + "“模型名”是本程序里使用的短名，“实际模型名”是请求体里的 model 字段。</div></html>");
        hint.setFont(Ui.SMALL);
        hint.setForeground(Ui.MUTED);
        root.add(hint, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Ui.CARD);
        form.setBorder(new EmptyBorder(12, 12, 12, 12));
        addRow(form, 0, "模型名：", nameField);
        addRow(form, 1, "API 地址：", providerField);
        addRow(form, 2, "实际模型名：", modelField);
        addRow(form, 3, "API Key：", keyField);
        addRow(form, 4, "最低等级：", levelField);
        imageableBox.setFont(Ui.BODY);
        imageableBox.setOpaque(false);
        addRow(form, 5, "图片输入：", imageableBox);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton cancel = new JButton("取消");
        cancel.setFont(Ui.BODY);
        cancel.addActionListener(e -> dispose());
        JButton save = new JButton("保存模型");
        save.setFont(Ui.BODY);
        save.addActionListener(e -> doSave());
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void addRow(JPanel form, int row, String label, java.awt.Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(5, 0, 5, 10);
        JLabel text = new JLabel(label);
        text.setFont(Ui.BODY);
        form.add(text, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        if (field instanceof JTextField) {
            ((JTextField) field).setFont(Ui.BODY);
        }
        form.add(field, c);
    }

    private void doSave() {
        String name = nameField.getText().trim();
        String provider = providerField.getText().trim();
        String modelName = modelField.getText().trim();
        String key = keyField.getText().trim();
        if (name.isEmpty() || provider.isEmpty() || modelName.isEmpty() || key.isEmpty()) {
            JOptionPane.showMessageDialog(this, "模型名、API 地址、实际模型名、API Key 都必须填写。",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int level;
        try {
            level = Integer.parseInt(levelField.getText().trim());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "最低等级必须是整数。", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (manager.hasModel(name)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "模型 " + name + " 已存在，是否覆盖？", "确认", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        manager.addModel(name, provider, modelName, key, level, imageableBox.isSelected());
        try {
            manager.SaveModels();
        } catch (Exception e) {
            Logger.log("保存模型表失败" + e);
            JOptionPane.showMessageDialog(this, "保存模型表失败：" + e, "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        saved = true;
        dispose();
    }

    public boolean showDialog() {
        setVisible(true);
        return saved;
    }
}

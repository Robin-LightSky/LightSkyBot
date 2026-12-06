package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import com.yis.Logger;

/** 日志页：实时显示 log.txt 里的内容。 */
public class LogPanel extends JPanel {
    private static final int MAX_LINES = 3000;

    private final JTextArea area = new JTextArea();
    private final JCheckBox autoScroll = new JCheckBox("自动滚动", true);

    public LogPanel() {
        super(new BorderLayout(0, 6));
        setBackground(Ui.BG);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setBackground(new Color(0x1E1E1E));
        area.setForeground(new Color(0xD4D4D4));
        area.setCaretColor(Color.WHITE);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        autoScroll.setFont(Ui.BODY);
        autoScroll.setOpaque(false);
        JButton clear = new JButton("清空显示");
        clear.setFont(Ui.BODY);
        clear.setFocusPainted(false);
        clear.addActionListener(e -> area.setText(""));
        top.add(autoScroll);
        top.add(clear);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        Logger.addListener(line -> SwingUtilities.invokeLater(() -> append(line)));
    }

    private void append(String line) {
        area.append(line + "\n");
        int lines = area.getLineCount();
        if (lines > MAX_LINES) {
            try {
                area.getDocument().remove(0, area.getLineStartOffset(lines - MAX_LINES));
            } catch (Exception ignored) {
                // 忽略裁剪失败
            }
        }
        if (autoScroll.isSelected()) {
            area.setCaretPosition(area.getDocument().getLength());
        }
    }
}

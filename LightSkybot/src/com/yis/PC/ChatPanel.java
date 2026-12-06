package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import com.yis.BotAdmin;

/**
 * 聊天页：与 bot 的本地对话。
 * 消息以「电脑」身份进入 bot 的处理链路（等同于主人给 bot 发 QQ 消息），
 * bot 的回复也回到这里，而不是发到 QQ。
 */
public class ChatPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JPanel messageList = new JPanel();
    private final JScrollPane scrollPane;
    private final JTextArea input = new JTextArea(3, 40);
    private final JButton sendButton = new JButton("发送 (Enter)");
    private final JButton clearButton = new JButton("清空本地对话");
    private final JLabel statusLabel = new JLabel(" ");

    public ChatPanel() {
        super(new BorderLayout());
        setBackground(Ui.BG);

        add(buildHeader(), BorderLayout.NORTH);

        messageList.setLayout(new BoxLayout(messageList, BoxLayout.Y_AXIS));
        messageList.setBackground(Ui.BG);
        messageList.setBorder(new EmptyBorder(8, 6, 8, 6));
        scrollPane = new JScrollPane(messageList);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        add(scrollPane, BorderLayout.CENTER);

        add(buildInputArea(), BorderLayout.SOUTH);

        PcBridge.addListener(() -> SwingUtilities.invokeLater(this::rebuild));
        rebuild();

        Timer timer = new Timer(1000, e -> refreshStatus());
        timer.start();
        refreshStatus();
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(Ui.CARD);
        header.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("电脑 · QQ " + PcBridge.PC_ID + " · 本地对话");
        title.setFont(Ui.TITLE);
        title.setForeground(Ui.TEXT);
        JLabel hint = new JLabel("电脑在 bot 眼里就是一个普通用户（QQ " + PcBridge.PC_ID
                + "，昵称「" + PcBridge.PC_NAME + "」）；这里发的消息按 QQ 私聊逻辑处理，回复也会回到这个窗口。"
                + " 发送 /help 可让 bot 把全部命令名和参数格式发给你。");
        hint.setFont(Ui.SMALL);
        hint.setForeground(Ui.MUTED);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(hint);

        statusLabel.setFont(Ui.SMALL);
        statusLabel.setForeground(Ui.MUTED);

        header.add(titles, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);
        return header;
    }

    private JComponent buildInputArea() {
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBackground(Ui.CARD);
        bottom.setBorder(new EmptyBorder(10, 12, 12, 12));

        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setFont(Ui.BODY);
        input.setForeground(Ui.TEXT);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5D8DE)),
                new EmptyBorder(6, 8, 6, 8)));
        input.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pc-send");
        input.getActionMap().put("pc-send", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                doSend();
            }
        });

        JScrollPane inputScroll = new JScrollPane(input);
        inputScroll.setBorder(null);
        inputScroll.setPreferredSize(new Dimension(100, 76));
        bottom.add(inputScroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));

        sendButton.setFont(Ui.BODY);
        sendButton.setFocusPainted(false);
        sendButton.addActionListener(e -> doSend());
        clearButton.setFont(Ui.BODY);
        clearButton.setFocusPainted(false);
        clearButton.addActionListener(e -> {
            PcBridge.clear();
            rebuild();
        });

        JButton helpButton = new JButton("命令帮助 /help");
        helpButton.setFont(Ui.BODY);
        helpButton.setFocusPainted(false);
        helpButton.addActionListener(e -> PcBridge.sendUserText("/help"));

        buttons.add(sendButton);
        buttons.add(Box.createVerticalStrut(6));
        buttons.add(clearButton);
        buttons.add(Box.createVerticalStrut(6));
        buttons.add(helpButton);
        bottom.add(buttons, BorderLayout.EAST);
        return bottom;
    }

    private void doSend() {
        String text = input.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        input.setText("");
        PcBridge.sendUserText(text);
        input.requestFocusInWindow();
        refreshStatus();
    }

    private void rebuild() {
        messageList.removeAll();
        List<PcBridge.Entry> entries = PcBridge.snapshot();
        if (entries.isEmpty()) {
            JLabel tip = new JLabel("<html><div style='width:520px;color:#8A8F98'>"
                    + "还没有本地对话。电脑的 QQ 号是 " + PcBridge.PC_ID
                    + "，在下面输入就相当于这个用户给 bot 发私聊；bot 发给 " + PcBridge.PC_ID
                    + " 的回复会显示在这里，不会发到 QQ。</div></html>");
            tip.setFont(Ui.BODY);
            tip.setBorder(new EmptyBorder(18, 8, 18, 8));
            messageList.add(tip);
        } else {
            for (PcBridge.Entry entry : entries) {
                messageList.add(row(entry));
            }
        }
        messageList.add(Box.createVerticalGlue());
        messageList.revalidate();
        messageList.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private JComponent row(PcBridge.Entry entry) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        String who = entry.fromBot ? BotAdmin.botName()
                : PcBridge.PC_NAME + " (QQ " + PcBridge.PC_ID + ")";
        String time = TIME.format(Instant.ofEpochMilli(entry.time).atZone(ZoneId.systemDefault()));
        JLabel meta = new JLabel(who + " · " + time);
        meta.setFont(Ui.SMALL);
        meta.setForeground(Ui.MUTED);
        meta.setAlignmentX(entry.fromBot ? Component.LEFT_ALIGNMENT : Component.RIGHT_ALIGNMENT);

        JTextArea bubble = new JTextArea(entry.text);
        bubble.setLineWrap(true);
        bubble.setWrapStyleWord(true);
        bubble.setEditable(false);
        bubble.setFocusable(false);
        bubble.setFont(Ui.BODY);
        bubble.setForeground(Ui.TEXT);
        bubble.setBackground(entry.fromBot ? Ui.BOT_BUBBLE : Ui.USER_BUBBLE);
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12));

        int textWidth = 0;
        java.awt.FontMetrics metrics = bubble.getFontMetrics(bubble.getFont());
        for (String line : entry.text.split("\n")) {
            textWidth = Math.max(textWidth, metrics.stringWidth(line));
        }
        int width = Math.min(470, Math.max(96, textWidth + 30));
        bubble.setSize(new Dimension(width, Short.MAX_VALUE));
        Dimension preferred = bubble.getPreferredSize();
        int height = Math.max(36, preferred.height);
        bubble.setPreferredSize(new Dimension(width, height));
        bubble.setMaximumSize(new Dimension(width, height));

        JPanel holder = new JPanel(new FlowLayout(entry.fromBot ? FlowLayout.LEFT : FlowLayout.RIGHT, 0, 0));
        holder.setOpaque(false);
        holder.setAlignmentX(Component.LEFT_ALIGNMENT);
        holder.setMaximumSize(new Dimension(Integer.MAX_VALUE, height + 4));
        holder.add(bubble);

        column.add(meta);
        column.add(holder);
        row.add(column, BorderLayout.CENTER);
        return row;
    }

    private void refreshStatus() {
        boolean waiting = PcBridge.isWaiting();
        boolean connected = BotAdmin.connected();
        if (waiting) {
            statusLabel.setText("等待 bot 回复…");
            statusLabel.setForeground(Ui.ACCENT);
        } else {
            statusLabel.setText(connected ? "SnowLuma 已连接" : "SnowLuma 未连接");
            statusLabel.setForeground(connected ? Ui.OK : Ui.BAD);
        }
    }
}

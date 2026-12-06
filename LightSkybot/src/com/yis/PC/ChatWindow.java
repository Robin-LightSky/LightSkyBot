package com.yis.PC;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

import com.yis.BotAdmin;

/** 主窗口：聊天 / 管理 / 命令 / 日志。 */
public class ChatWindow extends JFrame {
    private final JTabbedPane tabs = new JTabbedPane();

    public ChatWindow() {
        super(BotAdmin.botName() + " · 本地控制台");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1180, 820);
        setLocationRelativeTo(null);
        setJMenuBar(buildMenuBar());

        tabs.setFont(Ui.BODY);
        tabs.addTab("聊天", new ChatPanel());
        tabs.addTab("管理", new ManagePanel());
        tabs.addTab("命令", new CommandPanel());
        tabs.addTab("日志", new LogPanel());
        add(tabs, BorderLayout.CENTER);

        BotAdmin.addChangeListener(() -> javax.swing.SwingUtilities.invokeLater(this::refreshTitle));
        refreshTitle();
    }

    public void refreshTitle() {
        setTitle(BotAdmin.botName() + " · 本地控制台" + (BotAdmin.connected() ? "" : "（未连接）"));
    }

    public void showCommandTab() {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            if ("命令".equals(tabs.getTitleAt(i))) {
                tabs.setSelectedIndex(i);
                return;
            }
        }
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu settingMenu = new JMenu("设置");
        settingMenu.setFont(Ui.BODY);
        JMenuItem settings = new JMenuItem("初始化设置…");
        settings.setFont(Ui.BODY);
        settings.addActionListener(e -> GuiSetup.openSettings(this));
        settingMenu.add(settings);
        bar.add(settingMenu);

        JMenu helpMenu = new JMenu("帮助");
        helpMenu.setFont(Ui.BODY);
        JMenuItem commands = new JMenuItem("用户命令列表");
        commands.setFont(Ui.BODY);
        commands.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
        commands.addActionListener(e -> showHelpDialog());
        helpMenu.add(commands);
        JMenuItem sendHelp = new JMenuItem("把 /help 发到主人 QQ");
        sendHelp.setFont(Ui.BODY);
        sendHelp.addActionListener(e -> BotAdmin.sendTextToUser(BotAdmin.masterId(), BotAdmin.helpText()));
        helpMenu.add(sendHelp);
        bar.add(helpMenu);

        return bar;
    }

    private void showHelpDialog() {
        JTextArea area = new JTextArea(BotAdmin.helpText());
        area.setEditable(false);
        area.setFont(Ui.MONO);
        area.setRows(26);
        area.setColumns(66);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(new EmptyBorder(6, 6, 6, 6));
        JOptionPane.showMessageDialog(this, scroll, "用户命令帮助", JOptionPane.PLAIN_MESSAGE);
    }
}

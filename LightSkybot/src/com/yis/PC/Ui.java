package com.yis.PC;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.HashSet;
import java.util.Set;

import javax.swing.UIManager;

/** GUI 共用配色与字体（只用 JDK 自带能力，不依赖任何第三方主题）。 */
final class Ui {
    static final Color BG = new Color(0xF3F4F6);
    static final Color CARD = Color.WHITE;
    static final Color USER_BUBBLE = new Color(0xD8EAFF);
    static final Color BOT_BUBBLE = Color.WHITE;
    static final Color MUTED = new Color(0x6B7280);
    static final Color TEXT = new Color(0x1F2328);
    static final Color ACCENT = new Color(0x2563EB);
    static final Color OK = new Color(0x15803D);
    static final Color BAD = new Color(0xB91C1C);

    private static final String CJK_SAMPLE = "中文测试你好";

    static final Font BODY = font(13f, Font.PLAIN);
    static final Font SMALL = font(11f, Font.PLAIN);
    static final Font BOLD = font(13f, Font.BOLD);
    static final Font TITLE = font(16f, Font.BOLD);
    static final Font MONO = mono(12f);

    private Ui() {
    }

    /**
     * 把常用 Swing 组件的默认字体也换成支持中文的字体。
     *
     * <p>只设置自绘组件还不够：JOptionPane、菜单、表格等由 LAF 决定字体，
     * 有些默认字体（例如西文 Segoe UI / Consolas）不包含中文字形，会出现方框或问号。</p>
     */
    static void installGlobalFonts() {
        String[] bodyKeys = {
                "Label.font", "Button.font", "ToggleButton.font", "CheckBox.font",
                "RadioButton.font", "ComboBox.font", "TextField.font",
                "FormattedTextField.font", "PasswordField.font", "Spinner.font",
                "List.font", "Table.font", "Menu.font", "MenuItem.font",
                "CheckBoxMenuItem.font", "RadioButtonMenuItem.font", "PopupMenu.font",
                "TabbedPane.font", "TitledBorder.font", "ToolTip.font", "Tree.font",
                "ProgressBar.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "OptionPane.font", "ColorChooser.font", "FileChooser.font"
        };
        for (String key : bodyKeys) {
            UIManager.put(key, BODY);
        }
        UIManager.put("TableHeader.font", BOLD);
        UIManager.put("TextArea.font", MONO);
        UIManager.put("TextPane.font", MONO);
        UIManager.put("EditorPane.font", MONO);
    }

    private static Font font(float size, int style) {
        Set<String> families = families();
        String[] candidates = {"Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC",
                "Noto Sans CJK SC", "Source Han Sans SC", "SimHei", "Dialog"};
        for (String name : candidates) {
            if (name.equals("Dialog") || families.contains(name)) {
                Font font = new Font(name, style, Math.round(size)).deriveFont(size);
                if (canDisplayChinese(font)) {
                    return font;
                }
            }
        }
        Font fallback = new Font("Dialog", style, Math.round(size)).deriveFont(size);
        return canDisplayChinese(fallback) ? fallback : new Font(Font.SANS_SERIF, style,
                Math.round(size)).deriveFont(size);
    }

    /**
     * 等宽字体优先选择支持中文的字体。
     *
     * <p>Consolas / Cascadia Mono 在中文 Windows 上很常见，但它们没有中文字形；
     * 日志、命令输出、记忆查看等 JTextArea 用它时会显示成方框或问号。
     * 这里先尝试逻辑等宽字体，再尝试常见的中文等宽/宋体字体。</p>
     */
    private static Font mono(float size) {
        Set<String> families = families();
        String[] candidates = {"Monospaced", "Sarasa Mono SC", "Noto Sans Mono CJK SC",
                "Source Han Mono SC", "NSimSun", "SimSun", "Dialog",
                "Microsoft YaHei UI", "Microsoft YaHei"};
        for (String name : candidates) {
            if (name.equals("Monospaced") || name.equals("Dialog") || families.contains(name)
                    || isKnownChineseFontAlias(name)) {
                Font font = new Font(name, Font.PLAIN, Math.round(size)).deriveFont(size);
                if (canDisplayChinese(font)) {
                    return font;
                }
            }
        }
        Font fallback = new Font("Dialog", Font.PLAIN, Math.round(size)).deriveFont(size);
        return canDisplayChinese(fallback) ? fallback : new Font(Font.MONOSPACED, Font.PLAIN,
                Math.round(size)).deriveFont(size);
    }

    /** 有些中文字体的英文名不在 getAvailableFontFamilyNames() 里，但 new Font() 能解析。 */
    private static boolean isKnownChineseFontAlias(String name) {
        return "NSimSun".equals(name) || "SimSun".equals(name)
                || "Microsoft YaHei".equals(name) || "Microsoft YaHei UI".equals(name);
    }

    private static boolean canDisplayChinese(Font font) {
        return font != null && font.canDisplayUpTo(CJK_SAMPLE) == -1;
    }

    private static Set<String> families() {
        Set<String> families = new HashSet<>();
        try {
            for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
                families.add(name);
            }
        } catch (Throwable ignored) {
            // headless 或字体查询失败时退回逻辑字体
        }
        return families;
    }
}

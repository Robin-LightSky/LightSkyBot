package com.yis.PC;

import java.awt.GraphicsEnvironment;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.yis.Logger;

/**
 * GUI 生命周期。主函数调用 {@link #start()} 即可，自动在 Swing 事件线程上建窗口；
 * 没有图形环境（服务器/无桌面会话）时只记日志，不影响 bot 本身运行。
 */
public final class GUIManager {
    private static ChatWindow window;

    private GUIManager() {
    }

    public static synchronized void start() {
        if (window != null) {
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            Logger.log("当前环境没有图形界面，GUI 未启动");
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                    // 用默认 LAF 也能跑
                }
                // LAF 默认的西文字体不一定包含中文字形，统一换成支持中文的字体。
                Ui.installGlobalFonts();
                PcBridge.init();
                window = new ChatWindow();
                window.setVisible(true);
                Logger.log("本地控制台 GUI 已启动");
            });
        } catch (Exception e) {
            Logger.log("GUI 启动失败" + e);
            e.printStackTrace();
        }
    }

    /** 窗口是否已经建好（供脚本/测试判断）。 */
    public static synchronized ChatWindow window() {
        return window;
    }
}

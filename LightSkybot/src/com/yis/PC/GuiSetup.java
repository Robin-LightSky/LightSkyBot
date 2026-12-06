package com.yis.PC;

import java.awt.GraphicsEnvironment;
import java.awt.Window;

import javax.swing.SwingUtilities;

import com.yis.BotAdmin;
import com.yis.BotConfig;
import com.yis.Logger;

/**
 * 初始化配置引导。
 *
 * <p>没有完整配置（或模型表为空）时，在 Swing 事件线程上弹出 {@link SettingsDialog}，
 * 用户填完才能继续启动；没有图形环境时只打印一条明确的提示，不会带着空配置硬跑。</p>
 */
public final class GuiSetup {
    private GuiSetup() {
    }

    /** 确保配置可用；返回 false 表示用户取消或环境不允许弹窗。 */
    public static boolean ensureConfigured(BotConfig config) {
        if (config.isComplete()) {
            return true;
        }
        if (GraphicsEnvironment.isHeadless()) {
            Logger.log("配置不完整，且当前环境没有图形界面；请先在桌面环境运行一次完成初始化配置。");
            return false;
        }
        final boolean[] result = {false};
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    SettingsDialog dialog = new SettingsDialog(null, config, true);
                    result[0] = dialog.showDialog();
                } catch (Exception e) {
                    Logger.log("初始化配置窗口打开失败：" + e);
                    e.printStackTrace();
                }
            });
        } catch (Exception e) {
            Logger.log("初始化配置窗口打开失败：" + e);
        }
        return result[0];
    }

    /** 运行中再次打开设置窗口。 */
    public static boolean openSettings(Window owner) {
        if (GraphicsEnvironment.isHeadless()) {
            Logger.log("当前环境没有图形界面，无法打开设置窗口");
            return false;
        }
        BotConfig current = BotAdmin.config();
        SettingsDialog dialog = new SettingsDialog(owner, current, false);
        return dialog.showDialog();
    }
}

package com.yis;

/**
 * 程序入口。
 *
 * <p>启动顺序：读取 GUI 配置 → 首次运行时弹出配置向导 → 应用运行期配置 → 加载用户/模型数据
 * → 启动 OneBot 反向 WebSocket 服务 → 启动 ESP 轮询（若配置了 IP）→ 打开本地 GUI。</p>
 */
public class Main {
    static volatile DeepseekAI deepseekAI;
    static volatile BotServer server;

    public static void main(String[] args) {
        logEncodingInfo();
        BotConfig config = BotConfig.load();
        if (!com.yis.PC.GuiSetup.ensureConfigured(config)) {
            Logger.log("初始化配置未完成，程序退出。请在图形界面中完成首次配置后重新启动。");
            return;
        }
        config.applyToDataBridge();
        DataBridge.load();
        deepseekAI = new DeepseekAI();
        restartServer(config.wsPort);
        State.startESPGetter();
        com.yis.PC.GUIManager.start();
    }

    /**
     * 记录运行/编译编码，方便快速区分“字体缺字”和“源码编译编码错误”。
     */
    private static void logEncodingInfo() {
        String fileEncoding = System.getProperty("file.encoding", "");
        String nativeEncoding = System.getProperty("native.encoding", "");
        Logger.log("运行环境编码：file.encoding=" + fileEncoding
                + "，native.encoding=" + nativeEncoding);
        if (!"UTF-8".equalsIgnoreCase(fileEncoding)) {
            Logger.log("提示：建议使用 -Dfile.encoding=UTF-8 启动；数据文件本身已按 UTF-8 写入并兼容读取 GB18030。");
        }
        if (!"\u4e2d\u6587\u7f16\u7801\u68c0\u6d4b".equals("中文编码检测")
                || "中文编码检测".indexOf('?') >= 0) {
            Logger.log("警告：源码里的中文在编译阶段已经损坏（不是 UTF-8 编译），请把 IDE/Maven 的源文件编码设为 UTF-8 后重新编译。");
        }
    }

    /** 启动或重启 OneBot 服务；端口来自 GUI 配置。 */
    public static synchronized void restartServer(int port) {
        if (server != null) {
            try {
                server.stop(1000);
            } catch (Exception e) {
                Logger.log("停止旧 OneBot 服务失败：" + e);
            }
            server = null;
            BotServer.connection = null;
        }
        try {
            BotServer next = new BotServer(port);
            // 先挂上实例再启动：即使端口被占用启动失败，GUI 的本地会话/帮助也不至于空指针。
            server = next;
            next.start();
            Logger.log("OneBot 反向 WebSocket 服务已启动，端口 " + port);
        } catch (Throwable e) {
            Logger.log("OneBot 服务启动失败（端口 " + port + "）：" + e);
        }
    }
}

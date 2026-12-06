package com.yis;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 运行期初始化配置。
 *
 * <p>程序不再把机器人 QQ、主人 QQ、机器人名字、监听端口、文件目录等运行期信息写死在
 * Java 代码里，而是统一由 GUI 首次启动引导（或后续的“设置”入口）录入，并保存在
 * {@value #FILE_NAME} 中。分隔符、系统提示词等属于程序架构的信息仍然由代码固定。</p>
 *
 * <p>配置文件按行保存，前 5 行与旧版本完全兼容：</p>
 * <pre>
 * 0  API 地址
 * 1  模型名（API 请求里的 model）
 * 2  API Key
 * 3  模型表文件（默认 Models.ini）
 * 4  群聊模型名
 * 5  默认模型名
 * 6  机器人 QQ
 * 7  主人 QQ
 * 8  机器人名字
 * 9  反向 WebSocket 端口
 * 10 私聊文件/图片根目录
 * 11 群文件根目录
 * 12 ESP32 IP（可空）
 * </pre>
 */
public final class BotConfig {
    public static final String FILE_NAME = "DataBridgeinit.ini";
    public static final String DEFAULT_MODELS_FILE = "Models.ini";
    public static final int DEFAULT_PORT = 57458;

    public String apiProvider = "";
    public String apiModel = "";
    public String apiKey = "";
    public String modelsFile = DEFAULT_MODELS_FILE;
    public String groupModelName = "";
    public String defaultModelName = "";
    public String botQQ = "";
    public String masterQQ = "";
    public String botName = "Bot";
    public int wsPort = DEFAULT_PORT;
    public String filePath = defaultDataDir();
    public String groupFilePath = "";
    public String espIP = "";

    private BotConfig() {
    }

    /** 读取配置；文件不存在或字段缺失时用可编辑的空值/通用默认值填充。 */
    public static BotConfig load() {
        BotConfig config = new BotConfig();
        List<String> lines = readLines(new File(FILE_NAME));
        if (!lines.isEmpty()) {
            config.apiProvider = line(lines, 0, config.apiProvider);
            config.apiModel = line(lines, 1, config.apiModel);
            config.apiKey = line(lines, 2, config.apiKey);
            config.modelsFile = nonBlank(line(lines, 3, config.modelsFile), DEFAULT_MODELS_FILE);
            config.groupModelName = line(lines, 4, config.groupModelName);
            config.defaultModelName = line(lines, 5, config.defaultModelName);
            config.botQQ = line(lines, 6, config.botQQ);
            config.masterQQ = line(lines, 7, config.masterQQ);
            config.botName = nonBlank(line(lines, 8, config.botName), "Bot");
            config.wsPort = parseInt(line(lines, 9, ""), config.wsPort);
            config.filePath = nonBlank(line(lines, 10, config.filePath), config.filePath);
            config.groupFilePath = line(lines, 11, config.groupFilePath);
            config.espIP = line(lines, 12, config.espIP);
        }
        if (config.groupFilePath.trim().isEmpty() && !config.filePath.trim().isEmpty()) {
            config.groupFilePath = new File(config.filePath, "Group").getPath();
        }
        if (config.espIP.trim().isEmpty() && lines.size() < 13) {
            // 旧版配置没有 ESP 字段，从旧文件迁移一次；新版配置留空即表示不启用。
            config.espIP = readLegacyEspIp();
        }
        config.normalize();
        return config;
    }

    /** 从当前运行期字段生成一份快照，供保存或 GUI 编辑使用。 */
    public static BotConfig fromDataBridge() {
        BotConfig config = new BotConfig();
        config.apiProvider = DataBridge.APIprovider;
        config.apiModel = DataBridge.model;
        config.apiKey = DataBridge.LLM_API;
        config.modelsFile = DataBridge.modelsfile;
        config.groupModelName = DataBridge.groupmodelname;
        config.defaultModelName = DataBridge.defaultmodelname;
        config.botQQ = DataBridge.botQQid;
        config.masterQQ = DataBridge.masterQQid;
        config.botName = DataBridge.botname;
        config.wsPort = DataBridge.wsPort;
        config.filePath = DataBridge.FilePath;
        config.groupFilePath = DataBridge.GroupFilePath;
        config.espIP = DataBridge.espIP;
        config.normalize();
        return config;
    }

    public BotConfig copy() {
        BotConfig config = new BotConfig();
        config.copyFrom(this);
        return config;
    }

    public void copyFrom(BotConfig other) {
        if (other == null) {
            return;
        }
        apiProvider = other.apiProvider;
        apiModel = other.apiModel;
        apiKey = other.apiKey;
        modelsFile = other.modelsFile;
        groupModelName = other.groupModelName;
        defaultModelName = other.defaultModelName;
        botQQ = other.botQQ;
        masterQQ = other.masterQQ;
        botName = other.botName;
        wsPort = other.wsPort;
        filePath = other.filePath;
        groupFilePath = other.groupFilePath;
        espIP = other.espIP;
        normalize();
    }

    /** 去掉首尾空白，并在群目录为空时由私聊目录推导。 */
    public void normalize() {
        apiProvider = safe(apiProvider);
        apiModel = safe(apiModel);
        apiKey = safe(apiKey);
        modelsFile = safe(modelsFile);
        groupModelName = safe(groupModelName);
        defaultModelName = safe(defaultModelName);
        botQQ = safe(botQQ);
        masterQQ = safe(masterQQ);
        botName = safe(botName);
        filePath = safe(filePath);
        groupFilePath = safe(groupFilePath);
        if (groupFilePath.isEmpty() && !filePath.isEmpty()) {
            groupFilePath = new File(filePath, "Group").getPath();
        }
        espIP = safe(espIP);
    }

    /** 把配置写入运行期单例字段。 */
    public void applyToDataBridge() {
        normalize();
        DataBridge.APIprovider = apiProvider;
        DataBridge.model = apiModel;
        DataBridge.LLM_API = apiKey;
        DataBridge.modelsfile = modelsFile;
        DataBridge.groupmodelname = groupModelName;
        DataBridge.defaultmodelname = defaultModelName;
        DataBridge.botQQid = botQQ;
        DataBridge.masterQQid = masterQQ;
        DataBridge.botname = botName;
        DataBridge.wsPort = wsPort;
        DataBridge.FilePath = filePath;
        DataBridge.GroupFilePath = groupFilePath;
        DataBridge.espIP = espIP;
        EspGetter.setIp(espIP);
    }

    /** 保存到 {@value #FILE_NAME}。只写配置数据，不修改任何 Java 源文件。 */
    public void save() throws IOException {
        normalize();
        Path path = Paths.get(FILE_NAME);
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writeLine(writer, apiProvider);
            writeLine(writer, apiModel);
            writeLine(writer, apiKey);
            writeLine(writer, modelsFile);
            writeLine(writer, groupModelName);
            writeLine(writer, defaultModelName);
            writeLine(writer, botQQ);
            writeLine(writer, masterQQ);
            writeLine(writer, botName);
            writeLine(writer, Integer.toString(wsPort));
            writeLine(writer, filePath);
            writeLine(writer, groupFilePath);
            writeLine(writer, espIP);
        }
    }

    /** 保存失败时不抛出，供旧代码路径调用。 */
    public void saveQuietly() {
        try {
            save();
        } catch (IOException e) {
            Logger.log("保存初始化配置失败" + e);
        }
    }

    /** 基础字段是否齐全，且默认模型真实存在于模型表中。 */
    public boolean isComplete() {
        return !botQQ.isEmpty()
                && !masterQQ.isEmpty()
                && !botName.isEmpty()
                && wsPort > 0 && wsPort <= 65535
                && !filePath.isEmpty()
                && !modelsFile.isEmpty()
                && hasUsableModel();
    }

    /** 默认模型是否真实存在于模型表中。 */
    public boolean hasUsableModel() {
        if (defaultModelName.isEmpty()) {
            return false;
        }
        return availableModels().contains(defaultModelName);
    }

    /** 返回给用户看的校验错误；空列表表示可以保存。 */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        normalize();
        if (botQQ.isEmpty()) {
            errors.add("请填写机器人 QQ 号");
        } else if (!isDigits(botQQ)) {
            errors.add("机器人 QQ 号必须是数字");
        }
        if (masterQQ.isEmpty()) {
            errors.add("请填写主人 QQ 号");
        } else if (!isDigits(masterQQ)) {
            errors.add("主人 QQ 号必须是数字");
        }
        if (!botQQ.isEmpty() && botQQ.equals(masterQQ)) {
            errors.add("机器人 QQ 号和主人 QQ 号不能相同");
        }
        if (botName.isEmpty()) {
            errors.add("请填写机器人名字");
        }
        if (wsPort <= 0 || wsPort > 65535) {
            errors.add("监听端口必须在 1-65535 之间");
        }
        if (filePath.isEmpty()) {
            errors.add("请选择私聊文件目录");
        } else if (!ensureDirectory(filePath)) {
            errors.add("无法创建/访问私聊文件目录：" + filePath);
        }
        if (groupFilePath.isEmpty()) {
            errors.add("请选择群文件目录");
        } else if (!ensureDirectory(groupFilePath)) {
            errors.add("无法创建/访问群文件目录：" + groupFilePath);
        }
        if (modelsFile.isEmpty()) {
            errors.add("请填写模型表文件");
        }
        List<String> models = availableModels();
        if (models.isEmpty()) {
            errors.add("模型表里还没有任何模型，请先添加一个模型");
        } else if (defaultModelName.isEmpty()) {
            errors.add("请选择默认模型");
        } else if (!models.contains(defaultModelName)) {
            errors.add("默认模型不在模型表中：" + defaultModelName);
        }
        if (!groupModelName.isEmpty() && !models.contains(groupModelName)) {
            errors.add("群聊模型不在模型表中：" + groupModelName);
        }
        return errors;
    }

    /** 模型表里可用的模型名（第一列）。 */
    public List<String> availableModels() {
        List<String> names = new ArrayList<>();
        String file = nonBlank(modelsFile, DEFAULT_MODELS_FILE);
        File modelFile = new File(file);
        if (!modelFile.isFile()) {
            return names;
        }
        List<String> lines = readLines(modelFile);
        for (String raw : lines) {
            String lineText = raw;
            if (lineText.isEmpty()) {
                continue;
            }
            String[] fields = lineText.split(DataBridge.spilterf, -1);
            if (fields.length < 5) {
                continue;
            }
            String name = fields[0].trim();
            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    // ───────────────────────── 内部工具 ─────────────────────────

    private static String defaultDataDir() {
        return Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize().toString();
    }

    private static String readLegacyEspIp() {
        File file = new File("ESPIP.txt");
        if (!file.isFile()) {
            return "";
        }
        List<String> lines = readLines(file);
        return lines.isEmpty() ? "" : lines.get(0).trim();
    }

    private static List<String> readLines(File file) {
        return TextIO.readLines(file);
    }

    private static String line(List<String> lines, int index, String fallback) {
        return index < lines.size() ? lines.get(index).trim() : safe(fallback);
    }

    private static void writeLine(BufferedWriter writer, String value) throws IOException {
        writer.write(safe(value));
        writer.newLine();
    }

    private static int parseInt(String text, int fallback) {
        if (text == null || text.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean isDigits(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean ensureDirectory(String path) {
        File dir = new File(path);
        return dir.isDirectory() || dir.mkdirs();
    }

    private static String nonBlank(String value, String fallback) {
        String text = safe(value);
        return text.isEmpty() ? safe(fallback) : text;
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}

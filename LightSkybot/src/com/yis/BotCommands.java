package com.yis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户命令注册表。
 *
 * <p>QQ 私聊/群聊里的 {@code /命令}、GUI 命令面板、{@code /help} 帮助文本全部以这里为
 * 唯一数据源，避免命令列表在多个地方各写一份、互相不一致。</p>
 */
public final class BotCommands {

    /** 参数在 GUI 里用哪种输入控件。 */
    public enum Kind {
        TEXT, INT, LONG, BOOL, USER, GROUP, MODEL
    }

    /** 一个命令参数的元数据。 */
    public static final class Param {
        public final String name;
        public final String hint;
        public final Kind kind;
        public final String defaultValue;
        /** 该参数吞掉命令名之后的整段文本（例如 SettingSeter 的人设）。 */
        public final boolean restOfLine;
        public final boolean optional;

        Param(String name, String hint, Kind kind, String defaultValue, boolean restOfLine, boolean optional) {
            this.name = name;
            this.hint = hint;
            this.kind = kind;
            this.defaultValue = defaultValue;
            this.restOfLine = restOfLine;
            this.optional = optional;
        }
    }

    /** 一条用户命令。 */
    public static final class Command {
        public final String name;
        public final String usage;
        public final String description;
        public final int minLevel;
        public final boolean masterOnly;
        public final Param[] params;
        private final Handler handler;

        Command(String name, String usage, String description, int minLevel, boolean masterOnly,
                Param[] params, Handler handler) {
            this.name = name;
            this.usage = usage;
            this.description = description;
            this.minLevel = minLevel;
            this.masterOnly = masterOnly;
            this.params = params;
            this.handler = handler;
        }

        public boolean hasRestOfLineParam() {
            return params.length == 1 && params[0].restOfLine;
        }

        public String permissionText() {
            return masterOnly ? "仅主人" : (minLevel <= 0 ? "所有已登记用户" : "用户等级 ≥ " + minLevel);
        }

        @Override
        public String toString() {
            return usage;
        }
    }

    /** 命令执行失败时抛出，最终以一句可读中文返回给用户/GUI。 */
    public static final class CommandException extends RuntimeException {
        public CommandException(String message) {
            super(message);
        }
    }

    private interface Handler {
        String run(String source, String[] args);
    }

    private static final Map<String, Command> COMMANDS = new LinkedHashMap<>();

    private static final String HELP_HINT = "发送 /help 查看全部命令名和参数格式。";

    static {
        register("level", "level <QQ号> <等级>", "修改指定用户的等级", 5, true,
                new Param[]{
                        param("QQ号", "目标用户 QQ 号", Kind.TEXT, ""),
                        param("等级", "0-5 的整数", Kind.INT, "2")
                },
                (source, args) -> executeAction(new LevelChanger(args[0], intArg("等级", args[1])), source));

        register("SettingSeter", "SettingSeter <设置内容>", "设置自己的说话风格/人设（可含空格）", 3, false,
                new Param[]{
                        rest("设置内容", "自由文本，例如：说话简洁一点")
                },
                (source, args) -> executeAction(new SettingSeter(args[0]), source));

        register("Clear", "Clear", "清空自己的上下文、总结和印象", 2, false,
                new Param[0],
                (source, args) -> executeAction(new Clear(), source));

        register("add", "add <QQ号> <昵称> <等级>", "添加一个新用户", 5, true,
                new Param[]{
                        param("QQ号", "新用户的 QQ 号", Kind.TEXT, ""),
                        param("昵称", "新用户的昵称", Kind.TEXT, ""),
                        param("等级", "0-5 的整数", Kind.INT, "2")
                },
                (source, args) -> executeAction(
                        new Useradder(args[0], args[1], intArg("等级", args[2])), source));

        register("remove", "remove <QQ号>", "删除一个用户", 5, true,
                new Param[]{
                        param("QQ号", "要删除的用户 QQ 号", Kind.USER, "")
                },
                (source, args) -> executeAction(new Userremover(args[0]), source));

        register("MemoryClear", "MemoryClear", "清空所有全局记忆", 5, false,
                new Param[0],
                (source, args) -> executeAction(new MemoryClear(), source));

        register("getESP", "getESP", "读取 ESP32 传感器数据", 3, false,
                new Param[0],
                (source, args) -> executeAction(new EspGetter(), source));

        register("ESPIP", "ESPIP <IP地址>", "设置 ESP32 的地址并保存", 5, false,
                new Param[]{
                        param("IP地址", "例如 192.168.1.50", Kind.TEXT, "")
                },
                (source, args) -> setEspIp(source, args[0]));

        register("addmodel", "addmodel <模型名> <API地址> <实际模型名> <API Key> <最低等级> <是否支持图片>",
                "向模型表添加/覆盖一个模型", 5, false,
                new Param[]{
                        param("模型名", "本程序内使用的短名", Kind.TEXT, ""),
                        param("API地址", "例如 https://api.deepseek.com/chat/completions", Kind.TEXT, ""),
                        param("实际模型名", "请求体里的 model", Kind.TEXT, ""),
                        param("API Key", "接口密钥", Kind.TEXT, ""),
                        param("最低等级", "0-5 的整数", Kind.INT, "3"),
                        param("是否支持图片", "true / false", Kind.BOOL, "false")
                },
                (source, args) -> addModel(source, args));

        register("changemodel", "changemodel <模型名>", "切换自己的模型（需要达到模型最低等级）", 3, false,
                new Param[]{
                        param("模型名", "模型表里的模型名", Kind.MODEL, "")
                },
                (source, args) -> executeAction(new ModelChanger(args[0]), source));

        register("groupmodel", "groupmodel <模型名>", "切换群聊使用的模型", 5, true,
                new Param[]{
                        param("模型名", "模型表里的模型名", Kind.MODEL, "")
                },
                (source, args) -> executeAction(new GroupModelChanger(args[0]), source));

        register("getmodels", "getmodels", "查看模型表里的所有模型", 3, false,
                new Param[0],
                (source, args) -> executeAction(new ModelGetter(), source));

        register("removemodel", "removemodel <模型名>", "从模型表删除一个模型", 5, false,
                new Param[]{
                        param("模型名", "模型表里的模型名", Kind.MODEL, "")
                },
                (source, args) -> removeModel(source, args[0]));

        register("request", "request", "立即让 AI 处理自己的待处理消息", 2, false,
                new Param[0],
                (source, args) -> executeAction(new Requester(), source));

        register("addgroup", "addgroup <群号> <群名> <群简介> <等级>", "添加一个受管理的群", 5, true,
                new Param[]{
                        param("群号", "QQ 群号", Kind.TEXT, ""),
                        param("群名", "群名称", Kind.TEXT, ""),
                        param("群简介", "可留空", Kind.TEXT, ""),
                        param("等级", "0-5 的整数", Kind.INT, "1")
                },
                (source, args) -> executeAction(
                        new Groupadder(args[0], args[1], args[2], intArg("等级", args[3])), source));

        register("help", "help [命令名]", "把命令名和参数格式发送到你的 QQ", 0, false,
                new Param[]{
                        optional("命令名", "留空列出全部命令", Kind.TEXT, "")
                },
                (source, args) -> helpText());
    }

    private BotCommands() {
    }

    // ───────────────────────── 查询 ─────────────────────────

    public static List<Command> all() {
        return new ArrayList<>(COMMANDS.values());
    }

    public static Command find(String name) {
        if (name == null) {
            return null;
        }
        String key = name.trim();
        if (key.startsWith("/")) {
            key = key.substring(1).trim();
        }
        int space = indexOfWhitespace(key);
        if (space >= 0) {
            key = key.substring(0, space);
        }
        Command command = COMMANDS.get(key);
        if (command == null && "help".equalsIgnoreCase(key)) {
            command = COMMANDS.get("help");
        }
        return command;
    }

    public static boolean isHelp(String line) {
        if (line == null) {
            return false;
        }
        String text = line.trim();
        if (text.startsWith("/")) {
            text = text.substring(1).trim();
        }
        int space = indexOfWhitespace(text);
        String name = space < 0 ? text : text.substring(0, space);
        return "help".equalsIgnoreCase(name);
    }

    public static String helpText() {
        StringBuilder sb = new StringBuilder();
        sb.append("NapcatBot 用户命令帮助\n");
        sb.append("在私聊或群聊发送，命令以 / 开头。命令名和参数格式如下：\n\n");
        for (Command command : COMMANDS.values()) {
            sb.append("/").append(command.usage);
            if (!command.description.isEmpty()) {
                sb.append("  —— ").append(command.description);
            }
            sb.append('\n');
        }
        sb.append("\n发送 /help 命令名 查看单条命令的参数说明。");
        return sb.toString();
    }

    public static String detail(String name) {
        Command command = find(name);
        if (command == null) {
            return "未知命令：" + name + "\n" + HELP_HINT;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("/").append(command.usage).append('\n');
        sb.append(command.description).append('\n');
        sb.append("权限：").append(command.permissionText()).append('\n');
        if (command.params.length == 0) {
            sb.append("参数：无");
        } else {
            sb.append("参数：\n");
            for (int i = 0; i < command.params.length; i++) {
                Param param = command.params[i];
                sb.append("  ").append(i + 1).append(". ").append(param.name);
                if (param.hint != null && !param.hint.isEmpty()) {
                    sb.append(" —— ").append(param.hint);
                }
                if (param.optional) {
                    sb.append("（可选）");
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    // ───────────────────────── 执行 ─────────────────────────

    /** 解析整行命令并执行。 */
    public static String execute(String source, String line) {
        if (line == null) {
            return "";
        }
        String text = line.trim();
        if (text.startsWith("/")) {
            text = text.substring(1).trim();
        }
        if (text.isEmpty()) {
            return HELP_HINT;
        }
        int space = indexOfWhitespace(text);
        String name = space < 0 ? text : text.substring(0, space);
        String rest = space < 0 ? "" : text.substring(space).trim();
        Command command = find(name);
        if (command == null) {
            return "未知命令：" + name + "\n" + HELP_HINT;
        }
        String[] args;
        if (command.hasRestOfLineParam()) {
            args = new String[]{rest};
        } else if (rest.isEmpty()) {
            args = new String[0];
        } else {
            args = rest.split("\\s+");
        }
        return executeArgs(source, command.name, args);
    }

    /** 直接使用参数数组执行（GUI 命令面板走这条路径，参数里可以带空格）。 */
    public static String executeArgs(String source, String name, String[] rawArgs) {
        Command command = find(name);
        if (command == null) {
            return "未知命令：" + name + "\n" + HELP_HINT;
        }
        String[] args = new String[rawArgs == null ? 0 : rawArgs.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = rawArgs[i] == null ? "" : rawArgs[i].trim();
        }

        if ("help".equals(command.name)) {
            if (args.length > 1) {
                return "/" + command.usage + "\n" + command.description;
            }
            if (args.length == 1 && !args[0].isEmpty()) {
                return detail(args[0]);
            }
            return helpText();
        }

        if (command.hasRestOfLineParam()) {
            String joined = join(args);
            if (joined.isEmpty() && !command.params[0].optional) {
                return "参数不完整。用法：/" + command.usage;
            }
            args = new String[]{joined};
        } else if (args.length != command.params.length) {
            return "参数不完整。用法：/" + command.usage;
        }

        for (int i = 0; i < args.length; i++) {
            if (args[i].isEmpty() && !command.params[i].optional) {
                return "参数 " + command.params[i].name + " 不能为空。用法：/" + command.usage;
            }
        }

        if (source == null || source.trim().isEmpty()) {
            return "无法确定命令发起人";
        }

        try {
            String result = command.handler.run(source, args);
            return result == null ? "" : result;
        } catch (CommandException e) {
            return e.getMessage();
        } catch (Action.IllegalActionException e) {
            return "命令不合法：" + e.getMessage();
        } catch (Exception e) {
            Logger.log("执行命令 " + command.name + " 失败：" + e);
            return "命令执行失败：" + e;
        }
    }

    // ───────────────────────── 各命令实现 ─────────────────────────

    private static String executeAction(Action action, String source) {
        action.sourceid = source;
        return action.run();
    }

    private static String setEspIp(String source, String ip) {
        String result = executeAction(new ESPIPSetter(ip), source);
        if ("Succeed".equals(result)) {
            DataBridge.espIP = ip.trim();
            EspGetter.setIp(ip);
            DataBridge.Saveini();
            State.startESPGetter();
            return "Succeed：ESP32 IP 已设置为 " + ip.trim();
        }
        return result;
    }

    private static String addModel(String source, String[] args) {
        int level = intArg("最低等级", args[4]);
        boolean imageable = boolArg("是否支持图片", args[5]);
        ModelAdder adder = new ModelAdder(args[0], args[1], args[2], args[3], level, imageable);
        String result = executeAction(adder, source);
        if ("Succeed".equals(result)) {
            if (DataBridge.defaultmodel == null && DataBridge.modelManager != null) {
                DataBridge.defaultmodel = DataBridge.modelManager.getModel(args[0]);
                DataBridge.defaultmodelname = args[0];
            }
            BotAdmin.reloadModels();
            DataBridge.Saveini();
        }
        return result;
    }

    private static String removeModel(String source, String name) {
        String result = executeAction(new ModelRemover(name), source);
        if (!"Succeed".equals(result)) {
            return result;
        }
        BotAdmin.reloadModels();
        if (name.equals(DataBridge.groupmodelname) && DataBridge.modelManager != null) {
            String firstName = DataBridge.modelManager.firstModelName();
            DataBridge.groupmodelname = firstName == null ? "" : firstName;
            DataBridge.groupmodel = firstName == null ? null : DataBridge.modelManager.getModel(firstName);
        }
        BotAdmin.reloadModels();
        DataBridge.Saveini();
        return result;
    }

    // ───────────────────────── 参数工具 ─────────────────────────

    private static Param param(String name, String hint, Kind kind, String defaultValue) {
        return new Param(name, hint, kind, defaultValue, false, false);
    }

    private static Param optional(String name, String hint, Kind kind, String defaultValue) {
        return new Param(name, hint, kind, defaultValue, false, true);
    }

    private static Param rest(String name, String hint) {
        return new Param(name, hint, Kind.TEXT, "", true, false);
    }

    private static void register(String name, String usage, String description, int minLevel,
            boolean masterOnly, Param[] params, Handler handler) {
        Command command = new Command(name, usage, description, minLevel, masterOnly, params, handler);
        COMMANDS.put(name, command);
    }

    private static int intArg(String label, String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            throw new CommandException(label + " 必须是整数：" + value);
        }
    }

    private static boolean boolArg(String label, String value) {
        String text = value == null ? "" : value.trim();
        if ("true".equalsIgnoreCase(text) || "1".equals(text) || "是".equals(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text) || "0".equals(text) || "否".equals(text)) {
            return false;
        }
        throw new CommandException(label + " 必须填 true 或 false：" + value);
    }

    private static String join(String[] args) {
        StringBuilder sb = new StringBuilder();
        for (String arg : args) {
            if (arg == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(arg);
        }
        return sb.toString().trim();
    }

    private static int indexOfWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}

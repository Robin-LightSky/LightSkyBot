package com.yis;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * GUI 与核心逻辑之间的唯一桥：GUI（com.yis.PC）只通过这里读写用户、群、模型和配置，
 * 避免把内部字段暴露得到处都是。
 */
public final class BotAdmin {
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private BotAdmin() {
    }

    // ───────────────────────── 配置 ─────────────────────────

    /** 当前运行期配置快照。 */
    public static BotConfig config() {
        return BotConfig.fromDataBridge();
    }

    /**
     * 应用 GUI 设置页的修改：更新运行期字段、重载模型表，必要时重启 OneBot 服务。
     *
     * @param config  已校验并保存的配置
     * @param oldPort 修改前的端口，用于判断是否需要重启
     */
    public static synchronized void applyConfig(BotConfig config, int oldPort) {
        if (config == null) {
            return;
        }
        config.applyToDataBridge();
        DataBridge.modelManager = new ModelManager(DataBridge.modelsfile);
        DataBridge.defaultmodel = DataBridge.modelManager.getModel(DataBridge.defaultmodelname);
        if (DataBridge.defaultmodel == null) {
            String firstName = DataBridge.modelManager.firstModelName();
            DataBridge.defaultmodelname = firstName == null ? "" : firstName;
            DataBridge.defaultmodel = firstName == null ? null : DataBridge.modelManager.getModel(firstName);
        }
        DataBridge.groupmodel = DataBridge.modelManager.getModel(DataBridge.groupmodelname);
        if (DataBridge.groupmodel == null) {
            DataBridge.groupmodel = DataBridge.defaultmodel;
            if (DataBridge.defaultmodelname != null && !DataBridge.defaultmodelname.isEmpty()) {
                DataBridge.groupmodelname = DataBridge.defaultmodelname;
            }
        }
        DataBridge.Saveini();
        ensureMasterUser();
        refreshUserModels();
        if (Main.server == null || oldPort != DataBridge.wsPort) {
            Main.restartServer(DataBridge.wsPort);
        }
        State.startESPGetter();
        notifyChanged();
    }

    public static void addChangeListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    private static void ensureMasterUser() {
        String master = DataBridge.masterQQid;
        if (master == null || master.trim().isEmpty() || DataBridge.userList.containsKey(master)) {
            return;
        }
        new QQUser(master, "主人", 5, DataBridge.defaultmodelname, 0);
    }

    /** 模型表重载后，让已有用户重新指向新的模型对象（API Key/地址修改后才能立即生效）。 */
    private static void refreshUserModels() {
        if (DataBridge.modelManager == null) {
            return;
        }
        boolean changed = false;
        for (QQUser user : DataBridge.userList.values()) {
            ModelManager.Model model = DataBridge.modelManager.getModel(user.modelname);
            if (model == null) {
                model = DataBridge.defaultmodel;
                String oldName = user.modelname;
                user.modelname = DataBridge.defaultmodelname;
                changed = changed || !java.util.Objects.equals(oldName, user.modelname);
            }
            user.model = model;
        }
        if (changed) {
            QQUser.saveUsers();
        }
    }

    private static void notifyChanged() {
        for (Runnable listener : LISTENERS) {
            try {
                listener.run();
            } catch (Exception e) {
                Logger.log("GUI 刷新监听器出错" + e);
            }
        }
    }

    // ───────────────────────── 命令 ─────────────────────────

    /** 执行一条用户命令（带不带前导 / 都可以），返回给用户/GUI 的文本。 */
    public static String executeCommand(String source, String line) {
        return BotCommands.execute(source, line);
    }

    /** 用参数数组执行命令，GUI 命令面板使用（参数里可以带空格）。 */
    public static String executeCommandArgs(String source, String name, String[] args) {
        return BotCommands.executeArgs(source, name, args);
    }

    public static String helpText() {
        return BotCommands.helpText();
    }

    /** 直接向指定 QQ 发一条消息（GUI 帮助/通知用）。 */
    public static void sendTextToUser(String id, String text) {
        if (id == null || id.trim().isEmpty() || text == null || text.isEmpty()) {
            return;
        }
        if (Main.server != null) {
            Main.server.sendQQMessage(text, id);
        }
    }

    // ───────────────────────── 只读信息 ─────────────────────────

    public static String masterId() {
        return DataBridge.masterQQid;
    }

    public static String botId() {
        return DataBridge.botQQid;
    }

    public static String botName() {
        return DataBridge.botname;
    }

    public static String defaultModelName() {
        return DataBridge.defaultmodelname;
    }

    public static String groupModelName() {
        return DataBridge.groupmodelname;
    }

    public static String modelsFile() {
        return DataBridge.modelsfile;
    }

    public static boolean connected() {
        return BotServer.connection != null && BotServer.connection.isOpen();
    }

    public static final class UserRow {
        public final String id;
        public final String nickname;
        public final String model;
        public final int level;
        public final int contextSize;

        UserRow(String id, String nickname, String model, int level, int contextSize) {
            this.id = id;
            this.nickname = nickname;
            this.model = model;
            this.level = level;
            this.contextSize = contextSize;
        }
    }

    public static final class GroupRow {
        public final String id;
        public final String name;
        public final int level;
        public final int contextSize;

        GroupRow(String id, String name, int level, int contextSize) {
            this.id = id;
            this.name = name;
            this.level = level;
            this.contextSize = contextSize;
        }
    }

    public static final class ModelRow {
        public final String name;
        public final int minLevel;
        public final boolean imageable;

        ModelRow(String name, int minLevel, boolean imageable) {
            this.name = name;
            this.minLevel = minLevel;
            this.imageable = imageable;
        }
    }

    public static final class ModelDetail {
        public final String name;
        public final String modelName;
        public final int minLevel;
        public final boolean imageable;

        ModelDetail(String name, String modelName, int minLevel, boolean imageable) {
            this.name = name;
            this.modelName = modelName;
            this.minLevel = minLevel;
            this.imageable = imageable;
        }

        public String display() {
            return name + " (" + modelName + ", Lv" + minLevel + (imageable ? ", 图片" : "") + ")";
        }
    }

    public static List<ModelRow> models() {
        List<ModelRow> rows = new ArrayList<>();
        if (DataBridge.modelManager == null) {
            return rows;
        }
        for (String name : DataBridge.modelManager.modelNames()) {
            ModelManager.Model model = DataBridge.modelManager.getModel(name);
            if (model != null) {
                rows.add(new ModelRow(name, model.minlevel, model.imageable));
            }
        }
        return rows;
    }

    public static List<ModelDetail> modelDetails() {
        List<ModelDetail> rows = new ArrayList<>();
        if (DataBridge.modelManager == null) {
            return rows;
        }
        for (String name : DataBridge.modelManager.modelNames()) {
            ModelManager.Model model = DataBridge.modelManager.getModel(name);
            if (model != null) {
                rows.add(new ModelDetail(name, model.name, model.minlevel, model.imageable));
            }
        }
        return rows;
    }

    public static String removeModel(String name) {
        if (DataBridge.modelManager == null) {
            return "模型管理器未初始化";
        }
        if (DataBridge.modelManager.getModel(name) == null) {
            return "模型不存在：" + name;
        }
        DataBridge.modelManager.removeModel(name);
        DataBridge.modelManager.SaveModels();
        if (name.equals(DataBridge.defaultmodelname)) {
            String firstName = DataBridge.modelManager.firstModelName();
            DataBridge.defaultmodelname = firstName == null ? "" : firstName;
            DataBridge.defaultmodel = firstName == null ? null : DataBridge.modelManager.getModel(firstName);
        }
        if (name.equals(DataBridge.groupmodelname)) {
            String firstName = DataBridge.modelManager.firstModelName();
            DataBridge.groupmodelname = firstName == null ? "" : firstName;
            DataBridge.groupmodel = firstName == null ? null : DataBridge.modelManager.getModel(firstName);
        }
        DataBridge.Saveini();
        refreshUserModels();
        notifyChanged();
        return "Succeed";
    }

    public static List<UserRow> users() {
        List<UserRow> rows = new ArrayList<>();
        for (QQUser user : new ArrayList<>(DataBridge.userList.values())) {
            rows.add(new UserRow(user.userId, user.nickname, user.modelname, user.level,
                    sizeOf(user.context)));
        }
        rows.sort((a, b) -> a.id.compareTo(b.id));
        return rows;
    }

    public static List<GroupRow> groups() {
        List<GroupRow> rows = new ArrayList<>();
        for (GroupContext gc : new ArrayList<>(DataBridge.groupContextMap.values())) {
            rows.add(new GroupRow(gc.groupid, gc.name, gc.level, sizeOf(gc.context)));
        }
        rows.sort((a, b) -> a.id.compareTo(b.id));
        return rows;
    }

    private static int sizeOf(List<?> list) {
        try {
            return list.size();
        } catch (Exception e) {
            return 0;
        }
    }

    // ───────────────────────── 模型设置 ─────────────────────────

    public static void setDefaultModel(String name) {
        ModelManager.Model model = model(name);
        if (model == null) {
            return;
        }
        DataBridge.defaultmodelname = name;
        DataBridge.defaultmodel = model;
        DataBridge.Saveini();
    }

    public static void setGroupModel(String name) {
        ModelManager.Model model = model(name);
        if (model == null) {
            return;
        }
        DataBridge.groupmodelname = name;
        DataBridge.groupmodel = model;
        DataBridge.Saveini();
    }

    private static ModelManager.Model model(String name) {
        return DataBridge.modelManager == null ? null : DataBridge.modelManager.getModel(name);
    }

    /** 供 GUI 的模型编辑窗口使用。 */
    public static ModelManager modelManager() {
        return DataBridge.modelManager;
    }

    /** 重新读取 Models.ini。 */
    public static void reloadModels() {
        if (DataBridge.modelManager == null) {
            return;
        }
        DataBridge.modelManager.modelMap.clear();
        DataBridge.modelManager.LoadModelsfromFile();
        DataBridge.defaultmodel = DataBridge.modelManager.getModel(DataBridge.defaultmodelname);
        if (DataBridge.defaultmodel == null) {
            String firstName = DataBridge.modelManager.firstModelName();
            DataBridge.defaultmodelname = firstName == null ? "" : firstName;
            DataBridge.defaultmodel = firstName == null ? null : DataBridge.modelManager.getModel(firstName);
        }
        DataBridge.groupmodel = DataBridge.modelManager.getModel(DataBridge.groupmodelname);
        if (DataBridge.groupmodel == null) {
            DataBridge.groupmodel = DataBridge.defaultmodel;
            if (DataBridge.defaultmodelname != null && !DataBridge.defaultmodelname.isEmpty()) {
                DataBridge.groupmodelname = DataBridge.defaultmodelname;
            }
        }
        refreshUserModels();
        DataBridge.Saveini();
        notifyChanged();
    }

    // ───────────────────────── 用户管理 ─────────────────────────

    public static QQUser user(String id) {
        return DataBridge.userList.get(id);
    }

    public static void addUser(String id, String nickname, int level, String model) {
        if (id == null || id.trim().isEmpty() || DataBridge.userList.containsKey(id)) {
            return;
        }
        new QQUser(id.trim(), nickname, level, model, 0);
    }

    public static void removeUser(String id) {
        DataBridge.userList.remove(id);
        QQUser.saveUsers();
    }

    public static void setUserLevel(String id, int level) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null) {
            user.level = level;
            QQUser.saveUsers();
        }
    }

    public static void setUserModel(String id, String modelName) {
        QQUser user = DataBridge.userList.get(id);
        ModelManager.Model model = model(modelName);
        if (user != null && model != null) {
            user.model = model;
            user.modelname = modelName;
            QQUser.saveUsers();
        }
    }

    public static void renameUser(String id, String nickname) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null) {
            user.nickname = nickname;
            QQUser.saveUsers();
        }
    }

    public static void clearUserContext(String id) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null) {
            user.clearcontext();
        }
    }

    public static String userSetting(String id) {
        QQUser user = DataBridge.userList.get(id);
        return user == null || user.Setting == null ? "" : user.Setting;
    }

    public static void setUserSetting(String id, String setting) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null) {
            user.Setting = setting == null ? " " : setting;
            QQUser.saveUsers();
        }
    }

    /** 等价于用户命令 Clear：清空上下文、总结、印象。 */
    public static void clearUserAll(String id) {
        QQUser user = DataBridge.userList.get(id);
        if (user == null) {
            return;
        }
        user.clearcontext();
        user.clearsummary();
        user.clearimpression();
    }

    public static String userInfo(String id) {
        QQUser user = DataBridge.userList.get(id);
        return user == null ? "用户不存在：" + id : user.getAll();
    }

    public static List<String> aliases(String id) {
        List<String> out = new ArrayList<>();
        QQUser user = DataBridge.userList.get(id);
        if (user != null && user.alias != null) {
            out.addAll(user.alias);
            out.sort(String.CASE_INSENSITIVE_ORDER);
        }
        return out;
    }

    public static void addAlias(String id, String alias) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null && alias != null && !alias.trim().isEmpty()) {
            user.addalias(alias.trim());
        }
    }

    public static void removeAlias(String id, String alias) {
        QQUser user = DataBridge.userList.get(id);
        if (user != null && alias != null) {
            user.removealias(alias);
        }
    }

    // ───────────────────────── 全局记忆 / 传感器 ─────────────────────────

    public static List<String> memories() {
        List<String> out = new ArrayList<>();
        if (Memory.memories == null) {
            return out;
        }
        for (Memory memory : Memory.memories) {
            out.add(memory.toString());
        }
        return out;
    }

    public static void clearMemories() {
        Memory.memories.clear();
        Memory.saveMemory();
    }

    public static void removeMemory(int index) {
        if (Memory.memories != null && index >= 0 && index < Memory.memories.size()) {
            Memory.memories.remove(index);
            Memory.saveMemory();
        }
    }

    public static String espIp() {
        return EspGetter.getIp();
    }

    public static String readEsp() {
        if (EspGetter.getIp().isEmpty()) {
            return "尚未配置 ESP32 IP，请在“设置”里填写。";
        }
        return new EspGetter().getSensorData(EspGetter.getIp());
    }

    // ───────────────────────── 群管理 ─────────────────────────

    public static GroupContext group(String id) {
        return DataBridge.groupContextMap.get(id);
    }

    public static void addGroup(String id, String name, int level, String intro) {
        if (id == null || id.trim().isEmpty() || DataBridge.groupContextMap.containsKey(id)) {
            return;
        }
        new GroupContext(id.trim(), name, level, intro == null ? "" : intro);
    }

    public static void removeGroup(String id) {
        DataBridge.groupContextMap.remove(id);
        GroupContext.SaveGroupMaptoFile();
    }

    public static void setGroupLevel(String id, int level) {
        GroupContext gc = DataBridge.groupContextMap.get(id);
        if (gc != null) {
            gc.level = level;
            GroupContext.SaveGroupMaptoFile();
        }
    }

    public static void clearGroupContext(String id) {
        GroupContext gc = DataBridge.groupContextMap.get(id);
        if (gc != null) {
            gc.clearContext();
        }
    }

    // ───────────────────────── 电脑会话 ─────────────────────────

    /** 电脑本地会话的 QQ 号是 1：和一个普通用户一样建库、落盘、可管理。 */
    public static QQUser ensurePcUser(String id, String name) {
        QQUser existing = DataBridge.userList.get(id);
        if (existing != null) {
            return existing;
        }
        QQUser master = DataBridge.userList.get(DataBridge.masterQQid);
        int level = master == null ? 3 : master.level;
        QQUser user = new QQUser(id, name, level, DataBridge.defaultmodelname, 0);
        if (master != null) {
            user.Setting = master.Setting;
        }
        if (user.model == null) {
            user.model = DataBridge.defaultmodel;
            user.modelname = DataBridge.defaultmodelname;
        }
        return user;
    }
}

# LightSkyBot

**用纯 Java 开发的 QQ 机器人，适配 SnowLuma。**

仓库地址：<https://github.com/Robin-LightSky/LightSkyBot>

发行包下载：<https://github.com/Robin-LightSky/LightSkyBot/releases/tag/v0.1-beta>

> [!WARNING]
> **这是一个个人实验项目，请务必谨慎使用。**
>
> - 这是一个**个人项目**，很多想法还**不成熟**，更接近边做边试、想到哪写到哪的玩具，而不是经过设计、测试和长期维护的软件。
> - 作者**没有工程经验**，代码风格**差、不规范**，命名、分层、异常处理、线程模型、文件格式和 Swing 界面都带有明显的随手编写痕迹。
> - 项目里**bug 很多**，而且很可能还有不少尚未发现的问题。它可能崩溃、卡死、丢上下文、写坏数据、重复发消息、发错消息，甚至泄露配置和聊天记录。
> - **不要直接用于生产环境、公开服务或重要账号。** 使用前请自行审计代码、备份数据、限制网络访问，并接受“随时可能出问题”的现状。
> - 作者没有提供稳定性、安全性或适用性保证。继续使用即表示你理解并自行承担风险。

本文档依据 GitHub 仓库 `main` 分支的源码，以及 Releases 中 `v0.1-beta` 预发行包的实际内容整理。由于项目本身不成熟，文档也可能与后续代码不一致；有疑问时请以源码和发行包为准，并先备份数据。

## 0. 一句话概括

LightSkyBot 是一个 **Java 17/21 + Swing** 桌面程序：它作为 **OneBot v11 反向 WebSocket 服务端**接收 SnowLuma 上报的 QQ 消息，把聊天记录整理后发给 **OpenAI 兼容的 Chat Completions 接口**，要求模型输出自定义的“动作指令”，再由 Java 代码解析并执行发消息、写总结、记记忆、读文件、查传感器等操作。

它的核心思路不是“调用聊天 API 后显示文字”，而是让模型生成类似下面的指令串：

```text
MsgSender#####spilt2#####123456789#####spilt2#####你好#####spilt2#####回复私聊#####spilt#####Ender
```

程序解析这些指令后执行动作，再把执行结果反馈给模型。**这既有可玩性，也意味着很高的提示词注入、误操作和越权风险。**

## 1. 功能一览

- **QQ 私聊和群聊**：内置 OneBot v11 反向 WebSocket 服务，SnowLuma 作为 WS 客户端连接进来。
- **AI 行动代理**：模型输出结构化动作而不是普通文本；动作结果会反馈给模型，最多循环 20 轮。
- **用户和群白名单**：只有已登记用户能私聊机器人，只有已登记群会被处理；用户和群有 0–5 级等级。
- **多个模型**：模型表支持配置多个 OpenAI 兼容接口，包含 API 地址、实际模型名、API Key、最低等级和是否支持图片。
- **用户/群模型选择**：有默认模型、群聊模型和每个用户自己的模型；用户可通过命令切换模型。
- **上下文与记忆**：保存逐条聊天上下文、用户总结、用户印象、群总结和全局记忆；支持为登记用户维护别名。
- **图片和文件**：把 QQ 图片/文件下载到本地；支持模型识图，也支持让模型读取文本文件。
- **离线历史同步**：连接后调用历史消息接口翻页补消息，并尝试触发 AI 处理。
- **ESP32 传感器**：定期请求 `http://<IP>/api/sensors`，读取光照、温度和湿度；仓库提供配套 Arduino 示例。
- **本地桌面控制台**：Swing GUI 提供本地聊天、用户/群/模型管理、命令面板、日志面板和设置窗口。
- **“电脑”本地会话**：本地窗口使用 QQ 号 `1`、昵称“电脑”，对 bot 来说是一个普通用户；发给 `1` 的消息只显示在窗口里，不走 QQ。
- **纯文本落盘**：数据保存成可读的文本文件，日志写入 `log.txt`，读取时对 UTF-8 和 GB18030 做了简单兼容。

## 2. 可运行版本与源码仓库（很重要）

GitHub 上的**源码仓库**和**可直接运行的发行包**是两部分：

- `main` 分支主要用来展示 Java 源码、许可证和 ESP32 示例，**仓库树里没有构建脚本、依赖 jar、运行脚本或预编译产物**。
- 实际可运行的项目放在 **Releases** 中。目前有一个预发行版本 `v0.1-beta`，附带两个压缩包：JDK 17 版和 JDK 21 版。

### 2.1 预发行包

| 发行文件 | 适用 JDK | 解压后的目录 | `run.bat` 使用的 jar |
| --- | --- | --- | --- |
| [lightskybot-jdk21.zip](https://github.com/Robin-LightSky/LightSkyBot/releases/download/v0.1-beta/lightskybot-jdk21.zip) | JDK 21+ | `lightskybot/` | `target\LightSkyBot-standalone.jar` |
| [lightskybot-jdk17.zip](https://github.com/Robin-LightSky/LightSkyBot/releases/download/v0.1-beta/lightskybot-jdk17.zip) | JDK 17+ | `lightskybot-jdk17/` | `target\LightSkyBot-standalone-jdk17.jar` |

下载页：<https://github.com/Robin-LightSky/LightSkyBot/releases/tag/v0.1-beta>

发行说明原文是：

> 要求JDK21+/17+可能有许多bug，建议每次运行前备份数据。

这两个压缩包不是“点开就结束”的单文件程序，而是**完整项目包**，包含：

- 源码（`src/main/java`）；
- Maven 构建配置（`pom.xml`、`settings.xml`）；
- 依赖 jar（`target/lib`）；
- 预编译 jar（`target/LightSkyBot-standalone*.jar`）；
- Windows 启动脚本 `run.bat`；
- 空的 `Models.ini`；JDK 17 包还附带 `Models.ini.example`；
- `log.txt` 等运行痕迹。

源码和发行包的关系：

- JDK 21 包的 Java 源码与 GitHub `main` 分支一致；
- JDK 17 包把 `Action.java`、`QuestionContext.java` 中的 `getLast()` 改成了等价的索引访问，以兼容 Java 17；功能行为基本相同；
- 两个包都**没有预填** `DataBridgeinit.ini`，`Models.ini` 也是空的，所以仍然需要完成首次配置；
- JDK 21 包没有附带 `Models.ini.example`，需要自己在 GUI 中添加模型，或按本文格式手动创建模型表。

### 2.2 GitHub 源码树

当前 `main` 分支只包含：

```text
.
├─ LICENSE                 Apache License 2.0
├─ esp32demo1.ino          ESP32 传感器示例（Arduino sketch）
└─ LightSkybot/
   └─ src/
      └─ com/yis/          Java 源码
         └─ PC/            Swing GUI 源码
```

仓库树中**没有**：

- `pom.xml`、`settings.xml` 等构建配置；
- `run.bat` 等启动脚本；
- 依赖库 jar；
- `Models.ini`、`DataBridgeinit.ini` 等配置示例；
- 预编译 jar；
- 单元测试、集成测试、CI 配置；
- `.gitignore` 等开发辅助文件。

所以：

- **想直接运行：下载上面的 JDK 17 或 JDK 21 发行包。**
- **想阅读代码：浏览 `LightSkybot/src/com/yis/`。**
- **想从源码重建：建议下载发行包，因为它带了 `pom.xml`、`settings.xml` 和依赖；单纯 `git clone` 不能直接 Maven 构建。**

> 发行包中的 `log.txt` 可能保留了作者打包时的运行日志。运行时会在工作目录生成 API Key、聊天记录和用户数据。建议自行添加 `.gitignore`，不要把这些文件提交到公开仓库。

## 3. 技术栈、依赖与运行要求

| 项目 | 说明 |
| --- | --- |
| 语言 | 提供 JDK 17 和 JDK 21 两个构建版本；GitHub `main` 源码使用 `List.getLast()`，直接编译源码需要 JDK 21 |
| GUI | JDK 自带的 Swing，没有额外 UI 库 |
| JSON | Gson 2.11.0 |
| WebSocket | Java-WebSocket 1.5.7 |
| 日志 | 项目自己的 `Logger` 写 `log.txt`；WebSocket 使用 SLF4J 2.0.6（发行包中包含 `slf4j-api`、`slf4j-simple`） |
| QQ 侧 | SnowLuma / OneBot v11 反向 WebSocket |
| AI 侧 | 兼容 OpenAI Chat Completions、支持 SSE 流式输出的接口 |
| 操作系统 | 明显偏 Windows：提供 `run.bat`，多处路径直接拼接反斜杠 |
| 构建/测试 | 发行包包含 Maven 工程和预编译 jar；GitHub 源码树不包含构建文件；没有测试 |

发行包的 `pom.xml` 固定了主要依赖版本：Gson 2.11.0、Java-WebSocket 1.5.7、SLF4J simple 2.0.6（Java-WebSocket 会带入 SLF4J API 等依赖）。发行包的 `target/lib/` 也已经包含运行所需 jar。GitHub 源码树本身没有声明依赖版本；如果只拿到源码，需要自行准备这些库。

不要把“能启动”或“能编译”理解为运行正确：项目没有测试保护。

## 4. 快速开始（推荐使用发行包）

### 4.1 下载并解压

根据本机 JDK 选择发行包：

- JDK 21 及以上：下载 `lightskybot-jdk21.zip`，解压后进入 `lightskybot/`；
- JDK 17：下载 `lightskybot-jdk17.zip`，解压后进入 `lightskybot-jdk17/`。

下载地址见第 2 节或 Release 页面：

<https://github.com/Robin-LightSky/LightSkyBot/releases/tag/v0.1-beta>

两个包都自带预编译 jar，正常情况下不需要先安装 Maven 或重新编译。不要从源码树里找一个“绿色版 exe”，项目没有这种东西；入口就是包内的 `run.bat`（Windows）或直接用 `java` 运行 jar。

### 4.2 启动

确保已经安装对应的 JDK，并且 `java` 命令在命令行 PATH 中可用。Windows 下可以直接双击包目录里的 `run.bat`，或在 PowerShell 中：

```powershell
cd lightskybot
.\run.bat
```

JDK 17 包：

```powershell
cd lightskybot-jdk17
.\run.bat
```

`run.bat` 会先把自己所在目录设为工作目录，然后执行：

```bat
java -Dfile.encoding=UTF-8 -jar target\LightSkyBot-standalone.jar
```

JDK 17 包对应的 jar 是 `target\LightSkyBot-standalone-jdk17.jar`。

注意：

- `run.bat` 调用的是 PATH 中的 `java`，如果提示找不到 `java`，先配置好 JDK。
- 不要删除 `target/` 下的预编译 jar，否则启动脚本会报“找不到 jar”。
- 运行时数据文件默认写在当前工作目录。`run.bat` 会切换到包所在目录，因此配置、日志和数据会落在解压目录中；不要把它随便放到受保护目录。
- 项目有 Windows 路径硬编码，Linux/macOS 下不保证文件相关功能正常。Linux/macOS 可以尝试直接在包目录执行：
  ```bash
  java -Dfile.encoding=UTF-8 -jar target/LightSkyBot-standalone.jar
  ```
  JDK 17 包替换为 `LightSkyBot-standalone-jdk17.jar`。
- `run.bat` 只负责启动，没有安装程序、系统服务或自动更新功能。

### 4.3 首次配置

发行包里没有预填的 `DataBridgeinit.ini`，`Models.ini` 也是空的。首次运行时：

- 如果当前环境有图形界面，程序会弹出模态的首次运行设置窗口；
- 如果没有图形界面，程序会记录日志并退出，不会带着空配置继续运行。

首次配置窗口至少需要填写：

- 机器人 QQ 号；
- 主人 QQ 号；
- 机器人名字；
- 反向 WebSocket 监听端口（默认示例为 `57458`）；
- 私聊文件保存目录；
- 群文件保存目录；
- 至少一个模型，并选择默认模型。

设置窗口有两个页签：

- “基本”：机器人 QQ、主人 QQ、机器人名字、端口、文件目录、ESP32 IP；
- “模型”：模型表文件路径、模型列表、添加/删除模型、默认模型和群聊模型。

JDK 17 包附带 `Models.ini.example` 模板；JDK 21 包没有这个模板。两个包都可以在设置窗口的“添加模型”中创建模型，也可以直接根据第 7 节的格式编辑 `Models.ini`。群聊模型可以不指定；不指定或无效时会回退到默认模型。保存端口变更后，运行中的配置会尝试重启 OneBot 服务。

### 4.4 让 SnowLuma 反向连接

本程序是**反向 WebSocket 服务端**。在 SnowLuma 中配置 WS 客户端（Universal/通用角色）连接到：

```text
ws://127.0.0.1:<本程序配置的端口>
```

本项目假设对端能处理这些 OneBot 动作：

- `send_private_msg`
- `send_group_msg`
- `get_friend_msg_history`
- `get_group_msg_history`
- `get_file`

如果 SnowLuma 支持“上报自身消息（reportSelfMessage）”，建议开启。`message_sent` 事件会用于推进历史锚点。

**连接本身没有任何鉴权。** 服务端构造 `InetSocketAddress(port)` 会监听所有网络接口，没有 token、TLS、来源 IP 白名单或角色校验。不要把这个端口暴露到公网或不信任的网络；建议只在本机/受信内网使用并用防火墙限制来源。

### 4.5 添加用户和群

初始只有主人会被自动创建为等级 5 的“主人”用户。普通 QQ 用户必须登记，否则私聊会被直接拒绝并回复“你无权”。只有登记过的群才会进入群处理流程。

可以通过 GUI 的“管理”页添加用户和群，也可以由主人通过 QQ 命令 `/add`、`/addgroup` 添加。命令见下一节。

### 4.6 可选：重新构建

发行包内已经带有 `pom.xml`、`settings.xml`、源码和预编译 jar。需要自己构建时，可以在解压后的项目根目录执行（JDK 21 包示例）：

```powershell
cd lightskybot
mvn -s settings.xml package
```

JDK 17 包在 `lightskybot-jdk17/` 中执行同样的命令。构建输出名：

| 包 | 普通 jar | 包含依赖的可执行 jar |
| --- | --- | --- |
| JDK 21 | `target/LightSkyBot.jar` | `target/LightSkyBot-standalone.jar` |
| JDK 17 | `target/LightSkyBot-jdk17.jar` | `target/LightSkyBot-standalone-jdk17.jar` |

`settings.xml` 只是把 Maven central 指向阿里云镜像；如果网络无法访问，需要自行调整。**单纯 `git clone` 的 GitHub 源码树没有这些构建文件**，不能直接执行 `mvn package`。如果坚持直接编译源码，必须自己准备 Gson、Java-WebSocket、SLF4J 依赖并使用 UTF-8 编码；`main` 分支使用了 Java 21 的 `List.getLast()`，直接编译需要 JDK 21（JDK 17 发行包已经做了 Java 17 语法兼容替换）。这不是推荐路径。

## 5. 用户命令

用户在私聊或群聊里发送以 `/` 开头的命令。命令名区分大小写（`help` 查找做了大小写兼容）；除 `SettingSeter` 外，参数按空白切分，不能随意带空格。`/SettingSeter` 会把命令名之后的整行作为设置内容。

命令的唯一注册表是 `BotCommands.java`。QQ 命令、GUI 命令面板和 `/help` 文本都来自它。

| 命令 | 参数 | 设计权限 | 实际行为/备注 |
| --- | --- | --- | --- |
| `/level` | `<QQ号> <等级>` | 仅主人 | 修改已存在用户的等级；不检查 0–5 范围 |
| `/SettingSeter` | `<设置内容>` | 等级 ≥ 3 | 设置当前用户自己的说话风格/人设，内容可含空格 |
| `/Clear` | 无 | 等级 ≥ 2 | 清空自己的上下文、总结和印象 |
| `/add` | `<QQ号> <昵称> <等级>` | 仅主人 | 添加用户；已存在则提示 |
| `/remove` | `<QQ号>` | 仅主人 | 删除用户 |
| `/MemoryClear` | 无 | 等级 ≥ 5 | 清空所有全局记忆；命令元数据中未标“仅主人” |
| `/getESP` | 无 | 等级 ≥ 3 | 读取 ESP32 传感器数据 |
| `/ESPIP` | `<IP地址>` | 等级 ≥ 5 | 设置并保存 ESP32 地址 |
| `/addmodel` | `<模型名> <API地址> <实际模型名> <API Key> <最低等级> <是否支持图片>` | 等级 ≥ 5 | 添加/覆盖模型并写回模型表；API Key 会出现在命令参数中，注意泄露 |
| `/changemodel` | `<模型名>` | 等级 ≥ 3 | 切换自己的模型，并检查模型的 `minlevel` |
| `/groupmodel` | `<模型名>` | 仅主人 | 切换全局群聊模型 |
| `/getmodels` | 无 | 等级 ≥ 3 | 列出模型表、地址、最低等级、图片能力和群聊模型 |
| `/removemodel` | `<模型名>` | 等级 ≥ 5 | 从模型表删除模型 |
| `/request` | 无 | 等级 ≥ 2 | 立即让 AI 处理自己的待处理消息/队列 |
| `/addgroup` | `<群号> <群名> <群简介> <等级>` | 仅主人 | 添加并登记受管理群；简介不能含空格（除非通过 GUI 参数表单） |
| `/help` | `[命令名]` | 所有已登记用户 | 私聊中直接回复帮助；群聊中的 `/help` 会把帮助内容私聊发给发送者 |

补充说明：

- 群聊中的命令只在发送者已登记时执行。**除 `/help` 外，普通命令的返回值通常不会发回群聊**，群里看起来可能像“没有反应”。
- 权限判断不统一：`BotCommands` 中的 `minLevel`/`masterOnly` 主要是 GUI 展示信息，真正是否允许执行取决于各个动作自己的检查；部分动作或群动作缺少来源等级/目标归属校验。
- 主人和本地“电脑”会话（QQ `1`）在 `Action.isMaster()` 中被视为等价，拥有最高权限。不要将 QQ `1` 当成普通、可随意碰撞的身份。
- `/addmodel` 把 API Key 当作普通聊天参数传递，不适合在不信任的环境里使用。
- 命令结果以文本返回给用户或 GUI；命令本身不会被追加进上下文，但在 QQ 聊天记录中可能被别人看到。

## 6. 本地桌面控制台

主窗口是一个 Swing `JFrame`，包含四个页签。

### 6.1 聊天

- 本地会话使用 QQ 号 `1`、昵称“电脑”。
- 在输入框发送的文字会被包装成伪造的私聊事件，走与真实 QQ 私聊相同的 `MessageReceiver` 处理流程。
- 发给 `1` 的消息不会调用 OneBot 发送接口，而是进入 `PcBridge`，显示在窗口里。
- 聊天页只保留本次运行期间的内存消息列表（最多 400 条）；但“电脑”的上下文也会像普通用户一样写入 `user_context_1.txt`。
- “清空本地对话”只清空窗口内存列表和内存中的上下文对象，不会重写磁盘上的上下文文件。
- 没有图片、文件或富文本输入能力。
- 输入 Enter 的发送行为由源码中的 Swing 快捷键控制；“命令帮助”按钮会发送 `/help`。

### 6.2 管理

- 用户表格：QQ、昵称、等级、模型、上下文条数。支持添加/删除、改等级、改模型、改昵称、改人设、清空上下文、清空全部（上下文/总结/印象）、别名管理、查看资料。
- 群表格：群号、群名、等级、上下文条数。支持添加/删除、改等级、清空上下文。
- 模型区域：默认模型、群聊模型、添加模型、删除模型、重载模型表。
- 顶部按钮：设置、全局记忆、ESP 数据、命令面板、刷新。
- “全局记忆”可查看、清空全部或按序号删除一条。
- “ESP 数据”会同步发一次 HTTP 请求，显示当前 IP 和返回内容。
- 操作直接修改内存对象并调用保存逻辑，没有事务和回滚。

### 6.3 命令

- 左侧是全部注册命令，右侧根据参数元数据自动生成输入框、下拉框等控件。
- 顶部可选择执行身份：电脑、主人以及已登记用户。
- 可以按表单执行，也可以输入原始命令。
- 只调用 `BotCommands.execute`/`executeArgs`，与 QQ 命令共用逻辑；不会自动把结果发到 QQ，除非命令本身有发送行为或使用“把帮助发到我的 QQ”。
- 输出显示在底部文本区域。

### 6.4 日志

- 监听 `Logger` 广播，实时显示本次运行期间新增的日志行。
- `Logger` 同时写入 `log.txt`。日志页不会自动加载历史 `log.txt`。
- 最多保留约 3000 行；自动滚动可关闭。
- 部分代码使用 `System.out`/`System.err` 而不是 `Logger`，这些内容不会显示在日志面板里。

### 6.5 设置窗口

- 从“设置”菜单或管理页打开。
- 运行中保存设置会更新运行期字段、重载模型表、刷新用户模型、必要时重启 OneBot 服务，并通知 GUI 刷新。
- 首次配置没有图形界面就无法完成；程序记录日志后退出。

## 7. 配置文件和数据格式

GitHub 源码树本身**不包含任何配置文件或示例配置**；发行包带有空的 `Models.ini`（JDK 17 包另有 `Models.ini.example`），但没有 `DataBridgeinit.ini`。第一次运行后，以下文件会在工作目录中生成。它们都是项目私有格式，没有版本号、校验和或迁移器。

### 7.1 `DataBridgeinit.ini`

运行期配置保存在当前工作目录的 `DataBridgeinit.ini`，每行一个字段，UTF-8 文本：

| 行号（从 0 开始） | 字段 | 说明 |
| --- | --- | --- |
| 0 | API 地址 | 旧版本字段；当前 AI 请求从模型表取 provider，不由这一行决定 |
| 1 | 模型名 | 旧版本字段；当前请求从模型表取实际模型名 |
| 2 | API Key | 旧版本字段；仍会明文保存，但当前请求使用模型表中的 Key |
| 3 | 模型表文件 | 默认 `Models.ini` |
| 4 | 群聊模型名 | 空或无效时回退到默认模型 |
| 5 | 默认模型名 | 必须存在于模型表 |
| 6 | 机器人 QQ | |
| 7 | 主人 QQ | |
| 8 | 机器人名字 | |
| 9 | 反向 WS 端口 | 默认 57458 |
| 10 | 私聊文件根目录 | 为空时使用当前工作目录 |
| 11 | 群文件根目录 | 为空时由私聊目录下的 `Group` 推导 |
| 12 | ESP32 IP | 为空表示不启用 |

注意：

- 前三行是旧格式遗留字段。**当前 `DeepseekAI` 真正使用的是 `Models.ini` 里的 provider、模型名和 API Key**，不要把密钥只填到 `DataBridgeinit.ini` 的前三行。
- 第 10/11 行目录会被真正创建/写入，不要指向重要目录。
- 旧版本缺少第 12 行时，程序会尝试读取旧的 `ESPIP.txt` 作为兼容。
- 没有图形界面时，程序完全依赖这个文件判断配置是否完整。

### 7.2 `Models.ini`

每行一个模型，共 6 段，用 `#####spiltf#####` 分隔，顺序固定：

```text
注册名#####spiltf#####完整URL#####spiltf#####实际模型名#####spiltf#####APIKey#####spiltf#####最低等级#####spiltf#####是否图片
```

示例（请替换成真实 Key）：

```text
deepseek#####spiltf#####https://api.deepseek.com/chat/completions#####spiltf#####deepseek-chat#####spiltf#####sk-REPLACE_ME#####spiltf#####1#####spiltf#####false
```

- 第一列是程序内使用的短名；
- 第二列必须是完整的 Chat Completions 地址；
- 第三列是请求体里的 `model`；
- 第四列是 Bearer 使用的 API Key，**明文保存**；
- 第五列是整数最低等级；
- 第六列是 `true`/`false`，决定图片是否作为 image 内容发给模型。
- 字段不足的模型行会被跳过；解析错误通常不会把整行密钥写进日志，但密钥仍明文存在于文件里。
- 默认模型无效时，程序会按名称排序回退到第一个模型，而不是按文件顺序。
- 发行包中的 `Models.ini` 是空的。JDK 17 包附带 `Models.ini.example`，可以复制为 `Models.ini` 后替换 Key；JDK 21 包没有这个模板，可以通过设置窗口里的模型编辑对话框创建，或直接按上面的格式编辑。

### 7.3 运行期数据文件

以下文件默认位于当前工作目录（配置了文件目录的除外）。都是纯文本、无加密、无锁。**备份、迁移或恢复时请整体复制，不要随意手改字段。**

| 文件/目录 | 内容 |
| --- | --- |
| `qq_users.txt` | 用户列表：QQ、昵称、等级、Setting、模型名、最后消息 ID，用 `#####spilt#####` 分隔 |
| `user_context_<QQ>.txt` | 该用户私聊上下文 |
| `user_summary_<QQ>.txt` | 用户总结 |
| `user_impression_<QQ>.txt` | 用户印象 |
| `user_alias_<QQ>.txt` | 用户别名，一行一个 |
| `group_context.txt` | 已登记群列表：群号、群名、等级、简介、最后消息 ID，用 `#####spiltf#####` 分隔 |
| `context_<群号>.txt` | 群聊上下文 |
| `summary_<群号>.txt` | 群总结 |
| `Memories.txt` | 全局记忆 |
| `log.txt` | 运行日志，追加写入 |
| `ESPIP.txt` | 旧版 ESP IP 文件，仍会被兼容读取/写入 |
| `<私聊文件目录>/<QQ>/` | 该用户发来的图片/文件，文件名通常为“时间戳+原文件名” |
| `<群文件目录>/<群号>/` | 该群发来的图片/文件 |

序列化格式使用 `#####newline#####` 表示换行，使用 `#####spilt#####` / `#####spiltf#####` 分隔字段。没有转义机制、版本号和原子写入，因此聊天内容中恰好含有这些字符串时可能破坏解析；崩溃或并发写入也可能截断/覆盖数据。**这些文件是最需要备份的部分，也不要提交到 GitHub。**

## 8. AI 与动作协议

### 8.1 请求方式

`DeepseekAI.chat()` 会向模型配置中的 `provider` 地址发送：

```text
POST <Models.ini 中填写的完整地址>
Authorization: Bearer <API Key>
Content-Type: application/json
```

请求体固定包含：

- `model`：模型表中该模型的“实际模型名”；
- `temperature`：`1.0`；
- `max_tokens`：`16384`；
- `stream`：`true`；
- `messages`：固定的 system 提示词（加上用户 Setting）、历史上下文、系统提示和动作执行结果。

模型必须按 OpenAI Chat Completions 的 SSE 格式返回 `data: ...` 行。程序会拼接 `choices[0].delta.content`，也会读取 `reasoning_content`。它**不会自动补全** `/v1/chat/completions`，所以 `provider` 必须是完整 URL，否则通常会得到 404。代码没有重试、上下文截断或 token 预算控制。

### 8.2 动作输出格式

系统提示词要求模型只输出动作，不输出自然语言：

- 动作之间用 `#####spilt#####` 分隔；
- 动作参数之间用 `#####spilt2#####` 分隔；
- 最后一个动作必须是 `Ender` 或“需要响应”的动作，例如 `UserGetter`、`FriendListGetter`、`FileReader`、`GroupFileReader`；
- 动作不合法、解析失败或结尾不合法时，错误信息会作为系统提示追加给模型，让模型重新生成；
- 一轮对话最多进行 20 次模型调用。

动作由 `Action.toActions()` / `Action.GrouptogActions()` 解析。解析方式是对字符串直接 `split`，没有转义层；如果模型输出的正文恰好包含分隔符，整段动作串就会被破坏。**不要拿这些分隔符做测试，也不要把用户输入的内容无保护地拼进动作里。**

### 8.3 支持的动作

以下为当前源码中解析器支持的主要动作。实际权限检查分散在各动作类里，部分并不严格。

**私聊相关：**

| 动作 | 参数 | 作用 |
| --- | --- | --- |
| `Namechanger` | QQ号、新昵称 | 修改用户昵称（普通用户通常只能改自己；修改后是否立即落盘取决于后续保存路径） |
| `Summarier` | 开始时间、结束时间、QQ号、总结、印象 | 给用户追加总结和印象，并清空该用户上下文 |
| `MsgSender` | 目标QQ、消息内容、可选 extra | 把消息放入目标用户的待发送队列 |
| `Memorize` | 时间戳、内容 | 添加一条全局记忆 |
| `DeMemorize` | 索引 | 删除指定全局记忆 |
| `UserGetter` | QQ号 | 返回用户完整信息（等级、昵称、上下文、总结、印象等） |
| `FriendListGetter` | 无 | 返回所有已登记用户的简表 |
| `AliasAdder` | QQ号、别名 | 添加用户别名 |
| `AliasRemover` | QQ号、别名 | 删除用户别名（检查主人身份） |
| `FileReader` | QQ号、文件名 | 读取该用户文件目录下的文本文件 |
| `MemoryGetter` | 无 | 返回全局记忆列表（提示词中标注已弃用，但解析器仍支持） |
| `EspGetter` | 无 | 读取 ESP32 数据（提示词中相关示例被注释，但解析器支持） |

**群聊相关：**

| 动作 | 参数 | 作用 |
| --- | --- | --- |
| `GroupMsgSender` | 群号、消息内容、extra | 向指定群发送消息 |
| `GroupMsgSenderWithoutextra` | 群号、消息内容 | 同上，不带 extra |
| `GroupFileReader` | 群号、文件名 | 读取该群文件目录下的文本文件 |
| `GroupSummarier` | 群号、总结、开始时间、结束时间 | 追加群总结并清空群上下文 |

**控制动作：**

| 动作 | 作用 |
| --- | --- |
| `Ender` | 结束本轮动作执行 |

`Willingsend` 队列里的消息会在 AI 回合结束后由队列线程真正发送。部分动作只把消息放进队列，不代表已经成功发到 QQ；动作执行结果是否准确反映发送结果，也没有统一的确认机制。

### 8.4 权限和等级

- 用户等级 0–5；主人通常为 5。
- 本地“电脑”会话被 `Action.isMaster()` 当成主人。
- 不同动作有各自的 `minlevel`；动作里还区分 `checklevel()`、`checkmaster()`、`checkid()`、`existaim()` 等检查。
- 群聊触发不是“每条都回复”：群等级 2 需要消息中出现 `[CQ:at,qq=<botQQ>]` 才触发自动处理；群等级 ≥ 3 时普通消息也会触发；群等级 0/1 不会自动触发。
- 提示词中描述了“提到名字也回应”等策略，但代码触发条件主要看 CQ `@`，两者并不完全等价。
- 模型表的 `minlevel` 主要影响 `/changemodel`；通过 GUI 或默认模型分配时，历史代码并不总是检查最低等级。
- 不要把“白名单”和“等级”当成可靠的安全边界：真正的权限边界非常松散，尤其 AI 可以调用文件读取、记忆修改和多目标发消息等动作。

## 9. 消息处理流程

### 9.1 启动顺序

`Main.main()` 的大致流程：

1. 记录运行环境编码（`file.encoding`、`native.encoding`）。
2. `BotConfig.load()` 读取 `DataBridgeinit.ini`。
3. `GuiSetup.ensureConfigured()` 校验配置；不完整则弹首次配置窗口，没有 GUI 则退出。
4. `config.applyToDataBridge()` 把配置复制到 `DataBridge` 的静态字段。
5. `DataBridge.load()` 加载模型表、用户、群上下文、全局记忆、发送队列，并确保主人用户存在。
6. 构造全局 `DeepseekAI` 实例。
7. `Main.restartServer(port)` 启动/重启 OneBot 反向 WebSocket 服务。
8. `State.startESPGetter()` 启动或确保传感器轮询线程。
9. `GUIManager.start()` 在 Swing 事件线程里创建主窗口，并初始化“电脑”用户。

任何一步抛出的异常大多只会写日志，主流程不一定会中止；它不是一个健壮的启动框架。

### 9.2 私聊

1. OneBot 上报 `post_type=message`、`message_type=private`。
2. `BotServer` 异步创建 `MessageReceiver`。
3. 读取发送者 QQ 和正文。
4. 如果发送者不在用户表里且不是主人，回复“你无权”并丢弃，不记录上下文。
5. 以 `/` 开头的文本交给 `BotCommands.execute()`，只回复命令结果，不进入 AI 上下文。
6. 图片/文件 CQ 码交给 `CQcoder` 下载，并记录为 `QQimage:<文件名>` 或 `QQfile:<文件名>`；普通文本直接追加到上下文并写盘。
7. 更新该用户的最后 `message_id`，把消息放入 `MessageQueue`，调用 `progress()`。
8. 队列线程合并同一用户尚未处理的消息（以最新时间戳为准），构造 `QuestionContext` 并调用模型。
9. 模型产生动作后，`MsgSender` 等动作把消息放入用户 `willingsend`；AI 回合结束后，队列线程再调用 `BotServer.sendQQMessage` 发送，并追加到上下文。

### 9.3 群聊

1. 只处理 `group_context.txt` 中已登记的群。
2. 命令同样只对已登记发送者生效。
3. 普通文本会追加到群上下文，并处理 CQ 图片/文件。
4. 仅当群等级为 2 且消息包含 `[CQ:at,qq=<botQQ>]`，或群等级 ≥ 3 时，才把消息时间放入 `sendtime` 并调用 `progress()`。
5. 群处理会在 AI 回合后，把 `GroupMsgSender` 产生的消息发到该群并追加到群上下文。
6. 群等级低于 2 的群不会自动回应，但 AI 仍可能被其他上下文触发并产生 `GroupMsgSender`；实际是否发送还要看后续检查。
7. 群消息处理线程、群上下文对象和发送队列都没有强一致的并发保护。

### 9.4 自身消息回显

如果 OneBot 上报 `post_type=message_sent`：

- 私聊回显只更新目标用户/发送者对应的 `last_msg_id`；
- 群回显只更新群上下文的 `last_msg_id`；
- 它们不会重复写入聊天上下文，主要用于离线同步时保留锚点。

## 10. 离线历史同步

`HistorySync` 是项目中较复杂、也较实验性的部分：

- 连接建立后，在第一次心跳或 `lifecycle connect` 后等待约 2 秒触发一次同步。
- 为每个已登记用户和群分别拉取历史，先请求最新一页，每页 50 条，最多向前翻 20 页。
- 使用本地上下文最后一条消息时间作为水位，用 `last_msg_id` 作为已知锚点。
- 只把比水位更新（或位于锚点之后）的消息缓存下来。
- 按时间升序写回上下文，按用户/群分别处理图片、文件、普通文本。
- 私聊补入新消息后会推动处理队列；群聊补入新消息时，如果 `gc.at` 为真且群等级 ≥ 2，会触发一次群 AI 处理。
- 请求失败会记录日志并稍后重试，同一连接上有限次重试。

需要注意：

- 这依赖 SnowLuma/OneBot 实现对历史消息字段、排序、`message_id` 和 `reverse_order` 的具体行为，兼容性没有保证。
- 群聊的 `gc.at` 是持久状态，历史同步设置后没有看到对应的重置逻辑，可能让后续同步继续触发群处理。
- 历史同步与实时消息、AI 处理之间没有严格串行化，可能出现重复上下文、顺序错乱或并发读写。
- `BotServer.onClose()` 会丢弃正在进行的同步；重连后重新触发，但本地锚点/水位可能让结果不精确。

## 11. ESP32 与 `esp32demo1.ino`

仓库根目录提供了一份 Arduino sketch `esp32demo1.ino`，用于演示配套传感器板。

- 设备通过 HTTP 提供 `GET /api/sensors`，返回包含 `temperature`、`humidity`、`light` 字段的 JSON。
- Java 侧在设置中填写 ESP32 IP，或通过 `/ESPIP` 设置；程序请求 `http://<IP>/api/sensors`，每 10 秒轮询一次。
- 读取结果缓存在 `State` 的静态字段中，并作为系统信息提供给**私聊** AI 上下文；群聊上下文构造函数目前没有加入这些传感器字段。
- GUI 的“ESP 数据”按钮会再发一次请求，不依赖轮询结果。
- IP 为空时轮询线程会等待，配置后自动开始使用新地址。
- 协议是明文 HTTP，没有认证；IP 值会被直接拼接到 URL 中，没有严格格式校验。

`esp32demo1.ino` 中的实现概览：

- 使用 `WebServer` 监听 80 端口；
- 使用 DHT22、DS18B20（OneWire/DallasTemperature）和 BH1750 等传感器；
- 使用 SSD1306 OLED 显示温湿度、光照和体感温度等数据；
- 使用 `Preferences` 保存 WiFi 信息；
- 提供 `POST /api/WIFI` 用于写入 WiFi 信息；
- `/api/sensors` 返回 Java 侧使用的 JSON 数据。

示例中的 WiFi SSID、密码、AP 名称等变量初始为空，硬件引脚和传感器型号也固定写在 sketch 里。实际使用前需要按自己的板子和网络修改，并安装 sketch 中引用的 Arduino 第三方库。Java 程序**只使用** `/api/sensors`，不会调用 `/api/WIFI`。

## 12. 代码结构

GitHub `main` 分支的实际结构如下：

```text
.
├─ LICENSE
├─ esp32demo1.ino
└─ LightSkybot/
   └─ src/
      └─ com/
         └─ yis/
            ├─ Main.java                     入口
            ├─ BotConfig.java                配置读取、校验、保存
            ├─ DataBridge.java               全局静态状态、下载工具
            ├─ BotServer.java                OneBot 反向 WS 服务、事件分发、下行动作
            ├─ MessageReceiver.java          私聊/群聊/文件回包处理
            ├─ MessageQueue.java             私聊 AI 处理队列
            ├─ QQUser.java                   用户数据、上下文、总结、印象、别名
            ├─ GroupContext.java             群数据、群上下文、群总结、群处理触发
            ├─ Memory.java                   全局记忆
            ├─ ModelManager.java             模型表读写
            ├─ DeepseekAI.java               AI 请求、系统提示词、SSE 解析
            ├─ QuestionContext.java          构造模型消息并驱动动作循环
            ├─ Action.java                   动作基类、权限辅助、动作解析
            ├─ BotCommands.java              用户命令注册表和执行
            ├─ BotAdmin.java                 GUI 与核心逻辑之间的管理桥
            ├─ HistorySync.java              离线历史同步
            ├─ CQ.java / CQcoder.java        CQ 码解析、私聊文件处理
            ├─ GroupCQcoder.java             群聊文件处理
            ├─ Logger.java / TextIO.java     日志、文本编码读写
            ├─ State.java                    传感器轮询与缓存
            ├─ EspGetter.java                传感器 HTTP 读取
            ├─ ModelAdder.java 等            模型、用户、记忆、群、ESP 等动作类
            └─ PC/
               ├─ GUIManager.java            GUI 启动入口
               ├─ GuiSetup.java              首次配置引导
               ├─ ChatWindow.java            主窗口和菜单
               ├─ ChatPanel.java             本地聊天页
               ├─ ManagePanel.java           用户/群/模型管理页
               ├─ CommandPanel.java          命令表单页
               ├─ LogPanel.java              日志页
               ├─ SettingsDialog.java        设置对话框
               ├─ ModelEditorDialog.java     模型编辑对话框
               ├─ PcBridge.java              本地会话桥接
               └─ Ui.java                    配色与中文字体
```

Releases 中的两个压缩包则在源码之外额外带有 `pom.xml`、`settings.xml`、`run.bat`、空的 `Models.ini`、`target/`（预编译 jar、class 文件和 `target/lib` 中的依赖）；JDK 17 包还多一个 `Models.ini.example`。解压后各文件位于包根目录。

### 12.1 分层和依赖关系

- `com.yis` 是核心层，大量使用 `static` 字段和单例式访问（`DataBridge.userList`、`Main.deepseekAI`、`Main.server` 等）。
- `com.yis.PC` 是 Swing 表现层，通过 `BotAdmin`、`PcBridge` 与核心层交互。
- 但核心层也直接引用 `com.yis.PC.PcBridge`（例如 `Action.isMaster()`、`BotServer.sendQQMessage()`），所以“核心与 GUI 解耦”只是部分做到，实际存在双向依赖。
- 动作类直接读写 `DataBridge` 和领域对象；没有服务接口、依赖注入、仓储层或事务边界。
- 这不是一个设计严谨的框架。修改时需要对全局状态和线程安全保持非常保守的态度。

### 12.2 增加或修改功能时的入口

- 增加用户命令：在 `BotCommands` 的静态注册块里加入 `register(...)`，并让对应 `Action` 在 `run()` 中自行做权限和参数校验；GUI 命令面板和 `/help` 会自动获得命令。
- 增加 AI 动作：新增 `Action` 子类，在 `Action.toActions()` 和 `Action.GrouptogActions()` 两处解析分支中加入，同时在 `DeepseekAI` 的系统提示词中描述参数格式，并设置 `isneedresponse`/`minlevel` 等。两个解析器目前重复维护，容易遗漏。
- 修改模型请求：入口是 `DeepseekAI.chat()`；当前协议固定，不支持通用工具调用、非流式响应或完整 OpenAI 适配细节。
- 修改持久化格式：入口分散在 `QQUser`、`GroupContext`、`Memory`、`ModelManager` 和 `TextIO`，没有迁移器；改动前应备份全部数据文件。

## 13. 安全、隐私与使用边界

### 13.1 网络面

- OneBot 反向 WebSocket 服务没有 token、鉴权、TLS、来源 IP 白名单或消息签名校验。
- 服务端构造 `InetSocketAddress(port)`，会监听本机所有网络接口，而不是只监听 `127.0.0.1`。
- 任意能连上该端口的客户端都可以上报伪造的 QQ 事件、动作响应（带任意 `echo`）或接收下行内容；连接对象的覆盖和分发逻辑也不校验角色。
- **必须用防火墙/局域网隔离**，不要将端口映射到公网。共享主机或不信任网络尤其危险。
- ESP32 接口同样是无认证 HTTP。

### 13.2 密钥和隐私数据

- API Key 明文保存在 `Models.ini`；旧字段还可能明文保存在 `DataBridgeinit.ini`。
- 聊天上下文、总结、印象、记忆、用户信息、下载的文件全部明文保存，没有加密和访问控制。
- 日志会记录部分运行状态；`QuestionContext` 还会把完整消息数组、模型回复和推理内容 `System.out.println` 到标准输出，这些输出可能包含敏感聊天内容，且不受日志文件权限管理。
- 模型上下文和文件内容会发送到配置的第三方 API 服务；请自行确认服务方的数据政策。
- 不要把真实密钥提交到公开仓库；建议使用单独、可撤销、有限额的测试密钥。
- 源码仓库和发行包都没有 `.gitignore`，运行时生成的数据文件很容易被误提交，请自行处理。

### 13.3 提示词注入与 AI 动作

- 用户消息、群消息、文件内容、记忆、图片都来自不受信输入，却会进入 AI 上下文；模型可能被诱导执行 `MsgSender`、`GroupMsgSender`、`Memorize`、`FileReader` 等动作。
- “模型只能输出动作”不是安全机制，只是提示词约定；模型可以输出错误动作，也可能被注入操纵。
- `FileReader` / `GroupFileReader` 接受模型给出的文件名，直接拼接到本地路径，没有规范化、白名单或越出目录检查；理论上可借路径穿越读取其他文件。群文件读取还硬编码了 `FilePath\Group`，与可配置的群文件目录可能不一致。
- AI 可以向任意已登记用户/群发送消息，没有人工确认、速率限制或“仅回复当前会话”的硬约束。
- 使用者应把 AI 当成**拥有很大动作权限但不可靠的组件**，而不是可信用户。

### 13.4 其他

- 项目没有测试、CI、依赖漏洞扫描或发布流程。
- 仓库的 `LICENSE` 文件是 Apache License 2.0。
- 开源许可证只解决使用、复制、修改和分发的授权问题，不代表代码质量、安全性或稳定性有保证。

## 14. 已知问题和局限

这一节不是完整的 bug 列表，只是源码阅读中比较明显、值得使用者提前知道的部分。

### 14.1 并发和持久化

- 大量使用原始 `new Thread(...)`，持续运行可能产生线程堆积；发送队列用 `volatile boolean` 做简单互斥，检查和置位不在同一临界区。
- 用户表、群上下文等使用普通 `HashMap`/`ArrayList`，在消息线程、历史同步线程、GUI 线程和 AI 线程之间共享，缺少同步。
- 每次变更都直接重写整个文本文件；没有临时文件、原子替换、锁或版本校验。崩溃、并发写入和异常中断都可能导致文件截断、丢失或混乱。
- 数据格式没有转义，聊天内容中的分隔符/换行标记会破坏字段结构。
- 群总结等部分记录的写入格式和读取解析并不完全一致，重启后可能无法正确恢复。

### 14.2 平台和兼容性

- 提供 JDK 17、JDK 21 两个版本，但两者源码只在 `Action.java`、`QuestionContext.java` 等极少数 `getLast()` 调用上做了兼容替换；JDK 17 版本并不是经过单独验证的另一套实现。
- 多处路径直接用 `\\` 拼接（`CQcoder`、`FileReader`、`GroupFileReader`、`QuestionContext` 等），在 Linux/macOS 上文件读写可能失败。
- `GroupFileReader` 使用 `DataBridge.FilePath + "\\Group"`，不读取 `DataBridge.GroupFilePath`，自定义群文件目录后可能读不到。
- 对 SnowLuma/OneBot 的字段、历史接口、自身消息回显和 CQ 码格式都有假设，换 OneBot 实现或版本可能失效。
- AI 端依赖固定的 OpenAI 风格 SSE 解析和固定参数；不同供应商可能返回非 `data: ` 前缀、分块边界异常、拒绝 `max_tokens=16384` 或使用不同字段，导致请求失败。

### 14.3 AI 与上下文

- 上下文没有长度上限，会一直追加；模型可能因上下文过长而失败，调用费用也会持续上升。
- 只有模型主动调用 `Summarier`/`GroupSummarier` 时才可能清空上下文，代码不会自动做定期总结。
- AI 请求失败只简单提示“出错了喵”，没有重试、降级、计费提示或明确错误展示。
- 每个用户模型的最低等级主要在 `/changemodel` 时检查；默认模型、GUI 分配、重载模型表后的回退等路径并不一定执行等级校验。
- 图片以 base64 塞进请求体，长上下文里可能重复携带图片，成本和请求大小都可能失控。
- 系统提示词里存在大量前后不完全一致的要求（例如必须回复、群聊可沉默、结尾动作约束、示例参数等）；模型实际输出不一定是合法动作。

### 14.4 触发、命令和管理

- 群聊触发条件是实现层面的简单 CQ `@` 判断，不解析自然语言“提到名字”，也不处理引用/回复等更复杂的语义。
- 群聊里除 `/help` 外的命令输出不会发回群聊，用户可能以为命令没执行。
- 命令权限声明和动作实际检查不一致；`/level` 不校验等级范围；参数解析不支持引号、转义和多词参数（`SettingSeter` 例外）。
- 本地“电脑”会话总能获得主人级权限，而且其显示名和真实用户表里的 QQ `1` 绑定。
- GUI 的本地聊天清除不完整落盘；日志页只能看新日志；部分操作直接修改数据对象，出错时没有回滚。
- 没有优雅退出流程，直接关闭窗口/杀死进程时可能正在写文件。

### 14.5 无测试

项目没有发现单元测试、集成测试或端到端测试。以上行为和格式均可能在不经意间被改动，且没有自动化回归保护。

## 15. 故障排查

### 无法启动 / 无法构建

- 使用预编译包时应下载与 JDK 匹配的版本：JDK 17 包至少用 JDK 17，JDK 21 包至少用 JDK 21。用低版本 JDK 运行高版本构建的 jar 会报 class 版本错误。
- 如果 `run.bat` 提示找不到 jar，确认解压完整，并且 `target\LightSkyBot-standalone.jar`（JDK 21 包）或 `target\LightSkyBot-standalone-jdk17.jar`（JDK 17 包）存在。
- 如果提示找不到 `java`，检查 JDK 是否已安装并加入 PATH。
- 如果要重新构建，必须在解压后的发行包目录执行 Maven，而不是在只有源码的 GitHub 克隆目录执行。
- GitHub `main` 源码使用了 Java 21 的 `List.getLast()`，直接编译需要 JDK 21；手动编译时还要自己提供 Gson、Java-WebSocket、SLF4J API 和 SLF4J 实现。
- 使用 `-encoding UTF-8` 编译；如果中文在编译阶段损坏，运行日志会给出提示。
- 单纯 GitHub 源码树没有 `pom.xml` 或 `settings.xml`。如果想用 Maven 构建，请下载发行包；或者自己补上构建配置。

### 程序启动后马上退出

- 查看工作目录下的 `log.txt`。
- 首次运行、无图形界面时，配置不完整会退出；先在桌面环境打开一次配置窗口，或手工准备合法的 `DataBridgeinit.ini` 和 `Models.ini`。
- 确认默认模型名在模型表中存在，模型表文件路径可从工作目录找到。
- 确认是用 `run.bat`（或 `java -jar`）从解压目录启动；如果从错误的工作目录启动，可能找不到配置而重新进入首次配置。
- 确认 jar 与当前 JDK 版本匹配。

### SnowLuma 连不上 / 状态一直未连接

- 确认 `DataBridgeinit.ini` 第 9 行端口与 SnowLuma 的 WS 地址一致。
- 确认 SnowLuma 是“反向 WS 客户端”，URL 指向本机正确端口。
- 确认防火墙/安全软件没有拦截，且日志中没有端口占用。
- 项目没有鉴权；如果连接被其他程序抢占，尝试关闭占用者。
- 查看 `log.txt` 中的 `SnowLuma connected` / `disconnected` 和 GUI 顶部状态。

### 发消息没反应

- 私聊用户是否已登记；未登记用户会被直接拒绝。
- 群是否已登记；群等级 0/1 不会自动触发，等级 2 需要 @ 机器人，等级 ≥ 3 才会对普通消息触发。
- 模型是否已选择、API Key 是否有效、API 地址是否为完整的 `/chat/completions` URL。
- 查看日志和标准输出中的 HTTP 错误与动作解析错误。
- 发送 `/request` 可以手动推动一次处理，但它仍受权限、队列和模型状态影响。

### AI 返回 404 / 401 / 400

- 404：`provider` 不是完整地址，或者服务商要求不同路径；程序不会自动补 `/v1/...`。
- 401/403：API Key 无效或权限不足。检查 `Models.ini`，而不是只看 `DataBridgeinit.ini` 的第一行。
- 400：检查实际模型名、`max_tokens=16384` 是否被服务商支持、上下文是否超长。
- 如果服务商不兼容 SSE 流式响应，当前代码会失败或返回空内容；项目没有非流式降级。

### 中文乱码

- 以 `-Dfile.encoding=UTF-8` 启动。
- 数据文件统一按 UTF-8 写入，读取时会先试 UTF-8，失败后回退 GB18030；旧数据混用编码时仍可能异常。
- 如果源码中文在编译阶段损坏，需要把源码编码设为 UTF-8 后重新编译。

### 文件读不到

- 检查私聊/群文件根目录的实际位置。
- 注意许多读取逻辑硬编码 `FilePath\Group`；如果自定义了群文件目录，现有 `GroupFileReader` 可能仍去默认位置找。
- 注意文件名通常带时间戳前缀。
- Linux/macOS 下反斜杠路径可能无法工作。

### ESP 数据读取失败

- 确认 ESP32 和本机网络互通，地址只填 IP/主机，不要带 `http://` 或路径。
- 确认设备提供 `GET /api/sensors` 并返回含 `light`、`temperature`、`humidity` 的 JSON。
- 失败会被静默吞掉，GUI 的“ESP 数据”按钮也会返回失败文本；结合设备日志排查。
- 检查 `esp32demo1.ino` 中 WiFi、引脚和传感器配置是否与实际硬件一致。

## 16. 开发与维护建议

- 先备份所有运行期 `.txt`/`.ini` 数据文件、`Models.ini` 和 API Key。
- 先读代码再改行为。项目核心状态几乎都在静态字段里，一个小改动可能同时影响 GUI、AI 处理和持久化。
- 不要信任模型输出的目标 ID、文件名和动作串。如果要在真实环境使用，至少应补齐路径规范化、动作权限校验、网络鉴权和数据写入原子性。
- 新增命令时同时检查 `BotCommands` 元数据和对应 `Action` 的校验；新增动作时同步修改两处解析器和系统提示词。
- 修改落盘格式前先写迁移方案；当前格式没有版本字段，也没有兼容层保证。
- 发行包已经包含 `pom.xml`、`settings.xml`、`run.bat` 和预编译 jar，但 GitHub 源码树仍缺少这些文件。建议让源码仓库与发行包保持一致，并补充 `.gitignore`、配置模板和基础测试；不要因为补了这些就认为项目已经可靠。
- JDK 17 和 JDK 21 两个发行包需要同步维护，避免功能或 bug 修复只出现在其中一个版本里。
- 如果要长期运行，建议先重构线程模型、持久化和权限边界，而不是继续堆功能。

## 17. 许可证与免责声明

- 仓库根目录的 [LICENSE](LICENSE) 为 **Apache License 2.0**。
- 使用、复制、修改和分发本项目时请遵守该许可证。

这是一个**个人、实验性、完成度不高**的项目。作者没有工程经验，代码不成熟、不规范，存在大量已知和未知缺陷。任何使用、部署、二次开发、数据迁移或公开运行行为都由使用者自行判断并承担风险；作者不承诺项目可用、安全、稳定、合规或适合任何特定目的。

如果你只是把它当成一个学习 Java、OneBot、Swing 和 LLM Agent 的小玩具，请享受折腾的过程；如果你想把它放到真实生产环境，请先认真审计并重写关键部分。

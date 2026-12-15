# 开发与架构

发布与开发数据的隔离、默认经济／加工数值及 FTBQ 条件加载见[发布默认数据](release-data.md)。免费采集和压力目录仅进入 testMod，主 jar 不带开发覆盖。

当前网络协议为 `6`。新增原生委托状态操作、通用奖励预览和活动状态载荷，两端需要同步更新。固定交付业务与持久化位于 `assistant.quest.Commissions` / `CommissionDataStorage`，复用通用任务来源；`ActivityWindow` 由 `EntryConditions` 统一接入，见[委托](commissions.md)和[活动窗口](activity-windows.md)。

## 当前版本

Assistant Core 提供 ASR / TTS 协议及客户端录音后端。System 的 `AssistantRecognition` 管理录音会话、取消和草稿填充，`LocalSpeechUsage` 按客户端账号 UUID 保存语音用量。F8 与识别按钮均调用 Core 的 `RecognitionRecording`。 [语音识别](asr.md)

NLS 凭据为客户端 AppKey 与 AccessKey ID / Secret；`AliyunNlsToken` 通过 JDK HMAC-SHA1 签名调用 CreateToken，跨 session 复用内存缓存并在有效期不足两分钟时按需刷新。设置保存和 `validate` 不联网，签发随识别工作线程取消；`AsrProvider.recognize` 的 `requestStarted` 回调在发送首次识别命令前启动计量，鉴权和握手失败不计 ASR 尝试。

System 的 `SystemServices.TTS` 和 `SystemServices.ASR` 指向 Assistant Core 的同名供应商工厂，并为已有的 System 凭据绑定适配实现。协议实现位于 Assistant Core 的 `speech.aliyun` 和 `speech.deepseek`。阿里云默认使用 `qwen3-tts-flash`，也支持设计音色使用的 Qwen-Audio-TTS HTTP 协议。 [语音合成与音色设计](tts.md)

| 组件 | 配置 |
| --- | --- |
| 模组与 Agent Java toolchain / 字节码 | 25 / Java 25 |
| Gradle / ModDev | 9.2.1 / 2.0.148 |
| Minecraft / NeoForge | 26.1.2 / 26.1.2.126 |
| Assistant Core | 1.0 / CurseMaven 10216740，运行时客户端和服务端安装独立模组 JAR |
| ApricityUI | 1.3.2，客户端和服务端均必装，提供助手容器菜单与槽位 |
| CommonMark Java | 0.32.0；core、GFM tables、GFM strikethrough 三个 JAR 随模组 Jar-in-Jar 分发，用于客户端 Markdown |
| Jupiter | CurseMaven 8569832 |
| Saturn | 1.4-beta.1 / CurseMaven 9661688；客户端和服务端均必装，提供 CostTarget.display、Cost、模块 DataStorage、Codec 工具、压缩 NBT 文件、玩家信息视图及 HUD 编辑器 |
| exp4j | 0.4.8；仅 compileOnly，运行时复用 Saturn 内嵌版本，用于分解数量公式的严格求值 |
| Evaluate | 1.0-beta.2 / CurseMaven 9626124；通过 `implementation jarJar(...)` 内嵌，提供服务端物品相对价值 API，最低 NeoForge 26.1.2.126 |
| Simple Voice Chat | 2.6.26+26.1.2 / CurseMaven 9307181，可选客户端录音。Assistant Core 使用 `compileOnly`，System 通过 `localRuntime` 在开发运行中加载。 |
| Card JSON 编辑器（独立开发工具） | Vite 8.3.6；Node.js ^20.19.0 或 >=22.12.0，位于 html/card-editor；不进入模组 JAR |
| Gson | 2.13.2；主项目直接声明依赖，Minecraft 提供运行时类 |
| FTB Quests / Library / Teams | 26.1.2.8 / 26.1.2.9 / 26.1.2.4，可选 compileOnly |
| Curios | 15.0.0+26.1.2，可选 `compileOnly`，为助手背包面板提供饰品槽位 |
| LangChain4J | 已移除；使用 JDK HTTP 网关 |
| 本地意图路由 | `directive-lexical-tfidf-v2`，组合语法 + 参数契约 + TF-IDF；JDK + 已有 Gson，无新增第三方依赖、native 或模型文件 |
| 产物体积上限 | 完整 System JAR 不超过 10,000,000 字节，`jar` 任务强制检查 |

AUI 1.2.9 将布局状态从 `RenderElement` 拆到 `LayoutState`。卡片折叠与分页刷新通过 `Element.getLayout().invalidateLayoutSubtree()` 使布局失效，再由 `AssistantPages.commit` 提交更新。

玩家查询与卡片使用 Saturn 的 `data.information.PlayerViews`、`PlayerInformation` 与 `InformationText`，展示结果类型为 `data.information.model.InformationEntry`。查询仍选取 basic/status 分组和既有行白名单，并保留 32 行、每行 256 字的上限；分组按 ResourceKey 从当前世界解析为 Holder，结果通过 entry.value()/label()/tooltip() 直接使用；排序和 importance 从原始行定义读取。Saturn 为必装依赖，当前要求最低版本 1.4-beta.1，通知位置编辑复用其 HUD 框架，存档使用其 `NBT_COMPRESSED` 入口。费用展示 API 自发布版 1.3.1 提供，当前依赖坐标为 `curse.maven:saturn-lib-1767455:9661688`；`build.gradle` 通过 `saturn_file_id` 引用此发布文件，版本与文件 ID 分别由 `gradle.properties` 的 `saturn_version`、`saturn_file_id` 管理，模组元数据使用同一最低版本。

直接执行下方 System 编译命令，Gradle 会从 CurseMaven 解析 Saturn 发布文件。

Evaluate 发布 JAR 随 System 的 Jar-in-Jar 分发，不需额外下载；版本与 CurseForge 文件 ID 分别由 `evaluate_version`、`evaluate_file_id` 管理。它要求 Saturn 1.3.1 和 NeoForge 26.1.2.126。离线签到已接入其相对价值查询，商城与抽奖价格仍由数据包 Cost 定义；查询入口、返回值与线程约束见 [物品相对价值 API](evaluate-api.md)。

Gradle 从 CurseMaven 解析 Assistant Core 1.0。发布时客户端和服务端均安装独立的 Assistant Core JAR。

System 在 `com.iafenvoy.system.agent` 装配工作流、权限、存储和事件，使用 `com.iafenvoy.assistant` 提供的动作与凭据注册表、作用域注册、本地语义匹配、模型网关和任务预算。语音供应商通过凭据工厂实例化，录音、界面、声音播放和用量账本由 System 管理。 [包职责与数据流](architecture.md) · [功能模块化](feature-modules.md)

```powershell
.\gradlew.bat compileJava testModClasses jar
```

编译 System 时会解析所需的 Assistant Core 类。FTB 查询、详情和领奖通过 System 的类型化 Tool 在进程内执行。

模型请求统一使用 OpenAI Chat Completions 格式，默认保留 DeepSeek；专用思考参数按提供商隔离。配置与消息边界见 [模型接口与 DeepSeek 兼容](model-api.md)。

管理员 AI 权限入口在 Assistant Core 的 `com.iafenvoy.assistant.command.AiManagementCommands`，由核心模块注册 `/system ai <玩家>`。配置按 UUID 写入当前存档的 `AiAccessData` SavedData，沿用 `setDirty` 自动保存；默认等级也由该数据保存，路径为 `<存档>/data/system/ai_access.dat`。`/system ai default [模式]` 查看或修改默认等级。`AssistantServer.refreshAiAccess` 负责取消在途交互、同步状态及聊天提示，执行上下文继续在请求边界核对管理员与个人开关。客户端只接收自己的生效权限，不能写管理员配置。命令与界面说明见[自由聊天](free-chat.md)。

## 界面主题与共享样式

System 保留现有窗口布局，通过 `assistant-theme.css` 将 AUI 内置主题的颜色、表面、圆角、选中态和文字 token 映射到 `--assistant-*`。Arwes 沿用前置的青色主调；参考终端面板的细描边、固定内侧高光和标题底色，区分卡片层次。其他皮肤继续使用自己的配色，选中背景优先读取 `selected-background` 并配套 `selected-foreground`，缺失时回退到按钮悬停表面，避免浅底浅字。弹出菜单使用不透明的主题画布色。

共享样式覆盖主界面、设置、用量、通知、常驻卡片及 emotion HUD；HUD 根透明和鼠标穿透规则继续保留。主题在运行时后加载，System 仅提高按钮绘制与卡片标题颜色规则的优先级，保留控件尺寸与滚动结构。结果卡片外框不使用整卡 hover，高亮反馈落在实际按钮或条目上，不增加全屏滤镜、持续动画或 hover 期间的主题变量修改。卡片编辑器的共享 CSS 副本与游戏资源保持一致。

左侧导航由固定外壳和内缩的独立滚动区组成，顶部、底部留出安全间距；溢出的条目与原生图标在内部区域裁剪，不延伸到窗口边框。按钮在普通块流中排列，列表过长时不缩小条目；长标签单行省略。窄窗口使用对应的内缩尺寸，条目较少时不显示滚动条。

## 目录与职责

| 路径 | 职责 |
| --- | --- |
| `agent` | AgentResult、AgentException、AgentFailure、AgentLifecycle 公共契约；详细分包见 [Agent 运行结构](agent-runtime.md) |
| `agent/execution` | AgentEngine、交互/事件执行器、执行上下文、预算、取消与会话读写 |
| `agent/module、agent/tool` | 工作流契约与动作分派、模块登记；工具类型、权限作用域和类型化观察 |
| `agent/chat` | ChatSupport 提示词 / ToolProvider 扩展、ChatActions 合并工作流与只读工具、ChatObservation 类型化观察；自由聊天工作流在 module/builtin/chat |
| `agent/command、agent/react` | Brigadier 指令声明与解析；通用有界 ReAct 循环及独立上下文 |
| `agent/storage` | AgentStore / AgentJournal 存储契约、ConversationMemory 历史投影；持久化实现仍在 data/store |
| `agent/routing、agent/model` | 混合路由、语义匹配与缓存；模型接口、统一请求和计量入口、OpenAI 兼容协议 |
| `agent/request、agent/response` | 独立请求/响应与 MapCodec，注册声明仍由 SystemRequestTypes / SystemResponseTypes 提供 |
| `assistant` | 服务端组装、绑定业务、玩家连接、请求分派、游戏线程队列、MinecraftTools 与客户端会话桥接 |
| `assistant/tool、assistant/item` | 玩家、物品、发奖与交易等 MC 单行为 Tool，以及游戏物品名称索引 |
| `assistant/commerce` | 玩家目录权限、Saturn Cost 求值、短期报价和交易编排；不由 AgentEngine 持有 |
| `assistant/progression、assistant/signin` | 游戏线程上的 Evaluate 进度评估、离线奖励包筛选与独立的每日权益 / 签到归档维护 |
| `assistant/usage、data/usage` | 用量服务、独立 SavedData、AI/联网计量和不可变快照，不随 revoke 删除 |
| `module` | 功能契约、ModuleContext 安装依赖、ModuleManager、玩家权限、存储声明与生命周期 |
| `module/builtin` | 内置功能装配、平台指令、两端入口；子包按功能组织 Agent 工作流，BuiltinTools 声明共享工具键 |
| `module/builtin/storage` | 签到、系统空间、成就、交易、模块覆盖与常驻卡片固定记录的业务 DataStorage |
| `module/client` | 客户端模块契约、绑定/指令缓存、动态导航与工作台 |
| `data` | 公共状态和业务数据；按定义、存储、网络或资源加载职责分包 |
| `data/input、data/output、data/result` | 类型化工具/工作流参数、查询结果与卡片业务结果；搜索证据类型位于 Assistant Core |
| `data/store` | FileAgentStore、玩家记录、对话文件、业务回执模型与 AgentJournalDataStorage 实现 |
| `data/database、data/prompt` | 存档共享/玩家数据库、知识索引；提示词快照、占位符和 txt 重载监听器 |
| `data/module、data/catalog` | 模块定义、三类目录与 CommerceCatalog 注册表快照；SystemDefinition / LotteryPool 位于 data 根包 |
| `data/action、data/condition` | Saturn 扩展类型 |
| `data/card、data/card/client` | 公共 CardData/Builder/View/Update、动作和播报描述；客户端快照与统一动作控制器 |
| `screen/card、screen/card/node` | 卡片模板、节点 dispatch Codec、渲染、占位符和资源重载 |
| `screen、screen/gui` | 工作台、设置、用量界面与通知队列 |
| `speech/quest` | 任务口播格式化、模型整理和背景分类缓存，通过 Agent 上下文共用预算与计量 |
| `speech/tts、speech/asr` | 流式播放会话、音频缓存、可取消录音与用量统计 |
| Assistant Core `search` | Search / Fetch 协议、DeepSeek 客户端、逐请求生命周期、SearchGateway 用量信息及 SearchResearch 证据整理；System 模块负责授权和卡片 |
| `registry` | 静态和数据包注册表声明、按键/声音/协议注册项、客户端模块缓存与语音工厂 Map |
| `config` | Agent、模型、语义、客户端、语音与计费配置及 ConfigInstance |
| `command、command/client` | 两端指令装配与补全桥接，具体入口由模块声明 |
| `util、util/codec` | Codec/Schema、类型分派、HTTP/SSE 和其他通用工具 |
| `compat/ftb` | 检测依赖后才加载的 FTB 工具与事件。SVC 收音实现位于 Assistant Core。 |
| `event、network、network/payload` | 扩展事件、协议 3、Handler 与有界载荷 |

上表路径均相对于 `src/main/java/com/iafenvoy/system/`。Agent 与游戏接入代码处于同一主项目；详细依赖和生命周期见[包职责与数据流](architecture.md)。模块、工具和服务接口仍保留职责划分，工具使用稳定逻辑 ID，方便后续扩展业务。

注册项由 registry 类的 public static final 字段公开。静态 SERVER_MODULE 是 MapCodec 类型注册表；动态 SystemModule 配置来自世界的 system:system_module 注册表，server 字段按 type dispatch。ServerModule 与 ClientModule 的实现分文件，客户端 Map 仅由 SystemClientMod 初始化，公共注册表不再引用 ClientModule。数据包 client 字段只存 Identifier；客户端绑定缓存按 client ID 分组并关联配置 ID 列表。ToolModule、WorkflowModule、SharedModule、CoreModule 仍按接口划分服务端职责，SharedModule 不再继承 ClientModule。完整入口与生命周期见[功能模块化](feature-modules.md)和[注册表速查](registries.md)。

`AssistantServer` 负责组装引擎、安装模块、转发游戏事件及资源刷新；`AssistantPlayers` 管理连接与绑定流程，`AssistantBindings` 封装绑定事务和业务删除，ModuleManager 根据 ServerModule.runtime 创建 PlayerModule 并统一管理模块会话、事件、tick 和关闭；成就基线与派发由成就模块管理，`AssistantRequests` 管理类型化请求分派与回复，`AssistantUsage` 管理用量查询及计量队列。命令、网络和可选桥接通过 `players()`、`requests()`、`usage()` 调用对应服务；异步回复仍核对连接代次，模型计量仍由服务端主线程写入 SavedData。

AssistantServer 的 INSTANCE 随服务端加载创建、卸载清空并关闭，get(server) 保留对象身份检查；不使用服务器键 Map，也不挂入 MinecraftServer。FTB 状态由共享 FtbQuestRuntime 持有，ModuleContext.sharedRuntime 在本次安装范围按类型复用，ModuleManager 对共享实例只执行一次 validate/tick/close；事件监听随实例注销，未安装 FTB 时不加载可选类。

`AssistantClientState` 统一保存对话、待响应请求、服务端偏好与能力、当前交互结果，每次更新生成不可变快照。`AssistantClient` 只持有一个状态引用并处理导航、网络和语音等副作用；登出或成功撤销时替换为 `AssistantClientState.EMPTY`。界面刷新版本号独立递增，不随状态清空归零。

客户端缓存统一由 `ClientModuleCaches` 暴露：`BINDINGS` 直接持有页面声明和本地卡片动作，`COMMAND` 直接持有命令声明与编译树，原来的 Bindings / Registry 中转对象已删除。绑定缓存接入 Saturn RegistryCache 并协调两份数据：客户端入口提前注册，首次使用惰性装配，静态标签更新重建，退出同时清空；每轮只遍历模块一次，完成后冻结页面/动作集合并释放命令 Builder，异步补全按命令缓存版本排除旧结果。模块 register 应可重复执行，只声明贡献。玩家权限仍实时读取，已打开页面的 Document 不进入缓存；CardTemplates 仅负责资源 JSON 重载，与绑定缓存解耦。无定时或逐 tick 扫描，详见[客户端贡献](feature-modules.md#客户端贡献)。

## Codec 边界

SystemDataPackRegistries 通过 DataPackRegistryEvent 同时登记 system:system 和 system:system_module，两者均使用同一个数据/网络 Codec 同步。SystemDefinition 保存名称/介绍翻译键及模块引用；ModuleDefinition 的 Either 指向 Holder<SystemModule> 或 TagKey<SystemModule>，condition 使用 Saturn EntityCondition。模块配置文件为 data/<namespace>/system/system_module/<path>.json，server 通过 ServerModule.CODEC 分派，client 仅为本地实现 ID。系统仍按玩家绑定 ID 从 RegistryAccess 读取，不缓存跨世界快照。ModuleManager 以配置 ID 管理启停、运行时和权限，当前参数配置只在世界加载时读取，不是 /reload retained listener。手动覆盖仍由玩家 ModuleAccessDataStorage 保存，撤销删除业务数据但保留用量。

同一入口还登记服务端专用的 system:signin_reward、system:shop_offer、system:lottery_pool 三张原生数据包注册表，分别使用 SignInRewardEntry、ShopOfferEntry 和 LotteryPool 的 CODEC，不提供网络 Codec。模块的 rewards / offers / pools 使用 Saturn RegistryCodecs.keyOrTagList，在同步配置中只传 ResourceKey / TagKey，不要求客户端解析服务端 Cost 或全目录。三张目录注册表的条目在世界加载时读取，tag 由原版流程加载与重载。

`system:currency` 使用 CurrencyDefinition.DIRECT_CODEC 加载并同步币种名称、说明、图标和排序，不包含余额。经济模块的 WalletDataStorage 保存币种 ID 到整数余额，system:currency Cost 与 system:add_currency / system:currency 实体动作、条件均复用 Wallets 服务。游戏线程只做非阻塞内存事务，由 ModuleManager.flush 合并保存，详见[经济系统](economy.md)。

配置类各自声明 `FILE_NAME`、`CODEC` 和 `ConfigInstance<T> INSTANCE = ConfigInstance.of(...)`。容器首次初始化时从 `/defaults/<文件名>` 复制缺失的默认文件，再通过 Codec 读取；已有文件不覆盖，加载失败时记录错误并在内存中使用默认值。读取使用 `INSTANCE.get()`，提交不可变新值使用 `INSTANCE.set(next)`，实际变化由容器自动调用 `markDirty()`。若未来使用可变配置并原地修改，则必须显式调用 `INSTANCE.markDirty()`，不能绕过变更标记。

`ConfigReloader` 在资源重载时调用 `reloadAll()`，客户端/服务端 tick 与关闭事件调用 `saveAll()`，只保存有标记的配置。检查标记、保存及加载使用同一实例锁；保存失败恢复标记以便重试，重载前先保存已提交的改动。所有生效配置从对应 `config.file.XxxConfig.INSTANCE.get()` 直接读取；引擎、路由、模型客户端和成就桥接不缓存配置对象，构造函数也不传递全局配置，删除 `settings()` 转发链。

助手输入框的设置指令为 `/settings`，执行与补全共享各 `ClientModule` 贡献的本地指令表，仅在系统界面输入，不注册原版游戏命令。打开设置保留原页面与草稿，不发送服务端命令或模型请求。设置控件在 input/change/开关操作时提交本页配置，本地配置先 `INSTANCE.set(next)` 标记修改，再立即 `save()`；服务端偏好沿用请求及确认流程。TTS / ASR 允许先保存不完整凭据，完整参数在试听、合成或开始识别时校验；非法音量保留原值并提示错误，其他设置仍保存。语音页没有 JSON 导入、重新加载或手动保存按钮。TTS 队列只存文本和会话，启动播报时读取配置；模型与语音请求发出后保留该次调用的报文、供应商和计量信息，不因配置变化改写在途请求。模型连接地址、鉴权和请求体在配置实例锁内一起读取，网络请求在锁外执行。路由阈值、缓存容量和新条目 TTL 按当前配置读取；词法索引和组合语法在成功资源重载后一起替换，修改例句、语言和词表无需重启；模型并发信号量仍在启动时构建，修改并发容量后需重启。

`ConfigInstance.getConfigFolder()` 提供所有配置共用的根目录，配置实例和 TTS 缓存分别在其下拼接文件名及固定 `tts-cache` 子目录，不再维护额外的 `SystemConfig` 路径工具。

`AgentConfig` 只保留执行预算、并发、每日模型限额和时区；`ApiConfig` 管本进程凭据、服务声明和用途绑定，`ModelConfig` 只管模型连接和提供商参数，`SemanticConfig` 管本地路由，`AdvancementConfig` 管成就绑定，`StorageConfig` 管玩家文件的容量预算。对应文件为 `system-agent.json`、`system-api.json`、`system-model.json`、`system-semantic.json`、`system-advancements.json`、`system-storage.json`，均位于 `config/system/`。奖励、商品和奖池完全由数据包定义，不参与配置解析，不提供旧聚合配置自动迁移。

`CodecIO` 统一 JSON 文本边界与 Codec 编解码。`Conversation` 的 `history` 与 `requests` 都用 Saturn `CollectionCodecs` 的容错容器：逐项解码，解析错误或构造异常只丢弃该项并记日志，不接受部分值，编码仍严格执行；外层 `lenientOptionalFieldOf` 处理整个字段类型无效的情况；不迁移旧载荷。`history` 的一轮对话是 sealed `Message`，`role` 是唯一判别字段：`user` 存原文，`assistant` 直接嵌套 `AgentResult`（与 `requests` 相同），读取方按变体取值，不再各自解析 JSON 字符串；新增 role 只需加一个 record 和 dispatch 的一个分支。绑定、奖励、订单、写步骤、请求输入指纹等保持严格读取。配置使用不可变 record、`RecordCodecBuilder` 和 record getter，按字段以 `lenientOptionalFieldOf` 读取。范围与字段语义在子 Codec 校验，枚举及嵌套构造异常通过 `ConfigCodecs` 转为解析错误。配置中缺失、null、类型错误、无效枚举、越界值或嵌套 Codec 构造异常只回退该字段，其他有效配置保留；配置集合返回不可变快照，玩家文件仍使用 FileAgentStore 的原有 force/原子替换事务。

`AgentRequest` 表达聊天、模块调用、卡片按钮、控制请求和偏好，通过 `SystemRequestTypes` 向 `SystemRegistries.AGENT_REQUEST_TYPE` 登记 `StreamCodec`；对象的 `streamCodec()` 返回注册实例，根 `STREAM_CODEC` 按同步的注册表数字 ID 分派。`AgentResponse` 使用对应的正式注册表分派，已删除旧 `DispatchRegistry`；任务查询按 Tool 声明固定返回单个数据对象或 List，不使用多态结果注册表。两端载荷直接以 StreamCodec 编解码类型对象，不再先走 Codec；仅嵌套的持久化结构（`AgentResult`、`AgentAction`）仍复用其 Codec。JSON 只用于文本边界。模型路由返回值按 `capabilityId` 从本次可选模块的 Codec Map 分派，签到仅接收 SignInDecision，发送的玩家投影不包含其他在线玩家。ConversationMemory 使用有界、允许字段组成的对象投影：每个卡片通过 `CardData.memoryFact()` 描述自己的可指代实体，默认返回空，截断与数量上限集中在 `CardFact`，新增卡片类型无需改动中心注册表。

固定业务数据、配置、存档、模型与语音报文使用 Codec。JSON 只保留在动态 JSON Schema 与通用界面格式化边界；工具写入回执使用原版 Dynamic/PASSTHROUGH 保存暂不解释的结果，回放时由对应工具结果 Codec 解码，不在业务中按键取值。

配置容错只适用于已经解析成对象的合法 JSON；语法损坏、重复键、超出文件大小限制或文件不可读时记录错误，容器在内存中回退该配置的默认值，不自动覆盖坏文件。列表、映射及严格业务参数中的错误可使所属配置字段整体回退，其他顶层设置继续保留；不为奖励、事件和付款引用编造 ID。收费表无法确定单价的条目跳过并标为未估价，其余有效条目继续使用；整个收费表加载失败时使用空表，继续记用量但不估价。

## 网络约定

主注册类只负责载荷及处理器注册。C2S 由服务端 Handler 在主线程验证 UUID、从连接读取玩家并分派到服务端能力；S2C 由客户端 Handler 解码并分派到客户端状态或界面。客户端处理器通过 NeoForge 的客户端注册事件绑定，专用服务端不解析客户端界面类。连接代次、迟到回包防护、结果长度限制与用量权限检查保持原有规则。

Assistant Core 管理 Agent 请求、响应及连接代次。System 通过自己的频道和物品检索附件 Codec 接入，NeoForge 网络协议版本为 `7`。

| 载荷类 | 网络 ID |
| --- | --- |
| `AssistantChannel.Request` | `system:assistant_request_c2s` |
| `AssistantChannel.Response` | `system:assistant_response_s2c` |
| `TokenUsageRequestC2S` | `system:token_usage_request_c2s` |
| `TokenUsageResponseS2C` | `system:token_usage_response_s2c` |

客户端与服务端需一起更新。C2S 请求包含请求 UUID、`AgentRequest` 和可选的物品检索附件。S2C 通过 `AgentResponse` 的类型区分回复、HUD 通知、界面导航、绑定变更、状态与历史，操作不再占用请求 ID。导航可以携带关联请求 UUID，客户端先清除该请求的等待状态，再请求界面状态；用量载荷以独立 `open` 标志表示打开页面。无效或未知类型由载荷的流式解码阶段拒绝。当前项目未发布，不保留旧网络字段兼容。新增载荷时在 `network/payload` 定义带方向后缀的类型，在对应 Handler 增加处理方法，再由 `NetworkManager` 注册。

## 扩展模块

实现 `AgentModule<I, ExecutionContext, CardUpdate>`，通过 `inputCodec()` 提供已注册的 `MapCodec<I>`，另声明描述信息和 `List<ToolRegistry.Tool<?, ?, ExecutionContext>> tools()`；`execute` 直接接收动作对象。动作实现的 `codec()` 返回自己的 MapCodec。内置模块继承 `AbstractAgentModule<I>`：构造时只传 `SchemaMapCodec<I>`、描述和工具列表，注册 ID 与输入 Schema 从同一个 Codec 获取，工具白名单从列表生成，避免重复声明。模块是受信 Java 代码，Codec 不替代业务授权，也不是同 JVM 沙箱。

模块 ID 使用原版 `Identifier`：`Descriptor.id`、`AgentAction.id()` 及模块注册表的键均为该类型。先通过 DeferredRegister 向 `SystemResourceKeys.ACTION_TYPE` 登记动作 MapCodec，内置定义由 `SystemActionTypes` 提供。模块的 `inputCodec()` 和动作的 `codec()` 必须复用同一实例；引擎拒绝注册 ID 不一致或未注册的 Codec。无参数动作使用独立类型与 Codec，不能将同一个 EmptyInput Codec 注册为多个动作。配置和网络仍编码为 `namespace:path` 字符串。

每个 Tool 只负责一个行为，`ToolRegistry.Type<I, O>` 保存稳定 ID、参数 `MapCodec<I>` 和结果 `Codec<O>`，`Tool<I, O>` 保存写入、幂等、事件权限和单一 Handler。模块直接调用 `context.tool(type, stepId, typedInput)` 获得类型化结果；一个流程需要多个行为时使用模块的 `List.of(toolA, toolB)` 组合。同一模块配置内共享工具实例；不同配置可有同类型工具的不同处理器，调用时按配置 owner 选择。相同 ID 不同工具类型键仍被拒绝。

功能类型通过 DeferredRegister<MapCodec<? extends ServerModule>> 注册到 SystemResourceKeys.SERVER_MODULE，codec() 返回登记的 MapCodec；数据包在 system_module 注册表创建可配置实例。ModuleContext 每配置独立，保留当前 id() 与配置内工具缓存；AgentEngine 和模块注册表是构造器固定字段，通过 engine() / modules() 读取。其他服务共用按 ContextType<T> 索引的 Map，AssistantServer 逐项 put，模块 get 直接取得类型化对象。新增服务无需修改 ModuleContext；键按身份匹配，使用同一个公开常量。ModuleContextEvent 在游戏总线发布，位于内置服务注入之后、任何模块装配之前，供扩展同步添加服务。客户端在独立入口调用 SystemClientModules.register(id, instance)，数据包 client 引用该 ID。不同配置提供同一动作时，ModuleRegistry 和 ToolRegistry 按玩家启用的 owner 选择实现、保留当前流程的 owner 校验；命令、模型和语义契约仍按动作类型声明一次。SharedModule 仅提供公共平台 / 管理指令，CoreModule 表示必需基础设施。只有工作流的扩展仍可通过 AssistantRegistrationEvent 添加；详细契约见[功能模块化](feature-modules.md)。

`AgentAction.CODEC` 通过正式 `AssistantRegistries.ACTION_TYPE` 的 `byNameCodec().dispatch(...)` 按 `moduleId` 选择实例返回的 MapCodec；参数平铺为 `{"moduleId":"system:item_query","query":"stone"}`。`ModuleRegistry.call` 根据 Codec 注册 ID 定位当前服务器已安装模块并核对实例身份。指令、语义提取和按钮解码共用 `AgentAction.validate` 校验 Java 创建的动作；模型只接受当前可用目录中的动作。未安装模块、事件专用模块、`structuredOnly()` 模块不会成为模型可选能力。网络、配置和事件存档在边界使用 Codec，内部直接传 `AgentAction`，没有额外的 type/value 包装。

`AgentCodecs.strict` 在原版 Codec 基础上额外拒绝未知键和显式 null；精确整数 Codec 拒绝小数和溢出值，避免原版 `Codec.INT` 的截断行为影响索引。业务参数的缺省值由严格 `optionalFieldOf` 提供，类型错误不静默回退；配置字段统一使用 `lenientOptionalFieldOf` 回退默认值，两者互不影响。Codec 解析失败不接受部分结果。写工具回放要求指纹完全一致，再由对应工具的结果 Codec 恢复对象；不匹配时拒绝执行，不归一旧格式，也不重新执行已完成写操作。

### 助手背包和卡片槽位

完整版和简版都使用 AUI 容器。背包从上到下显示装备、副手及扩展槽位、主物品栏和快捷栏。服务端安装 Curios 时会注册可见的饰品槽和外观槽。槽位在打开菜单时绑定，Curios 增加槽位后可重新打开助手刷新布局。

- 在通用初始化阶段调用 `com.iafenvoy.system.api.BackpackSlots.register(id, provider)` 扩展背包。每次打开助手时，提供器收到 `ServerPlayer`，按返回顺序追加 `Entry(Component label, Slot slot)`。每次提供新建的原版 `Slot`，并绑定到实际存储。返回空列表表示当前玩家没有扩展槽位。扩展槽默认只接收普通容器操作。显式传入 `new BackpackSlots.Entry(label, slot, true)` 后，卡片 Shift 转移会在快捷栏和主物品栏之后尝试该槽位。
- 在通用初始化阶段调用 `com.iafenvoy.system.api.CardSlots.register(id, dataClass, provider)` 给 `CardData` 类型挂载原版 `Container`。提供器应返回当前玩家的存储，或返回 `null` 表示该玩家不可用。菜单打开期间需要保持容器与格数稳定。同类型卡片共用一个容器，槽位挂在该类型最新的可操作卡片上。第四个参数 `allowBackpackShift` 默认为 `false`，传入 `true` 后，如果该卡片是服务端发布且当前显示的最新卡片，背包 Shift 转移可以向其存入物品。目标不存在、拒收或已满时，剩余物品留在源槽。
- 系统空间卡片提供独立的 27 格手动储物区，随玩家保存，支持从背包 Shift 存入。待领取内容继续显示在卡片的条目区域。


### 客户端物品搜索附件

`AssistantChannel.Request` 在原请求之外携带可选的 `ItemSearchBatch` 二进制附件。客户端通过原版 `SearchTree<ItemStack>` 搜索名称与 tooltip，以 `ItemStackTemplate` 保留全部组件；每批最多 32 项、每堆叠 4 KiB、堆叠合计 24 KiB，最多扫描 256 个匹配项。服务端在正常限流链路内校验请求、游标、物品和组件，再签发玩家隔离的搜索引用；模型和按钮只携带引用及索引。生成商品、报价、付款继续服务端复核，不相信客户端价格或组件来源。引用与选择器由专门 Cache 保存并在退出／权限变化时清理。详见[客户端物品检索](item-search.md)。

`ItemSearchQuery.searchOffset()` 将物品游标与目录分页区分，抽奖以 `item_offset` 收集下一批候选、以 `offset` 翻奖池；奖池翻页保留搜索引用。`SpaceOutput.Entry.item` 仅在实际内容为物品时提供，客户端用这些真实堆叠建立独立的原版搜索树；图标不作为物品身份证明。空间取出只从服务端当前账本选择目标，候选未读完时不执行。`/recipe` 的名称检索复用物品查询工具及选择卡，原范围在继续检索和选择后保留。

### 调度、路由与执行职责

`ModuleRouting` 使用 Selection 区分 NORMAL、EXPLICIT_ONLY 和 STRUCTURED_ONLY。`explicitOnly()` 仍进入模型能力目录和返回值解码，目录中的 `explicitOnly: true` 要求模型只有在非常确信当前请求需要此能力时才选择，不确定则澄清；它不允许本地语义或意图缓存直接执行。`structuredOnly()` 才排除模型选择，保留已注册的明确指令、当前消息解析器和结构化按钮。执行入口分别核对模型可选性与本地语义可选性，避免相似度绕过高确信度要求。付款确认、实际抽奖与手动任务提交保留 structuredOnly，不因这次标记语义调整而开放模型自动执行。

- `AgentEngine` 提供统一入口，持有服务和玩家生命周期，并通过同一个 `execute` 校验模块权限、选择策略、执行流程、报告部分成功。
- `InteractiveExecutor` 管理每玩家一个交互请求、取消代次、请求指纹与结果回放；入队、初始化和写回都检查取消代次。
- `EventExecutor` 管理持久事件、规则授权、去重和恢复；恢复使用已保存策略、预算与工具回执。
- `ConversationService` 负责历史读取、清空和偏好修改，不重复实现执行或队列逻辑。
- `QuestNarration` 管理只读任务口播、短期同玩家并发约束、模型整理片段缓存及同批合并，不占用主聊天、不创建对话记录。`QuestBackgrounds` 按任务唯一 ID、语言和内容指纹持久化背景分类与文案（含无背景），使用共享数据库的 `system:quest_backgrounds` 表，不含玩家进度。FTB 的 `FtbQuestSpeech` 只提供主线程定义快照；卡片同步返回已有结构化段落，缓存未就绪时后台整理供后续卡片使用，不阻塞通知或重播当前消息；读取源复核当前权限，模型预算与客户端 session 边界见[语音合成](tts.md)。
- `TaskExecutor` 统一有界调度、队列满错误、关闭和 Future 收尾；关闭后未执行的任务也得到 `CANCELLED`。
- Core 的 `HybridRouter` 编排结构化调用 → 指令注册表/明确解析器 → 组合语法与参数契约 → 精确缓存/词法相似度 → 一次模型回退。每个模块通过 `ModuleRouting<I>` 提供自己的指令、DirectiveRouting、例句、参数提取和可选只读快捷入口。
- `ExecutionContext` 是执行权限、预算、模型与工具调用的共同入口。Module 组合流程，Tool 每次只执行一个行为。

`engine.start()` 校验模块策略和事件引用，随后冻结模块、工具、指令和语义注册信息。扩展必须在 `AssistantRegistrationEvent` 中完成注册；当前不支持运行中增删模块。管理员生命周期指令与客户端界面操作各留在对应端，Agent 能力通过统一注册表调用。模块命令只在系统输入框中解析，原版 `/system` 不转发任意文本，也不装配 Agent 节点。助手输入框通过状态快照取得候选，参数补全由专用 command_suggestions 请求读取私有 Agent 指令树，不需要为扩展修改客户端指令表。详细扩展示例见 [Agent 运行结构](agent-runtime.md)。

### 内置输入与输出

`data.input` 与 `data.output` 中每个类型独立成文件，直接导入后使用 `QuestDetailInput`、`PlayerSnapshotOutput` 等名称，不再通过聚合外类引用。输入使用带校验和 Schema 元数据的 MapCodec，输出使用 Codec；任务列表和名称搜索返回 `List<QuestBriefOutput>`，详情返回 `QuestOutput`，礼包返回 `StarterGiftOutput`。奖励入账参数 `RewardCreditInput` 归入输入包，物品直接使用原版 `ItemStackTemplate.CODEC`，奖励使用 `data.store.Reward.CODEC`；`Reward.ITEMS_CODEC` 与 `CONTENTS_CODEC` 分别接受 0～36 项，签到／商品至少一项产出。`contents` 复用 `SpaceContent` 分派，支持系统币、原版经验与 Saturn action，详见[奖励结果](rewards.md)。重载阶段不创建物品堆，运行时在游戏线程调用模板的 `create()`。

### 从 Codec 定义生成输入 schema

`SchemaCodecs.record((i, f) -> ...)` 继续使用原版 `RecordCodecBuilder`，在声明字段时同时记录 JSON Schema 元数据，返回可直接用于原版 dispatch 的 `SchemaMapCodec`。例如：

```java
public record Search(String query, int offset) {
    public static final SchemaMapCodec<Search> CODEC = SchemaCodecs.record((i, f) -> i.group(
            f.required("query", SchemaCodecs.STRING).forGetter(Search::query),
            f.optional("offset", SchemaCodecs.NON_NEGATIVE_INT, 0).forGetter(Search::offset)
    ).apply(i, Search::new));
}
```

`Search.CODEC.schema()` 返回包含 `type`、`properties`、`required`、`default`、非负数约束和 `additionalProperties: false` 的 schema。`SchemaCodecs.STRING`、`NON_NEGATIVE_INT`、`BOOL` 提供常用类型；确有业务依据时可用 `string(min, max)`、`intRange(min, max)` 指定范围。`matching` 同时提供正则校验与 `pattern`，`object` 和 `Value.listOf()` 支持嵌套对象与数组，`described` 为字段或对象补充说明。空参数使用 `SchemaCodecs.unit`。schema 只在定义时组装，不增加网络调用或依赖；路由器沿用模块描述入口读取生成结果，模块构造函数不再接收手写 schema。

这不是对任意原版 Codec 的反射反编译：原版没有通用结构访问接口，`xmap` 和 `validate` 也可能包含任意 Java 逻辑。`SchemaMapCodec` 的 `xmap`、`flatXmap`、`validate` 和生命周期包装保留已有结构元数据，但不会自动翻译额外谓词。例如任务选择器三选一仍在 Codec 中校验，并通过 `described` 向模型说明。接入外部 Codec 时可显式构造 `SchemaCodecs.Value(codec, schema)`，或用 `SchemaMapCodec(codec, schema)` 包装外部对象 Codec；该显式 schema 的准确性由扩展负责。生成结果用于提示模型，执行时仍以 Codec 和业务授权为准，不启用新的模型侧 structured-output 协议。

### 结果卡片与动作

AgentResult 不再继承 Saturn 的结果类型：`Result<T>` 在 Saturn 1.2 是 `sealed interface`，只允许它自己的 `SuccessResult` / `FailureResult` 实现，因此 AgentResult 自己持有 cards 字段，并由 Status 派生 `isSuccess()` / `isFailure()`。Status 为 SUCCEEDED/FAILED/PARTIALLY_SUCCEEDED，按稳定小写字符串编码，部分成功算失败，不能写成功缓存。CardUpdate 以 CardRef(UUID, revision) 标识一条消息，支持 SHOW、REPLACE、REMOVE；更新投递语义独立于业务成功状态。

公共 card 包定义 CardData、CardBuilder/CardView、CardButton/CardAction、CardContext 和 SpeechContent；不加载客户端、AUI、FTB 或服务端运行时。CardData 自己提供 MapCodec 和 buildCard，客户端调用后得到完整的模板、参数、主文案、按钮与播报。CardPresentation 负责本地翻译、CardText 延迟物品解析、通用模式和受控 callback，JSON 仅控制布局。仅一个纯文本节点且没有按钮或额外内容时显示为普通消息，文字带按钮继续作为卡片。

服务端 DTO 包含分页原查询词、目录版本、报价、领取引用及可操作状态，客户端不反查工作流或自行判断业务。CardAction.Server 发送动作 Identifier 和字符串参数，由 ModuleRouting.button 转成原类型化输入并校验，继续进入原 AgentModule/Tool。Local 由客户端控制器 Map 执行；labelKey 只用于显示与语音匹配。ClientCardBindings 和按标签推断行为的 notificationAction 已移除。

ClientCards 保存连接内最新消息、版本和活动状态，ServerCards 只保存已发布版本元数据，并在异步动作开始时预留版本。REPLACE 只修改同一 ID，不新入队或播报；REMOVE 停止该卡片的显示/语音，历史保留只读快照。通知不按时长或播报结束自动切换；WAIT 保留当前通知并禁用服务端操作，失败、请求超时和零卡片回复都完成等待。状态与历史独立响应，历史恢复不发包、不播报，不恢复旧引用的交互能力。

CardNode 在 screen/card/node 实现 codec/render/text/css，根 Codec 从正式 CARD_NODE_TYPE 按 type 分派；style 支持字符串或列表。Context 三表平铺且共享，items 直接绑定 List<ItemPreviewOutput>，不经 JSON 字符串传物品。通知正文 actions 只显示 BODY 按钮，FOOTER 仍由代码生成；任务列表通知每页 10 项，节点内本地翻页，查看详情后可返回原页。模板缺失使用 summary 和已有按钮回退，不显示原始 DTO。格式见[客户端 JSON 卡片](cards.md)，完整流程和 BuiltinTools 职责见[卡片数据流](card-flow-design.md)。

网络、历史和玩家存档的结果统一使用 AgentResult.CODEC，文本边界使用 CodecIO。协议为 3；项目未发布，不提供旧卡片、网络或开发存档迁移。CardData 的 Codec 始终共用且不引用可选模组类，FTB 真实工具与工作流仅在安装后加载。TTS/ASR 私人密钥和用量不上传服务端。

游戏访问继续通过受限主线程队列，禁止在主线程等待模型或工具 Future。扩展模块在 `routing()` 中声明 `ModuleRouting<I>`，由同一次模块注册自动建立指令与 `RoutingProfile`，参见 [轻量本地意图路由](semantic-routing.md)。

工具声明是否写入、是否幂等、是否允许事件主体调用。事件专用模块不进入聊天目录。可恢复写步骤使用稳定的 `stepId`；恢复重复执行模块入口时，已完成的写步骤按回执跳过。不要在工具分派之外产生隐藏副作用、调用模型或运行无限循环，Java 接口不能强制隔离恶意扩展。

## 独立策略

`AgentConfig.INSTANCE.get().policies()` 按模块 ID 覆盖整个 `ExecutionPolicy` 对象。路由单独用 `routingPolicy`，已消耗的模型调用与 tokens 转入被选模块；模块总期限从最初收到请求计时。

| 字段 | 含义 / 有效值 |
| --- | --- |
| `modelCalls` | 实际模型尝试数，非负整数 |
| `toolCalls` | 工具尝试数，非负整数 |
| `steps` | 模型/工具总步骤尝试，正整数 |
| `writeSteps` | 写工具尝试，非负整数 |
| `inputBytes` | 每次提示词+输入的 UTF-8 字节上限，正整数 |
| `outputTokens` | 每次最大输出，正整数 |
| `totalTokens` | 全任务保守输入字节估计+输出预留及实际用量差额，正整数 |
| `ttlMillis` | 从接受时起的任务期限，正整数 |
| `modelTimeoutMillis` | 单次模型期限，正整数且不超过任务期限 |
| `reactIterations` | 单个 ReAct 循环的模型决策轮数，含最终整理，非负整数；0 禁用，缺失 / 无效回退 3 |

预算由模块默认策略或管理员配置决定，不再给预算值另设任意硬上限。配置在 Codec 边界检查有效值，引擎和平台启动时不重复遍历校验相同字段；权限、重复 ID、业务引用、付款状态和执行预算仍在相应边界检查。配置字段继续使用 `lenientOptionalFieldOf`，错误字段回退默认值。

首批快速模块通常 0..2 次模型调用、14.5 秒，成就模块默认 5 分钟且确定性路径不调用模型。自定义模块可在自己的执行逻辑中做更多有界决策，不会改变快速模块策略。配置示例见 [examples/agent](../examples/agent)。

当前使用固定有界线程池：4 个交互工作者/32 等待槽、2 个事件工作者/64 槽、2 个维护工作者/32 槽；同玩家一个活动交互任务。模型并发还受全服信号量限制，队列容量与工作者数暂未配置化。平台主线程队列每 tick 尝试最多 16 项、2ms 调度预算，单项 API 无法被抢占；大型查询仍需观察并进一步拆片。

## 持久化与恢复

存档内的自管文件统一位于 `<存档>/system/`：`players/<UUID>.dat` 保存业务状态，`chat/<UUID>.dat` 保存对话与请求回放缓存，`database/shared.dat` 和 `database/players/<UUID>.dat` 保存共享及玩家独立数据库，`signin/<UUID>/<archiveScope>/<年>/<日期>.dat` 保存签到归档。所有数据文件均通过 `FileAccess.NBT_COMPRESSED` 与 Codec 读写为 GZIP 压缩 NBT；`store.lock` 是进程文件锁。原版 SavedData 继续由 Minecraft 管理，保留在 `data/system/`。

读取由 Saturn 自动识别 GZIP / 未压缩、标准 / 旧版省略根名称头部；新写入始终为 GZIP 加标准 NBT 头部。现有 `system/` 内的未压缩文件无需迁移，后续正常保存时改为压缩格式，不批量重写存档。

不同世界使用各自目录，原型只支持单进程本地文件系统：`AtomicFiles` 统一写同目录的 `<文件名>.tmp`、`force(true)` 后原子替换。文件系统不支持原子替换时拒绝写，不退化为不安全覆盖。业务文件与回放缓存的字节上限、日志两张表的条数与字节上限、对话保留条数与天数都来自 `config/system/system-storage.json`，默认业务 4MiB、缓存 32MiB、日志 768KiB（步骤回执）/256KiB（事件任务）；文件上限按实际压缩字节数计算，日志预算按每条记录的 GZIP NBT 编码大小累计，并被夹在业务文件预算之内，避免日志自己顶穿业务文件。上限在每次读写与回收时实时读取，修改后资源重载（`/reload`）即生效。缓存超限时按最早轮次淘汰，仍放不下则跳过本次缓存写入并记日志，不影响业务事务。没有 SQLite 或多服务器共享写入。

本次直接启用新目录和格式，不迁移、读取或删除旧的 `system-agent/`、`system-database/`。旧目录中的绑定、业务状态、聊天和知识库不会自动出现在新目录；`data/system/` 内的累计用量和管理员 AI 权限沿用现有记录。客户端 `config/system/` 的设置、私人语音用量和音频缓存不属于存档，本次不改变它们的位置或格式。

玩家文件按 NBT 二进制读取，文件句柄在解码前关闭，避免 Windows 下未释放的读取句柄阻止后续原子替换。读写、删除和目录枚举失败会在服务端记录操作、路径与异常原因，并通过带 cause 的 `AgentException(AgentFailure.STORAGE_UNAVAILABLE, cause)` 保留错误链；异常保存 Saturn `Failure`，客户端只接收其翻译键与可展示文本，不发送内部路径或堆栈。完整失败传递约定见[Agent 运行结构](agent-runtime.md)。

`CardUpdate` 按 `mode` 分派，SHOW / REPLACE 要求 `data`，REMOVE 只读取引用，避免缺少载荷时构造出无效的部分对象。读取玩家文件时自动丢弃无法解析的回放结果和助手历史卡片，保留有效结果及用户消息；清理后的内容随下一次正常保存落盘，无需手工删除玩家文件。恢复日志仅记录丢弃数量和必要的文件位置，不记录缓存正文。NBT 格式错误、业务 Codec 构造异常和编码异常统一归入存储错误；保留原文件，不自动创建空玩家覆盖，既有 `STORAGE_FULL` 等业务错误码继续保留。

长期 AI 用量使用服务器全局 SavedData，保存在 `<存档>/data/system/token_usage.dat`，不进入上述业务文件或玩家附件，也不随 revoke 清理。所有 AI 请求统一经过 `ModelGateway`，按 API 实际 usage 累计。TTS / ASR 由客户端使用私人凭据请求，用量按客户端账号 UUID 只存本机 `config/system/speech-usage/<UUID>.json`，费用读取客户端 `SpeechPricingConfig`。服务端没有语音上报消息、存储字段或快照字段；管理员全服视图只有 AI，个人语音面板跨服务器累计，协议为 3。详情见[用量统计](token-usage.md)。

业务文件包含每日签到、系统空间、业务操作回执、事件任务、成就状态及模块覆盖，各业务状态分属独立 DataStorage；对话与请求回放单独存放在 `chat/` 下，清空对话不影响业务唯一标记。配置不进入玩家文件；密钥始终来自服务端环境变量。请用宿主机权限保护存档、临时文件和备份。

数据包条目的持久化引用统一用 `PersistHolder<T>(id, value)`（`util`）：codec 把 value 的字段平铺在 `id` 旁边，数据包 JSON 与旧存档形状都不变；订单、系统空间交付、签到历史、回执和奖励卡片保存写入当时的 id 与取值，数据包后续被修改或删除都不会改写已落盘的内容。运行时读取注册表时用 `Holder<T>`（`CommerceCatalog`），只有落盘和跨线程传递才转成 `PersistHolder`。

签到由 `assistant.signin.SignIns` 共用运行时维护：玩家文件最多保留 32 条近期签到快照，登录及新签到入账前将较早的快照写入 `data.store.SignInArchive`。先写不可变归档再删除活动快照，新签到始终随玩家事务提交；失败重试校验已有归档一致性。完整奖励及每日去重均可从归档恢复，未领完、处理中或状态未知的空间权益继续保留；仅在归档存在且内容已取完时删除重复交付收据。`archiveScope` 隔离不同绑定代次，撤销系统会删除该玩家的签到归档。

`PlayerData` 顶层 `RecordCodecBuilder` 只保存版本、绑定与偏好、`DataStorageHolder<Identifier>` 和 `ModelQuota` 共 6 项；`Conversation` 由独立的聊天文件按同一事务写入，`copy()` 仍复制两份以保持读取快照一致。签到、系统空间、事件/操作回执、商城、成就状态和模块覆盖分别实现 Saturn `DataStorage`，由 ServerModule.storages 声明，内置 Codec 由 `SystemDataStorages` 注册，扩展 Codec 独立注册到 Saturn DATA_STORAGE_TYPE，并由 `DataStorageHolder.codec(Identifier.CODEC)` 分派；扩展模块可用自己的 DataStorage 避免继续扩大共享玩家记录。访问入口为 `ModuleData.get(data, SomeSystemModule.STORAGE)`，底层按 Holder 键和类型调用 `get` / `set`，与 DataStorage Codec 类型 ID 分开；复制必须隔离可变集合和其中的可变记录。玩家文件仍由 `AgentStore.update` 整体事务化写入，不属于玩家附件。对话历史和请求回放由 `Conversation` 管理，`Conversation.clear()` 统一清理并推进记忆代次；内部交付、事件、步骤回执和订单使用 `RecordCodecBuilder`。

成就规则与事件存档将完整动作保存在 `action` 字段中，动作内部按 moduleId 分派并平铺参数，避免与规则的 advancementId、事件任务的 ruleId 重名；事件授权只使用任务自身保存的 ruleId。结果、语音统计和 ASR 统计按当前 Codec 结构读取，不从旧记录猜测或回退字段。

## 绑定与撤销

`PlayerData.systems` 默认 `SystemBindings.EMPTY`，`bound()` 从集合推导，不再单独存储布尔状态。集合以不可变副本为后续多系统预留结构，当前 Codec 与授予入口最多允许一个 ID。管理员通过 `/system grant <系统ID> [玩家]` 或对自己的 `/system grant <系统ID>` 授予，类型从存档的数据包注册表补全并在服务层检查，再调用 `AssistantBindings.grant(UUID, systemId, initialize)`。事务锁内核对是否已有绑定：同 ID 返回已绑定，不同 ID 拒绝；只有新绑定落盘成功才发送绑定 HUD 消息，不自动打开界面、不清空记录。未绑定的交互任务与事件任务在读取或创建业务状态前被拒绝。MC 适配器在绑定时建立已完成成就基线，不补发绑定前的奖励。

ModuleAccess 在登录事务中取得绑定 ID，在主线程确认定义仍存在，再按该玩家选定的定义求值模块条件；`ModuleManager.system(uuid)` 暴露当前就绪系统，`has_system` 的可选 ID 参数也据此匹配。ClientState 同步当前系统 ID，客户端从同步数据包注册表读取对应翻译键和介绍；不使用全服固定默认定义。被移除的定义不会隐式改绑，恢复定义或显式撤销后可重新操作。业务账本目前仍按玩家保存，多系统的独立账本与同时运行逻辑尚未启用。

`AssistantBindings.clear(UUID, reset)` 通过 `engine.invalidatePlayer` 先切换玩家运行代次、取消交互并禁用事件规则；维护线程执行 AgentLifecycle.revoked 钩子，再由绑定服务删除玩家文件和对话缓存。交易服务自行清空报价，任务口播取消在途请求，数据库服务删除玩家独立库，FTB 适配器清理领取引用。成功回包会关闭系统界面并清空客户端会话；失败会报告真实错误。

业务任务和平台工具必须使用 `context.store()`；平台异步工作可在提交前获取 `engine.playerStore(UUID)`。这个受限视图会在实际事务锁内核对提交时的运行代次；撤销前的工具回调、事件回执与对话结果不能重建已删除数据。`context.check()` 同时拒绝失效代次，因此撤销后的排队游戏回调也不会执行。`engine.store()` 为受信平台的原始管理接口，不应在异步业务回调中绕过视图使用；第三方 Java 扩展仍不是沙箱。

服务器同时更换该玩家的回包代次，丢弃旧交互回复；事件通知和登录初始化另检查运行代次，重复初始化使用独立标记。删除失败时原运行任务仍被取消，客户端解除旧请求等待，但不声称清理成功。撤销不回滚已经发生的 MC 背包变化、FTB 进度或外部扣款；在途外部支付也可能晚于本地撤销结束，需由管理员确认后再使用这一测试重置操作。

`grant/revoke/reset [玩家]` 只允许 `COMMANDS_GAMEMASTER`；省略目标时使用执行者本人，显式目标必须为单个在线玩家。网络包和模型不能调用这些管理操作。`reset` 与 `revoke` 一样直接删除玩家文件，不尝试迁移无法解析的旧格式；它额外给出旧格式提示，完成后需要再次 `grant`。玩家数据格式仍为 1，新增布尔字段按默认值补齐。

交互任务不在崩溃后自动续推理，重新请求会校验业务回执。事件任务保存输入、模块版本、策略、累计预算和每个写步骤的稳定回执；重登后恢复 `QUEUED/RUNNING/WAITING`，原期限不刷新。删除或禁用规则后不会授权其旧任务。当前没有通用动态步骤图、租约多工作者协调、自动补偿或独立通知 outbox；恢复通过模块入口与写步骤回执实现。

成就监听使用已读取当前依赖源码确认的 `AdvancementEvent.AdvancementEarnEvent`。每玩家/规则/成就只触发一次；初次建立基线时已有成就不补奖。后续登录用当前完成状态查漏，无法还原撤销/重复历史。游戏事件与文件持久化之间仍可能漏事件，不承诺严格一次事件捕获。

默认成就模块可设置一个持久化 `featureId` 标记、记入固定奖励权益；`featureId` 当前仅为扩展模块可查询的解锁标记，没有旧版页面或数据包解锁机制。需要实际游戏行为时注册相应业务工具，不开放任意控制台命令。

## 商城与目录扩展

`data/catalog/CommerceCatalog` 从当前服务端 RegistryAccess 的三张目录注册表建立不可变业务快照；默认内容也放在 JAR 内 `data/system/system/signin_reward/`、`shop_offer/` 与 `lottery_pool/`，目录统一采用注册表的单数名称。CatalogReloadListener、目录文件扫描和逐 tick 发布逻辑已删除。原版负责资源优先级、条目 ID、Codec 加载与 tag，条目修改需重开世界 / 重启服务器；目录版本按服务端实例生成，不使用跨世界静态数据。提示词仍使用 retained reload listener 读取 txt。

签到、抽奖通过 CatalogModule 声明目录选项；固定商城通过 MergeableModule<ShopContribution> 和 ShopMergeRuntime.TYPE 进入通用合并组，组只注册一套工作流并初始化一次共享交易存储。catalogs.available(player) 仍仅合并已启用定义允许的条目，商城统一读取 ShopInventory，不保留另一条固定目录兜底。固定商品保留 Holder，重复引用合为一项并共用限购；非固定商品通过 ShopOffer 保留来源及版本，无需临时注册表条目。省略选项允许全表，空数组为空，三个内置定义仍使用各表的 #system:default；列表、候选、状态、报价和扣款共用受限视图。确认前复核可用性与商品版本，已支付权益不依赖来源继续启用。格式见[扩展配置](datapacks.md#模块目录可选项)，接口和生命周期见[模块合并](module-merging-design.md)。

AI 签到选择使用 `SignInDecision.Candidate`，仅携带请求内临时 ID、最多 80 字符的名称和最多 320 字符的内容摘要（最多 8 项），不序列化物品组件和 action。合格奖励按玩家 UUID 与日期固定打乱，最多生成 32 个候选；逐项使用 `ExecutionContext.fitsModelInput` 检查与 `model()` 相同的 UTF-8 序列化输入、提示词和剩余总预算，只发送能容纳的候选。服务端持有临时 ID 到完整奖励的映射，模型返回后仍校验候选、日期、玩家及目录条件；模型失败不随机发奖。

生效离线模式使用 `assistant.signin.OfflineSignIn`，通过 `CatalogAccess` 在游戏线程调用独立的 `PlayerProgression.estimate`：背包 / 装备 / 副手与可选已解锁配方静态产物去重，Evaluate 单件价值的向下经验 P90（可配 P95）形成区间，再按奖励包总价值筛选。非物品或未知价值包需声明 `offline_value`；样本不足时选允许范围内最低价值包，有样本但区间内为空时只向下找，不能突破价值上界或阶段硬性下界。`PlayerProgressionEvent` 提供阶段校准扩展，暂未安装具体阶段适配。`SignInCreditTool` 在入账前重新验证本地候选，在线分支保留外部服务门禁，两分支共用原有每日权益；详见[每日签到](sign-in.md)。

奖励和商品 ID 使用 `Identifier`，通过 `Identifier.CODEC` 解析；签到选择、报价请求和成就奖励引用保留该类型，只在搜索或对话摘要等文本边界转换。商品与奖池直接保存 `List<Cost>`，通过 Saturn `Cost.LIST_CODEC` 按注册类型分派；目录由原生注册表加载流程提供 RegistryOps，支持资源 Cost 的动态注册表引用。`CommerceCatalog.Price` 仅保存求值后的物品图标和文字组件，供客户端及订单快照使用，不含可执行费用。展示通过 `CostTarget.display(transaction.amount())` 多态生成 `CostDisplay`，由各个 Target 负责物品、资源或币种的展示；`CommerceCosts` 只转换和汇总，不按目标类型分支，也不重新求值。

`system:shop` 分页浏览、`system:shop_quote` 生成预览、`system:shop_purchase` 处理独立确认，后者拒绝模型路由直接进入。支付内容只来自服务端签发的 `CommerceQuotes`，绑定玩家、操作类型与目录版本；订单按报价 ID 持久化，清空对话不删除订单。`ShopPurchaseTool` 与 `LotteryDrawTool` 各自只负责一种确认行为，通过同一 `CommerceTransactions` 预留 `CommerceOrder` 与锁定的系统空间权益，再进入受限主线程队列验证模板并扣除材料，最后在同一玩家事务中完成订单并解锁权益。扣款失败与结果未知分别记录；未知订单不自动重试，权益保持锁定。`Purchase.order` 保存操作类型、来源、价格及完整奖励快照；没有迁移旧 `Purchase.offer` 的兼容逻辑，开发存档若无法解析，使用 `/system reset [玩家]` 后重新授予。

`system:lottery` 浏览奖池、`system:lottery_preview` 分页展示奖品权重并签发确认、`system:lottery_draw` 只接受结构化确认。浏览与预览声明指令及语义 profile；实际抽奖不进入模型能力目录。`LotteryPool` 通过 JDK `ThreadLocalRandom.nextLong(totalWeight)` 选择一个奖励，结果在支付前存入订单；整个奖池的物品模板在扣款前创建验证，避免错误奖品改变成功抽奖的概率。待支付或支付未知权益不进入系统空间奖励展示，仅返回订单状态；完成后重复确认返回原回执。

`LotteryPool.draw_counts/pity/draw_limit/cooldown` 定义可选抽数、硬保底、按周期限额及冷却。`entries[].max_wins` 为每玩家／奖池／奖励 ID 的非负整数获取上限，0 表示不限次数。成功结算的逐奖励命中次数保存在 `LotteryProgress.wins`，连抽先按本组累计次数筛选候选，达到上限后移除；有限奖励的剩余次数总和不足时扣款前拒绝，保底目标耗尽后暂停。旧存档通过 `lotteryCountsReady` 标记在存储线程一次性补齐活动与归档订单的实际逐抽次数，重叠订单按 ID 去重。`LotteryRolls` 在同一玩家预留事务内逐抽计算，并连同完整原奖励、保底标记及结算后的未命中次数存入 `CommerceOrder.lottery`；合并相同 `SpaceContent` 后只创建一份空间权益。普通奖励定义仍限 36 项物品 / 36 项通用内容，结算快照使用 `Reward.SNAPSHOT_CODEC` 支持最多 4096 种合并内容，数量溢出或超容量在付款前拒绝。Cost 绑定金额乘以抽数，不重复执行公式。只有成功结算或管理员确认已支付时，才提交 `CommerceDataStorage.lotteryProgress` 并启动冷却；未知付款继续占用实际抽数，阻止同池后续订单，避免旧保底状态被越过。归档计数按抽数加权，旧单抽仍按一次读取。`system:lottery_history` 是只读工作流，只取当前玩家的记录；列表和逐抽详情分开加载，每批最多 20 条，归档用轻量时间索引避免逐页解码全部文件。规则与配置变更语义见[抽奖文档](lottery.md)。

奖池浏览只发送一张 `LotteryCatalogOutput` 卡片：单元格携带奖池名与最多 2 件最稀有奖品的公开模板，点击格子才展开该奖池的 `system:lottery_preview`（沿用 `pool.<下标>` 服务端按钮，参数含目录版本），报价仍只在实际打开时求值。目录每批最多 128 个奖池，详情卡片 `LotteryPoolOutput.prizes` 每批通过 Codec 携带最多 64 个公开奖励模板、权重及个人当前候选总权重；`offset` 和总数生成独立的 BODY / REPLACE 翻批按钮，已有网格继续在批内本地分页。目录标明初始概率；详情按全池剩余候选计算基础概率，达到获取上限的条目显示为 0%，不按当前页重新归一化。货架与 tooltip 由同一份数据生成；`lottery_prize` 卡片类型保留给旧历史，不再逐奖品发送。预览不会生成抽奖结果、扣款或调用模型。单物品消耗统一由 `AssistantItems` 渲染，免费、资源及其他 Cost 使用文字；签到候选的物品卡片保留所属奖励包名称。

商城 / 抽奖模块共用只读 `CommercePreviewTool`，由 `CommerceTransactions.preview` 在游戏线程按目录 ID 获取可信费用并生成 `CommerceCosts.Prepared`。Cost 只定价一次，短期报价保留绑定玩家实体、支付目标及金额的 Saturn `CostPayment`；确认沿用该账单，掉线 / 重生导致实体更换时拒绝旧账单。`CostContext` 包含 `origin=system:shop` / `system:lottery` 和 `system:source`，扩展 Cost 可读取。支付统一走 Saturn Cost；System 自有钱包通过 system:currency 扩展费用类型接入，Saturn 资源仍可单独使用 saturn:resource，不混用两种余额。

`Prepared` 用 `Optional<Failure>` 表达定价拒绝（空即成功），展示价格单独作为字段持有——定价失败时预览仍需显示价格与失败说明，因此价格不能塞进「成败」里。对外以 `getData()` 读取展示价格、以 `isSuccess()` 判断是否可生成报价、以 `failure()` 读取拒绝原因；资源名由 `Failure.resource()` 提供（构造时会用 `withResource` 带上失败资源）。失败说明在创建不可变价格快照前加入，并由 `Failure.message(failedResource)` 格式化；账单、支付玩家及扣款跟踪留在服务端，不进入客户端快照。客户端 DTO 中的 `available` 仅是上述成功状态的投影。

支付全部通过 Saturn 的 `test()` / `pay()` 执行。当前依赖会在实际扣款出错后继续其他费用并可能返回成功，因此 `CommerceCosts` 包装绑定事务，额外追踪每项真实扣款的失败与异常；一旦出现部分 / 不确定扣款，订单和权益保持 `PAYMENT_UNKNOWN`，不发奖、不自动重试。Saturn 不统一预留重复 / 重叠费用，不保证跨费用回滚，数据包应合并同一种需求。扩展 Cost 必须遵守 `prepare`、`execute(true)` 只读的契约。

活动订单、系统空间各最多 4096 条，文件总体 4MiB。`CommerceTransactions.compact` 在登录恢复和预留订单时检查归档，账本达到 128 条则将较早的已结清记录写入 `data.store.CommerceArchive`，保留最新 64 条可归档订单；未领取、进行中和未知记录不删除。完整压缩 NBT 位于 `<存档>/system/commerce/`，玩家账本 `archivedCounts` 保留累计和最近 35 天精确时间戳用于限购。先写归档再提交玩家事务，重试校验已有归档，删除订单与累计计数在同一事务内完成。`archiveScope` 为每代账本隔离旧异步 I/O；撤销同时删除玩家归档。`command.CommerceCommands` 注册管理员 `list/show/archive/resolve`；`resolve` 只核对待定付款，记录审计信息，解锁原奖励或关闭订单，不重扣、不重抽、不退款。历史确认 / 领取先查活动记录再查当前代次归档，保留幂等行为。规则见[订单维护](commerce-orders.md)。材料匹配与扣除由 Saturn Cost 执行，普通物品 ID 可能消耗带自定义组件的同类物品，范围为玩家 Inventory。订单只保存展示价格与完整奖励快照，不序列化绑定的 CostPayment 或恢复后自动扣款。崩溃时 MC 存档与外部文件无法统一提交，人工核对窗口仍存在；旧价格存档不迁移，必要时用 `/system reset [玩家]` 清理开发数据。

## FTB 适配与边界

任务已抽出 [Quest／QuestProvider 通用接口](quests.md)。公共工具使用 quest.*，QuestService 汇总启用来源并分派详情、提交和领奖；FTBQ 原生行为在 FtbQuestProvider，说明书检索在 FtbQuestGuides。编号缓存属于通用层，FTBQ 通过任务摘要 revision 在操作前复核队伍和原生对象变化。


FTB 的安全模块定义始终注册，`QuestSystemModule.available()` 在内部检查 `ModList.get().isLoaded("ftbquests")`；ModuleManager、指令装配与存储枚举先过滤不可用定义，只有依赖存在才反射加载 `FtbQuestAdapter`。公共 DTO 和存储 Codec 的登记不随依赖改变，保留数据包与存档解析所需类型。适配器内部直接调用 Java API，反射只用于隔离加载，业务不走 MCP 传输。先检查 `ServerQuestFile.exists()`，再访问不可空的 `getInstance()`。

读取 Tool 各自返回固定类型，FTB 原生 `Quest` 和 `TeamData` 只在游戏线程内使用，对外返回可序列化的数据快照：

| Tool | 参数 | 固定返回类型 |
| --- | --- | --- |
| `quest.query` | `QuestQueryInput`：关键词、是否只看可领奖 | `List<QuestBriefOutput>` |
| `quest.find` | `QuestFindInput`：任务名或 ID，精确匹配优先 | `List<QuestBriefOutput>` |
| `quest.detail` | `QuestDetailInput`：已知 ID 或上次列表编号、详情分页偏移 | `QuestOutput` |
| `quest.starter_gifts` | `EmptyInput` | `StarterGiftOutput` |

`QuestDetailModule` 将名称输入先交给 `quest.find`；无匹配或多匹配显示候选列表，单匹配再按 ID 读取详情。唯一匹配直接打开详情，不替换玩家原先看到的编号列表；ID/编号查询不存在或不可查看时返回业务错误，不切换结果类型。详情的 `starterGift` 标记由兼容层分类，Module 遇到礼包后调用共享的 `quest.starter_gifts` 工具展示全部可领取礼包，不让详情 Tool 返回礼包对象。这些只读组合最多调用 3 次本地工具，不增加模型调用；礼包工具实例与独立礼包查询模块复用。

查询包含已完成但仍可领奖励的任务。任务列表一次返回全部匹配简表并连续编号，查询与名称候选不再携带列表分页偏移；详情保留每页 4 个奖励、每个自选奖励 8 个选项；更多奖励和选项由独立按钮继续读取。领取引用为随机短期令牌，绑定玩家、队伍、任务/奖励对象、完成时间、自选表版本，2 分钟失效；重启、换队或变化后重新查询。读取回执不以模型文字认定成功。26.1.2 普通奖励使用原生 `TeamData.claimReward`；自选路径校验索引，按目标版本 `ClaimChoiceRewardMessage` 先成功标记外层奖励，再调用候选奖励的 `claim`。此版本 `Reward.claim` 返回 void，没有 `tryClaim`，不能沿用 1.21.1 的布尔成功判断；最终检查原生已领取状态，不对第三方实际交付作独立保证。

任务列表在完整界面使用限高滚动区域，通知以每页 10 项的本地控件翻页，保留原固定宽度和高度上限；不创建服务端列表翻页动作。S2C 回复使用 trusted Codec 和 NeoForge 的大包拆分，不再受旧的 60000 字符回复拦截；C2S 仍使用受限解码。玩家文件容量不足时先按整轮淘汰对话及回放缓存，业务记录不参与淘汰。

`FtbQuestAdapter.install` 同时安装 `FtbQuestNotifications` 的进程级监听器，仍只有检测到可选依赖后才加载；其服务端快照按 `MinecraftServer` 隔离，停止时移除。26.1.2 使用 NeoForge 总线的 `FTBQuestsEvent.QuestProgress / TaskProgress / ChapterProgress / FileProgress`，以 `ProgressType.COMPLETED` 识别完成；`FTBQuestsEvent.ClearFileCache` 重建基线并使说明书快照失效，按事件中的 `ServerQuestFile` 隔离服务端。

FTB 没有专门的解锁事件。按队伍保存可见且 `canStartTasks` 的任务 ID 集合，收到进度事件后标记 dirty，在服务器 tick 结束时合并比较；完成提示按事件顺序先发送；新增且未完成的普通任务仅一项时直接发送 QuestOutput 详情，播报使用 unlocked 事件；多项时按章节/任务顺序合并成一条 QuestUnlockedOutput 列表通知，每位接收者每批至多一条，礼包仍先使用独立汇总。解锁列表复用 QuestList 的按任务 ID 查看按钮和 quest_list 模板，以 unlock_notice 隐藏编号及主动查询提示，不改最近查询缓存；摘要和播报仅提示数量。通知使用通用 grid 的 columns × max_row 容量，本地翻页不发请求；详情点击后按原入口查询，PUSH 保留来源视图与 CardUiState，返回恢复原页，底部确定结束整个窗口。完成通知仍每个任务独立发送。保留已完成但可推进的 ID 作为基线，避免普通重置直接冒充新解锁；每 20 tick 再扫描一次，以覆盖没有进度事件的锁定、重置与重复任务冷却变化。锁定切换、换队和任务文件 cache clear 重载只重建基线，不批量播报已有任务。只有新绑定成功会在 `AssistantPlayers` 标记一次待发送引导，绑定消息先发送，等登录基线就绪且队伍可用后由 FTB tick 消费该标记，依次发送可领取的新手礼包和普通任务概览（总数及前三项）；缺少内容时跳过。概览不生成列表编号，点击“查看任务”才重新执行完整列表查询。普通登录及重复授予不创建标记，登出、撤销或重置清除未发送标记，文件重载不重复引导；撤销后新绑定可再次触发。FTB 明确关闭通知的进度批次静默更新基线，隐藏章节与不可见任务不发送。

`FtbQuestText` 统一按 `ServerPlayer.clientInformation().language()` 读取 FTB 翻译，使用原生缺译回退；不改动全局 file locale 或缓存。列表、名称搜索、详情、提交、通知和播报共用此入口，无标题任务回退到第一个目标的本地化标题。JSON Component 使用原版服务端安全的 `ComponentSerialization.CODEC` 与注册表 JsonOps 解码，解析失败保留原文字面量，§ / & 交给 LegacyText，背景整理输入去除格式码；隐藏描述仍按 FTB 完成条件处理。根因、实际整合包样例与 26.1.2 同步记录见 [跨版本修复记录](ftb-quests-porting.md)。

`FtbQuestReader` 是独立的只读任务入口，按当前 `ServerQuestFile` 与 `TeamData` 创建并在服务端线程使用，不缓存进度。`stream(Predicate<Quest>)` 统一章节遍历、可见性和介绍任务过滤，其余类型可组合谓词扩展；查询、详情、播报、礼包和通知共用这里的读取判定。无任务或全部为原生 `CheckmarkTask` 且无奖励的任务视为介绍任务，系统不读取，也不修改其进度或绕过它作为前置时的依赖。至少有一个原生勾选目标且全部目标均为勾选、不可重复、至少一项非空原生物品奖励时，允许附带原生经验 / 等级奖励，所有奖励均须非隐藏，识别为新手礼包。使用精确类匹配，仅经验、混合目标、命令 / 自选 / 随机 / 第三方奖励及重复任务保留普通处理，不按任务名称猜测。

读取视图分别为 `active(player)`（可见、已解锁、可推进、未完成，排除队伍锁定和玩家暂停）、`unfinishedStarterGifts()`（所有可见但未完成的礼包，包含尚未解锁项）、`availableStarterGifts(player)`（现在可领取的礼包，包含已完成但尚未领取的礼包）、`claimable(player)`（有可领奖励的任务）、`manualSubmission(player)`（当前可执行且包含手动目标的任务）和 `submittable(player)`（存在未完成、受支持且顺序允许的直接提交目标）。`QuestQueryInput.view` 使用 ACTIVE / CLAIMABLE / SUBMITTABLE 枚举，分别连接三个公开查询视图，schema 和模型能力说明同步包含该选项；指令 `/submittable [query]` 和任务页按钮直接查询，不调用 AI。`find(player, name)` 按玩家语言的标题或十六进制 ID 精确优先匹配，完整列表快照与玩家编号仍由 `FtbQuestAccess` 管理。通知单独使用 `notificationBaseline()` 保留已完成且可推进的任务，避免重置被当作新解锁。

FTB 没有通用的服务端“需要手动提交”字段；`requiresManualSubmission(quest)` 对全部目标执行 `anyMatch`，任意一个原生手动目标就将整个任务归入手动提交，包括可选目标或已完成的手动目标。按实际配置区分消耗物品、仅任务界面物品、勾选、经验及仅启用按钮且不自动检查的自定义任务；未适配的资源目标保守交给 FTB 专用输入。类型判定不加载 `TaskClient`，也不把“没有 tick 自动检查”的击杀、观察等目标误当成手动任务。显式提交只遍历 `submittableTasks(quest)` 中支持直接调用的原生目标：消耗物品、勾选、经验和手动自定义按钮；仅任务界面、流体、能量与未知资源目标仍在 FTB 中操作，查询和通知不触发提交。

`canComplete(player, team, quest)` 判断全部剩余目标均为原生 `CheckmarkTask`；`canSubmit` 检查可执行状态和至少一个支持直接调用的未完成、顺序允许目标。`submissionAction` 返回公共枚举 `QuestSubmission.NONE / CHECKMARK / SUBMIT`，详情和通知都保存该快照，枚举统一构建“完成此任务”或“提交任务”按钮。查询不模拟提交，不预扣资源，也不承诺材料足够或自定义检查成功；原生接口决定部分提交及实际进度。勾选动作携带 `QuestSubmitInput.checkmarkOnly=true`，真正执行时重查仅剩勾选目标，避免旧按钮提交新增加的资源目标；普通提交在循环中重新检查每个目标的完成和顺序条件。依赖、暂停、重复任务代次和完成通知合并仍沿用原链路。按钮不会自动执行，也不改变介绍任务与新手礼包分类。当前网络协议为 `3`，任务列表没有分页偏移，Tool 直接返回完整简表 List，Module 再包装为 `QuestList` 卡片。

新手礼包详情使用 `StarterGiftOutput.gifts` 汇总全部当前可领取的匹配任务；每组只同步内部任务 ID、领取引用与可选错误，整体 items / icons 保存合计后的物品及经验 / 等级预览，界面和播报不显示任务名或章节。`StarterGiftQueryModule` 与只读 Tool 负责刷新完整列表，领取模块只接受可信按钮携带的 `StarterGiftInput.claimRefs`，不参与自由模型路由。礼包领取引用绑定玩家、队伍、原任务/奖励对象及完成时间，同一连接内保留供聊天历史使用；登出、撤销或任务模块停止时清理。普通任务奖励仍为两分钟引用。显式批量领取先校验引用归属，再逐组核对解锁、暂停、可见和奖励阻止状态，在 `withPlayerContext` 内执行原生勾选提交，并通过 `TeamData.claimReward` 领取原奖励；不消耗物品或经验。成功项从列表移除，失败项保留错误与可用动作；回包仅静默更新状态和原礼包列表，不新建成功通知、对话记录或播报，全部领取后继续下一条通知。任务顺序、自动领取和队伍奖励语义沿用 FTB；不新建签到/系统空间权益，不重复推送礼包任务的普通完成消息。

明确提交完成的普通任务与 FTB 原生完成事件合并到同一队伍、任务 ID 的当批完成项；提交回包仅结束请求，不再追加“已提交”或“进度更新”通知。未完成时才返回实际进度是否变化。`AgentResult.silent()` 统一标记这两类静默回包，客户端更新请求与礼包状态，历史不新增空白结果；写步骤与请求回放仍保留。新增礼包列表输入和丰富任务通知载荷后，当前网络协议统一为 `3`，客户端与服务端需同步更新。

通知接收者为已完成系统绑定初始化的在线队员。`AssistantPlayers.notificationsEnabled` 复用服务端已完成登录基线作为绑定缓存，不在 tick 中读取玩家文件；发送前重新核对原玩家实例、连接代次、绑定运行代次及当前队伍。新加入或刚绑定的成员不接收加入前的解锁差异，离线队伍不保留积压。单队同 tick 最多保留 256 个不同完成项，客户端仍使用 32 个等待槽的限长 HUD 队列；大批量管理操作不承诺无限保留通知。消息由 `notifyEvent` 直接以 `event` 回包进入队列，没有模型请求、Agent 写任务或新奖励副作用；详情按钮继续走既有授权查询。通知没有独立持久化 outbox，不补播停机或离线期间的历史。FTB 原生 toast 不拦截。

完成通知在发送时按接收玩家的可领奖励生成操作，与详情共用 `FtbQuestAccess.reference`。仅一项普通奖励可直接复用 `quest_claim`，多项或自选奖励先走 `quest_detail` 供选择；没有可领奖励则只保留详情。事件到达本身不发奖，领取时仍校验引用期限、玩家/队伍和对象版本。可选模块安装时把共用的访问对象按服务器传给通知桥接，停服时清理。

非物品目标和奖励共用 `FtbQuestPreviews`，仅同步 `QuestIconOutput` 的类型 ID、文字、数量 / 进度和提示行；任务详情 / 提交结果、通知、礼包和自选项使用同一 `system:icons` 节点。客户端从 FTB 类型表获取原生图标供应器，不在服务端调用 Icon API，适配器只在安装依赖且首次渲染时反射加载。原生 tooltip 在现有物品 tooltip pass 中显示，绘制沿用 AUI pose、clip 与透明度合成。参见[卡片图标](cards.md#任务与奖励类型图标)及[26.1.2 同步记录](ftb-quests-porting.md)。

物品参数由 `CardData.buildCard()` 填入公共 `CardContext.Builder`，JSON 的 items 节点选择来源、分组标题和说明，再交给客户端 `AssistantItems` 共享绘制，卡片、当前回复和通知使用同一个 AUI `Item` 组件及共享 CSS。物品数据来自已解码的业务对象，不扫描 JSON 或模型文字；新类型在自己的 `buildCard()` 中扩展。`ItemPreviewOutput` 使用 `RecordCodecBuilder` 保存物品模板与数量文本，`QuestChoiceOutput` 保存候选名称与预览；只有隔离的 FTB 适配器访问 `ItemReward`，核心载荷及客户端不引用可选模组类。FTB 使用数量 1 的模板保留组件，再用 `getButtonText()` 展示真实配置数量/随机范围，不构造超出模板范围的物品，也不改动 FTB 原始栈。客户端在渲染阶段创建实际栈；原版 tooltip 接收该栈，保留物品 tooltip 组件和模组事件。详见[界面与本地化](ui-localization.md)。

客户端 `AssistantRecognition.Session` 通过 `BooleanSupplier` 接收所属 UI 的有效性判断，供输入界面与 HUD 通知共用录音、网络与计量；最终回调同时核对原连接。`AssistantRecognitionKeys` 优先将按住说话交给当前可见通知，再交给主输入界面。通知将按钮本地化键与回调分离，用共用 `LexicalIndex` 缓存固定例句向量；未命中时进入主聊天路由。资源包定义、匹配门槛和生命周期见[语音识别](asr.md)与[轻量路由](semantic-routing.md)。

## FTB 本地说明书索引

`QuestGuideModule` 提供 `system:quest_guide` 动作、guide / 说明书 / 查说明 指令及一个只读 `quest.guide` Tool。FtbQuestKnowledge 在服务端线程缓存勾选 / 无目标且不是礼包的各语言静态正文，FtbQuestGuides 每次只计算授权 ID 并在返回前复核原文。AgentDatabase 将原文保存在共享库的 `system:ftb_guides` 表，KnowledgeIndex 复用 LexicalIndex 构建内存稀疏 TF-IDF；权限不写入数据库。FTB 原生清缓存事件或 `/system ftb reload` 使快照失效，手动指令后台重建索引。

AssistantServer 统一拥有 AgentDatabases：`<存档>/system/database/shared.dat` 为共享库，`players/<UUID>.dat` 为按需创建的独立库，均使用 GZIP 压缩 NBT。两者使用相同的命名空间 DatabaseTable 和 Codec API，任务背景不再单独写文件。读写与索引构建在后台，查询排序使用不可变索引；revoke / reset 删除私有库，关闭服务端释放全部句柄。玩家事务与累计用量保持各自所有权，详细边界见 [分层本地数据库](databases.md)。

返回前重新核对连接 / 执行上下文、任务文件、队伍、语言、可见性和当前正文；intro 只在知识视图读取，不改变进行中 / 礼包 / 完成行为。QuestGuideOutput 直接展示片段和原文，任务页与 guide 指令不调用 embedding / LLM。FtbQuestAdapter 通过 ModuleContext 导出同一个 quest.guide Tool，供核心 QuestionModule 在授权后复用；普通知识问答可用模型整理片段，再查询一次以复核。两个入口都不自动提交任务。方法、限制和文件说明见 [本地说明书检索](quest-guides.md)。

## 当前语义增强与其余限制

本地路由由 Core 的组合语法、参数契约和纯 Java 词法匹配构成，默认新配置 ENFORCE；已有配置的 OFF 保留。18 个只读查询模块已声明 DirectiveRouting，词典、概念权重和中英语法使用 `data/system/assistant_core/routing_lexicon` 与 `routing_grammar`，scope 为 `system:assistant`。语法按当前请求绑定参数并验证完整文本，歧义或解析限额不会转成模糊自动执行；未命中语法时保留少量领域同义词、字词及相邻特征、TF-IDF 余弦相似度与覆盖率。没有模型运行库、外部词典或向量服务。不确定时依所选模式调用模型或返回选项卡。注册声明、模块工具声明和执行层共同限制只读直达，自动路由不会绕过商城确认。详见 [轻量本地意图路由](semantic-routing.md) 与 [选型依据和后续计划](semantic-routing-plan.md)。

执行成功的部分 LLM 只读意图可按玩家短期精确缓存，只保存模块 ID，当前参数仍重新解析，动态数据每次查询。JDK 有界 LRU/TTL 替代 Caffeine，关闭保存不读写此缓存。语言从 Minecraft `player.clientInformation().language()` 读取，执行上下文冻结后为每次模型调用注入 `requestContext.playerLanguage`。清空记忆、偏好变化、撤销与掉线清理对应缓存作用域，旧任务不得回填。旧 ONNX 字段和阈值不再读取，也不再需要模型目录或 JVM native 参数。

本地索引由可信模块声明和服务端数据包构建，查询在原有交互工作线程执行，不增加 native 线程池或网络请求。词表、语法、例句、索引语言及启动时 OFF 的切换支持 `/reload`，成功安装资源后一起替换不可变索引快照并隔离旧版缓存；模块注册变化仍需重启。模式、匹配阈值、缓存容量和新条目 TTL 直接读取配置实例。全量大小检查覆盖 System 内嵌资源及库，Minecraft、NeoForge 和原有 UI 依赖另计。

原设计稿是目标，不应把所有章节都当作已经实现。当前未包含：完整配方/整合包加工链规划、任意他人私有资料查询、多助手/多会话、模型摘要、逐模块可配置公平权重/重试、模型供应商故障熔断、事件热重载、数据库迁移、严格一次背包交付、完整观测后端与 MCP 端点。通用的有界只读工具循环已实现，见 [ReAct 循环](agent-react.md)。

本轮验证仅为编译、打包与静态检查；没有实际调用模型服务、启动客户端/服务端或验证游戏内布局/领奖。

## 知识问答与联网搜索实现入口

- `module/builtin/CoreSystemModule`：装配核心 `QuestionModule` 和跨能力只读 `ReasoningModule`；动作 ID system:question、system:reasoning。
- `module/builtin/knowledge`：DatabaseQueryTool 聚合当前玩家 / 共享知识及授权说明书；QuestionModule 固定执行查库、命中整理、空结果授权判断，不让模型跳过查库。
- `module/builtin/SearchSystemModule`：可选 ToolModule，仅导出两个工具；类型 ID system:web_search。相邻 SearchSystemClientModule 贡献搜索页，提交 QuestionInput.online。
- `agent/react`、`agent/tool/ToolContext`：通用的有界循环、独立观察状态和工具权限快照；普通多步分析及搜索共用，不重置请求总预算。
- `module/builtin/search`：WebResearch 将提示词、联网门禁、独立 ToolContext、失败策略和卡片输出接到 Assistant Core 的 SearchResearch；WebSearchTool / WebFetchTool 每次检查本次联网门禁。
- Assistant Core `model/DeepSeekWebSearch`、`model/ChatCompletion`、`model/ModelSettings`：处理原生联网请求、协议识别、公开来源元数据、去重、长度限制与 Unicode 引用位置；ModelClient.Options 将请求级联网选项传到实际模型，不修改全局配置。
- Assistant Core `search`：SearchProvider、DeepSeekSearchClient、SearchSettings、SelectingSearchProvider、SearchGateway、SearchResearch 与 SearchObservation；协议不依赖 System 或 Saturn，复用 HttpTransport 和通用 ReAct。AssistantServices.SEARCH 提供可扩展的凭据工厂，SystemServices 只适配配置和凭据选择。
- `config/file/SearchConfig`、`SearchPricingConfig`：分别管理连接与按千次价格；凭据从 `ApiConfig` 的 SEARCH 绑定解析，默认和模型共用 DeepSeek 凭据。
- `assistant/usage/AssistantUsage`：在 Core 的 SearchGateway 请求开始回调中快照价格，收到操作类型、成功、计费和未知状态后计算金额，再由主线程写入账本；Core 不读取价格配置、不计算金额。
- `config/credential`、`registry/SystemCredentialTypes`、`registry/SystemServices`、`screen/gui/ApiSettings`：凭据实现自己的 Codec、环境变量和控件，正式注册表分派类型；各用途 CredentialManager 直接创建实际服务，只选择账号，不保存服务 ID。设置编辑副本、标脏并立即保存；模型与搜索按请求捕获连接和凭据，语音继续独立会话，不同步密钥，见[API 管理](api-management.md)。
- Assistant Core 提供 DeepSeek 的流式 PCM 合成与 WAV 识别，`AsrProvider` 可接收识别结果中的音频时长。System 的 `SpeechPricingConfig` 支持 `SECONDS` 逐次取整计费。详见[DeepSeek 语音](deepseek-speech.md)。
- `data/usage/SearchUsage`：不可变计数，合入现有世界 SavedData 与 StreamCodec 快照；客户端语音账本不上传。

system:question 默认 6 次模型、9 次工具、20 步、90 秒，单次模型最多 20 秒，查库／内部 FTB 查询和网络步骤共用预算。Descriptor.optionalTools 声明可选只读依赖，未启用搜索模块不会禁用本地问答。数据库为空且模块启用时，DeepSeek 自动启用服务端搜索；其他模型仍需 QuestionInput.allowWeb 明确允许。localOnly 和 `/question` 禁止两种联网方式；有本地结果或查库失败均不搜索。原生联网不用 JSON 模式或自定义函数，也不执行 Search/Fetch；联网本身免费，Token 与模型限额正常统计，失败不降级收费。详见[搜索配置与流程](search-api.md)。

管理员 AI 权限由当前存档的 `AiAccessData` SavedData 保存，按 UUID 覆盖本存档默认等级，不改写玩家的外部 AI / 自由聊天 / 历史偏好。新流程及数据、接口见 [自由聊天](free-chat.md)。

## 目录条目条件

商品、奖池、签到奖励、在线作业实现 `ConditionalEntry`，共用 `EntryConditions` 平铺解码 `display_condition` / `condition`。`assistant.catalog.CatalogAccess` 将条件读取调度到游戏线程；调用方先结束存储事务再等待结果，不能持有玩家存储锁等待主线程。目录与锁定状态经 `CommerceCatalogs.View` 返回；付款前、签到入账前、作业开始前独立复核，不依赖客户端按钮状态。事件奖励工具只接受奖励 ID，由服务端重新查表；已入账先返回原收据。

条件不属于通用奖励快照。`OnlineJobEntry.DISPLAY_CODEC` 排除获得条件，同时用于卡片和已开始作业的存档，避免条件实现成为旧权益的解析依赖。效果继续走 SpaceContent / Saturn action。字段、阶段及恢复语义见[条目条件](catalog-conditions.md)。

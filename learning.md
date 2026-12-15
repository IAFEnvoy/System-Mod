# Agent 快速索引

从 [README](README.md)、[中文 README](README-zh.md) 的版本信息与文档导航整理，供恢复上下文时快速定位。整理日期：2026-11-08。

先阅读 [AGENTS.md](AGENTS.md) 的仓库约定，再按下表查阅相关文档；本文件仅作导航，不替代源码或详细设计。文档描述与实现不一致时，以当前源码和构建配置为准。

## 版本与依赖

| 项目 | 当前配置 / 要求 | 核对入口 |
| --- | --- | --- |
| System | `1.0-beta.3`；客户端与服务端均安装 | [gradle.properties](gradle.properties) 的 `mod_version` |
| Minecraft | `26.1.2` | [gradle.properties](gradle.properties) 的 `minecraft_version` |
| NeoForge | 开发配置 `26.1.2.114`；README 要求同一 MC 版本的此版本或更高版本 | [gradle.properties](gradle.properties) 的 `neo_version` |
| Java | `25`，toolchain 与字节码均使用 Java 25 | [build.gradle](build.gradle)、[Mixin 配置](src/main/resources/system.mixins.json) |
| Gradle / ModDev | `9.2.1` / `2.0.148` | [Wrapper 配置](gradle/wrapper/gradle-wrapper.properties)、[build.gradle](build.gradle) |
| ApricityUI | 开发配置与客户端最低版本 `1.2.9`；需兼容 MC `26.1.2` | [gradle.properties](gradle.properties) 的 `apricityui_version` |
| CommonMark Java | `0.32.0`；核心与 GFM 表格 / 删除线扩展，Jar-in-Jar 内置 | [gradle.properties](gradle.properties) 的 `commonmark_version`、[build.gradle](build.gradle)、[Markdown 正文](docs/cards.md#markdown-正文) |
| Saturn | `1.3.1` / CurseMaven `9606807`；两端必装，提供 CostTarget.display、Cost、DataStorage、Codec 工具、压缩 NBT 与 HUD 编辑器 | [gradle.properties](gradle.properties) 的 `saturn_version` / `saturn_file_id`、[build.gradle](build.gradle) 的依赖声明、[模组元数据](src/main/templates/META-INF/neoforge.mods.toml) 的最低版本、[开发与架构](docs/development.md) |
| Simple Voice Chat | 开发适配 `2.6.26+26.1.2`，CurseMaven 文件 ID `9307181`；可选客户端录音后端，不打入发布 JAR，服务端不要求安装 | [gradle.properties](gradle.properties)、[build.gradle](build.gradle) |
| FTB Quests | `26.1.2.8`；可选集成 | [gradle.properties](gradle.properties) 的 `ftb_quests_version` |
| FTB Library / FTB Teams | `26.1.2.9` / `26.1.2.4`；FTB 集成配套依赖 | [gradle.properties](gradle.properties) |
| 网络协议 | `1`；客户端和服务端必须匹配 | [NetworkManager.java](src/main/java/com/iafenvoy/system/network/NetworkManager.java) 的 `event.registrar(...)` |
| 音色工具 Python | `3.10+`；标准库实现 | [tools/voice_design.py](tools/voice_design.py)、[语音文档](docs/tts.md) |

模组尚未发布，网络协议统一为 `1`；实际注册值以 `NetworkManager` 为准。

改版本或依赖时同步维护本索引、两份 README 及 [开发文档版本表](docs/development.md)；实际配置集中在 `gradle.properties`、`build.gradle` 和 Wrapper 配置。可选依赖的安装检测与类隔离约定见 `AGENTS.md`。

## 架构快速定位

| 需要修改的内容 | 入口 |
| --- | --- |
| Agent 循环、路由、预算、会话记忆和 Tool/Module/Store/Journal 契约；AgentException 保存 Saturn Failure，AgentFailure 内置原因，异常链提取与消息展示 | [agent](src/main/java/com/iafenvoy/system/agent)：execution 引擎/执行，module 工作流契约，tool 工具，command 指令，react 通用循环，storage 存储契约；根包保留结果/异常/失败原因/生命周期。完整目录见 [Agent 运行结构](docs/agent-runtime.md) |
| MC 服务组装、绑定/撤销、玩家和主线程业务、交易与游戏工具 | [assistant](src/main/java/com/iafenvoy/system/assistant)；AssistantServer 创建服务，ModuleContext 显式注入 |
| 参数/结果 DTO、玩家文件事务、执行账本实现、数据库与提示词加载 | [data](src/main/java/com/iafenvoy/system/data)；data/input、output、store、database、prompt |
| 功能定义、工作流和单行为工具组合 | [module/builtin](src/main/java/com/iafenvoy/system/module/builtin)；共用工具键 BuiltinTools；业务存储位于 storage |
| ModuleContext 服务注入与泛型读取 | [ModuleContext](src/main/java/com/iafenvoy/system/module/ModuleContext.java) 固定 engine() / modules()；[ContextType](src/main/java/com/iafenvoy/system/module/ContextType.java)、[内置键](src/main/java/com/iafenvoy/system/module/ContextTypes.java) 按类型键共享其他服务；[ModuleContextEvent](src/main/java/com/iafenvoy/system/event/ModuleContextEvent.java) 在装配前提供扩展注入，配置 ID / 工具缓存独立 |
| TTS/ASR、播报会话和任务文案整理/背景缓存 | [speech](src/main/java/com/iafenvoy/system/speech)；任务相关服务位于 quest 子包 |
| 依赖方向、线程、失效与资源关闭；本次只做编译和静态检查 | [包职责与数据流](docs/architecture.md)、[验证记录](docs/testing.md) |

## 文档导航

完整入口：[docs/README.md](docs/README.md)。按修改主题直接查阅：

| 修改主题 / 查询内容 | 文档 |
| --- | --- |
| 自由聊天 AI 表情、system:emotion 同步数据包语义注册表与自动提示词目录、客户端资源贴图 / 事件 / 超时、Arwes 表情 HUD、Saturn 编辑器、/emotion 本地状态与服务端覆盖、neutral → 紫黑缺图回退 | [自由聊天表情](docs/emotions.md)、[状态机](src/main/java/com/iafenvoy/system/screen/emotion/EmotionStateMachine.java)、[HUD](src/main/java/com/iafenvoy/system/screen/AssistantEmotionHud.java) |
| 安装、绑定 / 撤销 / 重置、指令、界面、任务、商城、抽奖、隐私 | [使用与配置](docs/usage.md) |
| 类型化 Credential、多字段鉴权、自动环境变量、正式类型注册表；用途仅选择账号，CredentialManager 构造实际服务；编辑副本与立即保存，两端隔离 | [API 管理](docs/api-management.md)、[ApiConfig](src/main/java/com/iafenvoy/system/config/file/ApiConfig.java)、[服务构造入口](src/main/java/com/iafenvoy/system/registry/SystemServices.java)、[凭据类型](src/main/java/com/iafenvoy/system/registry/SystemCredentialTypes.java) |
| DeepSeek TTS / ASR、流式 PCM、完整 WAV 上传、自动语种、可选语音服务与按时长计费 | [DeepSeek 语音](docs/deepseek-speech.md)、[服务注册](src/main/java/com/iafenvoy/system/registry/SystemServices.java) |
| Agent 执行流程、AgentAction 与 MapCodec 分派、Module / Tool 契约、类型化输入输出、玩家模块 DataStorage 扩展 | [Agent 运行结构与扩展](docs/agent-runtime.md) |
| 标准 Chat Completions tools/tool_calls、ReAct 函数别名与 answer 收尾、非循环 JSON 决策、额度计费及常驻异常日志 | [模型接口](docs/model-api.md)、[通用 ReAct](docs/agent-react.md)、[协议 DTO](src/main/java/com/iafenvoy/system/agent/model/ChatCompletion.java) |
| 助手 Brigadier 命令、ClientModuleCaches（绑定/命令缓存直接持有数据与维护逻辑）、原生命令补全、标签同步与两端命令构建顺序 | [Agent 入口](docs/agent-runtime.md#给-module-声明入口)、[客户端模块贡献](docs/feature-modules.md)、[缓存时序](docs/registries.md#仍保留的运行时登记表) |
| 包组织、依赖、配置、持久化、MC 桥接、实现边界 | [开发与架构](docs/development.md) |
| 存档自管文件统一 system/players、chat、database，FileAccess.NBT_COMPRESSED GZIP 压缩读写、AtomicFiles 原子替换；旧目录不迁移；SavedData 仍在 data/system；旧卡片缓存丢弃、业务账本严格读取 | [持久化与恢复](docs/development.md#持久化与恢复)、[AtomicFiles](src/main/java/com/iafenvoy/system/util/AtomicFiles.java) |
| FTBQ 1.21.1 → 26.1.2 已同步：玩家语言、勾选礼包、图标 / tooltip、解锁汇总、分层数据库与数据库优先问答；分页点击与 ASR 收尾补充移植 | [跨版本同步记录](docs/ftb-quests-porting.md) |
| 勾选 / 无目标说明书、存档本地稀疏向量索引、guide 指令和任务页查询、玩家可见性复核 | [本地说明书检索](docs/quest-guides.md) |
| 12 章 80 个开发任务、JSON5 双语任务文件、显式安装到开发配置及手动检查步骤 | [FTBQ 开发任务集](docs/test-quests.md)、[测试配置](src/test-mod/ftbquests) |
| AgentDatabases 共享库 / 玩家独立库、Codec 数据表与段落索引、/system ftb reload、revoke / reset 清理私有库 | [分层本地数据库](docs/databases.md) |
| JVector 4.0.2 分发体积、磁盘图索引、Java / SIMD、TF-IDF 适配、性能边界与后续测量；仅评估未实施 | [JVector 索引评估](docs/jvector-evaluation.md) |
| 按键、声音、action/condition、模块目录、卡片节点注册与CredentialManager 服务构造映射；公开静态入口 | [registry 包](src/main/java/com/iafenvoy/system/registry)、[目录与职责](docs/development.md#目录与职责) |
| 内置功能定义与工作流集中 module.builtin、业务 DataStorage 位于 module.builtin.storage、执行账本位于 data.store、available() 可选依赖检查、模块侧栏 / 顶栏设置、底部工具栏开关、对话底部对齐与滚动跟随、模块条件/手动覆盖、两端指令与 ModuleManager 生命周期 | [功能模块化](docs/feature-modules.md)、[界面与滚动](docs/ui-localization.md)、[内置模块](src/main/java/com/iafenvoy/system/module/builtin) |
| ServerModule / ClientModule 及 ToolModule / WorkflowModule / SharedModule / CoreModule 分类、按接口判断类型、配置 owner 权限、服务端 MapCodec dispatch、动态 system_module、客户端独立实现 Map | [功能模块化](docs/feature-modules.md)、[注册表](src/main/java/com/iafenvoy/system/registry/SystemRegistries.java)、[编译与验收](docs/testing.md) |
| 注册表 ID 与公开字段速查、协议/载荷/卡片节点注册表、CredentialManager 服务构造映射、注册时序及扩展示例 | [注册表速查](docs/registries.md) |
| CardData.buildCard、公共 CardBuilder/CardView/CardUpdate、客户端 CardPresentation、26 份结构化模板的 title 约定与格式化后标题解析、纯文本无按钮约定、JSON 节点与平铺 Context、MarkdownNode / Txtmark Configuration 与 Decorator / AUI HTML 展示 / test-mod 在系统输入框执行的 /debug md 样例、FTBQ text、宿主双栏卡片 / player 模型跟随、朝向、缩放和偏移、KOOK 风格 click/value、CardButtonEvent 服务端字符串解析、本地/URL 动作 | [客户端 JSON 卡片](docs/cards.md) |
| 已实施：18 种节点分类与整理、PlainMessageNode / TextProjectingNode / HeadingNode 等能力接口、grid / groups、单物品 / FTB 图标、统一按钮及模板迁移 | [卡片节点设计稿](docs/card-nodes-design.md) |
| Vite Card JSON 编辑器、多文件脚本与独立模板、节点树／属性／源码、平铺示例 Context、模式与分页预览、工作文件导出及资源同步 | [编辑器说明](docs/card-editor.md)、[工具目录](html/card-editor)、[Vite 入口](html/card-editor/index.html) |
| GridNode / CardPagination：任务、商店、奖池与奖品共用分页；columns × max_row 自动容量、固定三行区域、单页置灰按钮、仅创建当前页 DOM | [共用分页网格](docs/cards.md#共用分页网格)、[GridNode](src/main/java/com/iafenvoy/system/screen/card/node/layout/GridNode.java) |
| 客户端 CardBuildEvent：按 CardData 类型给既有 Builder 补参数，再配合资源包 JSON；构建时触发，缓存读取不触发 | [卡片构建事件](docs/cards.md#构建事件给现有卡片补充参数)、[事件类](src/main/java/com/iafenvoy/system/event/client/CardBuildEvent.java) |
| 已实施卡片数据流：完整业务 DTO、消息 ID/版本、SHOW/REPLACE/REMOVE、状态与历史响应、Status 枚举和 BuiltinTools | [卡片与消息数据流](docs/card-flow-design.md) |
| OpenAI 兼容接口、DeepSeek 特殊参数、模型连接与 Token 响应 | [模型接口](docs/model-api.md) |
| 四模式菜单（发送框左侧，存档 SavedData defaultMode 初始值及普通玩家上限，单人 / LAN 房主默认全模式，缺少必需密钥时仅离线）、ConversationStrategy / ConversationMode、自由模式 ReAct 合并工作流与只读 Tool、ToolPriority 按 LOCAL / WORKFLOW / PAID 排序、ChatObservation 类型化分派、管理员 `/system ai default [模式]`、`/system ai <玩家>` 与存档 UUID 覆盖、PromptProvider / ToolProvider 请求级扩展 | [自由聊天](docs/free-chat.md)、[管理员命令](src/main/java/com/iafenvoy/system/module/builtin/chat/AiManagementCommands.java)、[ChatSupport](src/main/java/com/iafenvoy/system/agent/chat/ChatSupport.java) |
| 通用 ReActLoop、每轮 / 请求总预算、独立工具与观察上下文、system:reasoning；数据库优先问答、联网授权和 DeepSeek 计费 | [通用 ReAct](docs/agent-react.md)、[知识问答与网页搜索](docs/search-api.md)、[知识表入口](docs/databases.md#问答知识表) |
| 模组和音色工具会请求哪些 API、触发条件、发送数据、客户端 / 服务端归属 | [外部 API 请求清单](docs/external-apis.md) |
| 领域词表、稀疏 TF-IDF、阈值、玩家意图缓存、只读直达与模型兜底 | [本地意图路由](docs/semantic-routing.md) |
| 10MB 分发约束、路由方案比较、校准与后续方向 | [路由选型与计划](docs/semantic-routing-plan.md) |
| 物品来源工作流、typed CardData、RecipeDisplay 有序材料 / 组件快照、配方 / 掉落 / 标签分类及独立分页、tooltip 与读取边界 | [物品来源查询](docs/feature-modules.md#物品来源查询)、[RecipeNode](src/main/java/com/iafenvoy/system/screen/card/node/integration/RecipeNode.java) |
| 主手实际物品鉴定、耐久 / 附魔 / 组件快照，世界 RegistryOps 在存储、历史及工具回执中的绑定 | [物品鉴定](docs/item-inspection.md) |
| 装备工坊、Saturn Cost、两分钟报价、主手目标复核及显式维修确认 | [装备维修](docs/workshop.md) |
| 在线作业数据包注册表 / tag、单项目在线 tick、DataStorage 暂停续计与收件箱幂等入账 | [在线作业](docs/online-jobs.md) |
| system:currency 多币种定义、经济模块钱包、整数余额、管理员命令、system:currency Cost / condition 与 system:add_currency action | [系统币经济](docs/economy.md)、[Wallets](src/main/java/com/iafenvoy/system/assistant/economy/Wallets.java) |
| 系统定义、personality_prompt 引用 system/prompt 下的 TXT 并追加到自由聊天、system_module 配置实例与 server.type/client、grant 指定系统与单绑定/多系统结构预留、模块 ID/tag/condition、模块增删 action、签到奖励、商城商品、抽奖奖池；目录文本字符串直接作为翻译键，复用 MiscCodecs.TRANSLATABLE_COMPONENT；成就规则 | [数据包与扩展配置](docs/datapacks.md) |
| 三张服务端 Data Pack Registry：signin_reward / shop_offer / lottery_pool；CatalogModule 的 rewards / offers / pools 支持 ID、tag、混合数组；玩家并集权限与扣款前复核 | [目录可选项](docs/datapacks.md#模块目录可选项)、[注册表](docs/registries.md#数据包注册表与外部注册表)、[CommerceCatalog](src/main/java/com/iafenvoy/system/data/catalog/CommerceCatalog.java) |
| TTS 接口、流式播放、语种、音色、取消 session、Python 设计 / 复刻 / 临时上传 | [语音合成与音色设计](docs/tts.md) |
| ASR、NLS AccessKey 自动签发与 Token 缓存刷新、停止 / 自然 EOF 与设备关闭解耦、session 超时、可选 SVC、按键录音与按次估价 | [语音识别](docs/asr.md) |
| 服务端 AI/联网用量 SavedData、仅本地可见的个人 TTS / ASR 用量、字符与 Token、客户端计费配置、撤销后保留 | [用量统计](docs/token-usage.md) |
| 共享 CSS、完整 / 简约界面、通知与常驻卡片 HUD、Saturn 位置编辑与 config/saturn/hud.json、动画、物品 tooltip、输入法、双语键 | [界面与本地化](docs/ui-localization.md) |
| UI 卡顿：静态 opacity 的 GPU 回读、提前测量与 hover 过渡失效；本地 AUI 优化未解决用户实测，已撤回，按钮 / 卡片恢复即时高亮、图钉无插值，保留消息与 HUD 出入动画 | [页面布局审计](docs/ui-layout-audit.md) |
| 任务 pin 持久化、核心 DisplayCardsDataStorage、服务端卡片来源、独立左侧 HUD 与逐秒进度刷新 | [常驻卡片](docs/cards.md#常驻卡片-hud)、[AssistantCardDisplays](src/main/java/com/iafenvoy/system/assistant/AssistantCardDisplays.java) |
| 网文系统语气、提示词与模板边界、公开参考 | [文案与提示词](docs/system-voice.md) |
| 绑定、新手礼包、任务通知的文案与占位符；该稿不直接作为运行时模板 | [通知文案稿](docs/notification-copy-draft.md) |
| 编译检查、已执行验证、未验收范围、开发依赖 | [编译与验收](docs/testing.md) |
| 原始目标架构；实际已落地范围需结合运行结构与开发文档 | [原始设计稿](docs/agent-design.md) |

新增、改名或删除文档时同步更新本表和 `docs/README.md`；README 保留面向使用者的精简导航，本文件保留面向 Agent 的完整定位入口。

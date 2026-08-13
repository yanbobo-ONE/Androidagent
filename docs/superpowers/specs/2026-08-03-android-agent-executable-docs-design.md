# Android Agent 可执行文档体系设计

> 历史范围说明：本设计中的目标范围已由 [ADR 0001](../../adr/0001-user-enabled-real-ticketing-target.md) 和 v2 [安全边界](../../reference/05_安全边界与限制.md)替代。当前允许用户逐次启用身份可验证的 Android 大麦目标；真实目标由用户手动打开，AndroidAgent 不主动启动或重启它。

版本：v1.0  
日期：2026-08-03  
状态：已确认

## 1. 设计目标

为 Android 单机自动化 Agent 项目建立一套可由 AI 编程工具逐阶段执行的文档体系。

项目包含两个独立 APK：

- `fake-ticket-app`：提供受控的演唱会搜索、开售、选票、下单、模拟支付及异常场景。
- `android-agent`：通过无障碍、截图、OCR、状态机和规则引擎自动操作 `fake-ticket-app`。

文档体系必须满足：

- 根目录有且只有一个明确的执行入口。
- 每个阶段可以独立交给 Cursor、Claude Code 或 OpenCode 执行。
- 每个阶段具有明确前置条件、允许修改范围、测试命令、验收证据和停止条件。
- 未通过当前阶段测试时，不得进入下一阶段。
- 图片、截图和图表统一管理，不散落在项目根目录。
- LLM 不进入 MVP 关键路径，只保留可插拔接口和独立可选阶段。

## 2. 产品边界

### 2.1 MVP 范围

MVP 在一台 Android 手机上本地运行，不依赖 PC、后端或互联网服务。

工程基线固定为 `minSdk 26`（Android 8.0）；兼容性硬验收覆盖 Android 10 至 15。Android 8 和 9 仅保证能够安装并通过基础能力检查，不纳入 MVP 的完整端到端兼容承诺。

完整验收流程：

```text
启动 FakeTicketApp
-> 搜索“周杰伦”
-> 进入目标演唱会详情
-> 等待开售
-> 在受控频率内连续点击抢票按钮
-> 选择票档和数量
-> 确认模拟订单
-> 完成模拟支付
-> 到达成功页面
```

MVP 包含：

- FakeTicketApp 正常业务闭环与可注入异常。
- AndroidAgent 本地任务配置和运行控制台。
- AccessibilityService 节点读取、点击、输入、滑动、返回和事件监听。
- 屏幕截图、页面快照和本地 OCR。
- 页面状态检测、有限状态机、规则决策和动作校验。
- 目标包名白名单、高频点击限速、超时和全局停止。
- 运行日志、失败快照、异常恢复和端到端测试。
- Android 10 至 15 的重点兼容性验证。

### 2.2 MVP 不包含

- 真实支付、真实资金或真实用户数据。
- Web 管理端、云端后端、账号系统或远程调度。
- 多设备并发控制。
- LLM 在线调用。
- OpenCV 强制依赖。
- 绕过验证码、风控、平台限制或系统安全机制。

### 2.3 安全限制

- Agent 只操作构建内批准且身份验证通过的目标 profile；真实目标由用户手动打开。
- 当前前台包名变化时，Agent 必须立即暂停动作。
- 高频点击只允许在 `WAIT_SALE` 或 `BUY_READY` 状态和已验证目标元素上启动。
- 所有动作必须经过 `ActionValidator`。
- 用户必须随时能从 Agent 控制台或通知操作中停止任务。
- 连续点击必须设置最小间隔、最大次数和最大持续时间。

## 3. 技术架构

### 3.1 总体结构

```text
AndroidAgent APK
    |
    +-- Compose 控制台与任务配置
    +-- Permission/Capability Checker
    +-- Accessibility Observation
    +-- Screen Capture
    +-- OCR/Text Normalizer
    +-- State Detector/State Machine
    +-- RuleDecisionProvider
    +-- ActionValidator
    +-- Action Executor/RapidClickExecutor
    +-- Logger/Failure Snapshot
    |
    +------> FakeTicketApp APK
```

### 3.2 技术选型

| 范围 | 选择 | 说明 |
| --- | --- | --- |
| 语言 | Kotlin | 两个 APK 统一技术栈 |
| UI | Jetpack Compose | Agent 控制台和 FakeTicketApp 页面 |
| 架构 | 分层模块 + 单向数据流 | 避免为 MVP 引入过度复杂的多模块体系 |
| 异步 | Kotlin Coroutines + Flow | 观察、状态和动作事件流 |
| 自动操作 | AccessibilityService | 无 Root 的正式执行方案 |
| 截图 | AccessibilityService 截图或 MediaProjection 降级 | 按 Android 版本和设备能力选择 |
| OCR | 本地 ML Kit 中文文本识别模型 | MVP 离线集成简单；实测不达标再评估 PaddleOCR |
| 数据 | Room + 应用私有文件 | Room 保存任务与运行索引；JSONL 日志和截图写入应用私有文件 |
| 测试 | JUnit、Compose UI Test、Android Instrumented Test | 分层验证 |
| LLM | `DecisionProvider` 扩展接口 | MVP 不实现网络调用 |
| OpenCV | 后续可选 | 仅在节点和 OCR 无法覆盖时评估 |

### 3.3 决策链

```text
Accessibility 节点
-> 必要时截图和 OCR
-> 页面状态检测
-> RuleDecisionProvider
-> ActionValidator
-> ActionExecutor
-> 页面变化验证
```

元素定位按以下顺序降级：

```text
resource-id/contentDescription/text
-> OCR 文本与边界
-> 进入失败恢复
```

页面状态按以下顺序识别：

```text
Activity/节点特征
-> OCR 关键词组合
-> UNKNOWN
```

## 4. 运行闭环

Agent 使用事件驱动循环，不使用由固定时长串联的脆弱脚本：

```text
启动任务
-> 校验目标包名、无障碍和截图能力
-> 获取页面 Observation
-> 检测当前状态
-> 规则生成一个候选动作
-> 校验动作
-> 执行动作
-> 等待页面特征变化或超时
-> 记录结果
-> 进入下一轮
```

`Observation` 至少包含：

- 时间戳。
- 前台包名和 Activity。
- 屏幕尺寸、方向和密度。
- 可用的无障碍节点摘要。
- 可选截图引用。
- 可选 OCR 结果。
- 当前状态和最近动作历史。

`Action` 仅允许：

- `CLICK_NODE`
- `CLICK_BOUNDS`
- `INPUT_TEXT`
- `SWIPE`
- `BACK`
- `WAIT`
- `START_RAPID_CLICK`
- `STOP_RAPID_CLICK`
- `FAIL`

## 5. 状态与异常恢复

核心页面状态：

```text
INIT
PERMISSION_REQUIRED
APP_LAUNCHING
HOME
SEARCH
SEARCH_RESULTS
DETAIL
WAIT_SALE
BUY_READY
TICKET_SELECT
ORDER_CONFIRM
PAYMENT
SUCCESS
SOLD_OUT
NETWORK_ERROR
LOGIN_REQUIRED
UNKNOWN
RECOVERY
FAILED
FINISHED
```

连续点击器在出现以下任一条件时立即停止：

- 页面进入 `TICKET_SELECT`、`ORDER_CONFIRM`、`SOLD_OUT`、`NETWORK_ERROR` 或 `UNKNOWN`。
- 前台包名不再是 FakeTicketApp。
- 目标元素消失或位置变化后未重新验证。
- 达到最大次数、最大持续时间或任务总超时。
- 用户触发停止。

未知状态采用有限恢复链：

```text
重新获取节点和截图
-> 返回最近的已知安全状态
-> 重启 FakeTicketApp 并恢复任务
-> 标记任务失败
```

每级恢复均设置次数上限。达到上限后保存截图、节点摘要、OCR 结果、动作历史和设备信息，不再继续盲目操作。

## 6. 文档目录

```text
android-agent/
├── README.md
├── 00_项目执行总览.md
├── docs/
│   ├── stages/
│   │   ├── 01_工程初始化与质量基线.md
│   │   ├── 02_FakeTicketApp页面骨架与导航.md
│   │   ├── 03_FakeTicketApp业务数据与正常购票闭环.md
│   │   ├── 04_FakeTicketApp开售库存与异常场景.md
│   │   ├── 05_Agent控制台任务配置与权限引导.md
│   │   ├── 06_Accessibility节点观测与基础动作.md
│   │   ├── 07_截图管线页面快照与资源管理.md
│   │   ├── 08_OCR集成文本归一化与元素定位.md
│   │   ├── 09_页面状态检测与状态机.md
│   │   ├── 10_规则决策动作校验与包名白名单.md
│   │   ├── 11_高频点击限速停止与超时.md
│   │   ├── 12_端到端购票流程联调.md
│   │   ├── 13_日志失败快照回放与异常恢复.md
│   │   ├── 14_设备兼容性能回归与最终验收.md
│   │   └── 15_LLM决策扩展_可选.md
│   ├── reference/
│   │   ├── 01_总体架构与技术选型.md
│   │   ├── 02_页面状态与数据契约.md
│   │   ├── 03_Autojs能力调研.md
│   │   ├── 04_测试策略与设备矩阵.md
│   │   └── 05_安全边界与限制.md
│   ├── images/
│   │   ├── README.md
│   │   ├── architecture/
│   │   ├── flows/
│   │   ├── screens/
│   │   ├── ocr/
│   │   └── test-results/
│   └── archive/
├── fake-ticket-app/
├── android-agent/
└── test-data/
```

现有 `规划.md`、`01_项目总体规划.md` 和 `Android-Agent完整设计方案.md` 在新文档建立时不删除。新入口将它们标记为历史草稿和非执行依据；是否移动到 `docs/archive/` 由用户后续确认。

## 7. 阶段文档规范

每个 `docs/stages/*.md` 必须使用相同结构：

1. 阶段状态与编号。
2. 阶段目标。
3. 非目标。
4. 前置条件和依赖阶段。
5. 开始前检查。
6. 允许新增或修改的目录与文件。
7. 必须保持不变的契约。
8. 逐项任务清单。
9. 测试优先要求。
10. 构建和测试命令。
11. 人工验证步骤。
12. 验收标准。
13. 必须保留的证据。
14. 失败处理和停止条件。
15. 完成记录模板。
16. 下一阶段门禁。

每次只允许 AI 执行一个阶段。阶段完成回复必须给出：

- 改动文件清单。
- 关键实现说明。
- 实际执行的命令和结果。
- 测试截图或日志路径。
- 已知限制。
- 是否满足进入下一阶段的门禁。

## 8. 阶段拆分

| 阶段 | 主要输出 | 核心门禁 |
| --- | --- | --- |
| 01 | Gradle 工程、两个 App 模块、质量与测试基线 | Debug 构建和基础测试通过 |
| 02 | FakeTicketApp 页面、导航和稳定语义标识 | 全页面可人工导航 |
| 03 | 周杰伦演唱会、票档、订单和模拟支付正常闭环 | Compose UI 正常流程通过 |
| 04 | 开售倒计时、库存及可注入异常 | 每类场景可重复触发和重置 |
| 05 | Agent 控制台、任务配置、权限能力检查 | 未授权时禁止启动任务 |
| 06 | 节点快照和点击、输入、滑动、返回 | 仅对白名单包执行动作 |
| 07 | 截图授权、截图管线和资源释放 | 连续截图无明显泄漏 |
| 08 | 本地 OCR、归一化、关键词和边界定位 | 固定样本达到定位阈值 |
| 09 | 页面状态检测器和有限状态机 | 状态转换单元测试通过 |
| 10 | 规则决策、动作模型和校验器 | 非法动作全部被拒绝 |
| 11 | 连续点击、限速、超时和全局停止 | 所有停止条件可验证 |
| 12 | 从启动到模拟支付成功的完整自动流程 | 单设备主流程连续通过 |
| 13 | 结构化日志、失败快照、回放和有限恢复 | 注入异常可定位和复现 |
| 14 | 设备矩阵、性能回归和最终报告 | 达到最终验收指标 |
| 15 | 可选 LLM Provider 和严格输出校验 | 不影响 Rule Provider 和离线运行 |

## 9. 测试与验收

### 9.1 测试层级

- Kotlin 单元测试：状态机、规则、文本归一化、元素匹配、动作校验、限速器和恢复计数。
- FakeTicketApp Compose UI 测试：正常流程、未开售、售罄、网络错误、登录失效和弹窗。
- AndroidAgent instrumented test：可测试的系统适配器、任务配置、日志和校验边界。
- 真实设备端到端测试：无障碍授权、截图授权、应用切换、OCR 和完整购票流程。
- 兼容性测试：Android 10 至 15，以及可获得的小米、华为、OPPO/vivo、三星或原生 Android 代表设备。

### 9.2 最终硬门槛

- 正常主流程连续执行 30 次，成功率不低于 95%。
- 至少三种注入异常各执行 10 次，均生成完整恢复日志和失败证据。
- Agent 离开目标包后不再产生点击或输入动作。
- 用户停止操作在定义的响应时间内终止连续点击和任务循环。
- 所有任务均有开始、状态转换、动作、验证和结束日志。
- 关键页面 OCR 样本、状态检测和规则决策测试全部通过。
- 最终报告按设备和 Android 版本记录通过、失败和已知限制，不宣称支持未经测试的所有安卓机。

100 次主流程压力测试作为增强目标，不作为第一版硬门槛。

## 10. LLM 扩展槽位

核心接口：

```kotlin
interface DecisionProvider {
    suspend fun decide(observation: Observation): DecisionResult
}
```

MVP 只实现 `RuleDecisionProvider`。`LlmDecisionProvider` 属于阶段 15，默认不启用，也不要求 API Key。

未来 LLM 输出必须经过：

```text
响应超时控制
-> JSON Schema 解析
-> 动作类型白名单
-> 目标包名白名单
-> 置信度阈值
-> ActionValidator
-> 执行
```

网络失败、超时、非法 JSON、未知动作或越界坐标统一返回不可执行结果。LLM 不得绕过状态机或直接调用 AccessibilityService。

## 11. 图片资源规范

图片仅存放在 `docs/images/`：

- `architecture/`：架构图。
- `flows/`：业务和状态流程图。
- `screens/`：FakeTicketApp 与 AndroidAgent 选定页面截图。
- `ocr/`：提交到仓库的 OCR 固定样本和标注图。
- `test-results/`：最终验收选定证据。

命名使用小写英文和连字符，例如 `flows/e2e-ticket-flow.png`。

`docs/images/README.md` 必须记录：

- 文件路径。
- 图片用途。
- 来源或生成方式。
- 关联文档。
- 更新时间。

运行期生成的失败截图保存在 Android 应用私有目录，不直接写入文档图片目录。只有经过筛选、用于说明或验收的图片才复制到 `docs/images/test-results/`。

## 12. Auto.js 官方能力调研结论

Auto.js 仅作为技术参考，不作为正式依赖。

官方文档确认：

- Auto.js Pro V9 提供无障碍点击、文本输入、滑动、事件监听和全局动作。
- V9 的 `takeScreenshot` 需要 Android 11 或以上；图片模块也支持基于截图授权的截屏。
- Pro 9.2 起提供基于 PaddleOCR 的官方 OCR 插件，插件可随 APK 打包，无需单独安装。
- 图片模块支持裁剪、缩放、二值化、找色、模板匹配和特征匹配。
- Pro 9 提供内置 `@autojs/opencv` 模块。
- 官方项目配置支持包名、权限、资源、签名和 APK 打包选项。

采用原生 Kotlin 的原因：

- 项目最终要求独立、可维护的原生 APK。
- Auto.js Pro 是商业运行时，正式依赖会引入授权、版本和打包约束。
- 官方说明 API 处于持续更新状态，部分功能按稳定性分级。
- 官方提示截图授权在定制 ROM 和高版本 Android 后台环境可能受限。
- 模板匹配对分辨率变化敏感，不能替代节点和 OCR 的优先定位策略。

参考链接：

- https://www.autojs.plus/docs/
- https://www.autojs.plus/docs/v8/ocr.html
- https://www.autojs.plus/docs/v8/coordinatesBasedAutomation.html
- https://www.autojs.plus/docs/v8/images.html
- https://www.autojs.plus/docs/v9/generated/modules/accessibility.html
- https://www.autojs.plus/docs/v9/generated/modules/opencv.html
- https://www.autojs.plus/docs/guide/project.html

## 13. 文档生成验收

后续正式生成执行文档时必须满足：

- `00_项目执行总览.md` 能单独说明执行顺序、阶段状态和统一 AI 指令。
- 14 个必做阶段和 1 个可选阶段全部存在，编号与依赖一致。
- 每个阶段都包含真实可验证的交付物和门禁，不使用模糊的“完成相关功能”。
- Reference 文档不与阶段文档产生相互矛盾的技术选型。
- LLM 和 OpenCV 不被误写为 MVP 阻塞依赖。
- 全部图片引用指向 `docs/images/`。
- 不含 `TBD`、`TODO`、未解释占位符或未经确认的“支持所有安卓机”承诺。
- 现有历史文档被明确标记为非执行依据，但不被删除。

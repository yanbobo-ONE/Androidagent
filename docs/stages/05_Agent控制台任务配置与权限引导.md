# 阶段 05：Agent 控制台、任务配置与权限引导

## 阶段状态与编号

- 阶段编号：`05`
- 阶段状态：`NOT_STARTED`
- 执行顺序：依赖阶段 04 的第 5 个必做阶段
- 上一阶段：[阶段 04：FakeTicketApp 开售、库存与异常场景](04_FakeTicketApp开售库存与异常场景.md)
- 设计依据：[Android Agent 可执行文档体系设计](../superpowers/specs/2026-08-03-android-agent-executable-docs-design.md)

## 阶段目标

在 `:android-agent` 中实现本地 Agent 控制台、可持久化任务配置、字段校验、能力状态展示和系统权限引导。未满足配置与能力要求时，“启动任务”必须被阻止并给出具体原因。

本阶段只产生经过校验的 `TaskStartRequest`，不执行跨应用动作。AccessibilityService 的节点读取、事件处理、点击、输入、滑动和返回全部留给阶段 06；本阶段不得创建虚假可用的 Accessibility 实现。

## 非目标

- 不实现 `AccessibilityService` 子类、服务声明、节点树读取、点击、输入、滑动、返回或事件监听。
- 不请求或执行屏幕截图，不实现 MediaProjection；截图能力在阶段 07 接入。
- 不实现 OCR、页面状态检测、状态机、规则决策、ActionValidator 或连续点击。
- 不启动或控制 FakeTicketApp，不执行任何跨应用 Intent 自动流程。
- 不接入后端、PC、远程配置、账号、LLM 或 OpenCV。

## 前置条件和依赖

- 阶段 04 状态必须为 `VERIFIED`，FakeTicketApp 包名和页面语义契约必须稳定。
- `AgentContract.APPLICATION_PACKAGE` 必须为 `com.yanbo.androidagent`。
- Agent 目标包名白名单的唯一初始值必须为 `com.yanbo.faketicket`，且用户不能在普通 UI 中改成任意包名。
- 使用阶段 01 完成记录确认的真实 Gradle 任务名。
- AndroidAgent 当前应仍是最小启动应用，不应已有未验收的 Accessibility 内部实现。

## 开始前检查

1. 阅读阶段 04 完成记录，确认 FakeTicketApp 的目标包名、演唱会 ID、票档 ID 和页面状态契约。
2. 运行 AndroidAgent 当前本地测试和 Debug 构建，确认修改前基线。
3. 检查 `android-agent/src/main/AndroidManifest.xml`，记录现有权限和组件；本阶段不得添加 Accessibility service 组件。
4. 检查项目是否已有 Room 或其他本地存储方案；若没有，按设计使用 Room 保存任务配置，避免同时引入第二套持久化框架。
5. 确认系统设置 Intent 在 `minSdk 26` 可用，并设计无匹配 Activity 时的可见失败结果。

若阶段 04 未通过、Agent 包名不一致或已有范围外 Accessibility 代码与本阶段冲突，停止并记录冲突，不得覆盖未知实现。

## 允许修改范围

允许新增或修改：

```text
android-agent/build.gradle.kts
android-agent/src/main/AndroidManifest.xml
android-agent/src/main/java/com/yanbo/androidagent/MainActivity.kt
android-agent/src/main/java/com/yanbo/androidagent/AgentContract.kt
android-agent/src/main/java/com/yanbo/androidagent/data/local/**
android-agent/src/main/java/com/yanbo/androidagent/data/repository/**
android-agent/src/main/java/com/yanbo/androidagent/domain/config/**
android-agent/src/main/java/com/yanbo/androidagent/domain/capability/**
android-agent/src/main/java/com/yanbo/androidagent/domain/task/**
android-agent/src/main/java/com/yanbo/androidagent/ui/console/**
android-agent/src/main/java/com/yanbo/androidagent/ui/theme/**
android-agent/src/main/res/values/strings.xml
android-agent/src/test/java/com/yanbo/androidagent/**
android-agent/src/androidTest/java/com/yanbo/androidagent/**
docs/stages/05_Agent控制台任务配置与权限引导.md
docs/images/test-results/stage-05/**
```

禁止新增或修改 `android-agent/src/main/java/com/yanbo/androidagent/accessibility/**`，禁止在 Manifest 中声明 Accessibility service。不得修改 `fake-ticket-app/**`、根模块拓扑、包名、`minSdk` 或阶段 02 至 04 的契约。

## 必须保持的契约

配置与持久化类型：

```text
com.yanbo.androidagent.domain.config.AgentTaskConfig
com.yanbo.androidagent.domain.config.TaskConfigValidator
com.yanbo.androidagent.domain.config.ConfigValidationResult
com.yanbo.androidagent.data.local.AgentDatabase
com.yanbo.androidagent.data.local.AgentTaskDao
com.yanbo.androidagent.data.local.AgentTaskEntity
com.yanbo.androidagent.data.repository.TaskConfigRepository
com.yanbo.androidagent.data.repository.RoomTaskConfigRepository
```

能力与启动类型：

```text
com.yanbo.androidagent.domain.capability.AgentCapability
com.yanbo.androidagent.domain.capability.CapabilityStatus
com.yanbo.androidagent.domain.capability.CapabilitySnapshot
com.yanbo.androidagent.domain.capability.CapabilityChecker
com.yanbo.androidagent.domain.capability.AndroidCapabilityChecker
com.yanbo.androidagent.domain.capability.PermissionSettingsLauncher
com.yanbo.androidagent.domain.task.TaskStartRequest
com.yanbo.androidagent.domain.task.StartEligibility
com.yanbo.androidagent.ui.console.AgentConsoleUiState
com.yanbo.androidagent.ui.console.AgentConsoleViewModel
com.yanbo.androidagent.ui.console.AgentConsoleScreen
```

`AgentTaskConfig` 必须至少包含：

| 字段 | 默认值 / 约束 |
| --- | --- |
| `targetPackage` | 固定 `com.yanbo.faketicket`，只读 |
| `query` | `周杰伦`，去除首尾空白后不能为空 |
| `concertId` | `jay-2026-shanghai`，不能为空 |
| `ticketTierId` | `tier-580`，仅允许 `tier-580` 或 `tier-880` |
| `quantity` | `1`，范围 1..2 |
| `rapidClickIntervalMs` | `200`，范围 100..1000 |
| `maxRapidClicks` | `50`，范围 1..100 |
| `maxRapidClickDurationMs` | `10000`，范围 1000..15000 |
| `taskTimeoutMs` | `120000`，范围 30000..300000 |

这些连续点击参数在本阶段只配置和校验，不执行。

能力枚举至少包含：

```text
AgentCapability.ACCESSIBILITY
AgentCapability.SCREEN_CAPTURE
```

能力状态至少包含：

```text
CapabilityStatus.GRANTED
CapabilityStatus.REQUIRED
CapabilityStatus.NOT_AVAILABLE_YET
```

本阶段的能力规则：

- `ACCESSIBILITY` 通过读取系统已启用服务列表检查未来组件名 `com.yanbo.androidagent.accessibility.AgentAccessibilityService`。因为阶段 05 不声明该服务，通常结果为 `REQUIRED`；不得伪造 `GRANTED`。
- 权限引导通过 `Settings.ACTION_ACCESSIBILITY_SETTINGS` 打开系统设置；无法打开时显示可测试错误，不崩溃。
- `SCREEN_CAPTURE` 固定报告 `NOT_AVAILABLE_YET`，文案明确由阶段 07 接入；本阶段不发起授权。
- `StartEligibility` 必须要求配置有效且 `ACCESSIBILITY == GRANTED`。屏幕截图尚未实现的事实必须显示，但不允许本阶段假装已获得。
- 即使资格满足，点击启动也只发出一次不可执行的 `TaskStartRequest` 交接事件并显示“等待阶段 06 执行器”；不得操作其他应用。

控制台稳定标签：

```text
page_agent_console
field_query
field_concert_id
field_ticket_tier
field_quantity
field_click_interval
field_max_clicks
field_click_duration
field_task_timeout
text_target_package
status_accessibility
status_screen_capture
action_open_accessibility_settings
action_refresh_capabilities
action_save_task
action_start_task
text_start_block_reason
```

## 实施步骤

1. 定义 `AgentTaskConfig` 和纯函数 `TaskConfigValidator`。每个非法字段必须返回稳定字段级错误，不能只返回笼统失败。
2. 配置 Room：`AgentTaskEntity`、`AgentTaskDao`、`AgentDatabase` 和仓库。数据库只保存当前任务配置；Flow 必须在保存和进程重启后提供最后一次有效配置。
3. 数据库版本从 1 开始，禁止 `fallbackToDestructiveMigration` 作为默认策略。测试使用内存数据库并显式关闭。
4. 实现 `AgentCapability`、`CapabilityStatus`、`CapabilitySnapshot` 和 `CapabilityChecker`。Android 检查器只读取系统状态，不持有 AccessibilityService，也不注册监听。
5. 实现未来 Accessibility 组件名的精确匹配。解析系统服务列表时使用 `ComponentName`，不得用不安全的字符串 contains 判断其他应用服务为本应用授权。
6. 实现 `PermissionSettingsLauncher` 打开 `Settings.ACTION_ACCESSIBILITY_SETTINGS`，捕获没有处理 Activity 的情况并返回结构化失败。
7. 实现 `StartEligibility`：聚合配置校验和能力状态，输出 `canStart` 及有序阻断原因。未授权时必须包含可见原因。
8. 实现 `AgentConsoleViewModel`，以 `StateFlow<AgentConsoleUiState>` 暴露表单、保存状态、能力快照、阻断原因和一次性启动请求。耗时存储和能力刷新使用 Coroutines。
9. 实现紧凑、可滚动的 Compose 控制台。使用下拉选项选择票档、步进/数字输入配置数值、状态行展示能力、明确按钮保存/刷新/打开设置/启动。连续点击控件必须把 `rapidClickIntervalMs >= 100`、`maxRapidClicks <= 100`、`maxRapidClickDurationMs <= 15000` 显示和校验为不可放宽的硬边界；`taskTimeoutMs` 继续作为独立有界设置。
10. `targetPackage` 只读显示为 `com.yanbo.faketicket`。禁止普通用户输入任意目标包，避免在后续阶段绕过白名单。
11. 当表单无效或 Accessibility 未授权时禁用 `action_start_task`，并通过 `text_start_block_reason` 显示全部当前阻断原因。
12. 点击保存只持久化有效配置；无效配置保留在表单供修正，但不得覆盖最后一份有效配置。
13. 点击启动时再次校验最新配置和能力快照，防止 UI 状态陈旧；通过后只创建 `TaskStartRequest`，不得启动服务、FakeTicketApp 或任何自动动作。
14. 不在 Manifest 中声明 Accessibility service；加入测试防止阶段 05 意外出现该声明或对应实现类。
15. 按测试优先要求完成验证，并在应用回到前台时刷新能力状态。

## 测试优先要求

- 先写 `TaskConfigValidatorTest`，覆盖所有边界值、空查询、未知票档、错误包名，以及每个范围上下界；连续点击必须显式覆盖 interval `99/100`、clicks `100/101`、duration `15000/15001`，任务总超时边界单独覆盖。
- 先写 `RoomTaskConfigRepositoryTest`，覆盖保存有效配置、观察 Flow、重建数据库后读取和无效配置不落库。使用 instrumented 内存/临时数据库，不依赖测试顺序。
- 先写 `StartEligibilityTest`，至少覆盖：有效+授权可请求、无效+授权阻止、有效+未授权阻止、多个原因顺序稳定。
- 先写 `AndroidCapabilityCheckerTest` 的可测试解析层，验证精确 `ComponentName` 匹配，其他包同名服务不能被识别为 GRANTED。
- 先写 `AgentConsoleViewModelTest`，验证 StateFlow 表单更新、保存、刷新能力和启动前二次校验。
- 先写 `AgentConsoleScreenTest`：默认目标包只读；未授权时启动按钮禁用；非法数量显示字段错误；点击权限引导调用 launcher；能力刷新后 UI 更新。
- 增加 Manifest 契约测试或确定性静态检查，断言阶段 05 没有 `<service ... BIND_ACCESSIBILITY_SERVICE>` 声明。
- 每个生产行为必须经过失败测试再实现；不得通过硬编码测试环境为 GRANTED 绕过权限检查。

## 构建与测试命令

以阶段 01 已确认任务名为准，预期命令为：

```bash
./gradlew :android-agent:testDebugUnitTest
./gradlew :android-agent:lintDebug
./gradlew :android-agent:assembleDebug
./gradlew :android-agent:connectedDebugAndroidTest
```

为防止破坏双模块基线，再执行：

```bash
./gradlew :fake-ticket-app:testDebugUnitTest :fake-ticket-app:assembleDebug
```

任务名需要核实时执行：

```bash
./gradlew :android-agent:tasks
```

**阶段 01 完成记录中的真实任务名是执行依据，本文命令仅为标准 Android 插件下的预期名称。** Room 和 Compose 测试需要 Android 运行环境的部分必须通过 connected 测试执行，不能将未执行记录为通过。

## 人工验证

1. 冷启动 AndroidAgent，确认直接进入 `page_agent_console`，所有默认配置与固定契约一致。
2. 修改查询词、票档、数量和超时，保存后杀死并重启应用，确认最后一份有效配置恢复。
3. 分别输入数量 0、点击间隔 99、最大次数 101、持续时间 15001、未知票档或空查询，确认字段级错误出现、保存不覆盖有效配置、启动被禁用；100 ms、100 次、15000 ms 的硬边界值必须可保存。
4. 确认目标包名只读显示 `com.yanbo.faketicket`，界面没有输入任意包名的路径。
5. 在 Accessibility 未授权状态确认 `status_accessibility` 为 REQUIRED、阻断原因可见且启动按钮不可用。
6. 点击权限引导，确认打开系统无障碍设置；返回应用后能力自动刷新。由于阶段 05 尚未声明服务，不能要求列表中出现 Agent 服务。
7. 确认屏幕截图状态显示 NOT_AVAILABLE_YET 且没有弹出 MediaProjection 授权。
8. 检查系统无障碍服务列表和应用 Manifest，确认没有 AndroidAgent Accessibility 服务组件。
9. 使用测试替身模拟 ACCESSIBILITY 为 GRANTED，确认点击启动只产生一个 `TaskStartRequest` 和“等待阶段 06 执行器”状态，不打开 FakeTicketApp、不点击屏幕。
10. 在窄屏设备滚动控制台，确认所有字段、状态和按钮可访问且无重叠。

## 验收标准

- 任务配置字段、默认值、范围和固定白名单完全符合契约。
- 有效配置可持久化并通过 Flow 恢复；无效配置不能覆盖最后一份有效配置。
- 权限检查精确识别未来 Accessibility 组件，不把其他服务误判为授权。
- 未授权或配置无效时启动始终被阻止，并显示具体原因。
- 权限引导能打开系统设置或返回结构化失败，应用不崩溃。
- SCREEN_CAPTURE 如实显示 NOT_AVAILABLE_YET，不请求权限或伪造授权。
- 即使测试模拟资格满足，也只产生 `TaskStartRequest`，不执行跨应用动作。
- Manifest 不包含 Accessibility service，代码中不包含 Accessibility 节点或动作内部实现。
- Agent 单元测试、Room/Compose 测试、Lint 和 Debug 构建通过；FakeTicketApp 基线未被破坏。

## 必须保留的证据

- 配置校验、StartEligibility、能力解析和 ViewModel 单元测试报告。
- Room 持久化及 Compose 控制台 connected 测试报告。
- 未授权控制台、字段错误、系统设置引导返回后、SCREEN_CAPTURE 未接入状态的截图，存入 `docs/images/test-results/stage-05/`。
- Manifest 检查结果，证明不存在 Accessibility service 声明。
- 模拟 GRANTED 时只生成一个 `TaskStartRequest`、没有跨应用动作的测试记录。
- AndroidAgent Lint、APK 路径、实际命令和退出码，以及 FakeTicketApp 回归构建结果。

## 失败处理与停止条件

- 未授权时仍能触发启动请求、无效配置仍落库或目标包可改为任意值时立即停止并修复。
- 权限检查使用模糊字符串匹配、误判其他服务为本应用服务或伪造 GRANTED 时，本阶段不通过。
- Manifest 出现 Accessibility service、代码实现节点读取/动作执行或启动 FakeTicketApp 时，视为越过阶段 06 边界，停止并移除范围外实现。
- Room 数据库测试泄漏、迁移策略破坏数据或进程重启不能恢复配置时不得进入下一阶段。
- 任一核心测试、Lint、Agent assemble 或 FakeTicketApp 回归构建失败时不得通过门禁。
- 无设备导致 Room/Compose connected 测试未运行时必须如实记录；未经负责人明确接受，不得宣称阶段通过。

## 完成记录模板

```text
阶段编号：05
最终状态：VERIFIED / FAILED / BLOCKED
执行日期：
阶段 04 门禁证据：
改动文件：
配置模型、默认值与校验：
Room 持久化实现：
能力检查与权限引导：
Accessibility 未实现边界检查：
实际命令与退出码：
单元测试结果与报告路径：
Room/Compose 测试结果与报告路径：
Lint、Agent APK 与 FakeTicket 回归结果：
人工验证结果：
截图及其他证据路径：
未执行项及原因：
已知限制：
下一阶段门禁结论：VERIFIED / FAILED / BLOCKED
```

## 下一阶段门禁

只有同时满足以下条件才能开始阶段 06 `Accessibility 节点观测与基础动作`：

- 阶段 05 自动测试和适用的人工验证通过。
- 任务配置可持久化，字段校验、固定目标包白名单和阻断原因可验证。
- 未授权时无法启动，能力状态不会被伪造。
- `TaskStartRequest` 接口已冻结，可由阶段 06 执行层消费。
- Manifest 和代码确认尚未实现 AccessibilityService 内部能力。
- FakeTicketApp 阶段 04 契约与构建未被破坏。

阶段 06 必须在此基础上新增真正的 Accessibility service、声明和节点/动作实现；不得回退或绕过阶段 05 的配置、能力和白名单门禁。

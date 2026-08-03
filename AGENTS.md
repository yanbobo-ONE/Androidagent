# Android Agent 开发规则

本文件是本仓库对 AI 编程工具的统一执行规则。若本文件与用户最新明确指令冲突，以用户指令为准；若与项目规范文档冲突，先停止并报告 `BLOCKED`，不得自行选择一套继续实现。

## 开始工作

1. 先读取根目录 `README.md`。
2. 再读取 `00_项目执行总览.md`，确认当前唯一允许执行的阶段和前置门禁。
3. 只读取当前阶段文档及该文档明确引用的 `docs/reference/` 文件，不提前执行其他阶段。
4. 检查 `git status`，理解已有修改；不得撤销、覆盖或删除用户及其他 Agent 未产生的修改。
5. 阶段 01 前不猜测 Gradle task；阶段 01 完成后以仓库实际输出的 task 名称为准。

## 阶段纪律

- 一次只能执行一个阶段。
- 必做阶段必须按 `01 -> 02 -> ... -> 14` 顺序执行。
- 前一阶段没有 `VERIFIED`，禁止开始下一阶段。
- 当前阶段的测试、人工验证、安全检查或证据任一失败，状态只能是 `FAILED` 或 `BLOCKED`。
- 禁止预做后续阶段、修改后续阶段状态或使用后续模块补齐当前门禁。
- 阶段 15 是可选 LLM 扩展，只能在阶段 14 `VERIFIED` 后执行或标记 `SKIPPED_OPTIONAL`。
- 每个阶段结束后必须停止，不得在同一任务中自动进入下一阶段。

## 修改范围

- 只修改当前阶段文档列出的允许路径。
- 跨阶段修改、修改稳定契约、修改历史文档或扩大权限前，先报告并停止。
- 采用最小实现，避免无关重构、重复模型和未经需求证明的兼容层。
- 新增共享类型前先检查 `docs/reference/02_页面状态与数据契约.md`，不得在阶段文档或不同模块重复定义冲突版本。
- 所有图片、架构图、固定 OCR 样本和筛选后的测试证据放入 `docs/images/`；运行期原始截图必须留在 Android 应用私有目录。
- 不在仓库提交 API Key、密码、私钥、keystore、真实用户数据或未脱敏截图。

## 固定工程契约

- 项目交付两个原生 Kotlin Android APK：`:fake-ticket-app` 和 `:android-agent`。
- FakeTicketApp 包名和 namespace：`com.yanbo.faketicket`。
- AndroidAgent 包名和 namespace：`com.yanbo.androidagent`。
- `minSdk = 26`；完整兼容性验证覆盖 Android 10 至 15。
- UI 使用 Jetpack Compose；异步使用 Kotlin Coroutines 和 `Flow`/`StateFlow`。
- MVP 本地离线运行，不依赖 PC、Web 管理端、云端后端或远程调度。
- MVP 决策链为 `Accessibility -> Screenshot/OCR when needed -> StateDetector -> RuleDecisionProvider -> ActionValidator -> ActionExecutor -> PostActionVerifier`。
- 优先使用 Accessibility 的 resource-id、contentDescription 和文本；OCR 只作为同一有效帧的降级定位。
- OCR 坐标动作最低可执行置信度为 `0.85`；低置信度、无效或过期结果只能审计，不能生成动作。
- OpenCV 不是 MVP 强制依赖；只有节点和 OCR 实测不足时才单独评估。
- LLM 不是 MVP 必需能力；默认使用 `RuleDecisionProvider`，扩展必须实现同一 `DecisionProvider` 契约并经过 `ActionValidator`。

## 安全边界

- Agent 只允许操作自研 FakeTicketApp，不得操作真实票务平台或任何第三方应用。
- 每次启动目标应用和每个屏幕动作前都必须校验目标包名和构建生成的签名证书 SHA-256。
- 前台包名离开 `com.yanbo.faketicket`、签名不匹配、签名不可读或值为空时，立即停止动作。
- 所有候选动作必须经过 `ActionValidator`；Provider、LLM、调试入口和执行器不得绕过它。
- 不得使用固定绝对坐标作为默认定位方式，不得把旧 Observation、旧帧或旋转前坐标用于动作。
- 连续点击只允许在 `WAIT_SALE` 或 `BUY_READY` 且目标已重新验证时启动。
- 连续点击硬限制：间隔不低于 `100 ms`、最多 `100` 次、最长 `15` 秒；任务配置只能进一步收紧。
- 连续点击必须支持用户停止、包失焦、状态变化、目标消失或移动、次数上限、持续时间上限和任务总超时。
- 禁止验证码、风控、排队、频控、平台限制或 Android 安全机制绕过。
- 禁止真实支付、真实资金、真实账号、真实个人信息和网络上传原始截图、OCR 原文、完整节点树或运行日志。
- 可选 `llm` flavor 只有在用户逐次开启并确认最小脱敏摘要后才能联网；默认 `offline` MVP 不声明 `INTERNET`。

## 测试与证据

- 状态机、规则、OCR 归一化、元素定位、动作校验、限速器和恢复计数必须测试先行。
- 不使用空测试、恒真断言、忽略测试、放宽断言或删除失败样本制造通过结果。
- 实际运行构建、Lint、单元测试、Compose UI 测试和 instrumented test；未执行的命令必须明确标记未执行。
- 无障碍授权、截图授权、应用切换、OCR、连续点击停止和完整流程需要按阶段要求在真实设备验证。
- 每阶段证据至少包含命令和退出码、测试报告、人工验证、设备信息、关键日志/截图、失败修复记录和门禁结论。
- 最终验收要求正常流程连续 30 次至少成功 29 次；`NETWORK_ERROR`、`BLOCKING_DIALOG`、`UNKNOWN_PAGE` 各执行 10 次。
- 不得宣称支持所有 Android 手机，只能报告实际验证过的设备、版本和限制。

## 交接格式

阶段结束回复必须包含：

- 阶段编号和最终状态：`VERIFIED`、`FAILED` 或 `BLOCKED`。
- 改动文件和关键实现。
- 实际命令、工作目录、退出码和结果。
- 自动化测试、人工验证和安全负向验证。
- 证据路径、失败与修复、已知限制和阻塞项。
- 下一阶段门禁结论。

不得因为阶段通过就自动开始下一阶段。

## Git 规则

- 提交前检查 `git status`、`git diff` 和最近提交记录。
- 只暂存当前任务相关文件。
- 提交信息使用团队格式，例如：`[docs]: 增加 Agent 执行规则`。
- 未经用户明确要求，不创建 PR、不推送、不发布、不打包 APK。
- 不使用 `git reset --hard`、`git checkout --`、强制推送或 amend 覆盖历史。
- 完成后报告实际提交、验证命令和未执行项目，不虚构构建、测试或部署结果。

## 规范入口

- [项目 README](README.md)
- [项目执行总览](00_项目执行总览.md)
- [总体架构与技术选型](docs/reference/01_总体架构与技术选型.md)
- [页面状态与数据契约](docs/reference/02_页面状态与数据契约.md)
- [安全边界与限制](docs/reference/05_安全边界与限制.md)

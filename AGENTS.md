# Android Agent 开发规则

本文件规定 AI 编程工具在本仓库中的执行顺序。用户最新明确指令优先；规范之间出现冲突时，将当前阶段标记为 `BLOCKED` 并停止实现。

## 开始工作

1. 读取根目录 `README.md`。
2. 读取 `00_项目执行总览.md`，只选择其中唯一标记为 `READY` 或 `IN_PROGRESS` 的 v2 阶段。
3. 只读取该阶段任务包及其明确引用的 `docs/reference/` 文件。
4. 检查 `git status`，保留用户和其他 Agent 的已有修改。
5. 阶段 01 完成前不猜测 Gradle task；之后只使用仓库实际列出的 task。

旧 `docs/stages/*.md` 是 v1 历史任务包，不再作为执行依据。v2 任务包位于 `docs/stages/v2/`。

## 阶段纪律

- 必做顺序为 `00R -> 01 -> ... -> 19`；阶段 20 是可选 LLM 扩展。
- `REVALIDATION_REQUIRED` 表示仓库可能已有实现，但尚未按 v2 契约验收，不能视为完成。
- 前一阶段没有 `VERIFIED`，下一阶段不能变为 `READY` 或开始执行。
- 一次只执行一个阶段；完成、失败或阻塞后停止，不在同一任务自动进入下一阶段。
- 只修改当前阶段列出的允许路径。扩大范围或修改稳定契约前先报告并获得明确授权。
- 测试、人工验证、安全负向验证或证据任一缺失，阶段状态只能是 `FAILED` 或 `BLOCKED`。

## 固定工程契约

- 交付两个原生 Kotlin Android APK：`:fake-ticket-app` 与 `:android-agent`。
- 包名分别为 `com.yanbo.faketicket` 与 `com.yanbo.androidagent`。
- `minSdk = 26`；完整兼容验证覆盖 Android 10 至 16，只报告实际设备和系统结果。
- UI 使用 Jetpack Compose；异步使用 Coroutines 与 `Flow`/`StateFlow`。
- 默认本地离线运行，不依赖 PC、Web 管理端、云端后端或远程调度。
- 决策链固定为 `Accessibility -> Screenshot/OCR when needed -> StateDetector -> RuleDecisionProvider -> ActionValidator -> ActionExecutor -> PostActionVerifier`。
- Accessibility 的 resource-id、contentDescription、文本和节点关系优先；OCR 仅作同一有效帧的降级定位。
- 页面状态置信度最低为 `0.90`，OCR 坐标动作最低为 `0.85`；歧义、低置信度、无效或过期结果只可审计。
- OpenCV 和 LLM 均不是默认链路的必需能力。

## 目标与安全

目标身份、执行模式、逐级解锁、连续点击、隐私和停止条件的唯一规范是 [安全边界与限制](docs/reference/05_安全边界与限制.md)。所有阶段必须遵守以下硬门禁：

- FakeTicketApp 是首个完整自动化和回归目标。
- 真实目标当前仅允许已批准的 Android 大麦目标配置；普通 UI 不能输入任意包名或证书摘要。
- 真实大麦由用户手动打开并返回约定入口页前台；AndroidAgent 只在身份校验通过后接管，不主动启动或重启真实目标。
- 真实目标按 `READ_ONLY -> NAVIGATION -> PURCHASE_ASSIST` 逐级验收，每次任务由用户显式确认。
- 每次启动和每个屏幕动作前校验当前目标配置、前台包名、安装包版本和已批准签名证书。
- 所有屏幕动作都经过 `ActionValidator`；Provider、LLM、调试入口和执行器没有旁路。
- 不使用固定绝对坐标，不复用旧 Observation、旧帧或旋转前坐标。
- 连续点击默认间隔 `200 ms`、硬下限 `100 ms`、最多 `100` 次、最长 `15` 秒；只能作用于重新验证的“预约抢票”或“立即购买”。
- 检测到排队后立即停止连续点击并只观察结果；不刷新、返回或自动重排。
- 验证码、风控、登录失效、未知页面、多候选歧义、包失焦、金额超限或支付页均立即停止。
- 允许在用户确认的任务中点击提交订单；进入支付页后停止，支付只能由用户本人完成。
- 不绕过验证码、风控、排队、频控、平台限制或 Android 安全机制。
- 原始截图、OCR 原文、完整节点树和运行日志只保存在应用私有目录，不上传也不提交仓库。

## 测试与证据

- 状态机、规则、文本归一化、元素定位、动作校验、限速器和恢复计数测试先行。
- 实际运行构建、Lint、单元测试、Compose UI 测试和 instrumented test；未执行项明确记录。
- 无障碍、截图、应用切换、OCR、连续点击停止和完整流程按阶段要求在真机验证。
- FakeTicketApp 最终基线为正常流程连续 30 次至少成功 29 次，三类异常各 10 次。
- 真实目标先完成固定样本与真机只读识别，再验证非支付导航；真实订单提交不作为批量自动回归。
- 证据包含命令、工作目录、退出码、测试报告、设备信息、关键日志/截图、失败修复和门禁结论。
- 仓库不提交 API Key、密码、私钥、keystore、真实账号、个人信息或未脱敏截图。

## Git 与交接

- 提交前检查 `git status`、`git diff` 和最近提交，只暂存当前阶段文件。
- 提交信息使用团队格式，例如 `[docs]: 重建真实目标执行规范`。
- 未经用户明确要求，不创建 PR、不推送、不发布、不打包 APK。
- 不使用硬重置、强制签出、强推或 amend 覆盖历史。
- 阶段回复包含状态、改动、命令及退出码、自动化与人工验证、证据、失败修复、限制、阻塞和下一阶段门禁。

## 规范入口

- [项目 README](README.md)
- [项目执行总览](00_项目执行总览.md)
- [领域语言](CONTEXT.md)
- [ADR 0001](docs/adr/0001-user-enabled-real-ticketing-target.md)
- [总体架构](docs/reference/01_总体架构与技术选型.md)
- [页面与数据契约](docs/reference/02_页面状态与数据契约.md)
- [测试策略](docs/reference/04_测试策略与设备矩阵.md)
- [安全边界](docs/reference/05_安全边界与限制.md)
- [大麦页面识别基线](docs/reference/06_大麦页面识别基线.md)

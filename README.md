# Android Agent

Android Agent 是一个纯 Android、本地运行的双 APK 项目：

- `fake-ticket-app`：提供受控的演唱会搜索、开售、选票、下单、模拟支付和异常注入场景。
- `android-agent`：通过无障碍节点、截图、本地 OCR、有限状态机和规则引擎自动操作 `fake-ticket-app`。

项目不依赖 PC、Web 管理端、云端后端或远程调度。工程基线为 `minSdk 26`（Android 8.0），MVP 完整兼容性验证覆盖 Android 10 至 15；Android 8 和 9 只要求可安装并通过基础能力检查，不属于完整端到端兼容承诺。

## 规范执行入口

[`00_项目执行总览.md`](00_项目执行总览.md) 是本项目唯一规范执行入口。它定义阶段顺序、依赖门禁、状态台账、标准工作流、验证证据和交接格式。任何实现工作都必须从该文件选择一个阶段，并且在当前阶段通过门禁前不得进入下一阶段。

规范依据与共享资料：

- [已批准的系统设计](docs/superpowers/specs/2026-08-03-android-agent-executable-docs-design.md)
- [文档体系实施计划](docs/superpowers/plans/2026-08-03-executable-documentation-system.md)
- [阶段任务包索引](00_项目执行总览.md#阶段顺序与进度)
- [总体架构与技术选型](docs/reference/01_总体架构与技术选型.md)
- [页面状态与数据契约](docs/reference/02_页面状态与数据契约.md)
- [Auto.js 能力调研](docs/reference/03_Autojs能力调研.md)
- [测试策略与设备矩阵](docs/reference/04_测试策略与设备矩阵.md)
- [安全边界与限制](docs/reference/05_安全边界与限制.md)
- [图片与验收证据目录](docs/images/README.md)

## MVP 决策链

MVP 使用确定性的本地决策链：

```text
Accessibility 节点
-> 必要时截图和本地 OCR
-> 页面状态检测
-> RuleDecisionProvider
-> ActionValidator
-> ActionExecutor
-> 页面变化验证
```

元素定位依次使用 `resource-id/contentDescription/text`、OCR 文本与边界，仍无法确认时进入有限失败恢复。在线 LLM 不进入 MVP 关键路径；`LlmDecisionProvider` 只属于可选阶段 15。OpenCV 也是可选增强，不是构建、运行或验收 MVP 的必需依赖。

Auto.js 仅作为能力和实现方式的参考资料，不是正式依赖、运行时或交付物。正式实现采用原生 Kotlin 与 Android API，具体结论见 [Auto.js 能力调研](docs/reference/03_Autojs能力调研.md)。

## 安全边界

Agent 只允许操作配置白名单中的 FakeTicketApp 包名，不得用于真实票务平台、真实支付、真实资金或真实用户数据。前台包名离开 FakeTicketApp 时必须立即暂停动作；每个动作必须通过 `ActionValidator`；连续点击只允许在规定状态和已重新验证的目标元素上运行，并受最小间隔、最大次数、最大持续时间、任务超时和用户全局停止控制。

项目不实现验证码、风控、平台限制或 Android 安全机制的绕过。

## 历史文档

以下根目录文档保留用于追溯，但属于历史草稿，均不是执行依据：

- [规划.md](规划.md)
- [01_项目总体规划.md](01_项目总体规划.md)
- [Android-Agent完整设计方案.md](Android-Agent完整设计方案.md)

如历史文档与规范执行入口、已批准设计、阶段任务包或共享契约冲突，以 [`00_项目执行总览.md`](00_项目执行总览.md) 及其链接的规范文档为准。未经用户确认，不删除或迁移这些历史文档。

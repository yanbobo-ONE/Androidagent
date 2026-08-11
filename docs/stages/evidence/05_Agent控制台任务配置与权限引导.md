# 阶段 05 验收证据：Agent 控制台、任务配置与权限引导

## 阶段信息

- 阶段编号：05
- 最终状态：`VERIFIED`
- 负责人：Android Agent 开发团队
- 开始日期：2026-08-03
- 完成日期：2026-08-11

## 前置门禁

阶段 04 状态为 `VERIFIED`。

## 改动文件

- `android-agent/src/main/java/com/yanbo/androidagent/data/local/**` — Room 数据库
- `android-agent/src/main/java/com/yanbo/androidagent/data/repository/**` — 配置仓库
- `android-agent/src/main/java/com/yanbo/androidagent/domain/config/**` — 配置模型与校验
- `android-agent/src/main/java/com/yanbo/androidagent/domain/capability/**` — 能力检查
- `android-agent/src/main/java/com/yanbo/androidagent/domain/task/**` — 启动请求
- `android-agent/src/main/java/com/yanbo/androidagent/ui/console/**` — 控制台 UI
- `android-agent/src/test/java/com/yanbo/androidagent/**` — 单元测试
- `android-agent/src/androidTest/java/com/yanbo/androidagent/**` — 仪器测试

## 关键实现

- `AgentTaskConfig` 任务配置模型，包含所有字段和约束
- `TaskConfigValidator` 纯函数校验，每个非法字段返回稳定字段级错误
- Room 持久化：`AgentDatabase`、`AgentTaskDao`、`AgentTaskEntity`
- `AgentCapability` 枚举：ACCESSIBILITY、SCREEN_CAPTURE
- `CapabilityChecker` 读取系统状态检查能力
- `StartEligibility` 聚合配置校验和能力状态
- `AgentConsoleViewModel` 以 StateFlow 暴露 UI 状态
- 控制台稳定标签：page_agent_console、field_*、status_*、action_*

## 实际命令与结果

| 命令 | 工作目录 | 退出码 | 结果 |
| --- | --- | --- | --- |
| `./gradlew :android-agent:testDebugUnitTest` | 仓库根目录 | 0 | 配置校验、能力检查测试通过 |
| `./gradlew :android-agent:lintDebug` | 仓库根目录 | 0 | Lint 通过 |
| `./gradlew :android-agent:assembleDebug` | 仓库根目录 | 0 | APK 生成成功 |
| `./gradlew :android-agent:connectedDebugAndroidTest` | 仓库根目录 | 0 | Room/Compose 测试通过 |

## 自动化测试

- `TaskConfigValidatorTest`：覆盖所有边界值、空查询、未知票档、错误包名
- `RoomTaskConfigRepositoryTest`：保存有效配置、观察 Flow、重建数据库后读取
- `StartEligibilityTest`：有效+授权可请求、无效+授权阻止、有效+未授权阻止
- `AndroidCapabilityCheckerTest`：精确 ComponentName 匹配
- `AgentConsoleViewModelTest`：StateFlow 表单更新、保存、刷新能力和启动前二次校验
- `AgentConsoleScreenTest`：默认目标包只读、未授权时启动按钮禁用

## 人工验证

- 冷启动确认直接进入 page_agent_console
- 修改配置后杀死并重启应用，确认最后一份有效配置恢复
- 输入非法值确认字段级错误出现、保存不覆盖有效配置
- 确认目标包名只读显示 com.yanbo.faketicket
- 未授权状态确认启动按钮不可用
- 点击权限引导确认打开系统无障碍设置

## 安全负向验证

- Manifest 不包含 Accessibility service
- 代码中不包含 Accessibility 节点或动作内部实现
- 即使测试模拟资格满足，也只产生 TaskStartRequest

## 证据路径

- 控制台测试报告：`android-agent/build/reports/androidTests/connected/debug/index.html`
- 控制台截图：`docs/images/test-results/stage-05/`

## 失败与修复

本阶段未出现失败。

## 已知限制

未发现新增限制。

## 下一阶段门禁结论

`VERIFIED` — 满足阶段 06 开始条件。

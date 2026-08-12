# 阶段 06：目标身份与 Accessibility 观测

- 状态：`REVALIDATION_REQUIRED`
- 前置：阶段 05 `VERIFIED`

## 目标

实现 profile/包名/版本/签名验证、受控启动器和不可变 Accessibility 节点快照。服务可观测 registry 允许包，但动作仍由当前任务 profile 与 validator 逐次限制。

## 允许路径

`android-agent/src/**` 的 identity、launch、accessibility 与测试，阶段证据、本文件和总览状态。

## 门禁

同包错误签名、空摘要、版本越界、包切换、空根和重复节点全部确定性拒绝；真机只在 FakeTicket 执行基础节点动作，大麦仅验证身份读取与 `READ_ONLY` 零动作。

# 阶段 04：FakeTicket 开售排队与异常场景

- 状态：`REVALIDATION_REQUIRED`
- 前置：阶段 03 `VERIFIED`

## 目标

实现可控未开售/开售、排队成功/失败/超时、售罄、网络错误、阻断弹窗、登录失效、风控、验证码和未知页 fixture，均可重置到固定初态。

## 允许路径

`fake-ticket-app/src/**`、测试专用场景入口、阶段证据、本文件和总览状态。

## 门禁

模型和 Compose 测试覆盖每个转换与重置；release 不暴露场景注入；排队 fixture 不依赖固定不可控网络。所有测试、Lint、assemble 和真机人工注入通过。

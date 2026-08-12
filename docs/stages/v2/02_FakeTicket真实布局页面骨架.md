# 阶段 02：FakeTicket 真实布局页面骨架

- 状态：`REVALIDATION_REQUIRED`
- 前置：阶段 01 `VERIFIED`

## 目标

按 reference 06 实现首页搜索、周杰伦演出卡内青岛/三亚/南京、三亚详情和预约选择页面，保留 reference 02 稳定语义 ID 与 Compose 可访问性。

## 允许路径

`fake-ticket-app/src/**`、本阶段测试证据、本文件和总览状态。

## 门禁

Compose 测试先行，覆盖页面信息层级、唯一 ID、返回导航、屏幕旋转和三亚必须位于目标演出卡内；JVM、Lint、assemble、UI 测试和真机截图验证全部通过。不得实现库存、排队、订单或 Agent 逻辑。

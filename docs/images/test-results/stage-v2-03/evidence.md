# 阶段 03 真机证据

本目录只保存 FakeTicketApp 的脱敏 fixture 页面，不包含真实账号、实名资料、票务平台页面、OCR 原文或完整节点树。

- 设备：vivo V2453A
- Android：16（API 36）
- 流程：三亚预约选择 -> 模拟订单摘要 -> 支付停止页
- 固定选择：2026-12-19 19:30、980 元票档、1 张、观演人 A fixture
- 金额：票款 980 元 + 服务费 10 元 = 合计 990 元
- 安全结论：支付停止页无支付动作；支付只能由用户本人处理
- 设备环境：截图右侧可见 vivo 系统 `com.vivo.upslide` 小窗控件，仅覆盖空白区域，未修改用户系统设置

文件：

- `01-reservation-selected.png`
- `02-order-summary.png`
- `03-payment-stop.png`

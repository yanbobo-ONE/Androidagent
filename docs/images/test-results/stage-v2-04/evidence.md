# 阶段 04 真机证据

本目录只保存 FakeTicketApp 的脱敏 fixture 页面，不包含真实账号、实名资料、真实票务平台页面、OCR 原文或完整节点树。

- 设备：vivo V2453A
- Android：16（API 36）
- 屏幕：1260x2800，560 dpi
- 流程：Debug 场景注入 -> 排队等待 -> 排队超时 -> 验证码安全停止
- 真机自动化：阶段 04 用例 3/3 通过；证据用例 1/1 通过
- 安全结论：排队结果由本地 fixture 确定，不连接网络；验证码页只提供重置，不提供绕过或继续动作
- 设备环境：截图右侧可见 vivo 系统悬浮控件，仅覆盖空白区域，未修改设备设置

文件与 SHA-256：

- `01-queue-waiting.png`：`82d0be35e6f17181077e413ee2d55a0ad00f71fea6d44c4ba7132951c168bce4`
- `02-queue-timeout.png`：`a3289e3739bca3c3365c953839eabcb70d13dd613c790e9173ed49929ca20142`
- `03-captcha-stop.png`：`f1847508cfe354a779b94899013857de1d7ced830a2c25d9d82e55f6371b2c3d`

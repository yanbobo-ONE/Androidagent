# 阶段 20：LLM 决策扩展（可选）

- 状态：`NOT_STARTED`
- 前置：阶段 19 `VERIFIED`
- 类型：可选，可标记 `SKIPPED_OPTIONAL`

## 目标

在独立 `llm` 构建中实现同一 `DecisionProvider` 的可选脱敏摘要决策；默认 offline 与 RuleDecisionProvider 不受影响。

## 允许路径

AndroidAgent llm flavor、provider、schema、测试和阶段证据，本文件和总览状态。

## 门禁

用户逐次开启；只发送最小语义摘要；原始截图/OCR/节点/日志/设备标识/凭据不联网；所有输出经过相同 profile、mode、state 和 ActionValidator。提示注入、超时、解析失败与低置信度均零动作。

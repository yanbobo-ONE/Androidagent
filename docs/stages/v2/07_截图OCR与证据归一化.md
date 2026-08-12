# 阶段 07：截图、OCR 与证据归一化

- 状态：`REVALIDATION_REQUIRED`
- 前置：阶段 06 `VERIFIED`

## 目标

建立 Accessibility 截图/MediaProjection、离线中文 OCR、同帧关联、资源释放和私有证据存储；节点足够时不强制截图。

## 允许路径

`android-agent/src/**` 的 capture/ocr/artifact 与测试，脱敏固定样本、阶段证据、本文件和总览状态。

## 门禁

固定样本 OCR、置信度边界、旋转/尺寸变化、拒绝/撤销、容量 1、Bitmap 释放和原始数据不出私有目录通过；真机验证两种可用截图路径及停止。

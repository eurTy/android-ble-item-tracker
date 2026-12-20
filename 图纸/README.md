# 定位贴片图纸

当前试装用 R0.1。原理图显示元件引脚与电气连接，PCB 布线图显示实际铜箔和过孔。点击图名可查看原尺寸图片。

| 图纸 | R0.1 当前版 | R0 历史版 |
| --- | --- | --- |
| 电路原理图 | [原理图 PNG](../hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.png) · [可编辑源文件](../hardware/Android-BLE-Tracker-R0.1/sch/Schematic1/P1.esch2) | [原理图 PNG](../hardware/Android-BLE-Tracker-R0/Tracker-R0.png) · [可编辑源文件](../hardware/Android-BLE-Tracker-R0/sch/Schematic1/P1.esch2) |
| PCB 双层布线图 | [顶面与底面](../hardware/Android-BLE-Tracker-R0.1/R0.1-PCB布线图.png) · [可编辑源文件](../hardware/Android-BLE-Tracker-R0.1/pcb/PCB1.epcb2) | [顶面与底面](../hardware/Android-BLE-Tracker-R0/R0-PCB布线图.png) · [可编辑源文件](../hardware/Android-BLE-Tracker-R0/pcb/PCB1.epcb2) |
| 器件摆放和板框尺寸 | [R0.1 摆件图](../hardware/Android-BLE-Tracker-R0.1/R0.1-PCB摆件图.png) | [R0 摆件图](../hardware/Android-BLE-Tracker-R0/R0-PCB摆件图.png) |
| 厚度与装配空间 | [R0.1 叠层图](../hardware/Android-BLE-Tracker-R0.1/R0.1-厚度叠层图.png) | [R0 叠层图](../hardware/Android-BLE-Tracker-R0/R0-厚度叠层图.png) |
| 局部复核 | [主控、钢网和天线](../hardware/Android-BLE-Tracker-R0.1/R0.1-局部核对图.png) | [原电路审核位置图](../process/2026-12-12-r0-电路核查图.svg) |

原理图和 PCB 源文件属于文件夹工程。编辑前请先[下载完整工程包](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_嘉立创完整工程.zip)，解压后从 `.eprj3` 入口打开。所有 PNG 均与对应版本工程中的原图逐字节一致。

## R0.2 FPC · 粘贴固定候选版

沿用 R0.1 的 CH592F 电路和 36 × 10 mm 外接尺寸。板框斜边改为 45°，与底层调试线平行。背面预留一片 0.20 mm PI 补强，9 个测试点集中在背面 3 × 3 阵列。旧版 2.54 mm 探针夹具无法直接复用。

[复检版原理图](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/03-Schematic.png) · [双层布线与开窗](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/01-Copper.png) · [贴装与背面 PI](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/02-Assembly.png) · [A5 实尺寸定位图](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/04-Fit-check-A5.svg)

[复检版完整工程](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.2-FPC_DFM复检版.zip) · [嘉立创源工程](../hardware/R0.2-DFM-final/Android-BLE-Tracker-R0.2-FPC/Android-BLE-Tracker-R0.2-FPC.eprj3) · [检查结果与试装说明](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/README.md) · [软板工艺确认单](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/CAM-confirmation.md)

复检版已完成嘉立创 ERC、DRC 和在线 PCB DFM。软板叠层、补强与通窗仍需 CAM 确认。合并时的[原始图纸](R0.2-FPC/)和[原始工程包](R0.2-FPC/R0.2-FPC-完整工程.zip)仅供对照。

[返回项目首页](../README.md)

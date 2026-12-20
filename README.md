# 寻贴 · Android 蓝牙防丢贴片

用 Android 查找附近的 CH592F 蓝牙贴片，让选中的贴片响铃。

[换机接续](process/RESUME.md) · [项目交接](process/PROJECT_HANDOVER.md) · [文档撰写与命名规则](CONTRIBUTING.md) · [加密原件](https://github.com/eurTy/android-ble-item-tracker/tree/migration/encrypted-20261220)

| 2026-12-20 交接 | 内容 |
| --- | --- |
| 当前版本 | R0.1 是五片硬板试装方案。R0.2 软板已完成在线 DFM 复检，联调应用为 0.2.1-lab。 |
| 工程入口 | [图纸](图纸/README.md) · [安卓](android/README.md) · [固件协议](protocol/README.md) |
| 实验与验证 | [换机校验与复现](docs/RESTORE.md) · [五片联调记录](docs/R0.2-五片联调记录.csv) |
| 下一步 | 先确认板厂工艺和电池尺寸，补板级驱动，再测首件天线、功耗与响铃。 |

## 硬板试装与交付

[进展记录](PROGRESS.md)

用 CH592F、CR2016 和板载天线验证安卓近距离查找与响铃。**R0.1 是当前五片试装版**，沿用 36 × 10 × 0.80 mm 双层 PCB。整机目标 38 × 30 mm，含背胶预计厚 3.40 mm。尚未制样，射频、功耗、响度和厚度待实测。

[R0.1 完整工程包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_嘉立创完整工程.zip) · [R0.1 五片测试 BOM](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_5片测试BOM.xlsx) · [试装与上电指南](hardware/Android-BLE-Tracker-R0.1/R0.1-布线与试装.md) · [独立图纸目录](图纸/)

## R0.2 双层 FPC 候选版

[DFM 复检版完整工程包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.2-FPC_DFM复检版.zip) · [嘉立创源工程](hardware/R0.2-DFM-final/Android-BLE-Tracker-R0.2-FPC/Android-BLE-Tracker-R0.2-FPC.eprj3) · [原理图](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/03-Schematic.png) · [双面布线](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/01-Copper.png) · [贴装与补强](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/02-Assembly.png) · [A5 定位图](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/04-Fit-check-A5.svg)

[复检记录](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/README.md) · [板厂工艺确认单](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/CAM-confirmation.md) · [五片机贴用量](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/R02-SMT-5pcs.csv)

下列链接保留 PR #1 合并时的原始版本，打样评估请使用上方 DFM 复检版。

[完整工程包](图纸/R0.2-FPC/R0.2-FPC-完整工程.zip) · [电路原理图](图纸/R0.2-FPC/R0.2-FPC-电路原理图.png) · [PCB 双层布线图](图纸/R0.2-FPC/R0.2-FPC-PCB布线图.png) · [摆件与工艺图](图纸/R0.2-FPC/R0.2-FPC-摆件与工艺图.png) · [A5 实尺寸定位图](图纸/R0.2-FPC/R0.2-FPC-A5定位图.svg)

R0.2 用于粘贴固定，沿用 R0.1 电路和 36 × 10 mm 外形范围，板框斜边改为 45°。背面增加 0.20 mm PI 补强，9 个测试点排成 3 × 3 阵列，横向节距 1.35 mm、纵向节距 1.50 mm。**原 2.54 mm 针床无法直接复用。**

复检版解压后先看 `R02-FPC-DFM-final/README.md`，制造文件和坐标须配套使用。嘉立创原生 ERC、DRC 均通过，在线 PCB DFM 余 76 项线宽提示和 1 项天线开路端提示，危险项为 0。官网 PDF 封面显示默认喷锡绿油。实际目标是 0.11 mm 双层软板、黄膜和沉金，打样前需按工艺确认单复核叠层、补强和通窗，并核对实物电池焊片。

## R0.1 电路原理图

[放大查看原理图](hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.png) · [嘉立创原理图源文件](hardware/Android-BLE-Tracker-R0.1/sch/Schematic1/P1.esch2) · [逐脚网表](hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.net)

[![R0.1 电路原理图，包含供电、主控、时钟、射频、按键、压电驱动和烧录测试点](hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.png)](hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.png)

## R0.1 PCB 双层布线图

[放大查看铜箔](hardware/Android-BLE-Tracker-R0.1/R0.1-PCB布线图.png) · [嘉立创 PCB 源文件](hardware/Android-BLE-Tracker-R0.1/pcb/PCB1.epcb2) · [带尺寸摆件图](hardware/Android-BLE-Tracker-R0.1/R0.1-PCB摆件图.png) · [厚度叠层图](hardware/Android-BLE-Tracker-R0.1/R0.1-厚度叠层图.png) · [钢网与射频细节](hardware/Android-BLE-Tracker-R0.1/R0.1-局部核对图.png)

[![R0.1 双层铜箔布线，顶面正视与翻板后的底面](hardware/Android-BLE-Tracker-R0.1/R0.1-PCB布线图.png)](hardware/Android-BLE-Tracker-R0.1/R0.1-PCB布线图.png)

## 预期使用流程

[联动方案和实机接入步骤](docs/R0.2-安卓联动方案.md) · [Android 12+ 调试 APK](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Finder-0.2.1-debug.apk) · [完整联调包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Android-Lab.zip) · [安卓源码](android/README.md) · [CH592F 协议](protocol/README.md) · [五片实测记录表](docs/R0.2-五片联调记录.csv)

[安卓交互演示](docs/R0.2-安卓交互演示.html) · [五片测试 BOM 与使用逻辑](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_5片测试BOM.xlsx)

将 HTML 文件保存到本机，用浏览器打开。默认从找钱包开始，也可点「首次添加」从头体验。演示只模拟一件物品，切换场景可重试。页面不调用蓝牙、相机或扬声器，关闭后不保存输入。

R0.2 双层 FPC 沿用 R0.1 的单按键和压电片。安卓联调版在 Android 16 模拟器上通过了[应用状态测试](process/2026-12-13-R02-Android/verification.json)。没有样机也可点「体验模拟找物」。下表为实板联调目标。CH592F 已有协议状态机和蓝牙服务接口，仍需接入板级驱动、编译及烧录，尚未与手机实测。

| 场景 | 用户操作 | 预期反馈 |
| --- | --- | --- |
| 首次使用 | 打开蓝牙，点「添加贴片」，扫包装内卡、命名。未绑定时长按贴片约 2 秒并松手，点「验证并添加」，允许「附近设备」。 | 约 60 秒内完成配对，手机显示绑定成功后试响，再固定贴片。若超时可长按重试。 |
| 附近查找 | 在「我的物品」中点选物品，持手机走动。 | 贴片平时低功耗广播。手机只显示信号强、中、弱，不显示米数或方向。 |
| 响铃与停止 | 点「响铃」，找到后点「停止响铃」或短按贴片。 | 验证绑定并收到贴片确认后，手机才显示「响铃中」。单次约 10 秒自动停，断连后计时仍有效。 |
| 附近暂未发现 | 扫描约 10 秒仍未找到时，回想上次使用物品的地方，回到附近重试。 | 仅显示本机最后发现时间，首次没有记录时显示「暂无记录」。没有 GPS、远程响铃或众包协寻。 |
| 低电与换机 | 低电时准备换新贴片。换手机或转让时，保留内卡，长按实体键约 8 秒恢复出厂。 | 连接时读取电量，显示正常或低电量。重置会清除旧绑定，需在新手机上用原配对码重新添加。 |

## R0.1 打开和试装

1. 下载完整工程包并解压，保留 `pcb` 和 `sch` 子目录。在嘉立创 EDA 专业版打开 [Android-BLE-Tracker-R0.1.eprj3](hardware/Android-BLE-Tracker-R0.1/Android-BLE-Tracker-R0.1.eprj3)。
2. 按 [单板 SMT 用料](hardware/Android-BLE-Tracker-R0.1/R0.1-SMT-BOM.csv)、[贴片坐标](hardware/Android-BLE-Tracker-R0.1/R0.1-SMT-14.csv) 和 [Gerber 与钻孔](hardware/Android-BLE-Tracker-R0.1/R0.1-Gerber.zip) 核对装配。每板 14 个顶面贴装位、2 个手焊件。R4 和 C8 必装，C5、C6、C7 首批留空。
3. 先装一片。电池断开时，从底面 TP9、TP2 限流供电，顶面 TP1 检查 R4 后的电压。按试装指南验证功能后，再装其余四片。

用 [首件测试记录表](docs/R0.1-首件测试记录.md) 记录五片的启动、休眠、响铃压降、通信表现和整机尺寸。

## 核验与版本

嘉立创专业版重新打开 R0.1 后，原理图和 PCB 严格检查均为 0 项错误，23 条命名网络全部连通，飞线 0 条。制造文件复核未发现开路和异网短路。

| 版本 | 工程 | 记录 |
| --- | --- | --- |
| R0.2 · FPC 候选版 | [图纸与完整工程包](图纸/R0.2-FPC/) | [合并核验](process/2026-12-13-r02-fpc-合并核验.json) |
| R0.1 · 当前试装版 | [工程目录](hardware/Android-BLE-Tracker-R0.1/) | [布线与装配核验](process/2026-12-12-r01-布线与装配核验.json) |
| R0 · 历史版 | [原始工程](hardware/Android-BLE-Tracker-R0/) | [原电路审核](process/2026-12-12-r0-电路审核.md) |

[项目进度](PROGRESS.md) · [历史核验和存档](process/) · [历次工程包与预算表](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/)

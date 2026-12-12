# 安卓 BLE 定位贴片

用 CH592F、CR2016 和板载天线验证安卓近距离查找与响铃。**R0.1 是当前五片试装版**，沿用 36 × 10 × 0.80 mm 双层 PCB。整机目标 38 × 30 mm，含背胶预计厚 3.40 mm。尚未制样，射频、功耗、响度和厚度待实测。

[完整工程包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_嘉立创完整工程.zip) · [五片测试 BOM](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_5片测试BOM.xlsx) · [试装与上电指南](hardware/Android-BLE-Tracker-R0.1/R0.1-布线与试装.md) · [独立图纸目录](图纸/)

## 电路原理图

[放大查看原理图](图纸/R0.1-电路原理图.png) · [嘉立创原理图源文件](hardware/Android-BLE-Tracker-R0.1/sch/Schematic1/P1.esch2) · [逐脚网表](hardware/Android-BLE-Tracker-R0.1/Tracker-R0.1.net)

[![R0.1 电路原理图，包含供电、主控、时钟、射频、按键、压电驱动和烧录测试点](图纸/R0.1-电路原理图.png)](图纸/R0.1-电路原理图.png)

## PCB 双层布线图

[放大查看铜箔](图纸/R0.1-PCB布线图.png) · [嘉立创 PCB 源文件](hardware/Android-BLE-Tracker-R0.1/pcb/PCB1.epcb2) · [带尺寸摆件图](图纸/R0.1-PCB摆件图.png) · [厚度叠层图](图纸/R0.1-厚度叠层图.png) · [钢网与射频细节](图纸/R0.1-局部核对图.png)

[![R0.1 双层铜箔布线，顶面正视与翻板后的底面](图纸/R0.1-PCB布线图.png)](图纸/R0.1-PCB布线图.png)

## 预期使用流程

首轮面向 Android 12 及以上手机，使用前台蓝牙扫描。贴片通过 BLE 广播，手机根据接收信号强弱辅助寻找。查找范围限于附近，扫描超时只显示本机最后发现时间。当前方案不提供 GPS 坐标或远程众包定位。

| 步骤 | 预期行为 |
| --- | --- |
| 激活与绑定 | 长按约 2 秒，进入约 60 秒的绑定窗口。使用包装内独立配对码完成绑定并命名。 |
| 附近查找 | 手机显示相对信号强弱，移动手机时观察变化。信号强度只作趋势参考。 |
| 响铃与停止 | 验证绑定后触发压电片响铃。按贴片按键或在手机上停响，断连时由贴片在约 10 秒内自动停止。 |

这些时间是固件联调目标。仓库目前提供硬件和使用逻辑，尚无可安装的安卓应用或可烧录的固件。

## 打开和试装

1. 下载完整工程包并解压，保留 `pcb` 和 `sch` 子目录。在嘉立创 EDA 专业版打开 [Android-BLE-Tracker-R0.1.eprj3](hardware/Android-BLE-Tracker-R0.1/Android-BLE-Tracker-R0.1.eprj3)。
2. 按 [单板 SMT 用料](hardware/Android-BLE-Tracker-R0.1/R0.1-SMT-BOM.csv)、[贴片坐标](hardware/Android-BLE-Tracker-R0.1/R0.1-SMT-14.csv) 和 [Gerber 与钻孔](hardware/Android-BLE-Tracker-R0.1/R0.1-Gerber.zip) 核对装配。每板 14 个顶面贴装位、2 个手焊件。R4 和 C8 必装，C5、C6、C7 首批留空。
3. 先装一片。电池断开时，从底面 TP9、TP2 限流供电，顶面 TP1 检查 R4 后的电压。按试装指南验证功能后，再装其余四片。

用 [首件测试记录表](docs/R0.1-首件测试记录.md) 记录五片的启动、休眠、响铃压降、通信表现和整机尺寸。

## 核验与版本

嘉立创专业版重新打开 R0.1 后，原理图和 PCB 严格检查均为 0 项错误，23 条命名网络全部连通，飞线 0 条。制造文件复核未发现开路和异网短路。

| 版本 | 工程 | 记录 |
| --- | --- | --- |
| R0.1 · 当前试装版 | [工程目录](hardware/Android-BLE-Tracker-R0.1/) | [布线与装配核验](process/2026-12-12-r01-布线与装配核验.json) |
| R0 · 历史版 | [原始工程](hardware/Android-BLE-Tracker-R0/) | [原电路审核](process/2026-12-12-r0-电路审核.md) |

[项目进度](PROGRESS.md) · [历史核验和存档](process/) · [历次工程包与预算表](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/)

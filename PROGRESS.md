# 安卓 BLE 定位贴片

## 当前状态

R0.1 原理图、双层布线和 5 片测试 BOM 已完成。PCB 沿用 36 × 10 × 0.80 mm 阶梯外形，整机目标 38 × 30 mm，含背胶厚度估算 3.40 mm。尚未制样。首件先用底面针床限流供电，确认 R4 后电压、烧录、PA4 唤醒、蓝牙和响铃，再测装壳后的频偏、匹配、功耗及实际厚度。首件通过后再装其余 4 片。

R0.2 双层 FPC [DFM 复检版](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.2-FPC_DFM复检版.zip) 已通过嘉立创原生 ERC、DRC，在线 PCB DFM 危险 0、警告 77。尚待板厂确认 0.11 mm 软板叠层、背面 PI 与 U1 通窗。按[工艺确认单](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/CAM-confirmation.md)核对后再评估打样。电池焊片、首件供电和贴合后的射频性能待实测。未下单。

安卓查找已有[联调 APK](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Finder-0.2.1-debug.apk)、[CH592F 协议与接口](protocol/README.md)及[离线交互演示](docs/R0.2-安卓交互演示.html)。CH592F 板级驱动、可烧录固件与真机验证待完成。

## 2026-12-20｜换机归档与复验

- [换机与复现指南](docs/RESTORE.md)列出了硬板、软板三轮检查、安卓联调与固件入口。11 月的 R1 探索另存至[历史目录](process/2026-11-28-R1/)，未覆盖当前方案。
- 独立副本通过离线构建和 5 项 JVM 测试。C 主机测试改用 MSVC 2022 复验通过。[交付校验脚本](tools/verify_transfer.py)核对了三轮硬件数据和安卓联调包。原 ERC、DRC、在线 DFM 与模拟器记录沿用原实验结果，尚无实板数据。

## 2026-12-13｜R0.2 安卓与 CH592F 联调

- 以 DFM 复检版网表核对 PA4 按键、PB4/PB7 差分压电、天线和供电。保留五片方案与现有 PCB。[联动方案](docs/R0.2-安卓联动方案.md) · [完整联调包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Android-Lab.zip) · [构建步骤](android/README.md)
- Android 16 模拟器已验证启动、合成二维码解码、Keystore、模拟响铃与断开计时。5 项 JVM 用例和 6 组共用协议帧测试通过。C 适配器通过沁恒 V1.40 头文件语法检查。[验证记录](process/2026-12-13-R02-Android/verification.json)
- 下一步在 CH592F 工程接入时钟、按键、压电、ADC、密钥与存储以及蓝牙事件。先用 01 号板测添加、重启、查找、响铃与失联停响，再扩展到其他四片。[五片联调记录](docs/R0.2-五片联调记录.csv)全部待测。

## 2026-12-13｜R0.2 安卓找物交互演示

- 按[五片测试 BOM 中的使用逻辑](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_5片测试BOM.xlsx)演示首次添加、附近查找、超时、低电与换机。[操作说明](README.md#预期使用流程)
- 在浏览器中检查了配对码错误、拒绝权限后重试、断连自动停响、无记录及重新发现、低电无法响铃、重置与重新配对入口。检查过 390 像素宽的显示。蓝牙、扫码和发声均为模拟。

## 2026-12-13｜R0.2 三轮嘉立创 PCB DFM

- 在[独立工程](hardware/R0.2-DFM-final/Android-BLE-Tracker-R0.2-FPC/Android-BLE-Tracker-R0.2-FPC.eprj3)调整线宽、调试线与地铜间距、R2 入口和电池极性丝印，合并顶层覆盖膜的重叠开窗。三轮危险项为 72、1、0。最终 76 条线宽提示与 1 处开路天线末端保留。[首检](process/2026-12-13-R02-FPC/jlc-dfm.json) · [第二轮](process/2026-12-13-R02-FPC-DFM/jlc-dfm.json) · [第三轮](process/2026-12-13-R02-FPC-DFM-final/jlc-dfm.json) · [35 项对照](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/R02-DFM-comparison.csv)
- CLI 严格 ERC、DRC 均为 0。原生网表未变，10 个制板文件回读无开路、短路或孤铜。[原生记录](process/2026-12-13-R02-FPC-DFM-final/eda-before-after.json) · [文件回读](process/2026-12-13-R02-FPC-DFM-final/gerber-readback.json) · [复检与五片试制资料](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/README.md)
- [板厂原始报告](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/JLC-DFM-PCB-geometry-only.pdf)的封面工艺与执行时的页面选择不同，两次导出一致。仅采信 PCB 几何结果，尚无专用 FPC CAM 确认或 SMT DFM。

## 2026-12-13｜R0.2 原生检查和制板文件修正

- 在[嘉立创专业版工程](hardware/Android-BLE-Tracker-R0.2-FPC/Android-BLE-Tracker-R0.2-FPC.eprj3)中修正 R1 与天线禁放区重叠，调整 U1 角脚及接地线、供电走线和过孔。严格检查由 ERC 0、DRC 1 变为双 0。[前后记录](process/2026-12-13-R02-FPC/eda-before-after.json)
- 从新导出的 10 个制板文件回读 23 个网络和 29 个镀通孔，无断路、短路或孤立铜区。铜环到开窗最小 0.210 mm。[回读结果](process/2026-12-13-R02-FPC/gerber-readback.json) · [检查报告与五片试装资料](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-checked/README.md)
- [首轮制板包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-checked/R02-FPC-Gerber.zip)作为首检底稿保留。登录后的首次板厂任务为 R02-DFM-1，后续复检结果见上方记录。

## 2026-12-13｜合并 R0.2 双层 FPC 候选方案

- 合并 [PR #1](https://github.com/eurTy/android-ble-item-tracker/pull/1)，在[项目首页](README.md)与[图纸目录](图纸/README.md)单列 [R0.2 图纸和完整工程包](图纸/R0.2-FPC/)。保留 R0、R0.1 全部工程和五片试装资料。
- 核对了包内清单、工程备份、钻孔及贴装坐标，导出网表与 R0.1 的 23 条网络、68 个联网引脚一致。9 个测试点移至背面 3 × 3 阵列，需另配针床。[合并核验记录](process/2026-12-13-r02-fpc-合并核验.json)

## 2026-12-12｜GitHub 项目与图纸目录

- 在 [eurTy/android-ble-item-tracker](https://github.com/eurTy/android-ble-item-tracker) 建立私有仓库，整理 R0 和 R0.1 工程、用料、制造文件及历史核验记录。
- [项目首页](README.md) 分列电路原理图和 PCB 双层布线图。[图纸目录](图纸/README.md) 按版本索引原图和源文件，另附 [首件测试记录表](docs/R0.1-首件测试记录.md)。

## 2026-12-12｜R0.1 布线、装配与五片用料

- 更换 32 MHz 主晶体，增加倒 F 天线接地支路和隔直电容。C2、C3、C4 顶面直连，裸露焊盘下方保留连续地铜。补上 1 脚标记、钢网分窗和底面 2 × 4 探针阵列。
- 嘉立创重新打开正式工程后，原理图与 PCB 严格检查均为 0 项错误。23 条命名网络连通，飞线 0。Gerber 复核未发现开路、异网短路或孤立铜皮。
- 测试表补齐 R4、C8，区分 R1 和 R4 的封装及用途。5 片共 70 个贴装位、10 个手焊件。未取得的报价留空。

[嘉立创工程](hardware/Android-BLE-Tracker-R0.1/Android-BLE-Tracker-R0.1.eprj3) · [布线与试装](hardware/Android-BLE-Tracker-R0.1/R0.1-布线与试装.md) · [五片测试 BOM](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_5片测试BOM.xlsx) · [核验记录](process/2026-12-12-r01-布线与装配核验.json) · [完整交付包](outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/安卓定位贴片_R0.1_嘉立创完整工程.zip)

## 2026-12-12｜R0 电路与五片试装清单复核

- 嘉立创原理图与 PCB 严格检查均为 0 错误。重新导出的网表与 PCB 逐脚一致，双层 Gerber 铜箔复核未发现开路或异网短路。
- R4 已在工程中，五片试装清单补列 5 颗 0603、0 Ω 电阻。原工程及旧预算表保持原样。R0 的按键仍用 PA4，底面烧录需配合顶面电源和地。

[电路审核与试装清单](process/2026-12-12-r0-电路审核.md) · [复核位置图](process/2026-12-12-r0-电路核查图.svg) · [核验记录](process/2026-12-12-r0-电路逻辑核验.json)

## 2026-12-11｜R0 双层布线与装配间距

- 调整了电池焊片旁的测试点、主控周边的阻容和晶振摆位。底面六个数字测试点排成 2 × 3，顶面完成贴装和压电焊线。
- 重新打开正式工程后，原理图和 PCB 严格检查均通过。制造包内的双层铜箔、钻孔和飞针焊盘与工程数据一致。

[嘉立创工程](hardware/Android-BLE-Tracker-R0/Android-BLE-Tracker-R0.eprj3) · [带尺寸的摆件图](hardware/Android-BLE-Tracker-R0/R0-PCB摆件图.png) · [双层布线图](hardware/Android-BLE-Tracker-R0/R0-PCB布线图.png) · [厚度叠层图](hardware/Android-BLE-Tracker-R0/R0-厚度叠层图.png) · [Gerber 和钻孔](hardware/Android-BLE-Tracker-R0/R0-Gerber.zip) · [核验记录](process/2026-12-11-r0-布线核验.json)

## 2026-12-03｜PCB 间距与测试空间

- 顶面留出三个电源探测点，底面将六个数字测试点排成 2.54 mm 节距的单排。元件可单面贴装，底面烧录安排在贴背胶和装壳之前。
- 同面器件间距小于 0.50 mm 的组合从 42 对降到 2 对，最小间距为 0.40 mm。两处晶振下方已在底层设置禁走线区，允许后续地覆铜。
- 原生 PCB 读回 28 个位号、75 个焊盘。23 条命名网络逐脚吻合。嘉立创严格 DRC 仅报 66 个待布线端点。实物焊片、探针落点和装壳射频性能待样机验证。

[本次布线前的工程、摆件图和约束存档](process/2026-12-10-r0-布线前工程.zip) · [坐标与自查记录](process/2026-12-03-r0-placement.json)

## 2026-11-26｜PCB 摆件自查

- 按 CH592F 的实际焊盘重排开关电源、晶振、烧录和响铃电路。PCB 内台阶左移 3.4 mm，压电片焊盘可从下板边引线。
- 已通过嘉立创摆位间距检查，28 个位号、23 条网络与原理图一致。非地飞线交叉估算由 45 处降至 13 处。
- 待验证实际电池焊片、压电片引线与壳体的装配。布线阶段仍需完成电源回路、地平面、天线辐射铜箔及匹配，并复查丝印和板边工艺。

[本版工程与摆件图存档](process/2026-12-03-r0-优化前工程.zip) · [自查记录](process/2026-11-26-r0-layout-review.json)

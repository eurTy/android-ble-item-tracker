# 寻贴换机与复现指南

2026-12-20 整理。建议先把整个仓库克隆到独立、可写的短路径。保留 `android/`、`firmware/`、`protocol/`、`outputs/` 和 `process/` 的同级关系。请先在刚克隆的副本执行校验，再用 EDA 或 IDE 打开工程。保存时工具可能会改写工程头、路径或版本字段。

```powershell
git clone --single-branch --branch main https://github.com/eurTy/android-ble-item-tracker.git
Set-Location android-ble-item-tracker
python -B tools/verify_transfer.py
```

校验只需 Python 3.9 或更新版本的标准库。应看到 Android、三轮 FPC 和历史工程共五条 `OK`。脚本会核对软件包内外的 SHA-256、APK、协议、C 源码、网表、各轮 Gerber、贴装坐标、EDA 工程结构及两份整包内容。项目继续开发后，工作区与封存的交付包可能出现预期差异。要复查交付时的状态，请在对应的 Git 提交副本中重跑。

## 选择工程

| 工作内容 | 从哪里开始 | 当前边界 |
| --- | --- | --- |
| R0.1 硬板五片试装 | [R0.1 原生工程](../hardware/Android-BLE-Tracker-R0.1/)与[试装说明](../hardware/Android-BLE-Tracker-R0.1/R0.1-布线与试装.md) | 36 × 10 × 0.80 mm，先做首件验证。 |
| R0.2 软板继续编辑 | [DFM 复检版原生工程](../hardware/R0.2-DFM-final/Android-BLE-Tracker-R0.2-FPC/Android-BLE-Tracker-R0.2-FPC.eprj3)与[交付目录](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/) | 打开整套工程目录。原检查环境为嘉立创 EDA 4.1.78。先核对原理图、双层铜箔、装配图和 A5 定位图，再从本机重跑 ERC、DRC。 |
| 查硬件修改缘由 | [初次检查](../process/2026-12-13-R02-FPC/) → [DFM 调整](../process/2026-12-13-R02-FPC-DFM/) → [复检](../process/2026-12-13-R02-FPC-DFM-final/) | 三轮依次对应 `R02-FPC-checked`、`R02-FPC-DFM`、`R02-FPC-DFM-final`。每轮的原始输出、处理后光绘、贴片坐标和报告应配套使用。 |
| 安卓查找及固件联调 | [安卓工程说明](../android/README.md)、[联动方案](R0.2-安卓联动方案.md)、[协议与芯片接入](../protocol/README.md) | 联调包 `0.2.1-lab` 对应 R0.2 复检网表。可运行模拟体验和主机测试。 |
| 回顾 11 月的减薄思路 | [历史进度](../process/2026-11-28-R1/PROGRESS-snapshot.md)、[选型方案](../process/2026-11-28-R1/docs/R1-选型与改版方案.md)、[草图](../process/2026-11-28-R1/docs/R1-布局草图.svg)、[当时的 R0/R1 工程](../process/2026-11-28-R1/hardware/) | 此处的 R1 是 11 月 28 日提出的 36 × 8 × 0.60 mm 矩形板探索。名称中的 1 不表示它晚于 12 月 R0.2。选型目标与草图可能尚未全部画入工程，不能用它替代复检版下单。 |

三轮 R0.2 的 `Tracker-R0.2.net` 均与[安卓验证记录](../process/2026-12-13-R02-Android/verification.json)的输入一致，SHA-256 为 `de3c496a4c9aaafe27fb57defa63253b2de2d0e8fd9bd96b63135a53fccee132`。网表一致只说明这些记录对应同一电气连接。层、开窗和装配文件有版本差异。

复检的 [DFM 对比](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/R02-DFM-comparison.csv)记录 PCB 几何检查危险 0、警告 77。下单前仍需按[工艺确认单](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/CAM-confirmation.md)核对 0.11 mm 软板叠层、背面 PI、U1 通窗与电池焊片。复检目录中 [rebuild_gerber.py](../process/2026-12-13-R02-FPC-DFM-final/rebuild_gerber.py) 以同目录 `native5.zip` 为输入，需要 Python 3.12+ 和 Shapely 2.2.0。参数为尚不存在的输出 ZIP 路径，请单独保存，重新核对各层后再考虑使用。

## 恢复软件开发

1. 准备 JDK 17、Android SDK Platform 36 和 Build Tools。配置本机 `ANDROID_HOME` 或在 `android/local.properties` 中写入 `sdk.dir`。用 Android Studio 打开 `android/`。Gradle Wrapper 固定为 8.13。首次构建需要取得依赖。
2. 在仓库根目录运行下列 PowerShell 命令。Windows 路径带有中文时请按[构建说明](../android/README.md)设置独立的英文输出路径。
3. 在 Android 12 或更新系统上使用[联调 APK](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Finder-0.2.1-debug.apk)或本机新构建的调试包。先点「体验模拟找物」检查信号变化、停止响铃和断开。自动化设备测试请按安卓说明在空白专用模拟器运行。
4. C 测试需要 Python 3 和可在桌面运行的 GCC。随后从 [tag.c](../firmware/r02/tag.c) 和 [wch_service.c](../firmware/r02/wch_service.c) 接入 CH592F SDK，完成时钟、PA4 按键、PB4/PB7 压电输出、掉电存储和低功耗调度。仓库没有可直接烧录的完整板级固件。用[五片联调记录](R0.2-五片联调记录.csv)逐片填入实测结果，保留未测项。

```powershell
Set-Location android
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
Set-Location ..
python -B firmware/r02/run_tests.py
```

仓库中只有公开的合成测试向量。真实配对内卡、手机 Keystore、电脑的调试签名私钥、SDK 和构建缓存均须单独管理。新电脑自动生成的调试签名可能无法覆盖旧机安装的 APK。若需要保留既有绑定，请先确认恢复或解绑流程，避免直接卸载或清除手机应用数据。

## 本次迁移复验与记录范围

- 在独立副本用 JDK 17 和本机缓存的 Gradle 8.13 离线构建，5 项 JVM 测试全部通过，调试 APK 和设备测试 APK 均已生成。交付的原始 APK 通过 `apksigner` v2 校验。设备测试 APK 已编译，本次没有连接手机、模拟器或实板。
- 本机旧版 MinGW 启动遇到 Windows DLL 重定位错误。改用 MSVC 2022 x64 在临时目录编译相同的 `tag.c`、`host_test.c` 和测试脚本生成的输入。6 组共享帧以及配对窗口、错误卡片、长度、超时、重复、按键、截止、复位和计时回绕检查通过。主机测试使用预计算答案，实板密码库、射频、功耗和响度仍待实测。
- 这次仅作工程迁移和文件校验，未重开 EDA、重跑 ERC/DRC、重生成光绘或重新提交在线 DFM。板厂确认和实物试制仍待完成。原实验日期及范围以 [12 月 13 日过程记录](../process/2026-12-13-R02-Android/verification.json)为准。
- 新增的工程副本只把工程头的 `owner_uuid`、`creator_uuid`、`modifier_uuid` 和 `profile.owner.uuid` 设为全零，保留工程标识、板图、原理图与网表。三轮 DFM 查询单号改以 `R02-DFM-1` 至 `R02-DFM-3` 区分。[检查修正版](../process/2026-12-13-R02-FPC/delivery.json)和[复检版](../process/2026-12-13-R02-FPC-DFM-final/delivery.json)中的 `sha256` 指向仓库整包，`original_sha256` 记录迁移前整包摘要。两个版本的 Gerber 均逐字节保留。

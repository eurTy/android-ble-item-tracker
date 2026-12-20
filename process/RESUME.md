# 寻贴 · Android 蓝牙防丢贴片 · 换机接续

[项目首页](../README.md) · [项目交接](PROJECT_HANDOVER.md) · [加密原件恢复](https://github.com/eurTy/android-ble-item-tracker/tree/migration/encrypted-20261220)

新电脑先读[完整换机与复现指南](../docs/RESTORE.md)，再对照[交接记录](PROJECT_HANDOVER.md)查看每轮需求和取舍。2026-12-20 已将交接时仍在本机的 R0.2 复检工程、安卓联调、固件协议和验证材料收进当前分支。

## 第一次打开

```powershell
git clone --single-branch --branch main https://github.com/eurTy/android-ble-item-tracker.git
Set-Location android-ble-item-tracker
python -B tools/verify_transfer.py
```

在仓库根目录执行 `python -B tools/verify_transfer.py`。先确认 Android、三轮 FPC、历史工程的五组结果为 `OK`，再用编辑器打开原生工程。开发工具可能更新文件时间戳和项目头。

| 目标 | 入口 | 下一步 |
| --- | --- | --- |
| 编辑 R0.2 软板 | [完整工程目录](../hardware/R0.2-DFM-final/Android-BLE-Tracker-R0.2-FPC/) | 先核对[工艺确认单](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-FPC-DFM-final/CAM-confirmation.md)，保持同轮生产文件成套 |
| 打开安卓端 | [Android 联调说明](../android/README.md) | JDK 17 和 SDK 36，先模拟找物，再做专用设备回归 |
| 继续芯片联调 | [协议](../protocol/README.md)和[固件源码](../firmware/r02/) | 补 CH592F 板级驱动，再逐片填写[五片记录](../docs/R0.2-五片联调记录.csv) |
| 检查早期设计 | [硬板试装说明](../hardware/Android-BLE-Tracker-R0.1/R0.1-布线与试装.md)与[早期 R1 记录](2026-11-28-R1/) | 以日期区分，R1 是早期减薄探索 |

## 验证范围

在隔离副本离线完成安卓调试和仪器测试 APK 打包，5 项 JVM 测试通过。C 协议测试在 MSVC 2022 下通过 6 组帧和负面场景。原在线 DFM 记录中危险项 0，警告 77。本次没有重跑在线检查、烧录芯片或测试实物。保留待确认的叠层、天线匹配、功耗和结构公差。

## 原件恢复

使用新目录单独克隆加密分支。按该分支的 `README.md` 和线下保存的恢复工具操作。解压目标应在 Git 仓库外，密钥单独保管。日常构建不需要恢复全部原件。

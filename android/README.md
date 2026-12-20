# 寻贴 · 联调 0.2.1-lab

[安卓与 CH592F 联动方案](../docs/R0.2-安卓联动方案.md) · [下载调试 APK](../outputs/01a20e41-3e7d-7de1-a8d6-4b550d967e1a/R02-Android/R02-Finder-0.2.1-debug.apk) · [协议与芯片接入](../protocol/README.md) · [五片联调记录](../docs/R0.2-五片联调记录.csv) · [验证结果](../process/2026-12-13-R02-Android/verification.json)

## 先看实际界面

Android 12 或更新系统可安装此调试 APK，包名 `cn.eurt.finder.lab`。仅供样机联调，安装时核对软件包来源。首页点「体验模拟找物」，可切换信号、开始或结束模拟响铃，试验低电与断开。体验不请求权限、不播放声音、不保存物品。

使用「添加贴片」需要已运行 R0.2 协议的硬件及对应的一片一卡。现有 [C 状态机](../firmware/r02/tag.c) 和 [GATT 接口](../firmware/r02/wch_service.c) 仍需接入板级驱动、编译和烧录。请保管内卡，不要将真实配对材料写入代码、截图或联调记录。重装、清除应用数据或更换签名会影响本机控制权。

- 蓝牙查找时需要「附近设备」。扫描二维码才会请求相机权限，亦可手动输入。没有声明互联网、精确定位或后台定位权限。
- 每部手机最多保存五件物品，每次查找一件。仅在当前查找页且已连接时可启用双击找手机。不会后台追踪、生成地图或通过其他手机中继位置。
- [MainActivity](app/src/main/java/cn/eurt/finder/MainActivity.kt) 组织界面和权限，[Finder](app/src/main/java/cn/eurt/finder/Finder.kt) 区分真机与演示，[QrPreview](app/src/main/java/cn/eurt/finder/QrPreview.kt) 做本机扫码。[BleLink](app/src/main/java/cn/eurt/finder/BleLink.kt) 负责扫描、连接和有序读写，[Protocol](app/src/main/java/cn/eurt/finder/Protocol.kt) 定义字节格式，[TagStore](app/src/main/java/cn/eurt/finder/TagStore.kt) 管理本机记录和 Keystore 中的控制密钥。

## 从源码构建

使用 JDK 17、Android SDK Platform 36 和相应 Build Tools。设置 ANDROID_HOME 指向本机 SDK，或在 android/local.properties 中指定 sdk.dir。保留同级 protocol 目录供测试读取公开向量。可在 Android Studio 打开 android 文件夹，或在解压根目录用 PowerShell 运行下面的命令。首次构建需取得 Gradle 和 Maven 依赖。Windows 中文路径下将构建输出放进独立的纯英文目录，避免 Gradle 测试进程找不到类。该目录请勿用于保存其他资料。

```powershell
Set-Location android
$buildDir = Join-Path $env:TEMP 'R02Finder-build'
.\gradlew.bat --no-daemon "-Pr02BuildBase=$buildDir" :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
Get-FileHash -Algorithm SHA256 -LiteralPath "$buildDir\outputs\apk\debug\app-debug.apk"
Set-Location ..
python -B firmware/r02/run_tests.py
```

若 TEMP 含非 ASCII 字符，将 buildDir 改为有写权限的英文绝对路径。未传 r02BuildBase 时，输出目录默认为 android/app/build。重建的 APK 使用本机调试签名，哈希可能变化。C 主机测试依赖 Python 3 和 GCC，使用公开测试向量，不能生成贴片烧录固件。

## 复现模拟器检查

选择一台**全新、无绑定记录的专用模拟器**，把下例的序列号改成 adb devices 中对应的模拟器。手机 APK 和测试 APK 需来自同次构建。测试会创建临时记录并移除，在测试应用目录保存画面。

```powershell
$serial = 'emulator-5554'
adb -s $serial install "$buildDir\outputs\apk\debug\app-debug.apk"
adb -s $serial install "$buildDir\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
adb -s $serial shell am instrument -w cn.eurt.finder.lab.test/cn.eurt.finder.LabTests
```

检查输出的 result 为 PASS 且 INSTRUMENTATION_CODE 为 -1。[LabTests](app/src/androidTest/java/cn/eurt/finder/LabTests.kt) 调用实际 Activity 和状态方法，用合成二维码位图验证解码。手指操作、摄像头实拍、蓝牙通信、实体发声和电流仍待实测。[JVM 用例](app/src/test/java/cn/eurt/finder/ProtocolTest.kt) 和 [C 主机测试](../firmware/r02/host_test.c) 共用 [公开协议向量](../protocol/r02-vectors.properties)。

## 依赖与分发

使用 Gradle 8.13、Android Gradle Plugin 8.13.2、Kotlin 2.1.21、AndroidX Compose 和 [ZXing core 3.5.4](https://github.com/zxing/zxing) 等，具体版本见 [构建文件](app/build.gradle)。Gradle Wrapper 随附 [LICENSE](third-party/Gradle-LICENSE.txt) 与 [NOTICE](third-party/Gradle-NOTICE.txt)。开源方案取舍及链接见上方联动方案。未引入 iTag 或 Nordic 项目源码，未附沁恒 SDK、正式配对材料或签名私钥。正式发行前需独立签名、完善依赖许可清单并完成板级与安全验证。

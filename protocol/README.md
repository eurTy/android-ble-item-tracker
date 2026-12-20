# R0.2 联调协议 v1 与 CH592F 接入

协议使用自定义 BLE GATT，Android 作为 Central 和 GATT 客户端，CH592F 作为 Peripheral 和 GATT 服务端。一次服务一个连接。两端权威定义见 [Wire](../android/app/src/main/java/cn/eurt/finder/Protocol.kt)、[tag.c](../firmware/r02/tag.c) 与 [wch_service.c](../firmware/r02/wch_service.c)。

## 1. 身份与广播

- 每片独立的 4 字节编号 ID 和 32 字节随机出厂密钥 Kc。内卡采用三个字段 `R02:<ID 的 8 位十六进制>:<Kc 的 43 位无填充 Base64URL>`。ID 按文本每两个十六进制字符依次转为 4 字节。密钥在出厂工位安全生成，实物一片一卡。Kc 不出现在广播、日志、测试表或 Git 中。
- 未绑定时，按下并松开 2 秒打开 60 秒可连接广播窗，建议起调间隔 160 ms。超时回休眠。已绑定时按 1 s 和 2 s 两档试测可连接广播。使用真实随机源更新广播数据，按 SDK 支持情况配置并实测地址隐私。手机不以 MAC 地址保存物品。
- 传统广播共 31 字节。先放 Flags `02 01 06`，再放 `1B 21`、16 字节小端服务 UUID 和下表的 10 字节 Service Data。不要追加其他字段或把它改成厂商数据。Android 用 [ScanFilter](https://developer.android.com/reference/android/bluetooth/le/ScanFilter.Builder) 的服务数据前缀匹配，取值时去掉 UUID。首板验证不同手机的广播过滤兼容性。

| 场景 | 第 0 字节 | 第 1–4 字节 | 第 5–9 字节 |
|---|---|---|---|
| 待绑定 | 0x10 | ID | 随机填充 5 字节 |
| 已绑定 | 0x11 | 本次随机值 S | HMAC(Ko, "R02B" ‖ ID ‖ S) 的前 5 字节 |

广播只用于筛选。未经有效回执，不保存最后发现时间、不显示已绑定或响铃成功。建议每个周期组重新生成 S，避免每次广播都执行散列。地址隐私、广播轮换及功耗仍须在板端定时器内配置和验证。

## 2. GATT 与操作顺序

| 对象 | UUID | 属性 | 值长度 |
|---|---|---|---:|
| Service | b3845100-3fd1-47a3-bf13-f42073c4a011 | Primary | — |
| Challenge | b3845101-3fd1-47a3-bf13-f42073c4a011 | Read | 16 |
| Command | b3845102-3fd1-47a3-bf13-f42073c4a011 | Write with response | 20 |
| Response | b3845103-3fd1-47a3-bf13-f42073c4a011 | Read | 20 |

每次命令都重新读取 16 字节贴片随机数 N。只接受当前连接、5 秒内的一次命令，读取新 N 会清除旧回执。手机写 Command 后等待写回调，成功再读 Response，回执只能读一次。断连清除本次交互，但不清除已保存的控制权或正在运行的停响计时。无须申请更大 MTU 或订阅 CCCD。

| 操作码 | 能执行的条件 | 动作 |
|---|---|---|
| 0x01 BIND | 未绑定且仍在实体键开启的配对窗内 | 生成并保存新控制密钥，立即关闭配对窗。绑定短鸣可由硬件层在成功后另行实现 |
| 0x02 STATUS | 已绑定且通过本次认证 | 查询电池、剩余秒数、按键事件和停止原因 |
| 0x03 RING | 已绑定，未进入禁止响铃档，当前未响 | 使能压电输出，独立计时 10 秒。重复启动返回忙，不能延长本次响铃 |
| 0x04 STOP | 已绑定且通过本次认证 | 立即停止，空闲时仍可确认停止 |

**写入帧**　前十字节 H 为版本 0x01、操作码、8 字节手机随机数。后十字节为 HMAC(K, "R02C" ‖ ID ‖ N ‖ H) 的前 10 字节。BIND 使用 Kc，其他使用 Ko。新 Ko 为 HMAC(Kc, "R02K" ‖ ID ‖ N ‖ H) 的完整 32 字节。手机先将临时 Ko 放入 Keystore，板端保存成功后用新 Ko 确认。回执丢失可用暂存 Ko 验证绑定。若板端未写入，移除未确认记录后再配对。

**回执帧**　前十字节 R 见下表，余下为 HMAC(Ko, "R02A" ‖ ID ‖ N ‖ H ‖ R) 的前 10 字节。所有域字符串按 ASCII 编码，无引号、分隔符和终止符。‖ 表示字节拼接。各处 HMAC 使用 SHA-256，参见 [RFC 2104](https://www.rfc-editor.org/rfc/rfc2104)。本协议为项目自定义联调协议。

| 偏移 | 字段 | 取值 |
|---|---|---|
| 0–1 | 版本与操作码 | 0x01 和原操作码 |
| 2 | 结果 | 0 成功，1 低电拒响，2 忙，3 执行失败 |
| 3 | 电池状态 | 0 未标定，1 正常，2 偏低，3 保护 |
| 4 | 剩余秒数 | 0 空闲，1–10 响铃，向上取整 |
| 5 | 双击计数 | 8 位自然回绕，连接首包作基准 |
| 6–7 | 供电 mV | 无符号小端，0 表示无读数 |
| 8 | 停止原因 | 0 无，1 手机，2 实体键，3 定时，4 低电 |
| 9 | 保留 | 必须为 0 |

**安全边界**　当前只校验消息真实性和新鲜度，GATT 数据没有额外加密。短广播提示不能作为身份凭证。测试向量是公开固定值，不得写入实物。商用前需完成 BLE 链路加密与配对策略、异常连接限流、掉电恢复、随机源评估和第三方安全审查。持原卡者仍拥有重新配对材料，转让时应具备更换出厂资料的流程。只用于本人或经同意的物品，不做无感后台追踪。

## 3. 接入沁恒工程

基线为 [CH592 Peripheral](https://github.com/openwch/ch592/tree/main/EVT/EXAM/BLE/Peripheral)。使用与目标芯片及工具链匹配的官方 EVT，保留厂商许可和工程配置。仓库提供状态机与 GATT 适配器，尚缺目标板 HAL 实现和完整固件构建。以下步骤是实板开发清单。

1. **工程**　选择 CH592F。将 `firmware/r02/tag.c` 和 `wch_service.c` 及同目录头文件加入工程，保留基础 GAP/GATT 服务。不要把 host_test.c 或测试向量编入固件。匹配 [CH59xBLE_LIB.h](https://github.com/openwch/ch592/blob/main/EVT/EXAM/BLE/LIB/CH59xBLE_LIB.h) 与同版库。与[官方服务示例](https://github.com/openwch/ch592/blob/main/EVT/EXAM/BLE/Peripheral/Profile/gattprofile.c)核对表项与回调。删除示例固定广播名、示例应用服务和默认口令依赖。
2. **初始化**　提供 [tag_hal](../firmware/r02/tag.h) 的全部 4 个回调。启动时从安全的非易失区域加载 ID、Kc、有效 Ko 或空指针。完成 `tag_init` 后调用 `r02_register(&state, now_ms)`，要求返回 SUCCESS。单调毫秒时钟在睡眠期间继续走时，32 位自然回绕。协议与驱动统一在 TMOS 任务执行，中断只投递事件。
3. **广播与连接**　在 [peripheral.c](https://github.com/openwch/ch592/blob/main/EVT/EXAM/BLE/Peripheral/APP/peripheral.c) 的广告管理处调用 `r02_build_ad`。返回 31 时把返回的字节传入 GAPROLE_ADVERT_DATA 并使能可连接广播。返回 0 时停止广播。GAP_LINK_ESTABLISHED_EVENT 传连接句柄给 `r02_connected`，GAP_LINK_TERMINATED_EVENT 调用 `r02_disconnected` 并重算广播。配对超时、重置、异常连接或未验证超时后调用 `r02_disconnect`。务必限制未认证连接占用时间并校验返回码。
4. **时钟、电池、按键**　按 R0.2 选择 32 MHz 和外置 32.768 kHz，启用与 L1 匹配的供电配置。PA4 内部上拉、下降沿唤醒，按下和释放消抖。松手后只发一次 `tag_button`，传稳定按下时长。响铃中立即处理短按，空闲状态才识别双击。长按 8 秒清绑定后需断开旧连接、重新进入 60 秒窗口。使用 [ADC_InterBATSampInit 与 CH_INTE_VBAT](https://github.com/openwch/ch592/blob/main/EVT/EXAM/SRC/StdPeriphDriver/inc/CH59x_adc.h) 起步，对照 TP1 仪表读数标定并调用 `tag_battery`。
5. **发声与超时**　PB4/PWM7、PB7/PWM9 参考 [CH59x_pwm.h](https://github.com/openwch/ch592/blob/main/EVT/EXAM/SRC/StdPeriphDriver/inc/CH59x_pwm.h)。确认复用相符后同周期、50% 占空、极性相反，停止时两端同时拉低。不将两脚用于日志。响铃期间独立调度 `tag_tick`，例如每 20–50 ms 一次，断连不能撤销该事件。空闲用低功耗定时器按下一截止时刻唤醒，避免 20 ms 常驻轮询。临界低电由驱动主动停响。
6. **落盘与换机**　`random` 提供可靠随机数，失败返回 false。`hmac` 通过已审查的密码库实现，接口须与 Python 测试向量一致。`save_owner` 对写入和清除做掉电保护，写完读回再确认，不能破坏出厂资料。用独立针床为五片分别写入，二维码上的编号与板号一一对应。应用只轮询已连接的单片，避免长期连接消耗 CR2016。

## 4. 回归测试

[六组公开向量](r02-vectors.properties) 用 [生成脚本](vectors.py) 固定两端字节顺序。覆盖绑定、状态、响铃、停止、低电、双击。C 侧主机测试仅使用基于这些公开数据的 HMAC 测试替身。正式 HAL 需要在 CH592F 上单独跑同一组已知答案测试，再擦除测试材料并写入正式单片资料。板厂 ERC、DRC 结果和模拟器通过均无法替代此项。

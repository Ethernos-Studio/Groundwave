# Groundwave

Groundwave 是 Skyfield Radio 与 HamRadio 生态共用的无线电仿真库：纯 Java 的 DSP、天线、射频、传播、电离层、噪声和 repeater 状态机都在这里；它同时提供独立 Fabric library mod 的打包元数据，供运行时作为共享依赖安装。

许可：Apache-2.0。

## 定位

- 只维护可复用、可离线测试的无线电逻辑与数据模型。
- 不包含 Minecraft 方块、实体、Screen 或能源方块实现；这些留在 Skyfield / HamRadio 适配层。
- Minecraft 适配层把世界地形、天气、玩家位置、天线端点和能耗转换为 Groundwave 输入。
- 所有对外算法都应能在无 Minecraft 的 JUnit 测试中运行。

## 模块概览

| 包 | 内容 |
|---|---|
| `dev.groundwave.core.signal` | 复数、FFT、复基带调制/解调、FM/CW/SSB/AM 基带 |
| `dev.groundwave.core.receiver` | FM 接收链、静噪、AGC/S 表 |
| `dev.groundwave.core.rf` | dB/W、同轴馈线、SWR、双工器损耗、噪声与仪表辅助 |
| `dev.groundwave.core.spectrum` | 频谱分析与瀑布数据 |
| `dev.groundwave.antenna` | 偶极/地面平面几何、方向图与馈电模型 |
| `dev.groundwave.propagation` | 自由空间、绕射、光滑地球、反射、折射、噪声、材料与 HF 天波辅助 |
| `dev.groundwave.link` | 可解释链路预算 `LinkEngine` / `LinkReport` |
| `dev.groundwave.ionosphere` | D/E/F 层、空间天气、HF 射线、旋转天线、流星散射 |
| `dev.groundwave.noise` | P.372 环境/银河/大气噪声底 |
| `dev.groundwave.audio` | AGC、重采样、CW 侧音、SSTV/压扩等音频辅助 |
| `dev.groundwave.station` | 服务器权威 `BandShard` / `VirtualStation`、多发射机混音、FM 捕获与半双工判决 |
| `dev.groundwave.repeater` | `DtmfDecoder` 与 `RepeaterController` 中继策略状态机 |
| `dev.groundwave.orbit` / `aprs` / `digital` | TLE/SGP4 轨道、卫星链路、AX.25/APRS/FT8 文本等辅助 |

具体类和公式见源码与 `docs/`；README 只保留稳定结构，不逐日罗列状态。

## 依赖与构建

要求 Java 25。Groundwave 通过 Gradle 构建；测试与发布：

```powershell
$env:JAVA_HOME = '<jdk-25>'
.\gradlew test build
```

在开发工作区中，Skyfield 和 HamRadio 通过 Gradle 复合构建引用同级 `../groundwave`；发布到 Maven 时可使用常规的 `mavenLocal()` 或远端仓库依赖。版本号由构建文件维护，不在 README 中固定快照版本。

## 设计边界

- 核心 Java 包不依赖 Minecraft。
- 天线与传播是分层的：几何/方向图、传播路径、链路预算、噪声、适配层解调分别职责明确。
- 物理模型会有明确近似（例如地面平面的 first-order 几何、有限段数绕射、简化的大气/电离层）；不会把它们标称为完整 MoM 或全波求解。
- HF 与 VHF/UHF 分支分开；VHF/UHF 的绕射损耗有上限，Deygout 地形路径与光滑地球绕射是替代模型，不做双重最坏值累加。
- 模组间互操作靠明确的纯 Java 接口和适配层，不共享 Minecraft 类。

## 文档

- [跨模组互操作契约](docs/cross-mod-interop.md)
- [离线音频/DSP 验证](docs/e2e-audio.md)
- [HamRadio 兼容说明](docs/hamradio-compatibility.md)
- [地形区间性能说明](docs/terrain-interval-performance.md)
- [VARadio 对齐记录](docs/varadio-alignment.md)

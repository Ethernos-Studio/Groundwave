# Groundwave

Groundwave 是面向 Minecraft 无线电模组的纯 Java 射频/传播仿真依赖库。它不依赖 Minecraft、Fabric 或 Team Reborn Energy，供 Skyfield Radio 与其他无线电模组（如 HamRadio 生态）共用同一套物理模型。

## 当前内容

- `dev.groundwave.core.signal`：复数、FFT、复低通、FM 基带调制/鉴频、AWGN
- `dev.groundwave.core.receiver`：FM 接收切片、静噪迟滞、S 表 AGC 弹道
- `dev.groundwave.core.rf`：dB/W 换算、同轴馈线（50 Ω、速度因子、输入阻抗、驻波）、ITU-R P.372 环境噪声、S 表换算
- `dev.groundwave.core.spectrum`：Hann 窗频谱分析与瀑布历史
- `dev.groundwave.antenna`：半波偶极子方向图与导线几何
- `dev.groundwave.propagation`：Fresnel 绕射、ITU-R P.526 §3.2 光滑地球绕射、Deygout、地面反射、大气折射、HF E/F1/F2 多层电离层与 D 层吸收
- `dev.groundwave.ionosphere`：HamRadio 3.1.0 兼容的 D/E/F1/F2 电子密度、空间天气脉冲、射线 D 层吸收积分
- `dev.groundwave.ionosphere.RadioSky` / `Meteors`：多跳 HF 路径、散射/流星路径、流星雨调度
- `dev.groundwave.noise`：HamRadio 3.1.0 兼容的 P.372 环境/银河/大气噪声底
- `dev.groundwave.rf.RadioPhysics` / `dev.groundwave.propagation.RfDetail`：HamRadio 兼容的偶极/八木/抛物面、频变同轴表、地面材质/双径/雨衰等基线数学
- `dev.groundwave.rf.TunerMatch` / `Instrument`：天线阻抗/SWR/反射矢量与 S 表/表针/驻波 foldback 显示模型
- `dev.groundwave.ionosphere.RotatorPropagation`：旋转八木的多层 HF 传播与偶发 E 路径
- `dev.groundwave.link.LinkEngine` / `LinkReport`：把 HF `RadioSky` 多跳与 VHF Deygout/P.526/雨衰/噪声统一为可解释的链路预算
- `dev.groundwave.event.EventLog` / `BandShard.replay`：控制事件日志、固定起始时钟与噪声种子逐采样回放
- `dev.groundwave.orbit`：HamRadio 3.1.0 兼容的 TLE/OMM、SGP4、轨道位置、太阳光照、过境/仰角/方位/距离与 pass 预测
- `dev.groundwave.orbit.SatelliteLink`：地球站-卫星仰角/方位、距离、FSPL 与由距离变化率计算的多普勒
- `dev.groundwave.aprs` / `dev.groundwave.digital`：HamRadio 兼容的 AX.25 帧、AFSK 调制、APRS 消息/FT8 文本槽位辅助
- `dev.groundwave.audio.SstvModes` / `SstvModem` / `PcmCompanding`：HamRadio 兼容的 SSTV 调制模式表、VIS/扫描编码器、解码状态机与 8-bit 压扩
- `dev.groundwave.station.BandShard` / `VirtualStation`：服务器权威频段分片、逐收听者传播加权混音、真实 FM 解调、P.372 噪声、确定性噪声种子
- `dev.groundwave.station.Modulation`：BandShard 按模式选择 FM/USB/LSB/AM 基带调制和对应 IF 带宽/解调器
- `dev.groundwave.audio`：HamRadio 兼容的 AGC、16 kHz IF 滤波器、Hilbert/SSB 复混频、CW 侧音包络、脉冲/爆裂噪声、信道准入规则
- `dev.groundwave.core.signal.SsbBaseband`：FFT 解析信号 SSB（USB/LSB）调制与解调，零填充自动处理任意帧长
- `dev.groundwave.core.signal.CwBaseband`：5 ms 键控包络、服务器侧 BFO/700 Hz 侧音解调；已接入 BandShard CW 模式

## 坐标

```text
dev.groundwave:groundwave:0.1.0-SNAPSHOT
```

Java 25。

## 构建与本地发布

```powershell
$env:JAVA_HOME = '<jdk-25>'
.\gradlew.bat test publishToMavenLocal
```

Skyfield 当前通过 Gradle 复合构建引用同级目录中的 Groundwave，因此两者的目录结构为：

```text
AIWorkspace/
├─ groundwave/
└─ skyfield-radio/
```

其他模组可以通过 `mavenLocal()` 或把发布产物上传到 Maven 仓库后依赖 `dev.groundwave:groundwave`。

## 设计边界

- Groundwave 只负责信号、射频、天线与传播物理，不包含 Minecraft 方块、实体、UI 或能源。
- Minecraft 适配层负责把方块、地形、天气与玩家位置转换成本库的纯 Java 输入。
- API 变动遵循语义化版本；`0.x` 阶段可能调整包与接口。

## 许可

Apache-2.0，见 `LICENSE`。

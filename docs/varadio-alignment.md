# Groundwave × VARadio 目标对齐

本文记录 Groundwave 的目标、已核对的参考材料，以及 Skyfield / HamRadio 的融合路线。

## 1. 宗旨（来自 VARadio）

VARadio 的定义是：**在云端运行的一台“虚拟地球 + 虚拟电离层 + 无数台虚拟电台”**。
客户端是一台电台，服务器是地球、大气层和所有其他电台。参考：

- `01-vision.md`：服务器权威；协议先行；可解释仿真。没有“频道”，只有电磁链路。
- `02-architecture.md`：以频段分片（band shard）为状态化单元；每片有信号表、台站表、
  确定性时钟和确定性随机源；按收听者做传播加权、混频、滤波、解调；事件日志可逐采样回放。
- `03-simulation-model.md`：物理自洽、数量级正确、参数可标定。发射链、天线、HF/VHF 传播、
  多径/衰落、P.372 噪声、AGC/S 表、模式、标定用例，以及“空间里永远有人”的交通引擎。
- `06-roadmap.md`：M1（SSB 双人可通）已完成；M2 是 HF 传播、噪声、衰落和多天线方向图；
  M3 是 CW/FM/中继/数字模式和频段计划；后续是 rigctld/场景/分片/卫星。

Groundwave 的定位不是“Skyfield 的内部工具类”，而是 Minecraft 无线电模组共用的、
**不依赖 Minecraft 的服务器权威仿真内核**。模组只负责把 Minecraft 世界、方块、物品和玩家
适配成 Groundwave 的虚拟世界，以及把服务器算出的音频呈现出来。

## 2. Groundwave 当前基础

目前已从 Skyfield 抽取：

- 信号：Complex、FFT、复低通、FM 基带调制/鉴频、AWGN、频谱/瀑布历史
- 接收：`FmReceiver`、静噪迟滞、S 表 AGC 弹道
- 射频：dB/W 换算、同轴 50 Ω/速度因子/输入阻抗/输入驻波、P.372 简化噪声、S 表
- 天线：半波偶极子方向图与导线几何
- 传播：Fresnel、P.526 §3.2 光滑地球、Deygout、地面反射、大气、HF E/F1/F2 解析多层与 D 吸收

这些是良好的起点，但还不是 VARadio 所说的“空间”：

- 没有虚拟地球/经纬度/地形提供器
- 没有电离层场、空间天气、吸收积分、衰落/多时变路径
- 没有台站表、频段分片、逐收听者混音、确定性时钟/事件日志
- 天线只有半波偶极子；没有 SSB/AM/CW；没有卫星/数字模式

## 3. HamRadio 3.1.0 能力盘点（仅依据公开 JAR 与反编译阅读）

`E:\下载\hamradio-3.1.0.jar`：Minecraft 26.2 / Fabric Loader 0.20.1 / Java 25，
Apache-2.0，`fabric-api` 0.161.x，内置 Team Reborn Energy 5.0.0。
作者尚未提供源码；以下只作为融合参考，不把反编译产物直接复制进 Groundwave。

可移植到纯 Java 内核的主要能力：

| HamRadio 类 | 可共享的物理/协议能力 |
|---|---|
| `Ionosphere` | 日地几何/大圆距离；D/E/F1/F2 高斯电子密度剖面；昼夜、纬度、TID 扰动；`Field`/`Column`/`Peak` |
| `SpaceWeather` | 内置 83/9/23/31 日脉冲；太阳活动、耀斑、地磁暴、质子事件、偶发 E；`Region`/`Layer`/`Conditions` |
| `SkyAbsorption` | D 层吸收沿射线数值积分；碰撞频率、电子密度；多跳吸收 |
| `ReceiverNoise` | P.372 环境分类（安静农村/农村/郊区/城市）、银河/大气噪声、天气/雷暴项 |
| `RadioSky` | 逐层返回、地面遮蔽、多跳、散射/流星路径 |
| `RadioPhysics` | FSPL、频变同轴衰减表、自由空间/天波、导线长度、电池与供电效率、偶极/八木/抛物面增益 |
| `RfDetail` | 地面材料电导率、地面镜像/双径、雨衰、降雨/雷暴、细节报告 |
| `RadioAtmosphere` / `WeatherPhysics` | 雷击时间衰减、天气、积灰、雷击概率与防护 |
| `audio.*` | AGC、IF 椭圆滤波、Hilbert、CW 包络/侧音、脉冲噪声、SSTV 调制解调、语音带限 |
| `aprs.*` / `AprsChannel` / `Ft8Messages` | AFSK/AX.25、APRS 中继、FT8 文本/槽位/自动应答辅助 |
| `orbit.*` / `SatelliteService` / `Rotator*` | SGP4、TLE、卫星过境/多普勒、旋转器几何与瞄准 |
| `RadioCatalog` / `AntennaGeometry` / `AntennaPlacement` | 机型、波段、模式、频率规划、天线物理与放置规则 |
| `RadioServer` | 台站会话、功率/能耗、发射链路、互调/干扰、频谱峰值、音频混音、APRS/FT8/卫星调度——高度依赖 Minecraft，需拆出纯 Java 部分 |

## 4. 融合原则

1. **VARadio 的服务器权威与可解释性优先**：Groundwave 输出 `LinkReport`/`PathReport`，
   模组 UI 只显示和适配，不再各自计算不同的物理。
2. **先抽象，后移植**：先定义纯 Java 的 `VirtualWorld`、`TerrainProvider`、`WorldClock`、
   `NoiseEnvironment`、`Station`、`BandShard`、`LinkProfile`；再按领域移植 HamRadio 算法。
3. **保持 HamRadio 体验不变**：把 HamRadio 3.1.0 的数值作为黄金向量/回归基线；
   适配层默认保持原行为，新模型通过显式配置或版本开关启用，不静默改变已有世界。
4. **取长补短**：保留 Skyfield 已有的 P.526 §3.2、Deygout、同轴输入阻抗/驻波；
   吸收 HamRadio 的四层电离层/空间天气、P.372 完整分类、天线方向图多样性、数字/卫星。
5. **可分阶段落地**：每一个模块必须带单元测试/标定；Groundwave 使用纯 Java，不引用
   Minecraft/Fabric/Team Reborn。
6. **可回放**：分片用确定性时钟、确定种子、事件日志；音频哈希/传播报告可复现。

## 5. 阶段划分

### G0 · 盘点与契约（当前）
- 读 VARadio 文档；盘点 HamRadio 3.1.0 JAR；维护本文
- 下一小步：建立 HamRadio 物理黄金向量（不依赖 Minecraft 的静态方法优先）

### G1 · 虚拟空间与传播内核
- `dev.groundwave.space`：GeoPoint、VirtualWorld、TerrainProvider、WorldClock、NoiseEnvironment
- `dev.groundwave.ionosphere`：Field/Column/Peak/SpaceWeather/SkyAbsorption
- 统一 `LinkEngine`：输入两个站点、频率、功率、模式、世界；输出路径/损耗/噪声/SNR/S 表/原因
- 先融合 HamRadio 的四层电离层、空间天气、吸收积分、P.372 完整噪声，以及现有 Skyfield 视距模型

### G2 · 台站、频段分片、混音
- `BandShard`：信号表、台站表、10 ms 确定性时钟、事件日志
- `VirtualStation`：VFO、模式、滤波、PTT、天线、功率；逐收听者混频/滤波/解调/噪声
- 多个虚拟电台/客户端可以进入同一个世界，由服务器计算而非按频道转发

### G3 · 模式、天线、终端
- AM/SSB/CW/数字音频模式；HamRadio 的 AGC、IF、CW、SSTV、APRS/FT8 辅助
- 偶极/垂直/八木/NVIS/抛物面天线方向图和极化；地面/雨衰/天气细节
- SGP4/TLE/卫星/旋转器（可选模块）

### G4 · 模组适配与兼容
- Skyfield 适配层使用 Groundwave 的接收/传播
- HamRadio 适配层：把方块/物品/会话映射到虚拟台站；保持操作、读数、能耗、已知配置行为
- 跨模组场景：同一虚拟地球、电离层、频率规划；发布 Groundwave 版本和 API 文档

## 6. 下一步验收

- HamRadio 3.1.0 的 `SpaceWeather`/`Ionosphere`/`SkyAbsorption`/`ReceiverNoise` 在多个时间、
  纬度、频率、距离下的输出被记录为回归测试向量
- Groundwave 公开 API 不依赖 Minecraft 类（可被无 Minecraft classpath 的 JVM 测试加载）
- 一个不依赖 Minecraft 的 smoke test：两个虚拟台站同频可通、偏频不可通、S 表随功率变化
- Skyfield 与 HamRadio 的适配层均能通过同一链路报告解释 S 表/SNR

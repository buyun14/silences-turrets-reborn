# Silence's Turrets Reborn (`silence_turrets`)

> **面向 Minecraft 26.4 / 26.3 / 1.21.1 / 1.20.1（NeoForge / Forge + Fabric MultiLoader）的现代化完全重构版炮台模组**  
> 基于原版 [Silence's Turrets v2.14.3（MC百科）](https://www.mcmod.cn/class/10765.html) 进行全量逆向工程与从零架构重写，在忠实保留并精雕原版特色玩法的同时，彻底解决 MCreator 性能瓶颈与历史 Bug，并同步维护全 4 个主流 MC 版本、8 个加载器产物。
> 🌐 **官方文档与图鉴 Wiki 站**：<https://buyun14.github.io/silences-turrets-reborn/>

---

## 多版本与多加载器支持矩阵

| MC 版本 | 分支 | 支持加载器 | Java 版本 | 可选 JEI | Release 下载 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`26.4`** | [`mc/26.4`](https://github.com/buyun14/silences-turrets-reborn/tree/mc/26.4) | **NeoForge** `26.4.0.33-beta+` / **Fabric** `0.169.4+26.4` | `Java 25` | `32.4.0.9+` | [`v0.4.0+mc26.4`](https://github.com/buyun14/silences-turrets-reborn/releases/tag/v0.4.0%2Bmc26.4) |
| **`26.3`** *(主线)* | `master` | **NeoForge** `26.3.0.119+` / **Fabric** `0.169.4+26.3` | `Java 25` | `31.25.0.136+` | [`v0.4.0+mc26.3`](https://github.com/buyun14/silences-turrets-reborn/releases/tag/v0.4.0%2Bmc26.3) |
| **`1.21.1`** | [`mc/1.21.1`](https://github.com/buyun14/silences-turrets-reborn/tree/mc/1.21.1) | **NeoForge** `21.1.268+` / **Fabric** `0.116.19+1.21.1` | `Java 21` | `19.76.1.484+` | [`v0.4.0+mc1.21.1`](https://github.com/buyun14/silences-turrets-reborn/releases/tag/v0.4.0%2Bmc1.21.1) |
| **`1.20.1`** | [`mc/1.20.1`](https://github.com/buyun14/silences-turrets-reborn/tree/mc/1.20.1) | **Forge** `47.3.0+` / **Fabric** `0.92.13+1.20.1` | `Java 17` | `15.75.0.244+` | [`v0.4.0+mc1.20.1`](https://github.com/buyun14/silences-turrets-reborn/releases/tag/v0.4.0%2Bmc1.20.1) |

- 前往对应版本的 **Releases** 页面下载对应加载器 JAR（`silence_turrets-<loader>-0.4.0+mc<ver>.jar`），放入 `.minecraft/mods/` 即可游玩；Fabric 版需搭配对应版本的 **Fabric API**。
- 上述 v0.4.0 发行版的共同内容包括（全部炮台、3D 模型与自发光层、地狱塔重制、寒冰地狱塔、元素增幅柱、支援光环塔、跨派系元素反应、高地/红石联动与 6 大生存工作站）。

---

## 核心亮点与重构成果

### 1. 现代化 MultiLoader 分层架构
- `common/`：零加载器耦合的纯 Vanilla 核心逻辑（通过 `PlatformServices` SPI 桥接各加载器，已原生适配 `MC 26.4` / `26.3` / `1.21.1` / `1.20.1`）。
- `neoforge/`（`mc/1.20.1` 分支为 `forge/`）：NeoForge / Forge 完整实现 + 服务端同步配置 + 可选 JEI 联动插件。
- `fabric/`：完整 Fabric 加载器实现（与 NeoForge/Forge **100% 1:1 注册表与功能对等**，含服务端安全桥接、同步网络包与内置配置文件，默认启用 `enableFabric=true`）。

### 2. 架构级性能与工程品质跃升
- **7 个统一实体替代原版 143 个实体类**：
  - `BaseTurretEntity`（51 座友方炮台 + 3 座野外敌对改装炮台 + 1 座 DPS 测试木桩，完全由 `TurretDefinition` 数据驱动）
  - `TurretProjectileEntity`（集成 13 套 3D 弹射物模型、19 张贴图、客户端拖尾粒子与通用无敌帧穿透）
  - `FieldOrbEntity`（黑洞奇点力场 / 球状闪电，配套 `FieldOrbRenderer` 发光核心）
  - `TurretSubmarineEntity`（可乘骑 3D 水下防御潜艇，二段制导鱼雷 + 耐久无损收纳）
  - `AmethystCageEntity`（紫水晶加农炮 3D 诡异紫水晶囚笼实体）
  - `JammerDroneEntity`（生物干扰装置悬浮无人机实体）
  - `HijackedSoulEntity`（噬魂弩击杀召唤的悬浮俘获之魂）
- **原生 `Level.clip` 射线索敌**：彻底移除原版反复刷出数十个不可见探针实体的 TPS 杀手，内置 **4 种目标优先级**（最近 / 残血优先 / 高血优先 / 首领优先）、**3 种攻击模式**（仅敌对 / 全生物 / 停火）与空闲智能休眠。
- **4 槽位自由配装 GUI (`TurretMenu` + `TurretScreen`)**：支持 **计数器 / 配件 1 / 配件 2 / 护甲或配件 3** 自由叠加配装，槽位变动瞬间重算并缓存全部属性，界面实时显示 HP、伤害、射速、射程与减伤。
- **全套 3D 视觉精雕**：自动移植全部 39 套 Blockbench 3D 炮台模型与 13 套 3D 弹射物模型，为电弧/等离子/灵魂/治疗/地狱塔/3级冰雪炮配置全亮自发光层（`RenderTypes.eyes`），并为 17 座特色炮台定制 3D 物品栏与掉落物模型。
- **数据包热重载 + 服务端同步配置**：`Codec` 持久化全局科技树（`TurretTechSavedData`）、服务端同步配置文件 `silence_turrets-synced.toml`（完整替代原版 9 项 GameRules）、`data/<ns>/turret_definitions/*.json` `/reload` 热覆写，以及 `/turrets status | addkills | config | list | inspect` 管理员指令。

---

**[26.3 预发行版 v0.5.0-alpha.1](https://github.com/buyun14/silences-turrets-reborn/releases/tag/v0.5.0-alpha.1%2Bmc26.3)** · [Fzzy 客户端设置](docs/manual/drones.md#fzzy-config) · [升级与回退](docs/guides/drone-upgrade.md) · [基站与维修](docs/manual/drone-stations.md) · [分类补给](docs/manual/workstation-terminal.md) · [独立服双人回归](docs/guides/drone-p7.md)

**v0.4.0** · [伴随无人机与 FPV 遥控](docs/manual/drones.md) — 部署 8 种机型，按 V 接入，按 C 切机，用探险机声呐找矿、磁吸机采矿运货。

## 特色玩法与重点重制

### 地狱塔（Lv1–Lv4）部落冲突风格重制 & 寒冰地狱塔
- **经典黑曜石尖塔外观**：4 级渐进式黑曜石尖塔 + 悬浮旋转能量核（随热量加速自转）+ 可展开轨道晶体环（单目标收束为聚焦透镜、多目标水平展开，外观一目了然），Lv4 拥有专属**白金纹饰与炽热白金熔岩色**。
- **单目标 / 多目标双模式自由切换**（GUI 按钮或 **潜行 + 空手右键** 一键切换）：
  - **单目标聚焦（Boss 融化者）**：真 3D 双层连续能量射线（内层高亮核心 + 外层旋转光晕，零服务端粒子刷包），三段指数升温至最高 `12.5×` 峰值 DPS + 禁疗 + 焚烧；遵循经典 CoC 规则，切换目标/目标死亡/脱视 0.4s 严格重置热量；Lv2+ 自带持续吸血，Lv3/Lv4 三阶击杀触发 **核心熔毁** 范围爆炸。
  - **多目标散射（清群利器）**：同步稳定锁定 **3 / 4 / 5 / 6** 个目标（装备「多重射击」额外 `+2`，最高 8 道射线）。
- **寒冰地狱塔转化（新增配件「极寒棱镜」`cryo_prism` / 「干冰」）**：装配后地狱塔自动切换为全套 4 级 **寒霜黑曜石尖塔** 与永冻青蓝自发光外观，射线转为深冰蓝 → 极光青 → 绝对零度冰白，附带 `FREEZE` 伤害、灭火、叠满冻伤刻、逐阶升级缓慢（I → II → IV）+ `Hypothermia` 冻伤，Lv3/Lv4 三阶击杀触发 **冰川碎裂** 范围冰爆。

### 跨经典塔防空间协同与沙盒机制（Phase 1 已上线，详见 [`docs/new_mechanics_and_synergies.md`](docs/new_mechanics_and_synergies.md)）
- **PvZ 风格元素增幅柱（4 种独立方块）**：烈焰增幅柱（`×1.45` 点燃 / 冰弹转蒸汽爆弹）、灵魂蓝火柱（`×1.75` 蓝火穿甲）、电弧增幅柱（`×1.25` + 闪电链）、寒霜折射柱（`×1.20` 冻伤），上半核心无实体碰撞箱，弹射物直接穿门质变并实时改变拖尾！
- **BTD6 风格支援光环塔（新增 2 座）**：**炼金蒸馏塔**（抛掷狂暴炼金药水赋予周围炮台 `+25% DMG / +20% SPD / +2 Range / 破甲` + 投掷 12% MaxHP 不稳定合剂）与 **战术雷达塔**（持续旋转 3D 天线，+3 射程/显隐光环 + 红石触发 8 秒 `+45% SPD / +15% DMG` 战吼超频）。
- **跨派系 4 大元素反应**：热冲击（火↔冰）、碎冰重击（重型物理→冰）、电蚀过载（电↔酸 3 目标连锁）、灵魂坍缩（黑洞→灵魂灼烧）。
- **MC 3D 沙盒深度联动**：高地压制（`>=4` 格高度差 `+15% 射程 / +12% 伤害`）、红石底座控停与比较器模拟输出（地狱塔热量 / 雷达就绪度 / 炮台血量），GUI 右上角实时展示 `[BREW]` `[RAD]` `[OC!]` `[HI]` `[RS]` 状态徽章。

### 5 大阵营代表炮台
- **驱动 / 机械阵营**：
  - 加农炮 Lv1–4（Lv3/4 霰弹齐射）、箭塔 Lv1–4（Lv3/4 二连发）& 超级箭塔（5 连发）、重弩（高单发重狙）、风之弩 Lv1–2（三段制导 + 飞行时长二次方增伤 + 安全短时失重浮空）。
  - **冰雪加农炮 Lv1–3**：内外双区冰霜引爆、指数级 `Hypothermia` 冻伤、Lv3 寒霜自发光外观与 3D 物品模型。
  - 飞镖发射器 Lv1（5 连发）& 巨型飞镖 Lv1–2（水平旋转悬停锯片 + Lv2 双模武器）、哨戒炮 Lv1–2（高爆弹 / 动态半径 / 敌对空爆与盾牌反制）、糖果炮 Lv1–2（三阶段循环弹幕 + 喂食糖/蜂蜜瓶提速回血）、**烟花发射器**（三向延迟制导烟花导弹 + 大型烟花 Lv1/2 芯片）、生物干扰装置（可见悬浮干扰无人机 + 仇恨嘲讽）。
- **电弧 / 等离子阵营**：
  - 闪击炮 Lv1–2（Lv2 持续预热加速）、球状闪电发生器（发光球体持续电击）、等离子炮（5×5 范围爆裂）、等离子轨道炮 Lv1–2（`Level.clip` 方块穿透遮挡 + Lv2 静止球状闪电）、黑洞发生器（安全失重奇点牵引 + `驱动核心 Lv3` 协同回血 + 过载坍缩）。
- **酸蚀阵营**：
  - 酸蚀炮台 Lv1–3（减速酸雾 AOE）、毒飞镖发射器 Lv2、酸蚀箭塔 Lv1–2（叠层腐蚀递增）、酸蚀迫击炮 Lv1–2（高抛酸液覆盖），配合修复版动态 **酸蚀**（虚弱 + 叠加易伤）与 **瘟疫** 传染效果。
- **下界 / 灵魂阵营**：
  - **地狱塔 Lv1–4**（双模 3D 连续射线 + 寒冰转化）、噬魂弩 Lv1–2（灵魂灼烧 + 击杀召唤俘获之魂）、粘性炸弹炮台（5 联制导蜂群 + 百分比血量引爆）、**紫水晶加农炮**（3D 诡异紫水晶囚笼 + 寄生禁锢 + 汲取回血 + 碎裂 4× 爆发）、暴君加农炮 Lv1–2（近战吞噬 / 远程炮击双模）、浮云炮（范围飘浮）。
- **支援阵营、方块炮台与特化内容**：
  - **治疗光塔 Lv1–4**：3D 陀螺仪旋转动画、血池倍率治疗周围炮台、Lv4 自带回血、右键损毁放置器直接消耗光塔生命修复。
  - **方块炮台**：特斯拉电塔（3D `tsl2` 模型 + 斩杀公式 + 麻痹）、伪装铜灯陷阱（触发高亮 15 级光 + 电弧反击）、炮台底座（严格绑定对应炮台，防止误连锁掉落）。
  - **6 大生存工作站 + JEI 联动**：核心升级台、炮台维修站、自动售货机、下界杂货铺、科技研究台、高级实验室。
  - **野外挑战与工具**：3 座敌对改装炮台（掉落交易币/精密元件/核心/芯片）、测试机器人（可穿戴护甲测试真实税后单发伤害与 5 秒滑动 DPS）、水下防御潜艇（水中自动呼吸/夜视 + 二段制导鱼雷）。
<!-- AUTO-GEN:STATS:START -->
- **全量实时内容统计** *(由 `scripts/generate_docs.py` 自动同步)*：**66 座**友方炮台 + **3 座**敌对改装炮台 + **1 座** DPS 测试木桩 + **4 种** 3D 元素增幅场发生器 + **2 座**方块炮台 + **2 座** 3D 综合战术工作站；**120 份** MC 26.4 合成配方、**30 种**计数器与芯片模组、**6 种**炮台护甲、**10 种**重构状态效果、**50 套** 3D 放置器模型、**13 份**方块掉落表、**12 节点**进度树与 **745 项**完整中英双语本地化。
<!-- AUTO-GEN:STATS:END -->

---

## 项目结构与文档导航

- [`common/`](common/) — MultiLoader 共享核心模块（实体、AI、战斗行为、模型、渲染、GUI、资源与数据包）
- [`neoforge/`](neoforge/) — NeoForge 入口、注册表、配置与 JEI 联动（`mc/1.20.1` 分支对应 `forge/`）
- [`fabric/`](fabric/) — Fabric 完整实现（含服务端安全客户端桥接、网络包、自定义配置与全量注册表）
- [`docs/new_mechanics_and_synergies.md`](docs/new_mechanics_and_synergies.md) — 新增协同机制、元素增幅柱、支援光环塔、元素反应、红石/高地联动与地狱塔重制全手册
- [`docs/reference/turrets.md`](docs/reference/turrets.md) — *(自动生成)* 全炮台数值与合成配方图鉴
- [`docs/reference/modules_and_blocks.md`](docs/reference/modules_and_blocks.md) — *(自动生成)* 全配件芯片、护甲与元素增幅柱参考表
- [`docs/reference/config.md`](docs/reference/config.md) — *(自动生成)* 服务端同步配置项参考
- [`docs/datapacks_and_config.md`](docs/datapacks_and_config.md) — 服务端同步配置、数据包炮台覆写与命令文档
- [`scripts/generate_docs.py`](scripts/generate_docs.py) — Single-Source-of-Truth 文档自动生成与 `--check` 防漂移校验脚本
- [`docs/reverse_engineering/`](docs/reverse_engineering/) — 原版 v2.14.3 完整逆向文档（架构、实体、方块物品、核心公式、资源审计）
- [`scripts/`](scripts/) — 资源迁移、配方生成与生存数据生成脚本

---

## 从源码构建

各分支默认同时构建双加载器（`enableFabric=true`）：

```bash
# 1. MC 26.3 (master 分支, Java 25) -> NeoForge + Fabric
git checkout master
gradle --no-daemon :common:build :neoforge:build :fabric:build

# 2. MC 26.4 (mc/26.4 分支, Java 25) -> NeoForge + Fabric
git checkout mc/26.4
gradle --no-daemon :common:build :neoforge:build :fabric:build

# 3. MC 1.21.1 (mc/1.21.1 分支, Java 21 目标字节码) -> NeoForge + Fabric
git checkout mc/1.21.1
gradle --no-daemon :common:build :neoforge:build :fabric:build

# 4. MC 1.20.1 (mc/1.20.1 分支, Java 17 目标字节码) -> Forge + Fabric
git checkout mc/1.20.1
gradle --no-daemon :common:build :forge:build :fabric:build
```

> 若在 Java 25 环境下统一运行 `fabric-loom:1.20.2` 并跨版本编译 Java 17/21 目标字节码，可通过 `-Porg.gradle.java.installations.paths=/path/to/jdk17,/path/to/jdk21,/path/to/jdk25` 指定多 JDK Toolchain 路径。

编译产物位于：
- NeoForge：`neoforge/build/libs/silence_turrets-neoforge-<version>+mc<ver>.jar`
- Forge（1.20.1）：`forge/build/libs/silence_turrets-forge-<version>+mc1.20.1.jar`
- Fabric：`fabric/build/libs/silence_turrets-fabric-<version>+mc<ver>.jar`

---

## 致谢与开源协议

- 原作：**Silence's Turrets** by **Silence**（[MC百科页面](https://www.mcmod.cn/class/10765.html)），感谢原作者慷慨公开授权并鼓励社区进行现代化重构与创作。
- 本重构项目采用 **MIT License** 开源，详见 [`LICENSE`](LICENSE)。

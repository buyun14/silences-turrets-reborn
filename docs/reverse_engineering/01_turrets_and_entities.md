# 01. 全量炮台、实体与弹射物逆向手册

> 共逆向解析 **143** 个已注册实体：友方炮台实体 **54** 个、可驾驶潜艇 **1** 个、野外敌对改装炮台 **3** 个、召唤/持续体/辅助实体 **18** 个、弹射物 **67** 个（另含 2 类纯方块炮台/机关：特斯拉电塔与伪装铜灯，详见 [02_blocks_items_and_progression.md](./02_blocks_items_and_progression.md)）。

## 1. 友方炮台实体总表（54 个实体，按阵营与系列分组）

| # | 注册 ID (`silence_s_defense_tower:*`) | 中文名 | 阵营系别 | 源码类 | 基础 HP | 护甲 | 追踪视野 | 渲染模型 | 贴图文件 | 发射/召唤实体 |
| :-: | :--- | :--- | :--- | :--- | :-: | :-: | :-: | :--- | :--- | :--- |
| 1 | `amethyst_cannon` | 紫水晶加农炮 | 下界/灵魂系 (Nether) | `ZiJjnpEntity` | 40 | 18 | 48 | `ModelZiJjnp1t` | `zijjnp1t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, SPELLBOOK_A_PROJECTILE` |
| 2 | `cloud_cannon` | 浮云炮 | 下界/灵魂系 (Nether) | `CloudJNPEntity` | 50 | 16 | 48 | `Modelcloud1t` | `cloud1t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, CLOUD_1A` |
| 3 | `hellraiser_level1` | 地狱塔（1级） | 下界/灵魂系 (Nether) | `DieEntity` | 22 | 10 | 46 | `ModelDie1t` | `die1t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, HELLRAISERLEVEL_1A_PROJECTILE` |
| 4 | `hellraiser_level2` | 地狱塔（2级） | 下界/灵魂系 (Nether) | `Die2Entity` | 28 | 12 | 47 | `ModelDie2t` | `die2t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, HELLRAISERLEVEL_2A_PROJECTILE` |
| 5 | `hellraiser_level3` | 地狱塔（3级） | 下界/灵魂系 (Nether) | `Die3Entity` | 36 | 14 | 48 | `ModelDie3t` | `die3t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, HELLRAISERLEVEL_3A_PROJECTILE` |
| 6 | `hellraiser_level4` | 地狱塔（4级） | 下界/灵魂系 (Nether) | `Die4Entity` | 40 | 17 | 48 | `ModelDie4t` | `die4t.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, HELLRAISERLEVEL_4A_PROJECTILE` |
| 7 | `soul_crossbow_turret_level1` | 噬魂弩 (1级) | 下界/灵魂系 (Nether) | `SoulNu1Entity` | 32 | 18 | 47 | `ModelSoulNu1t` | `soulnu1t2.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, SOUL_BALLISTA_1A_PROJECTILE` |
| 8 | `soul_crossbow_turret_level2` | 噬魂弩 (2级) | 下界/灵魂系 (Nether) | `SoulNu2Entity` | 40 | 20 | 48 | `ModelSoulNu2t` | `soulnu2t2.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, SOUL_BALLISTA_2A_PROJECTILE` |
| 9 | `sticky_bomb_battery` | 粘性炸弹炮台 | 下界/灵魂系 (Nether) | `NianEntity` | 36 | 15 | 52 | `Modelnxzdt` | `nxzdt.png` | `BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, B_MAGIC_1_A_PROJECTILE, STICKYBOMBA_PROJECTILE, NIAN_A_2_PROJECTILE` |
| 10 | `tyrant_cannon_level1` | 暴君加农炮（1级） | 下界/灵魂系 (Nether) | `BJjnp1Entity` | 40 | 15 | 46 | `ModelBJt1` | `bjt1.png` | `ANCIENT_VIRUS, BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, BJ_1A_PROJECTILE` |
| 11 | `tyrant_cannon_level2` | 暴君加农炮（2级） | 下界/灵魂系 (Nether) | `BJjnp2Entity` | 50 | 18 | 46 | `ModelBJt2` | `bjt2.png` | `ANCIENT_VIRUS, BGJ_2_A_PROJECTILE, BGJ_A_PROJECTILE, BJ_1A_PROJECTILE` |
| 12 | `healing_pylon_level1` | 治疗光塔（1级） | 支援/治疗系 (Support) | `HealTower1Entity` | 150 | 10 | 1 | `ModelHealTower2t1` | `healtower2t2.png` | `-` |
| 13 | `healing_pylon_level2` | 治疗光塔（2级） | 支援/治疗系 (Support) | `HealTower2Entity` | 250 | 18 | 28 | `ModelHealTower2t1` | `healtower3t4.png` | `-` |
| 14 | `healing_pylon_level3` | 治疗光塔（3级） | 支援/治疗系 (Support) | `HealTower3Entity` | 400 | 18 | 28 | `ModelHealTower3t1` | `healtower4t2.png` | `BALL_LIGHTNING_GENNERATOR2_AL` |
| 15 | `healing_pylon_level4` | 治疗光塔（4级） | 支援/治疗系 (Support) | `HealTower4Entity` | 600 | 18 | 28 | `ModelHealTower4t1` | `healtower5t2.png` | `BALL_LIGHTNING_GENNERATOR2_AL` |
| 16 | `firework_launcher` | 烟花发射器 | 机械/烟花系 (Driving) | `FireworktEntity` | 40 | 18 | 48 | `Modelfirework2t2` | `firework2t3.png` | `FIREWORK_A_PROJECTILE, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 17 | `biological_jamming_device` | 生物干扰装置 | 机械/物理系 (Driving) | `SWGREntity` | 30 | 18 | 45 | `ModelSWGRt` | `swgrt.png` | `JAMMER` |
| 18 | `candy_turret_level1` | 糖果炮（1级） | 机械/物理系 (Driving) | `CandyEntity` | 24 | 17 | 47 | `ModelCandyt` | `candyt.png` | `CANDY_A_1_PROJECTILE, CANDY_A_2_PROJECTILE, CANDY_A_3_PROJECTILE` |
| 19 | `candy_turret_level2` | 糖果炮（2级） | 机械/物理系 (Driving) | `Candy2Entity` | 34 | 22 | 47 | `ModelCandyt` | `candyt.png` | `CANDY_A_1_PROJECTILE, CANDY_A_2_PROJECTILE, CANDY_A_3_PROJECTILE` |
| 20 | `cannon_level1` | 加农炮(1级) | 机械/物理系 (Driving) | `JNPEntity` | 20 | 10 | 46 | `ModelJNP1t` | `jnp1t.png` | `JN_PA_PROJECTILE` |
| 21 | `cannon_level2` | 加农炮(2级) | 机械/物理系 (Driving) | `JNP2Entity` | 26 | 15 | 46 | `ModelJNP2t` | `jnpt2.png` | `JN_PA_PROJECTILE` |
| 22 | `cannon_level3` | 加农炮(3级) | 机械/物理系 (Driving) | `JNP3Entity` | 32 | 20 | 46 | `ModelJNP2t` | `jnpt2.png` | `JN_PA_PROJECTILE, JNP_3A_PROJECTILE` |
| 23 | `cannon_level4` | 加农炮(4级) | 机械/物理系 (Driving) | `JNP4Entity` | 40 | 24 | 48 | `ModelJNP2t` | `jnpt2.png` | `JN_PA_PROJECTILE, JNP_3A_PROJECTILE` |
| 24 | `crossbow_turret_leavl1` | 箭塔 (1级) | 机械/物理系 (Driving) | `LianNuEntity` | 16 | 10 | 48 | `ModelNu2t` | `nu2t2.png` | `NU_A_PROJECTILE` |
| 25 | `crossbow_turret_leavl2` | 箭塔 (2级) | 机械/物理系 (Driving) | `LianNu2Entity` | 20 | 14 | 47 | `ModelNu3t` | `nu3t2.png` | `NU_A_PROJECTILE` |
| 26 | `crossbow_turret_leavl3` | 箭塔 (3级) | 机械/物理系 (Driving) | `LianNu3Entity` | 30 | 20 | 47 | `ModelNu3t` | `nu6t.png` | `NU_A_PROJECTILE` |
| 27 | `crossbow_turret_leavl4` | 箭塔 (4级) | 机械/物理系 (Driving) | `LianNu4Entity` | 40 | 22 | 47 | `ModelNu3t` | `nu6t.png` | `NU_A_PROJECTILE` |
| 28 | `dart_launcher_level1` | 飞镖发射器（1级） | 机械/物理系 (Driving) | `SanBiao2Entity` | 20 | 8 | 45 | `Modelsanbiao1` | `sanbiao1.png` | `BIAOA_PROJECTILE, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 29 | `giant_dart_launcher_level1` | 巨型飞镖发射器（1级） | 机械/物理系 (Driving) | `GBiaoEntity` | 36 | 16 | 46 | `ModelGBiaot` | `gbiaot.png` | `GIANT_DART, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 30 | `heavy_crossbow_turret` | 重弩 | 机械/物理系 (Driving) | `ZhongNuEntity` | 80 | 18 | 52 | `ModelZongNut4` | `zhongnut2.png` | `LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE, ZHONG_NU_A_PROJECTILE` |
| 31 | `hurricane_crossbow_turret_level1` | 风之弩 (1级) | 机械/物理系 (Driving) | `Hurricane1Entity` | 30 | 15 | 50 | `ModelHurricane1t` | `hurricane1t.png` | `HURRICANE_A_1/2/3_PROJECTILE` |
| 32 | `hurricane_crossbow_turret_level2` | 风之弩 (2级) | 机械/物理系 (Driving) | `Hurricane2Entity` | 40 | 17 | 54 | `ModelHurricane1t` | `hurricane2t.png` | `HURRICANE_A_1/2/3_PROJECTILE` |
| 33 | `ice_cannon_level1` | 冰雪加农炮（1级） | 机械/物理系 (Driving) | `BXJNPEntity` | 26 | 14 | 46 | `ModelBXJNP2t` | `bxjnp2t.png` | `BXJN_PA_PROJECTILE, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 34 | `ice_cannon_level2` | 冰雪加农炮（2级） | 机械/物理系 (Driving) | `BXJNP2Entity` | 30 | 18 | 46 | `ModelBXJNP4t` | `bxjnp4t.png` | `BXJNP_2A, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 35 | `ice_cannon_level3` | 冰雪加农炮（3级） | 机械/物理系 (Driving) | `BXJNP3Entity` | 40 | 20 | 46 | `ModelBXJNP4t` | `bxjnp4t.png` | `BXJNP_2A, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |
| 36 | `sentry_gun_level1` | 哨戒炮（1级） | 机械/物理系 (Driving) | `BLEntity` | 28 | 20 | 47 | `Modelbl1t` | `bl1t.png` | `B_LA_1_PROJECTILE, B_LA_2_PROJECTILE` |
| 37 | `sentry_gun_level2` | 哨戒炮（2级） | 机械/物理系 (Driving) | `BL2Entity` | 32 | 20 | 48 | `Modelbl1t` | `bl1t.png` | `B_LA_1_PROJECTILE, B_LA_2_PROJECTILE` |
| 38 | `super_crossbow_turret` | 超级箭塔 | 机械/物理系 (Driving) | `LianNu5Entity` | 100 | 30 | 47 | `ModelNu3t` | `nu7t.png` | `NU_A_PROJECTILE` |
| 39 | `ball_lightning_gennerator` | 球状闪电发生器 | 电磁/能量系 (Electric) | `QZSD2Entity` | 30 | 18 | 48 | `Modelqzsdt` | `qzsdtg.png` | `BALL_LIGHTNING_GENNERATOR_AL` |
| 40 | `black_hole_generator` | 黑洞发生器 | 电磁/能量系 (Electric) | `Hd1Entity` | 36 | 16 | 48 | `Modelhdt` | `hd22.png` | `BLACK_HOLE` |
| 41 | `giant_dart_launcher_level2` | 巨型飞镖发射器（2级） | 电磁/能量系 (Electric) | `GBiao2Entity` | 40 | 16 | 38 | `ModelGBiao2t1` | `gbiao2t2.png` | `GIANT_DART_2, SJ_PA_PROJECTILE` |
| 42 | `plasma_rail_turret` | 等离子轨道炮 | 电磁/能量系 (Electric) | `DCP2Entity` | 40 | 18 | 60 | `ModelDCP2t` | `dcp2tg.png` | `DCP_2A_PROJECTILE` |
| 43 | `plasma_rail_turret_2` | 等离子轨道炮 (强化) | 电磁/能量系 (Electric) | `DCP3Entity` | 100 | 30 | 60 | `ModelDCP2t` | `dcp2tg.png` | `DCP_3A` |
| 44 | `plasma_turret` | 等离子炮 | 电磁/能量系 (Electric) | `DCP5Entity` | 40 | 18 | 48 | `Modeldcp5t` | `dcp5tg.png` | `DCP_5A_PROJECTILE` |
| 45 | `rapid_electro_turret_level1` | 闪击炮（1级） | 电磁/能量系 (Electric) | `SJPEntity` | 30 | 16 | 50 | `ModelSJP1t` | `sjp1t2.png` | `SJ_PA_PROJECTILE` |
| 46 | `rapid_electro_turret_level2` | 闪击炮（2级） | 电磁/能量系 (Electric) | `SJP2Entity` | 40 | 18 | 50 | `ModelSJP1t` | `sjp2t2.png` | `SJ_PA_PROJECTILE` |
| 47 | `acid_crossbow_turret_level1` | 酸蚀箭塔 (1级) | 酸蚀系 (Acid) | `AcidArrow1Entity` | 30 | 16 | 48 | `ModelAcidArrow1t` | `acidarrow2t.png` | `ACID_ARROW_1A_PROJECTILE` |
| 48 | `acid_crossbow_turret_level2` | 酸蚀箭塔 (2级) | 酸蚀系 (Acid) | `AcidArrow2Entity` | 32 | 20 | 48 | `ModelAcidArrow1t` | `acidarrow2t.png` | `ACID_ARROW_2A_PROJECTILE` |
| 49 | `acid_eater_level1` | 酸蚀炮台（1级） | 酸蚀系 (Acid) | `SuanEntity` | 32 | 10 | 46 | `ModelSuant` | `suant.png` | `SUAN_1A_PROJECTILE` |
| 50 | `acid_eater_level2` | 酸蚀炮台（2级） | 酸蚀系 (Acid) | `Suan2Entity` | 48 | 10 | 47 | `ModelSuant` | `suant.png` | `SUAN_1A_PROJECTILE` |
| 51 | `acid_eater_level3` | 酸蚀炮台（3级） | 酸蚀系 (Acid) | `Suan3Entity` | 64 | 14 | 48 | `ModelSuant` | `suant.png` | `SUAN_1A_PROJECTILE` |
| 52 | `acid_mortar_level1` | 酸蚀迫击炮（1级） | 酸蚀系 (Acid) | `AcidMortar1Entity` | 40 | 10 | 47 | `ModelAcidMortar1t` | `acidmortar1t1.png` | `ACID_MORTAR_1A_PROJECTILE` |
| 53 | `acid_mortar_level2` | 酸蚀迫击炮（2级） | 酸蚀系 (Acid) | `AcidMortar2Entity` | 50 | 14 | 47 | `ModelAcidMortar2t` | `acidmortar2t1.png` | `ACID_MORTAR_1A_PROJECTILE` |
| 54 | `dart_launcher_level2` | 飞镖发射器（2级） | 酸蚀系 (Acid) | `BiaoduEntity` | 26 | 12 | 45 | `ModelBiaoDut` | `biaodu1t.png` | `BIAODUA_PROJECTILE, LARGE_FIREWORKS_2_A_PROJECTILE, LARGE_FIRWORKS_1_A_PROJECTILE` |

## 2. 特色炮台家族机制深度拆解（配置默认数值 + 核心行为）

### 2.1 机械 / 物理驱动核心系（`#forge:class1`，铁锭维修）
| 炮台系列 | 等级 | 默认伤害 | 默认射程 | 默认 HP | 核心机制与特化行为 |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **加农炮 (Cannon)** | Lv1~4 | 4 / 7 / 9 / 11 | 16 / 16 / 17 / 18 | 20 / 26 / 32 / 40 | 常规火炮；Lv3~4 在目标距离 `<10` 时触发近距强化标记 `jnp3`；支持多重射击/连发/扫射/穿甲弹/燃烧瓶/炸药芯片 |
| **箭塔 (Crossbow Turret)** | Lv1~4 + 超级 | 2 / 3 / 3.3 / 5 / 3.5 | 18 / 20 / 20 / 22 / 30 | 16 / 20 / 30 / 40 / 100 | 高射速基础防线（原版 ID 拼写错误 `leavl1..4`）；超级箭塔为实验性高射程高血量终极版 |
| **风之弩 (Hurricane Ballista)** | Lv1~2 | 3 / 4.5 | 20 / 24 | 30 / 40 | 强击退+施加脆弱 (`FRAILTY`) 与焚烧效果的远程风系连弩 |
| **重弩 (Heavy Crossbow)** | Lv1 | 35 | 22 | 80 | 低射速超高单发狙击破甲弩，适合狙杀高血量 Boss/重甲怪 |
| **冰雪加农炮 (Ice Cannon)** | Lv1~3 | 5 / 4 / 7.5 | 16 / 17 / 18 | 26 / 30 / 40 | 炮弹命中施加冻伤 (`HYPOTHERMIA`) 与脆弱 (`FRAILTY`)，兼具控场与增伤 |
| **飞镖发射器 (Dart Launcher)** | Lv1~2 | 1.5 / 2.0 | 15 / 15 | 20 / 26 | 高频近战散射飞镖；Lv2 归入酸蚀/毒镖混合系（调用 `SuanShang` 与毒镖弹射物） |
| **巨型飞镖发射器 (Giant Dart Launcher)** | Lv1~2 | 2.0 / 1.5 | 16 / 20 | 36 / 40 | 发射持久实体 `giant_dart` / `giant_dart_2`，直线高速穿透多目标并持续切割 |
| **哨戒炮 (Sentry Gun)** | Lv1~2 | 主3副2 / 主4副3 | 17 / 18 | 28 / 36 | 双武器模组高速机枪哨塔，极高护甲（20） |
| **糖果炮 (Candy Turret)** | Lv1~2 | 主9副2 / 主13副3.5 | 17 / 17 | 24 / 34 | 发射双阶段糖果爆裂弹，主弹高爆+副弹溅射 |
| **烟花发射器 (Firework Launcher)** | Lv1 | 3（范围爆破） | 18 | 40 | 发射烟花火箭与辅助爆裂实体 `auxiliaryentityf_2`，强力群攻 |
| **生物干扰装置 (Biological Jamming Device)** | Lv1 | 无直接伤害 | 15 | 30 | 发射持续干扰器实体 `jammer`，对范围内敌怪持续施加干扰/控场（可在配置中单独禁用） |
| **机器人兵营 (Robot Factory A/S/C)** | 3 种 | 2 / 3 / 酸蚀 | 12 / 10 / 12（生成半径15） | 方块底座 | 底座定期召唤可移动安保机器人：`bow_robot`(弓箭)、`bomb_robot`(炸弹)、`acid_robot`(酸液) 巡逻作战 |
| **潜艇 (Submarine)** | Lv1 | 6 / 2s | 18 | 30 | **唯一可骑乘水下炮台**！骑乘时锁定玩家氧气=300，`W`/`S`（`QTW`/`QTS` 按键）沿视角潜行移动，自动发射水下鱼雷 `qian_ta_projectile`，空手右键收回 |

### 2.2 电磁 / 能量系（`#forge:class1`，`DianShang` / `DZgenxinK4`）
| 炮台系列 | 等级 | 默认伤害 | 默认射程 | 默认 HP | 核心机制与特化行为 |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **闪击炮 (Rapid Electro Turret)** | Lv1~2 | 3.6 / 3.6 | 20 / 20 | 30 / 40 | 高速电弧连射，配合电池芯片（能量未耗尽攻速+60%）爆发极高 |
| **球状闪电发生器 (Ball Lightning Generator)** | Lv1 | 5.5n / 3.5s | 18 | 30 | 发射缓慢漂移的实体 `ball_lightning_gennerator_al`，对途径所有敌怪持续放电+麻痹 (`PARALYSIS`) |
| **等离子炮 (Plasma Turret)** | Lv1 | 12 | 20 | 40 | 高伤能量直击炮，穿甲与爆发兼备 |
| **等离子轨道炮 (Plasma Rail Turret)** | Lv1~2 (`DCP2`/`DCP3`) | 25 | 30 | 40 / 100 | **全模组最长射程（30+科技）超高速穿透轨道炮**，命中附加麻痹，拥有独立自定义音效 `dcp2` (`result_3.ogg`) |
| **黑洞发生器 (Black Hole Generator)** | Lv1 | 3n / 6s | 18 | 36（配置18） | 发射 `black_hole` 实体：每 5 tick 取消周围敌怪重力并向中心 `0.3×delta` 强力牵引，持续造成无视无敌帧的虚空/魔法伤害，底座含 3 槽位与模式切换 `mod` |
| **特斯拉电塔 (Tesla Electric Tower)** | 纯方块 | 1.5 × (20/目标当前HP) | 8 | 方块 | 需放置于底座上；**斩杀型反残血公式**：目标血量越低伤害与麻痹时间（`300/HP` tick）呈反比暴增！ |

### 2.3 酸蚀核心系（`#forge:class2`，铜锭维修，`SuanShang` / `DZgenxinK2`）
| 炮台系列 | 等级 | 默认伤害 | 默认射程 | 默认 HP | 核心机制与特化行为 |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **酸蚀炮台 (Acid Eater)** | Lv1~3 | 靠酸蚀层数 DOT | 16 / 17 / 18 | 32 / 48 / 64 | 喷射酸液弹，叠加高倍率 `ACID_ETCHING`（酸蚀）状态效果，高叠层触发原版凋零与缓慢 III |
| **酸蚀箭塔 (Acid Crossbow Turret)** | Lv1~2 | 1.5 / 3.0 + 酸蚀 | 18 / 18 | 30 / 32 | 高频上毒/酸蚀远程箭塔，稳定刷新腐蚀层数 |
| **酸蚀迫击炮 (Acid Mortar)** | Lv1~2 | 2 / 2（轰炸半径10/12） | 24 / 24 | 40 / 50 | 超远程抛物线曲射迫击炮，落地形成大范围酸蚀 + 冻伤轰炸区 |

### 2.4 下界 / 灵魂核心系（`#forge:class3`，金锭维修，`DieShang` / `DZgenxinK3`）
| 炮台系列 | 等级 | 默认伤害 | 默认射程 | 默认 HP | 核心机制与特化行为 |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **地狱塔 (Hellraiser)** | Lv1~4 | 3→15 / 4→20 / 5→28 / 8→32 | 16 / 17 / 18 / 18 | 22 / 28 / 36 / 40 | **递增伤害地狱光束**：每次命中为目标叠加 `HATRED` (+5/层)，伤害 `min(MAX, BASE + HATRED/2)`，附带凋零并强行嘲讽目标，支持吸血芯片与奥术/血魔法扩展 |
| **噬魂弩 (Soul Ballista)** | Lv1~2 | 6 / 8 | 17 / 18 | 32 / 40 | 施加 `SOUL_BURNING`（灵魂灼烧），目标死亡时由 `SoulBurnKillProcedure` 生成 `hijacked_soul` 飞回炮台为其回血并赋予伤害吸收 |
| **粘性炸弹炮台 (Sticky Bomb Battery)** | Lv1~2 | 2.4 × 5 | 20 | 36 / 40 | 发射粘性炸弹施加 `STICKY_BOMB` 倒计时状态，叠加/结束时剧烈引爆，支持下界魔法道具 |
| **紫水晶加农炮 (Amethyst Cannon)** | Lv1~2 | 1n / 3s | 18 | 40 | 召唤 `spooky_amethyst_1/3` 诡异紫水晶晶体协同攻击，可配置额外血量倍率 |
| **暴君加农炮 (Tyrant Cannon)** | Lv1~2 | 远程9 / 近战12,15（吸血5） | 16 / 16 | 40 / 50 | **远近双模吸血坦克炮台**：远程炮击，敌怪近身时撕咬高伤并触发近战吸血回复 |
| **浮云炮 (Cloud Cannon)** | Lv1 | 7.5 | 16 | 50 | 归属下界系高机动/浮空弹道特殊炮台，支持血箭与魔法书芯片 |

### 2.5 支援 / 光环系（`SWDJheal`）
| 炮台系列 | 等级 | 单次转奶基数 | 转化倍率 | 自回血 | 覆盖范围 | 默认 HP | 核心机制 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **治疗光塔 (Healing Pylon)** | Lv1~4 | 12 / 20 / 20 / 20 | ×1.3 / ×1.5 / ×1.7 / ×2.0 | 0 / 0 / 0 / 2 | 15 / 20 / 25 / 25 | 150 / 250 / 400 / 600 | **血池转化 + 全图光环塔**：消耗自身高额 HP 按倍率转化为周边受损炮台的生命恢复 VI；同时将自身装配的芯片/护甲效果**扩散为范围光环**（友军抗性/吸收/反伤/史莱姆击退；敌军干冰减速/脆弱/血魔法吸血）！ |

## 3. 野外敌对改装炮台（3 种，自然生成于 `#forge:hostile_turrets_spawn`）

| 注册 ID | 中文名 | 源码类 | 继承父类 | 基础 HP | 护甲 | 生成权重 | 配置开关与倍率 |
| :--- | :--- | :--- | :--- | :-: | :-: | :-: | :--- |
| `modified_firework_launcher_2` | 被改装的烟花发射器 | `Firework2Entity` | `Monster` | 40 | 12 | 25 (1~1) | 受 GameRule 与 `Configuration1` 独立控制生成、伤害与血量 |
| `modified_amethyst_cannon` | 被改装的紫水晶加农炮 | `ZiJjnp2Entity` | `Monster` | 40 | 16 | 25 (1~1) | 受 GameRule 与 `Configuration1` 独立控制生成、伤害与血量 |
| `modified_sentry_gun` | 被改装的哨戒炮 | `BL3Entity` | `Monster` | 28 | 12 | 25 (1~1) | 受 GameRule 与 `Configuration1` 独立控制生成、伤害与血量 |

## 4. 召唤物、持续场实体与辅助实体（18 个）

| 注册 ID | 中文名 | 源码类 | HP | 贴图 | 作用说明 |
| :--- | :--- | :--- | :-: | :--- | :--- |
| `acid_robot` | 酸液机器人 | `SecurityrobotTypeCEntity` | 10 | `jiqir3.png` | C 型安保机器人（酸液喷射巡逻单位） |
| `ancient_virus` | 远古病毒 | `AncientVirusEntity` | 100 | `air10.png` | 远古病毒芯片/效果产生的传染源实体 |
| `auxiliaryentityf_2` | Firework | `Auxiliaryentityf2Entity` | 10 | `air10.png` | 烟花发射器辅助爆裂实体 |
| `ball_lightning_gennerator2_al` | 球状闪电 | `QZSDtzw2Entity` | 20 | `air10.png` | 球状闪电变体（如治疗光塔/芯片触发） |
| `ball_lightning_gennerator_al` | 球状闪电 | `QZSDtzwEntity` | 20 | `air10.png` | 球状闪电发生器发射的缓慢移动电球实体 |
| `black_hole` | 黑洞 | `HD3Entity` | 30 | `air10.png` | 黑洞发生器召唤的持续引力伤害实体（每5刻吸怪+真伤） |
| `bomb_robot` | 炸弹机器人 | `SecurityroboTypeSEntity` | 16 | `jiqir2.png` | S 型安保机器人（投弹爆破巡逻单位） |
| `bow_robot` | 弓箭机器人 | `SecurityrobotTypeAEntity` | 16 | `jiqir1.png` | A 型安保机器人（远程弓箭巡逻单位） |
| `giant_dart` | 巨型飞镖 | `GBiao1aEntity` | 30 | `gbiaopd.png` | 巨型飞镖发射器 Lv1 发射的持久穿透实体 |
| `giant_dart_2` | 巨型飞镖 | `GBiao2aEntity` | 30 | `gbiao2pd2.png` | 巨型飞镖发射器 Lv2 发射的强化持久穿透实体 |
| `hijacked_soul` | 被劫持的灵魂 | `HijackedSoulEntity` | 8 | `soul1.png` | 灵魂灼烧击杀目标后产生的被劫持灵魂，飞回噬魂弩提供回血/吸收 |
| `jammer` | 干扰器 | `JammerEntity` | 8 | `jammer3.png` | 生物干扰装置发射的干扰波实体 |
| `livinglightning_1` | 活体闪电 | `Livinglightning1Entity` | 4 | `air10.png` | 活体闪电（电系芯片/通电外壳触发的追踪雷电实体） |
| `plague_silverfish` | 瘟疫蠹虫 | `SilverEntity` | 6 | `silverfish.png` | 瘟疫效果击杀目标后孵化的友方瘟疫蠹虫（数量=`round(maxHP/15)`） |
| `spooky_amethyst_1` | 诡异的紫水晶 | `ZiJEntity` | 30 | `zj1.png` | 紫水晶加农炮召唤的友方协同紫水晶 |
| `spooky_amethyst_2` | 诡异的紫水晶 | `ZiJ2Entity` | 10 | `zj1.png` | 被改装的紫水晶加农炮召唤的敌对紫水晶 |
| `spooky_amethyst_3` | 诡异的紫水晶 | `ZiJ3Entity` | 30 | `zj1.png` | 紫水晶护甲/强化形态召唤的紫水晶 |
| `text_robot` | 测试机器人 | `TextSWEntity` | 200 | `jiqir3.png` | 测试机器人（木桩，配合 `DamageDisplay` 效果与测试工具测算 DPS） |

## 5. 弹射物实体全表（67 个，均继承 `AbstractArrow`）

| # | 注册 ID | 源码类 | 关联状态效果 | 关键过程（飞行/命中） |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `acid_arrow_1a_projectile` | `AcidArrow1aProjectileEntity` | `ACID_ETCHING, INCINERATION` | `AcidArrow1aFFFFProcedure, AcidArrow1aJZProcedure, ExplosiveProcedure` |
| 2 | `acid_arrow_2a_projectile` | `AcidArrow2aProjectileEntity` | `ACID_ETCHING, INCINERATION` | `AcidArrow1aFFFFProcedure, AcidArrow2aJZProcedure, ExplosiveProcedure` |
| 3 | `acid_mortar_1a_projectile` | `AcidMortar1aEntity` | `ACID_ETCHING, HYPOTHERMIA` | `AcidMortar1aFFFFProcedure, AcidMortar1aJZ2Procedure, AcidMortar1aJZProcedure` |
| 4 | `air_a_projectile` | `AirProjectileEntity` | `-` | `ClearProcedure` |
| 5 | `b_la_1_projectile` | `BLa1ProjectileEntity` | `INCINERATION` | `BLa1JZProcedure, BLaJZFKProcedure, BLfeiFFFFProcedure` |
| 6 | `b_la_2_projectile` | `BLa2ProjectileEntity` | `INCINERATION` | `BLa2JZProcedure, BLaJZFKProcedure, BLfeiFFFFProcedure` |
| 7 | `b_magic_1_a_projectile` | `BMagic1AProjectileEntity` | `PARTICLE_DISPLAY` | `BMagic1AFFFFProcedure, BMagic1AJZProcedure` |
| 8 | `baton_1_a_projectile` | `Baton1ProjectileEntity` | `-` | `Baton1FFFFProcedure, Baton1aJZProcedure`（原版视线探测假箭矢！） |
| 9 | `baton_attack_a_projectile` | `BatonAttackProjectileEntity` | `-` | `BatonAttackFFFFProcedure, BatonAttackaJZProcedure` |
| 10 | `baton_cease_fire_a_projectile` | `BatonCeaseFireProjectileEntity` | `-` | `BatonCeaseFireFFFFProcedure, BatonCeaseFireaJZProcedure` |
| 11 | `bgj_2_a_projectile` | `Bgj2ProjectileEntity` | `PARTICLE_DISPLAY` | `Bgj2AJZProcedure, BgjFFFFProcedure` |
| 12 | `bgj_a_projectile` | `BgjProjectileEntity` | `PARTICLE_DISPLAY` | `BgjAJZProcedure, BgjFFFFProcedure` |
| 13 | `biao_a_2` | `BiaoA2Entity` | `INCINERATION` | `BiaoA2JZProcedure, BiaoFFFFFFProcedure, ExplosiveProcedure` |
| 14 | `biao_dua_2` | `BiaoDua2Entity` | `INCINERATION` | `BiaoDua2JZProcedure, BiaoduaFFFFProcedure, ExplosiveProcedure` |
| 15 | `biaoa_projectile` | `BiaoaProjectileEntity` | `-` | `BiaoFFFFFFProcedure, BiaoaJZProcedure` |
| 16 | `biaodua_projectile` | `BiaoduaProjectileEntity` | `ACID_ETCHING` | `BiaoduJZProcedure, BiaoduaFFFFProcedure` |
| 17 | `bj_1a_projectile` | `BJ1aProjectileEntity` | `-` | `BJ1aJZProcedure, JNPFeiFFFFFFFFFProcedure` |
| 18 | `bl_3a_projectile` | `BL3aProjectileEntity` | `-` | `BL3aFFFFProcedure, BL3aJZProcedure, BL3aJZfkProcedure` |
| 19 | `bxjn_pa_2_projectile` | `BXJNPa2ProjectileEntity` | `-` | `BXJNPFFFFProcedure, BXJNPa2JZProcedure` |
| 20 | `bxjn_pa_projectile` | `BXJNPaProjectileEntity` | `-` | `BXJNPFFFFProcedure, BXJNPaJZProcedure` |
| 21 | `bxjnp_2a` | `BXJNP2aEntity` | `FRAILTY, HYPOTHERMIA` | `BXJNP2aJZProcedure, BXJNPFFFFProcedure` |
| 22 | `bxjnp_2a_2` | `BXJNP2a2Entity` | `FRAILTY, HYPOTHERMIA` | `BXJNP2a2JZProcedure, BXJNPFFFFProcedure` |
| 23 | `candy_a_12_projectile` | `CandyA12ProjectileEntity` | `INCINERATION` | `CandyA12JZProcedure, CandyA1FFFFProcedure, ExplosiveProcedure` |
| 24 | `candy_a_1_projectile` | `CandyA1ProjectileEntity` | `FRAILTY, HYPOTHERMIA, INCINERATION` | `CandyA1FFFFProcedure, CandyA1JZProcedure, ExplosiveProcedure` |
| 25 | `candy_a_22_projectile` | `CandyA22ProjectileEntity` | `INCINERATION` | `CandyA1FFFFProcedure, CandyA22JZProcedure, ExplosiveProcedure` |
| 26 | `candy_a_2_projectile` | `CandyA2ProjectileEntity` | `FRAILTY, HYPOTHERMIA, INCINERATION` | `CandyA1FFFFProcedure, CandyA1JZProcedure, ExplosiveProcedure` |
| 27 | `candy_a_3_projectile` | `CandyA3ProjectileEntity` | `FRAILTY, HYPOTHERMIA, INCINERATION` | `CandyA1JZ2Procedure, CandyA3FFFFProcedure` |
| 28 | `cloud_1a` | `Cloud1aEntity` | `-` | `Cloud1aFFFFProcedure, Cloud1aJZProcedure` |
| 29 | `dcp_2a_projectile` | `DCP2aProjectileEntity` | `PARALYSIS, PARTICLE_DISPLAY` | `ClearProcedure, DCP2FeiFFFFProcedure, DCP2JZProcedure` |
| 30 | `dcp_3a` | `DCP3aEntity` | `PARALYSIS, PARTICLE_DISPLAY` | `ClearProcedure, DCP3aFFFFProcedure, DCP3aJZProcedure` |
| 31 | `dcp_5a_projectile` | `DCP5aProjectileEntity` | `PARALYSIS, PARTICLE_DISPLAY` | `DCP5FeiFFFFProcedure, DCP5JZProcedure, DCP5aJZfkProcedure` |
| 32 | `firework_2a_projectile` | `Firework2aProjectileEntity` | `-` | `Firework2aFFFFProcedure, Firework2aJZProcedure, Firework2aJZfkProcedure` |
| 33 | `firework_a_projectile` | `FireworkAProjectileEntity` | `FRAILTY, HYPOTHERMIA, INCINERATION` | `Explosive2Procedure, FireworAJZProcedure, FireworkAfeiFFFFProcedure` |
| 34 | `hellraiserlevel_1a_projectile` | `Hellraiserlevel1aProjectileEntity` | `HATRED, PARTICLE_DISPLAY` | `Die1FeiFFFFProcedure, Die1JZongProcedure` |
| 35 | `hellraiserlevel_2a_projectile` | `Hellraiserlevel2aProjectileEntity` | `HATRED, PARTICLE_DISPLAY` | `Die2FeiFFFFProcedure, Die2JZongProcedure` |
| 36 | `hellraiserlevel_3a_projectile` | `Hellraiserlevel3aProjectileEntity` | `HATRED, PARTICLE_DISPLAY` | `Die3FeiFFFFProcedure, Die3JZongProcedure` |
| 37 | `hellraiserlevel_4a_projectile` | `Hellraiserlevel4aProjectileEntity` | `HATRED, PARTICLE_DISPLAY` | `Die4FeiFFFFProcedure, Die4JZongProcedure` |
| 38 | `hurricane_a_1_projectile` | `HurricaneA1ProjectileEntity` | `FRAILTY, INCINERATION, PARTICLE_DISPLAY` | `ExplosiveProcedure, HurricaneA1FFFFProcedure, HurricaneA1JZProcedure` |
| 39 | `hurricane_a_2_projectile` | `HurricaneA2ProjectileEntity` | `FRAILTY, INCINERATION` | `ExplosiveProcedure, HurricaneA2JZProcedure, NuAFFFFProcedure` |
| 40 | `hurricane_a_3_projectile` | `HurricaneA3ProjectileEntity` | `FRAILTY, INCINERATION, PARTICLE_DISPLAY` | `ExplosiveProcedure, HurricaneA1JZProcedure, HurricaneA3FFFFProcedure` |
| 41 | `jiqir_1a_projectile` | `Jiqir1aProjectileEntity` | `-` | `Jiqir1aJZProcedure, NuAFFFFProcedure` |
| 42 | `jiqir_2a_projectile` | `Jiqir2aProjectileEntity` | `-` | `Jiqir2aJZFKProcedure, Jiqir2aJZProcedure` |
| 43 | `jiqir_3a_projectile` | `Jiqir3aProjectileEntity` | `ACID_ETCHING` | `Jiqir3aFFFFProcedure, Jiqir3aJZProcedure` |
| 44 | `jn_pa_2_projectile` | `JNPa2ProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, JNPFeiFFFFFFFFFProcedure, JNPa2JZProcedure` |
| 45 | `jn_pa_projectile` | `JNPaProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, JNPFeiFFFFFFFFFProcedure, JNPaJZProcedure` |
| 46 | `jnp_3a_2_projectile` | `JNP3a2ProjectileEntity` | `FRAILTY, INCINERATION` | `ExplosiveProcedure, JNP3a2JZProcedure, JNPFeiFFFFFFFFFProcedure` |
| 47 | `jnp_3a_projectile` | `JNP3aProjectileEntity` | `FRAILTY, HYPOTHERMIA, INCINERATION` | `ExplosiveProcedure, JNP3aJZProcedure, JNPFeiFFFFFFFFFProcedure` |
| 48 | `large_fireworks_2_a_projectile` | `LargeFireworks2AProjectileEntity` | `-` | `LargeFireworks2AJZProcedure, LargeFirworks1AFFFFProcedure` |
| 49 | `large_firworks_1_a_projectile` | `LargeFirworks1AProjectileEntity` | `-` | `LargeFirworks1AFFFFProcedure, LargeFirworks1AJZProcedure` |
| 50 | `nian_a_2_projectile` | `NianA2ProjectileEntity` | `STICKY_BOMB` | `Fei7nianFFFFFFProcedure, NianA2JZProcedure` |
| 51 | `nu_a_2_projectile` | `NuA2ProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, NuA2JZProcedure, NuAFFFFProcedure` |
| 52 | `nu_a_projectile` | `NuAProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, Nu1aJZProcedure, NuAFFFFProcedure` |
| 53 | `qian_ta_projectile` | `QianTAProjectileEntity` | `-` | `QianTAFFFFProcedure, QianTAJZProcedure` |
| 54 | `sj_pa_projectile` | `SJPaProjectileEntity` | `PARALYSIS, PARTICLE_DISPLAY` | `SJPaJZProcedure, SJPfeiFFFFProcedure` |
| 55 | `slime_b_projectile` | `SlimeBProjectileEntity` | `-` | `JiSaProcedure, SlimeAFFFFProcedure` |
| 56 | `soul_ballista_1a_projectile` | `SoulNu1aEntity` | `PARTICLE_DISPLAY, SOUL_BURNING` | `SoulNu1aJZProcedure, SoulNuaFFFFProcedure` |
| 57 | `soul_ballista_2a_projectile` | `SoulNu2aEntity` | `-` | `SoulNu2aFFFFProcedure, SoulNu2aJZProcedure` |
| 58 | `spellbook_a_projectile` | `SpellbookAProjectileEntity` | `PARTICLE_DISPLAY` | `SpellbookAFFFFProcedure, SpellbookAJZProcedure` |
| 59 | `stickybomba_projectile` | `StickybombaProjectileEntity` | `STICKY_BOMB` | `Fei7nianFFFFFFProcedure, NianA1JZProcedure` |
| 60 | `suan_1a_projectile` | `Suan1aProjectileEntity` | `ACID_ETCHING, HYPOTHERMIA` | `Suan1aJZProcedure, SuanFeiFFFFFProcedure` |
| 61 | `t_2_a_projectile` | `T2ProjectileEntity` | `DAMAGE_DISPLAY` | `T2JZProcedure, T2feiFFFFProcedure` |
| 62 | `trap_copper_bulb_1a_projectile` | `TrapCopperBulb1aEntity` | `-` | `SJPfeiFFFFProcedure` |
| 63 | `zhong_nu_a_2_projectile` | `ZhongNuA2ProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, ZhongNuFeiFFFFProcedure, ZhongNua2JZProcedure` |
| 64 | `zhong_nu_a_projectile` | `ZhongNuAProjectileEntity` | `INCINERATION` | `ExplosiveProcedure, ZhongNuFeiFFFFProcedure, ZhongNuaJZProcedure` |
| 65 | `zi_j_3a_projectile` | `ZiJ3aProjectileEntity` | `-` | `ZiJ3aJZProcedure, ZiJjnpAFFFFProcedure` |
| 66 | `zi_jjnp_2_projectile` | `ZiJjnp2ProjectileEntity` | `-` | `ZiJjnp2AJZProcedure, ZiJjnp2FFFFProcedure` |
| 67 | `zi_jjnp_a_projectile` | `ZiJjnpAProjectileEntity` | `-` | `ZiJjnpAFFFFProcedure, ZiJjnpAJZProcedure` |

# 04. 全量贴图、模型、音效、结构与语言资产审计清单

> 所有原始二进制资源（PNG 贴图、JSON 模型、Blockbench 导出的 Java 实体模型、OGG 音效、NBT 结构、双语 JSON）已从 `temp/silence_s_turrets-2.14.3-forge-1.20.1.jar` 完整解包并审计。原作者已公开授权重制，现有美术资产可直接复用或在此基础上迭代。

## 1. 资产总量分布

| 资产目录 | 文件数量 | 格式 | 复用建议 |
| :--- | :-: | :--- | :--- |
| `assets/silence_s_defense_tower/textures/block/` | 120 | `.png` | 直接复用（炮台底座与工作站方块贴图） |
| `assets/silence_s_defense_tower/textures/entities/` | 101 | `.png` | 直接复用（建议清理下方 12 张未引用贴图） |
| `assets/silence_s_defense_tower/textures/item/` | 182 | `.png` | 直接复用（核心/芯片/护甲/工具/材料图标） |
| `assets/silence_s_defense_tower/textures/mob_effect/` | 25 | `.png` | 直接复用（15 种状态效果及变体图标） |
| `assets/silence_s_defense_tower/textures/particle/` | 108 + 6 | `.png` / `.mcmeta` | 直接复用（24 种粒子帧动画与贴图） |
| `assets/silence_s_defense_tower/textures/screens/` | 270 | `.png` | 重构为统一炮台 UI 后可大幅精简，仅保留风格化皮肤与工作站 UI |
| `assets/silence_s_defense_tower/models/block/` | 74 | `.json` | 方块/底座 Blockbench JSON 模型，1.20~1.21 直接通用 |
| `assets/silence_s_defense_tower/models/custom/` | 148 | `.json` | 自定义方块/道具 Blockbench JSON 模型 |
| `assets/silence_s_defense_tower/models/item/` | 346 | `.json` | 物品模型（含放置器 3D 手持模型） |
| `assets/silence_s_defense_tower/blockstates/` | 74 | `.json` | 重构为统一 `TurretBaseBlock` 后可大幅精简为状态属性驱动 |
| `assets/silence_s_defense_tower/particles/` | 24 | `.json` | 24 种粒子定义，直接复用 |
| `assets/silence_s_defense_tower/sounds/` | 2 | `.ogg` | `result_3.ogg`（轨道炮）、`water2.ogg`（水/酸液），可扩充炮台专属音效 |
| `assets/silence_s_defense_tower/lang/` | 2 | `.json` | `zh_cn.json` (1047条) + `en_us.json` (1057条)，重构时统一清理英文拼写错误 |
| `client/model/` (反编译 Java 实体模型) | 73 | `.java` (`EntityModel`) | **73 个 Blockbench 导出炮台/弹药实体模型**！保留完整 `PartDefinition`/`CubeListBuilder` 坐标与 UV，可直接迁移至现代 `LayerDefinition` 或转为 GeckoLib/Blockbench 动画模型 |
| `data/silence_s_defense_tower/structures/` | 1 | `.nbt` | `middle_ages_1.nbt` (8.7 KB) 遗迹/中世纪结构模板 |

## 2. 73 个 Java 实体模型文件清单 (`client/model/`)

这些类由 Blockbench 直接导出为标准的 `EntityModel` + `createBodyLayer()`，**只需将 SRG 方法名替换为 Mojmap 即可在 1.20.1 / 1.21.x 原生编译运行**：

```text
  ModelAcidArrow1t        , ModelAcidMortar1t       , ModelAcidMortar2t       , ModelBJ1pd              , ModelBJt1
  ModelBJt2               , ModelBXJNP2t            , ModelBXJNP3t            , ModelBXJNP4pd           , ModelBXJNP4t
  ModelBXJNPt             , ModelBgj                , ModelBiaoDut            , ModelCandyt             , ModelCandytzw1
  ModelCandytzw2          , ModelDCP2t              , ModelDie1t              , ModelDie2t              , ModelDie3t
  ModelDie4t              , ModelGBiao1t            , ModelGBiao2pd           , ModelGBiao2t1           , ModelGBiaopd
  ModelGBiaot             , ModelHealTower1t1       , ModelHealTower2t1       , ModelHealTower3t1       , ModelHealTower4t1
  ModelHurricane1t        , ModelHurricane2t        , ModelJNP1t              , ModelJNP2t              , ModelJiqir2
  ModelJiqir3             , ModelNu2t               , ModelNu3t               , ModelNu6t               , ModelQTpd
  ModelQTt                , ModelSHt1               , ModelSJP1t              , ModelSWGRt              , ModelSoul2
  ModelSoulNu1t           , ModelSoulNu2t           , ModelSuant              , ModelZJ1                , ModelZiJjnp1t
  ModelZongNut4           , Modelbiaodu1t           , Modelbl1t               , Modelbxjnppd            , Modelcloud1t
  Modeldcp5t              , Modeldiepd1             , Modeldiepd2             , Modeldiepd3             , Modeldiepd4
  Modelfirework2t2        , Modelfireworkpd2        , Modelgj                 , Modelhdt                , Modeljammer3
  Modeljiqir1             , Modeljnppd              , Modelnothing            , Modelnxzdt              , Modelqzsdt
  Models2                 , Modelsanbiao1           , Modelzhongnutzw2
```

## 3. 实体纹理审计（0 缺失，12 张冗余未引用贴图）

- **缺失纹理**：`0`（全部 143 个实体的渲染纹理均完整存在）。
- **冗余未引用实体贴图（12 张，重构时可归档或删除）**：
  `acidmorter1a.png`, `bxjnpt.png`, `diepd.png`, `healtower3t1.png`, `healtower3t2.png`, `nu3t.png`, `sht1.png`, `ssqt.png`, `t122.png`, `texture.png`, `texture3.png`, `texture5.png`

## 4. 注册名拼写错误与拼音类名规范化映射表

### 4.1 28 处注册 ID 拼写错误（建议重构全新 modid 时彻底修正）

| 注册类型 | 原版错误 ID | 建议修正规则 |
| :--- | :--- | :--- |
| `entities` | `crossbow_turret_leavl1` ~ `4` | `leavl -> level` |
| `entities` | `ball_lightning_gennerator`, `ball_lightning_gennerator_al`, `ball_lightning_gennerator2_al` | `gennerator -> generator` |
| `entities` | `text_robot` | `text_robot -> test_robot` |
| `entities` | `large_firworks_1_a_projectile` | `firworks -> fireworks` |
| `blocks` | `crossbow_turret_leavl1_base` ~ `4_base` | `leavl -> level` |
| `blocks` | `ball_lightning_gennerator_base` | `gennerator -> generator` |
| `blocks` | `laborartory` | `laborartory -> laboratory` |
| `items` | `crossbow_turret_leavl2_p` ~ `4_p`, `crossbow_turret_leavl1_base` ~ `4_base` | `leavl -> level` |
| `items` | `ball_lightning_gennerator_p`, `ball_lightning_gennerator_base` | `gennerator -> generator` |
| `items` | `text_robot_spawn_egg` | `text_robot -> test_robot` |
| `items` | `laborartory` | `laborartory -> laboratory` |
| `menus` | `laborartory_gui_1`, `laborartory_gui_2` | `laborartory -> laboratory` |

### 4.2 原版拼音缩写对照字典（阅读反编译源码必备速查表）
| 拼音/缩写 | 中文原意 | 对应英文/系统 |
| :--- | :--- | :--- |
| `JNP` | 加农炮 | Cannon (`JNPEntity`, `JNPdzBlock`) |
| `BXJNP` | 冰雪加农炮 | Ice Cannon (`BXJNPEntity`) |
| `BJ` / `BJjnp` | 暴君加农炮 | Tyrant Cannon (`BJjnp1Entity`) |
| `ZiJ` / `ZiJjnp` | 紫水晶加农炮 | Amethyst Cannon (`ZiJjnpEntity`) |
| `LianNu` / `ZhongNu` / `SoulNu` | 连弩(箭塔) / 重弩 / 噬魂弩 | Crossbow / Heavy Crossbow / Soul Ballista |
| `Die` | 地狱塔 | Hellraiser (`DieEntity`~`Die4Entity`) |
| `Suan` | 酸蚀炮台 | Acid Eater (`SuanEntity`~`Suan3Entity`) |
| `SanBiao` / `BiaoDu` / `GBiao` | 散镖(飞镖) / 毒镖 / 巨镖 | Dart Launcher / Giant Dart Launcher |
| `BL` | 堡垒(哨戒炮) | Sentry Gun (`BLEntity`, `BL2Entity`, `BL3Entity`) |
| `SJP` | 闪击炮 | Rapid Electro Turret (`SJPEntity`, `SJP2Entity`) |
| `DCP2` / `DCP3` / `DCP5` | 电磁炮(等离子轨道炮/等离子炮) | Plasma Rail Turret / Plasma Turret |
| `QZSD` | 球状闪电 | Ball Lightning Generator (`QZSD2Entity`) |
| `Hd` / `HD` | 黑洞 | Black Hole Generator (`Hd1Entity`, `HD3Entity`) |
| `TSL` | 特斯拉电塔 | Tesla Electric Tower (`TSL2Block`) |
| `SWGR` | 生物干扰装置 | Biological Jamming Device (`SWGREntity`) |
| `QianT` / `QT` | 潜艇 | Submarine (`QianTEntity`, `QTW`/`QTS` 按键) |
| `Nian` / `NianBong` | 粘性炸弹 | Sticky Bomb Battery (`NianEntity`) |
| `Jiqir` | 机器人 | Security Robots (`Jiqir*`) |
| `dz` | 底座 | Turret Base Block (`*dzBlock`) |
| `HXsj` | 核心升级台 | Core Upgrade Table (`HXsjBlock`) |
| `WXZ` | 维修站 | Maintenance Station (`WXZBlock`) |
| `ND` | 扭蛋/售货机 | Vending Machine (`NDBlock`) |
| `ZHP` | 杂货铺 | Variety Store (`ZHPBlock`) |
| `Dj` / `SWDJ` | 道具 / 生物点击(右键) | Prop/Chip evaluation & Entity Interact |
| `genxinK` / `si` / `Shang` / `HuiJi` | 更新刻 / 死亡 / 受伤 / 回击 | Tick / Death / Hurt / Retaliate |
| `JZ` / `JZFK` / `FFFF` | 击中(实体) / 击中方块 / 飞行 | Projectile onHitEntity / onHitBlock / onTick |
| `fyt` / `dta` | 防御塔 / 敌对攻击目标 | Forge Entity Tags (`forge:fyt`, `forge:dta`) |

## 5. 本地一键提取全部贴图、模型与反编译源码脚本
项目中已预置 [`scripts/extract_reference.sh`](https://github.com/buyun14/silences-turrets-reborn/blob/master/scripts/extract_reference.sh)，执行后可将原始贴图、JSON 模型、音效、语言文件、结构与全部 1,794 个 Vineflower 反编译 Java 源码解包至 `reference/` 目录（建议加入 `.gitignore` 仅作本地开发参考）：

```bash
bash scripts/extract_reference.sh
```

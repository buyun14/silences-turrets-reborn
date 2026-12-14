# Silence's Turrets Reborn (`silence_turrets`)

面向 **Minecraft 26.3（NeoForge + Fabric MultiLoader）** 的现代化重构版炮台模组，基于原版 **Silence's Turrets v2.14.3**（原作者已公开授权重制）进行全量逆向工程与从零架构重写。

---

## 核心特性与重构成果

- **MultiLoader 跨加载器分层**：
  - `common/`：纯 Vanilla MC 26.3 核心逻辑（零加载器耦合，使用 `NeoForm 26.3-1`），通过 `PlatformServices` SPI 桥接加载器。
  - `neoforge/`：MC 26.3 NeoForge (`26.3.0.119`) 完整实现 + 可选 **JEI 26.3** (`31.25.0.136`) 集成。
  - `fabric/`：MC 26.3 Fabric 适配骨架已预置（通过 `-PenableFabric=true` 启用）。
  - 后续扩展 **1.21.1 / 1.20.1** 版本分支只需薄适配层，核心数据驱动逻辑与玩法完全复用。
- **架构级性能与可维护性跃升**：
  - **4 个统一实体替代原版 143 个实体类**：`BaseTurretEntity`（51 座友方炮台 + 3 座敌对改装炮台 + 1 座 DPS 测试木桩，由 `TurretDefinition` 数据驱动 + 17 种策略化 `TurretAttackBehavior`）、`TurretProjectileEntity`、`FieldOrbEntity`（黑洞引力场 / 球状闪电）与 `TurretSubmarineEntity`（可乘骑水下防御潜艇）。
  - **39 套原版 Blockbench 3D 炮台模型全自动移植**：由 `scripts/port_models_and_assets.py` 自动从 1.20.1 SRG 迁移为 MC 26.3 Mojmap `LayerDefinition`（`PortedTurretModels` + `DynamicTurretModel`），并同步迁移 44 张实体贴图、113 张物品贴图与 MC 26.3 `items/*.json`、9 张状态图标、2 段定制 OGG 音效。
  - **原生 `Level.clip` 射线索敌**：彻底移除原版每轮生成数十个 `Baton1ProjectileEntity` 探针实体的 TPS 杀手，并新增目标优先级（最近 / 残血优先 / 高血优先 / 首领优先）与智能空转休眠。
  - **实时响应属性缓存**：3 槽位容器（计数器 / 芯片 / 护甲）变更瞬间重算伤害、攻速、射程、生命与减伤，移除原版 4 次延时任务轮询与“附魔保护头盔”Hack。
  - **Codec 持久化科技树 + 服务端同步配置 + 数据包热重载**：`TurretTechSavedData`、`silence_turrets-synced.toml`（`ModConfig.Type.SYNCED`，完整替代原版 9 项 GameRules）与 `data/<ns>/turret_definitions/*.json` `/reload` 热覆写，配套 `/turrets status | addkills | config | list | inspect` 指令。
  - **1 套通用炮台 GUI (`TurretMenu` + `TurretScreen`)**：实时显示最终 HP / 伤害 / 射程 / 减伤，内置攻击模式、目标优先级切换与一键打包拆解。
  - **修复全部已发现原版 Bug**：含死亡护甲全量无损掉落、脱战自然科技回血、原生 `MobEffect.onMobHurt` / `onMobRemoved` 效果管线、修复全部 28 处原版注册名拼写错误。

---

## 已落地完整玩法清单

- **5 大阵营全 51 座炮台 + 17 种战斗行为**：
  - 驱动 / 机械阵营：加农炮 Lv1–4、箭塔 Lv1–4 & 超级箭塔、重弩、风之弩 Lv1–2、冰雪加农炮 Lv1–3、飞镖发射器 Lv1 & 巨型飞镖 Lv1–2、哨戒炮 Lv1–2、糖果炮 Lv1–2、烟花发射器、生物干扰装置。
  - 电弧 / 等离子阵营：闪击炮 Lv1–2、球状闪电发生器、等离子炮、等离子轨道炮 Lv1–2、黑洞发生器。
  - 酸蚀阵营：酸蚀炮台 Lv1–3、毒飞镖发射器 Lv2、酸蚀箭塔 Lv1–2、酸蚀迫击炮 Lv1–2。
  - 下界 / 灵魂阵营：地狱塔 Lv1–4（仇恨叠层递增光束）、噬魂弩 Lv1–2、粘性炸弹炮台、紫水晶加农炮、暴君加农炮 Lv1–2（双模近战/远程）、浮云炮。
  - 支援阵营：治疗光塔 Lv1–4（血池倍率治疗友方炮台 + 光环）。
- **方块炮台与炮台底座**：特斯拉电塔（血量斩杀公式 + 麻痹）、伪装铜灯陷阱、炮台底座。
- **6 大完整工作站 + JEI 26.3 说明页**：
  - 核心升级台（驱动 Lv1–4 / 酸蚀 Lv1–3 / 下界 Lv1–4 共 8 条升级路径 + 科技面板查询）
  - 炮台维修站（分阵营消耗铁/铜/金锭修复损毁炮台）
  - 自动售货机（钻石/金锭/多余芯片换交易币，4 币抽取随机模组）
  - 下界杂货铺（4×下界疣菌酱兑换下界/灵魂芯片）
  - 科技研究台（拆解芯片为精密元件，或消耗材料+击杀数研究 5 系科技碎片）
  - 高级实验室（主手铁/钻护甲 + 副手催化剂合成荆棘/史莱姆/下界合金护甲）
- **物品、模组与状态效果**：11 种核心、7 种经济/制作材料、22 种芯片与计数器、6 种炮台护甲、3 种工具（手套/焊枪/拆解锤）、5 种全局科技与碎片、9 种重构状态效果（麻痹、酸蚀、仇恨、脆弱、粘性炸弹、灵魂灼烧、瘟疫、冻伤、焚烧）。
- **敌对挑战、测试工具与水下载具**：3 座野外敌对改装炮台（改装烟花发射器 / 改装紫水晶加农炮 / 改装哨戒炮，击毁掉落硬币、精密元件、核心与芯片）、测试机器人（实时单发伤害 & 5 秒滑动 DPS 显示，脱战自动满血）、可乘骑水下防御潜艇（水中自动水下呼吸 + 夜视 + 3D 潜航 + 自动电弧鱼雷防卫）。
- **85 份 MC 26.3 生存合成配方 + 9 份方块掉落表 + 15 节点完整进度树**：覆盖全部 6 大工作站、底座、方块炮台、基础核心、工具、护甲、科技升级、潜艇、测试机器人及全部 51 座炮台升阶路线，完整中英双语本地化（248 项词条）。

---

## 目录导航

- [docs/reverse_engineering/00_overview_and_architecture.md](docs/reverse_engineering/00_overview_and_architecture.md) — 原版 v2.14.3 逆向总览与重构蓝图
- [docs/reverse_engineering/01_turrets_and_entities.md](docs/reverse_engineering/01_turrets_and_entities.md) — 原版 143 个实体与弹射物全表
- [docs/reverse_engineering/02_blocks_items_and_progression.md](docs/reverse_engineering/02_blocks_items_and_progression.md) — 原版 73 方块、345 物品、6 大工作站与配方全表
- [docs/reverse_engineering/03_core_mechanics_and_systems.md](docs/reverse_engineering/03_core_mechanics_and_systems.md) — 原版核心公式、状态效果、事件与已知 Bug 清单
- [docs/reverse_engineering/04_assets_and_resources_manifest.md](docs/reverse_engineering/04_assets_and_resources_manifest.md) — 原版贴图/模型/音效审计、拼写修正与拼音字典
- [docs/datapacks_and_config.md](docs/datapacks_and_config.md) — 服务端配置文件、数据包炮台热重载与管理命令指南
- [scripts/port_models_and_assets.py](scripts/port_models_and_assets.py) — 原版 39 套 3D 模型、贴图、物品模型与音效自动迁移脚本
- [scripts/generate_recipes.py](scripts/generate_recipes.py) — MC 26.3 全部 85 份生存合成配方生成器
- [scripts/generate_survival_data.py](scripts/generate_survival_data.py) — 方块掉落表、挖掘标签、15 节点进度树与中英文词条生成器
- [scripts/extract_reference.sh](scripts/extract_reference.sh) — 一键解包原版全部贴图/模型与反编译源码到 `reference/`

---

## 构建与运行（Java 25 + MC 26.3）

```bash
# 编译 common 与 NeoForge 26.3（支持 --offline 离线构建）
JAVA_HOME=/usr/lib/jvm/zulu-25-amd64 gradle --offline --no-daemon build

# 启用 Fabric 26.3 子模块一起构建（需联网拉取 Fabric Loom 26.3 依赖）
JAVA_HOME=/usr/lib/jvm/zulu-25-amd64 gradle -PenableFabric=true --no-daemon build

# 重新生成全部 83 份 MC 26.3 生存合成配方
python3 scripts/generate_recipes.py
```

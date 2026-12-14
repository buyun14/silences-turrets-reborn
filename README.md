# Silence's Turrets Reborn (`silence_turrets`)

面向 **Minecraft 26.3（NeoForge + Fabric MultiLoader）** 的现代化重构版炮台模组，基于原版 **Silence's Turrets v2.14.3**（原作者已公开授权重制）进行全量逆向工程与从零架构重写。

---

## 核心特性与重构成果

- **MultiLoader 跨加载器分层**：
  - `common/`：纯 Vanilla MC 26.3 核心逻辑（零加载器耦合，使用 `NeoForm 26.3-1`），通过 `PlatformServices` SPI 桥接加载器。
  - `neoforge/`：MC 26.3 NeoForge (`26.3.0.119`) 完整实现。
  - `fabric/`：MC 26.3 Fabric 适配骨架已预置（通过 `-PenableFabric=true` 启用）。
  - 后续扩展 **1.21.1 / 1.20.1** 版本分支只需薄适配层，核心数据驱动逻辑与玩法完全复用。
- **架构级性能与可维护性跃升**：
  - **2 个统一实体替代原版 143 个实体类**：`BaseTurretEntity`（由 `TurretDefinition` 数据驱动 + 策略化 `TurretAttackBehavior`）与 `TurretProjectileEntity`。
  - **原生 `Level.clip` 射线索敌**：彻底移除原版每轮生成数十个 `Baton1ProjectileEntity` 探针实体的 TPS 杀手，并新增目标优先级（最近 / 残血优先 / 高血优先 / 首领优先）与智能空转休眠。
  - **实时响应属性缓存**：3 槽位容器（计数器 / 芯片 / 护甲）变更瞬间重算伤害、攻速、射程、生命与减伤，移除原版 4 次延时任务轮询与“附魔保护头盔”Hack。
  - **Codec 持久化科技树 (`TurretTechSavedData`)**：替代原版十进制位打包 GameRule，配套 `/turrets status` 与 `/turrets addkills` 指令。
  - **1 套通用炮台 GUI (`TurretMenu` + `TurretScreen`)**：实时显示最终 HP / 伤害 / 射程 / 减伤，内置攻击模式、目标优先级切换与一键打包拆解。
  - **修复全部已发现原版 Bug**：含死亡护甲全量无损掉落、脱战自然科技回血、原生 `MobEffect.onMobHurt` 脆弱增伤等。

---

## MVP 已落地内容

- **5 大阵营 7 座代表性炮台**：加农炮 Lv1/Lv2、箭塔 Lv1、地狱塔 Lv1（仇恨叠层递增光束）、等离子轨道炮（穿透射线 + 麻痹）、酸蚀炮台 Lv1（腐蚀 DOT + 凋零/缓慢阈值）、治疗光塔 Lv1（血池倍率治疗友方炮台 + 光环）。
- **核心与科技系统**：驱动/酸蚀/下界核心、5 种全局科技升级与击杀掉落碎片、计数器 / 超级计数器。
- **芯片、护甲与工具**：力量芯片、快速装填、多重射击、连发、橡皮筋、干冰、易爆物、能量护盾；铜/铁/钻/荆棘/史莱姆/下界合金护甲；收纳手套、焊枪、拆解锤。
- **工作站与状态效果**：核心升级台、炮台维修站、炮台底座；麻痹、酸蚀、仇恨、脆弱 4 种状态效果。

---

## 目录导航

- [docs/reverse_engineering/00_overview_and_architecture.md](docs/reverse_engineering/00_overview_and_architecture.md) — 原版 v2.14.3 逆向总览与重构蓝图
- [docs/reverse_engineering/01_turrets_and_entities.md](docs/reverse_engineering/01_turrets_and_entities.md) — 原版 143 个实体与弹射物全表
- [docs/reverse_engineering/02_blocks_items_and_progression.md](docs/reverse_engineering/02_blocks_items_and_progression.md) — 原版 73 方块、345 物品、6 大工作站与配方全表
- [docs/reverse_engineering/03_core_mechanics_and_systems.md](docs/reverse_engineering/03_core_mechanics_and_systems.md) — 原版核心公式、状态效果、事件与已知 Bug 清单
- [docs/reverse_engineering/04_assets_and_resources_manifest.md](docs/reverse_engineering/04_assets_and_resources_manifest.md) — 原版贴图/模型/音效审计、拼写修正与拼音字典
- [scripts/extract_reference.sh](scripts/extract_reference.sh) — 一键解包原版全部贴图/模型与反编译源码到 `reference/`
- [scripts/migrate_mvp_textures.sh](scripts/migrate_mvp_textures.sh) — 一键迁移原版 MVP 炮台贴图至 `common/` 资源目录

---

## 构建与运行（Java 25 + MC 26.3）

```bash
# 编译 common 与 NeoForge 26.3（支持 --offline 离线构建）
JAVA_HOME=/usr/lib/jvm/zulu-25-amd64 ./gradlew build

# 启用 Fabric 26.3 子模块一起构建（需联网拉取 Fabric Loom 26.3 依赖）
JAVA_HOME=/usr/lib/jvm/zulu-25-amd64 ./gradlew -PenableFabric=true build

# 迁移原版授权炮台贴图到 common 资源目录
bash scripts/migrate_mvp_textures.sh
```

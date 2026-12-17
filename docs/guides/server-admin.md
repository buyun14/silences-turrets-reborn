# 服主管理指南

> 用一份服务端同步配置、一个数据包目录和五条 `/turrets` 指令，掌控全服的炮台平衡与调试。

## 1. 配置文件位置

- 配置文件为 `config/silence_turrets-synced.toml`，属于服务端同步配置（`ModConfig.Type.SYNCED`），由 `NeoForgeTurretConfig.java` 解析。
- 配置变更后支持热重载：世界上所有已放置的炮台会在下一 tick 自动重算属性。
- 完整键位参考见[服务端同步配置参考](../reference/config.md)。

## 2. 关键设置一览

### 平衡倍率 `[balance]`

| 配置键 | 默认值 | 取值范围 |
| :--- | :-: | :-: |
| `globalDamageMultiplier` | `1.0` | `0.1` ~ `10.0` |
| `globalAttackSpeedMultiplier` | `1.0` | `0.1` ~ `5.0` |
| `globalHealthMultiplier` | `1.0` | `0.1` ~ `10.0` |

### 科技上限 `[tech_caps]`

| 配置键 | 默认值 | 取值范围 | 含义 |
| :--- | :-: | :-: | :--- |
| `maxTechDamageBonusPercent` | `80` | `0` ~ `500` | 伤害科技上限，`80` 即最高 180% |
| `maxTechSpeedBonusPercent` | `60` | `0` ~ `500` | 攻速科技上限，`60` 即最高 160% |
| `maxTechHealthLevels` | `20` | `0` ~ `200` | 生命科技步数，每步 +4 HP |
| `maxTechHealHundredths` | `200` | `0` ~ `2000` | 自然回血上限，单位 0.01 HP/s |
| `maxTechRangeBonus` | `24` | `0` ~ `64` | 射程科技加成上限（格） |

### 敌对炮台生成 `[hostile_turrets]`

- `hostileFireworkLauncherSpawn`（默认 `true`）：允许敌对改装烟花发射器生成。
- `hostileAmethystCannonSpawn`（默认 `true`）：允许敌对改装紫水晶加农炮生成。
- `hostileSentryGunSpawn`（默认 `true`）：允许敌对改装哨戒炮生成。

### 玩法 `[gameplay]`

- `muteTurretSounds`（默认 `false`）：全局静音所有炮台开火音效。
- `allowFriendlyFire`（默认 `false`）：允许友方炮台互相伤害。
- `enablePassiveOutOfCombatRegen`（默认 `true`）：允许炮台依据全局治疗科技脱战自然回血。
- `techShardDropChance`（默认 `0.20`，`0.0` ~ `1.0`）：炮台击杀掉落科技碎片的基础概率。
- `soulDropChance`（默认 `0.25`，`0.0` ~ `1.0`）：下界/灵魂系炮台击杀掉落灵魂的基础概率。

### 显示 `[display]`

- `enableTacticalHud`（默认 `true`）：瞄准炮台或工作站时显示准星战术 HUD 卡片。
- `enableRangeOverlay`（默认 `true`）：置顶或手持工具潜行时渲染 3D 射程 / 支援光环 / 盲区环。
- `enableGuiAnimations`（默认 `true`）：启用战术界面与 HUD 的开关过渡动画。

## 3. 数据包覆写炮台数值

在任意数据包中放置 `data/<namespace>/turret_definitions/<name>.json`，开服或执行 `/reload` 时即可动态覆写任意炮台的数值，也可以新增自定义炮台定义；所有已存在的炮台实体会自动同步新定义。

可覆写字段示例（强化 1 级加农炮）：

```json
{
  "id": "silence_turrets:cannon_level1",
  "faction": "driving",
  "tier": 1,
  "base_health": 40.0,
  "base_armor": 14.0,
  "base_damage": 8.5,
  "max_damage": 8.5,
  "base_cooldown_ticks": 30,
  "base_range": 22.0,
  "projectile_speed": 2.2,
  "attack_behavior": "silence_turrets:ballistic",
  "hostile": false,
  "training_dummy": false
}
```

## 4. 管理员指令

| 指令 | 作用 |
| :--- | :--- |
| `/turrets status` | 查看当前世界全局击杀数与 5 项科技进度 |
| `/turrets addkills <amount>` | 增补全局炮台击杀数（用于测试/奖励），数值范围 1 ~ 100000 |
| `/turrets config` | 实时查看当前生效的服务端配置与修订号 |
| `/turrets list` | 查看已加载炮台总数（友方 / 敌对 / 测试木桩）及数据包重载代数 |
| `/turrets inspect <id>` | 查看指定炮台当前生效的完整数值，如 `cannon_level1`、`plasma_rail_turret` |

- `/turrets inspect` 的 `<id>` 含 `:` 时按完整命名空间解析，否则自动补上 `silence_turrets` 前缀。
- 传入未知定义时会返回 `Unknown turret definition: <id>` 并执行失败。
- `/turrets addkills` 的成功消息会广播给其他管理员。

## 5. 版本与加载器

- 仓库维护 `master`（MC 26.3）、`mc/26.4`、`mc/1.21.1`、`mc/1.20.1` 分支。
- `master` 的 `gradle.properties` 目标为 MC `26.3`、NeoForge `26.3.0.119`、Java `25`，Fabric 侧为 Fabric API `0.169.4+26.3`。
- `1.21.1` 为 NeoForge + Fabric，`1.20.1` 为 Forge + Fabric。

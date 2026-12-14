# 服务端配置与数据包热重载指南 (`silence_turrets`)

Silence's Turrets Reborn 原生支持 **服务端配置文件（`silence_turrets-server.toml`）** 与 **数据包炮台覆写（`/reload` 实时热更新）**，让服主和整合包作者无需修改代码即可自由定制平衡性。

---

## 1. 服务端同步配置文件（`ModConfig.Type.SYNCED`：`silence_turrets-synced.toml`）

完整替代原版 9 项十进制打包 GameRules，并支持热重载（配置变更后世界上所有已放置的炮台会在下一 tick 自动重算属性）：

| 分组 | 配置项 | 默认值 | 说明 |
| :--- | :--- | :-: | :--- |
| `[balance]` | `globalDamageMultiplier` | `1.0` | 全局炮台伤害倍率（`0.1` ~ `10.0`） |
| `[balance]` | `globalAttackSpeedMultiplier` | `1.0` | 全局炮台攻速倍率（`0.1` ~ `5.0`） |
| `[balance]` | `globalHealthMultiplier` | `1.0` | 全局炮台生命上限倍率（`0.1` ~ `10.0`） |
| `[tech_caps]` | `maxTechDamageBonusPercent` | `80` | 伤害科技上限（`80` = 最高 180%） |
| `[tech_caps]` | `maxTechSpeedBonusPercent` | `60` | 攻速科技上限（`60` = 最高 160%） |
| `[tech_caps]` | `maxTechHealthLevels` | `20` | 生命科技步数上限（每步 +4 HP，`20` = +80 HP） |
| `[tech_caps]` | `maxTechHealHundredths` | `200` | 自然回血科技上限（单位 0.01 HP/s，`200` = 2.00 HP/s） |
| `[tech_caps]` | `maxTechRangeBonus` | `24` | 射程科技加成上限（格） |
| `[hostile_turrets]` | `hostileFireworkLauncherSpawn` | `true` | 允许敌对改装烟花发射器生成 |
| `[hostile_turrets]` | `hostileAmethystCannonSpawn` | `true` | 允许敌对改装紫水晶加农炮生成 |
| `[hostile_turrets]` | `hostileSentryGunSpawn` | `true` | 允许敌对改装哨戒炮生成 |
| `[gameplay]` | `muteTurretSounds` | `false` | 全局静音所有炮台开火音效 |
| `[gameplay]` | `allowFriendlyFire` | `false` | 允许友方炮台互相伤害 |
| `[gameplay]` | `enablePassiveOutOfCombatRegen` | `true` | 允许炮台依据全局治疗科技脱战自然回血 |
| `[gameplay]` | `techShardDropChance` | `0.20` | 炮台击杀掉落科技碎片的基础概率 |
| `[gameplay]` | `soulDropChance` | `0.25` | 下界/灵魂系炮台击杀掉落灵魂的基础概率 |

---

## 2. 数据包炮台覆写（`data/<namespace>/turret_definitions/<name>.json`）

在任意数据包中放置 JSON 文件即可在开服或执行 `/reload` 时动态覆写任意炮台的数值（甚至新增自定义炮台定义），所有已存在的炮台实体会自动同步新定义！

### 示例：强化 1 级加农炮（`data/my_pack/turret_definitions/cannon_level1.json`）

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
  "model": "silence_turrets:cannon_level1",
  "texture": "silence_turrets:textures/entity/turret/cannon_level1.png",
  "heal_transfer_base": 0.0,
  "heal_transfer_multiplier": 1.0,
  "support_pylon": false,
  "hostile": false,
  "training_dummy": false
}
```

---

## 3. 管理员调试与查询命令

- `/turrets status` — 查看当前世界全局击杀数与 5 项科技进度
- `/turrets addkills <amount>` — 增补全局炮台击杀数（用于测试/奖励）
- `/turrets config` — 实时查看当前生效的服务端配置与修订号
- `/turrets list` — 查看当前加载的炮台总数（友方 / 敌对 / 测试木桩）及数据包重载代数
- `/turrets inspect <id>` — 查看指定炮台（如 `cannon_level1`、`plasma_rail_turret`）当前生效的完整数值

# 服务端同步配置参考（自动生成）

> 自动解析自 `NeoForgeTurretConfig.java`（文件位于 `config/silence_turrets-synced.toml`）。

| 分组 | 配置键 | 默认值 | 取值范围 | 说明 |
| :--- | :--- | :-: | :-: | :--- |
| `[balance]` | `globalDamageMultiplier` | `1.0` | `0.1` ~ `10.0` | Global damage multiplier (default 1.0) |
| `[balance]` | `globalAttackSpeedMultiplier` | `1.0` | `0.1` ~ `5.0` | Global attack speed multiplier (default 1.0) |
| `[balance]` | `globalHealthMultiplier` | `1.0` | `0.1` ~ `10.0` | Global max health multiplier (default 1.0) |
| `[tech_caps]` | `maxTechDamageBonusPercent` | `80` | `0` ~ `500` | Max global damage tech bonus percent (default 80 => 180% total) |
| `[tech_caps]` | `maxTechSpeedBonusPercent` | `60` | `0` ~ `500` | Max global attack speed tech bonus percent (default 60 => 160% total) |
| `[tech_caps]` | `maxTechHealthLevels` | `20` | `0` ~ `200` | Max global health tech steps (+4 HP per step; default 20 => +80 HP) |
| `[tech_caps]` | `maxTechHealHundredths` | `200` | `0` ~ `2000` | Max global passive regen in 0.01 HP/s units (default 200 => 2.00 HP/s) |
| `[tech_caps]` | `maxTechRangeBonus` | `24` | `0` ~ `64` | Max global range tech bonus in blocks (default 24) |
| `[hostile_turrets]` | `hostileFireworkLauncherSpawn` | `true` | boolean | Allow Modified Firework Launcher spawns |
| `[hostile_turrets]` | `hostileAmethystCannonSpawn` | `true` | boolean | Allow Modified Amethyst Cannon spawns |
| `[hostile_turrets]` | `hostileSentryGunSpawn` | `true` | boolean | Allow Modified Sentry Gun spawns |
| `[gameplay]` | `droneDimensionFollow` | `true` | boolean | Follow the owner across dimensions. Hold Position stays behind. Disable to recall instead. |
| `[gameplay]` | `droneShipEscort` | `true` | boolean | Use exterior formation slots when riding an Unbound ship. |
| `[gameplay]` | `submarineSpeed` | `0.52` | `0.1` ~ `1.0` | Cruise speed in blocks per tick |
| `[gameplay]` | `submarineRange` | `18.0` | `4.0` ~ `48.0` | Base underwater lock range in blocks |
| `[gameplay]` | `submarineDamage` | `1.0` | `0.1` ~ `10.0` | Weapon damage multiplier |
| `[gameplay]` | `submarineReload` | `1.0` | `0.25` ~ `5.0` | Reload duration multiplier |
| `[gameplay]` | `droneEvasionRadius` | `3.5` | `0.0` ~ `6.0` | Autonomous drone combat maneuver radius in blocks. Zero disables evasion. |
| `[gameplay]` | `muteTurretSounds` | `false` | boolean | Mute turret firing sound effects globally |
| `[gameplay]` | `allowFriendlyFire` | `false` | boolean | Allow friendly turrets to damage other friendly turrets |
| `[gameplay]` | `enablePassiveOutOfCombatRegen` | `true` | boolean | Allow turrets to passively regenerate health from global Heal tech while idle |
| `[gameplay]` | `techShardDropChance` | `0.20` | `0.0` ~ `1.0` | Base probability for turret kills to drop a Tech Shard (default 0.20) |
| `[gameplay]` | `soulDropChance` | `0.25` | `0.0` ~ `1.0` | Base probability for Nether/Soul turret kills to drop a Soul (default 0.25) |
| `[gameplay]` | `magneticDisarmerStoreEquipment` | `true` | boolean | Store stripped enemy equipment (with battle-wear durability) in Turret Loot Buffer / Logistics Bench after Magnetic Disarmer shrapnel blast (false = vaporize into nuggets) |
| `[display]` | `enableTacticalHud` | `true` | boolean | Show compact crosshair tactical HUD card when aiming at turrets or workstations |
| `[display]` | `enableRangeOverlay` | `true` | boolean | Render 3D ground range / support aura / blind-zone rings when pinned or sneaking with tools |
| `[display]` | `enableGuiAnimations` | `true` | boolean | Enable smooth opening/fade transitions on tactical UI panels and HUD |

# 03. 核心机制、公式、状态效果、事件与配置全解析

## 1. 索敌、敌我识别与友伤保护系统

### 1.1 实体阵营标记 (`turretAttackMode1` / `turretAttackMode2`)
- 每个目标实体在首次被扫描时由 `Range3Procedure` / `TSL2genxinKProcedure` 惰性写入 `persistentData.turretAttackMode2`：
  - `3.0`：**敌对目标**（匹配配置列表 `turrets_attack_targets` 如 `slime/phantom/hoglin/ghast`，或属于 `Monster`）
  - `2.0`：**中立/被动生物**（其他 `Mob`）
  - `1.0`：**不可攻击目标**（拥有标签 `#forge:fyt` 的友方炮台、匹配配置 `non_attack_targets`、或非 `Mob` 如玩家/掉落物）
- 每座炮台拥有 `turretAttackMode1`（可用**手套潜行右键**切换）：
  - `2.0`（默认）：仅攻击 `mode2 > 2.0`（即只打 `3.0` 敌对怪）
  - `1.0`：攻击 `mode2 > 1.0`（同时攻击敌对与中立/被动生物）
  - `0.0`：停火模式（由 `BatonCeaseFire` 指挥棒触发）
- **友伤拦截 (`YouShangProcedure` 监听 `LivingAttackEvent`)**：
  - 任意炮台对 `mode2 == 1.0` 实体的攻击直接 `event.setCanceled(true)`；
  - `mode1 == 2.0` 炮台对 `mode2 == 2.0` 中立生物的误伤直接取消。

### 1.2 原版视线检测实现（重构重点替换目标！）
- `Seek03Procedure` / `Range3Procedure` 在候选目标中心生成 `Baton1ProjectileEntity`（伤害 0、穿透 3），第 1 刻按单位向量乘以 `attackRange` 高速射向炮台自身，若命中炮台（`Baton1aJZProcedure`）则判定无遮挡并锁定目标，第 2 刻销毁。
- 为防止卡墙泄漏，每轮有 `2%` 概率扫描 50 格 AABB 清除静止的 `*a_projectile` 与 `*baton*` 实体。
- **空转节能 (`standby`)**：连续 >16 次索敌无目标时将 `time1` 设为 `-80`，大幅拉长索敌周期降低轮询频率。
- **重构建议**：直接用 `Level.clip(new ClipContext(turretEyePos, targetCenterPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, turret))` 替代，同时保留智能睡眠轮询（无怪时降频至 10~20 tick/次）。

---

## 2. 伤害、攻速、射程、治疗与护甲核心公式

### 2.1 伤害倍率公式 (`JNPgenxinK01Procedure`)
```java
double techDamageMult = Math.floor(gamerule.TURRET_DAMAGE / 1000.0) / 100.0; // 默认 100180 -> 1.00 (上限 1.80)
double finalDamageMult = techDamageMult
    * (1.0 + additiveDamage + damage2)    // 力量芯片1(+0.25)/2(+0.40)、狂怒芯片、穿甲弹、多重射击(-0.30)、下界合金甲(+0.20)、强化零件(+0.20)
    * (1.0 + multDamage3)                 // 橡皮筋1(×1.85)/2(×2.0)/3(×2.3)、坚固零件(×0.75) 等乘区
    * (1.0 + baseBlockEntity.damage5);    // 力量芯片3/4 充能叠层（最高 +0.8/+1.0）
double finalDamage = baseTurretDamage * finalDamageMult;
```

### 2.2 攻速与冷却公式 (`Dj1Procedure`)
```java
double techSpeed = Math.floor(gamerule.TURRET_ATTACK_SPEED / 1000.0) / 100.0; // 默认 100160 -> 1.00 (上限 1.60)
double rawSpeed = techSpeed + additiveSpeed; // 快速装填1(+0.20)/2(+0.35)、扫射(+1.00)、连发(-0.40)、下界合金甲(+0.20)、铝制零件(+0.15)
if (rawSpeed < 1.0) {
    rawSpeed = 1.0 / (2.0 - rawSpeed);       // 低于 100% 时平滑递减，防止分母归零或负冷却
}
double speed0 = rawSpeed * speed3Mult - 1.0; // 神速力1(×1.4)/2(×1.6)、橡皮筋(×0.7)、坚固零件(×0.75)
double cooldownTicks = baseCooldownTicks / (1.0 + speed0);
```

### 2.3 射程公式
```java
int rangeTechBonus = gamerule.TURRET_RANGE % 100; // 默认 2400 -> 上限 +24，当前 +0
double effectiveRange = configBaseRange + rangeTechBonus;
```

### 2.4 回血与损毁维修机制
- **战斗回血**：`JNPgenxinK02Procedure` 每次开火回复 `((TURRET_HEAL % 1000) / 100.0 + chipHeal) * (2.2 / (1 + speed0))`（原版缺陷：不开火不回血，重构应改为独立秒级恢复）。
- **手套收纳 (`gloves`)**：内部 18 槽位，按偏移 `0 / 6 / 12` 最多存储 3 座完整炮台（底座 + 3 槽物品 + 血量）。
- **拆解锤回收 (`hammer`)**：仅可拆解满血炮台，或通过打破底座触发 `break=true` 按剩余生命百分比折算耐久 `maxDamage * (1 - hp / maxHp)` 掉落 `*_p` 放置器与 3 槽物品。
- **被击毁 (`DCP2siProcedure`)**：爆炸特效（不破坏方块），掉落 `damage = maxDamage - 1` 的损毁 `*_p` 物品 + 护甲 + 芯片；可用**维修站**或**焊枪**消耗对应金属锭修复（`#forge:class1`=铁锭25点、`#forge:class2`=铜锭10点、`#forge:class3`=金锭40点）。

### 2.5 护甲与能量/魔法护盾管线 (`Dj1Procedure` + `ArmorShangProcedure` + `YouShangProcedure`)
| 护甲类型 | 原版模拟保护等级 | 减伤标注 | 特殊机制 |
| :--- | :---: | :---: | :--- |
| 铜质护甲 / 铜质尖刺护甲 | 5 | 20% | 尖刺版 `spikeArmor = 1.0`（受击反伤 `1.0 × 全局伤害科技`） |
| 铁质护甲 / 铁质尖刺护甲 | 8 | 32% | 尖刺版 `spikeArmor = 2.0` |
| 钻石护甲 | 12 | 48% | 高基础防护，强化版可嵌套 1 配件 |
| 重型护甲 (Lv1/Lv2) | 14 | 56% | Lv2 每 8s 提供伤害吸收 I |
| 纳米护甲 (`nano_armor`) | 13 | 52% | 底座周期性消耗/回复内部耐久实现自修 |
| 荆棘护甲 (Lv1/Lv2) | 10 / 13 | 40% / 52% | 高额反伤 `spikeArmor = 4.0 / 5.5` |
| 史莱姆护甲 (Lv1/Lv2) | 13 | 40% / 56% | 受击向攻击者发射 `SlimeBProjectileEntity` 造成 `1.2×科技` 伤害与强力击退(2/3) |
| 下界合金护甲 | 14 | 56% | 额外提供 **攻击力 +20%、攻速 +20%** |
| 凋零/紫水晶/噬魂/通电外壳/血肉护甲 | 6~14 | 24%~56% | 对应系别专属触发：凋零虚弱、紫水晶召唤、击杀回血 40%/50%、近距电击反伤 |
| **能量护盾 / 粒子屏障** | - | 100% 格挡 | `YouShangProcedure` 消耗槽位 1 道具 `ceil(amount)` 点耐久完全抵消伤害；底座周期回充 |
| **魔法护盾 (`magicShield`)** | - | 格挡 >1 伤害 | 消耗 4 点耐久抵消本次伤害；等级 >1 时发射击退弹反击 |
| **嵌套强化配件** | +3 保护 | +12% | 强化护甲内置 1 槽：可放**铝制零件**(攻速+15%)、**强化零件**(攻击+20%)、**坚固零件**(抗性III,攻/速×0.75) 或任意第二枚小道具 |

### 2.6 击杀计数与科技掉落 (`DropBJProcedure`)
- 炮台击杀敌怪时：`MapVariables.killnumber += turret.counter`（计数器=1，超级计数器=2）。
- 掉落小型科技碎片概率：`DROP_REWARDS(20%) * clamp(counter, 1.0, 1.5)`（超级计数器为 30%），在 5 种小型科技（伤害/治疗/生命/攻速/射程）中均等随机。

---

## 3. 15 种自定义状态效果 (`MobEffect`) 完整逆向表

| 注册 ID | 中文名 | 类别 | 完整逻辑机制 |
| :--- | :--- | :-: | :--- |
| `paralysis` | 麻痹 | `HARMFUL` | 每刻强制锁定实体速度为 `(0, 0, 0)`（硬定身） |
| `acid_etching` | 酸蚀 | `HARMFUL` | 开始时熄灭火苗；每 10 刻触发一次：`num2 = amp * (1 + acid)`，≥10 给凋零 I，≥30 给凋零 II，acid≥0.4 给缓慢 III；造成 `0.1 * amp * min(2+acid3, 1+acid) * techDmg` 穿无敌帧伤害；结束 5 刻后清零 `acid`/`acid3` |
| `sticky_bomb` | 粘性炸弹 | `HARMFUL` | 粘附倒计时标记，`nian < 60` 时效果结束 3 刻触发 `Nianbong2Procedure` 爆破，高叠层 15 刻后剧烈引爆 |
| `violent_withering` | 剧烈凋零 | `HARMFUL` | 剧烈凋零持续高额 DOT 扣血（下界/凋零护甲与道具触发） |
| `damage_display` | 伤害显示 | `NEUTRAL` | `Shield0Procedure` 监听 `LivingHurtEvent`，在聊天栏输出原始 `Damage` 与扣血后真实 `Hurt`（测试木桩专用） |
| `hatred` | hatred | `HARMFUL` | ① 地狱塔叠层计数器（每次命中 +5+hate，增伤 `amp/2`）；② 治疗光塔光环施加给友方炮台时在 `ArmorShang` 触发 `amp/4` 反伤 |
| `hypothermia` | 冻伤 | `HARMFUL` | 冻伤持续减速与周期性寒冰伤害（冰雪加农炮、酸蚀迫击炮、干冰芯片触发） |
| `particle_display` | 粒子显示 | `NEUTRAL` | ① 粒子节流冷却标记（防止粒子刷屏）；② 治疗光塔携带史莱姆护甲时复用此效果作为友军击退反击光环载体！ |
| `frailty` | 脆弱 | `HARMFUL` | `Shield0Procedure` 监听 `LivingHurtEvent`，1 刻后追加 `实际所受伤害 × (amp / 100.0)` 点额外真实扣血（即 `amp%` 易伤） |
| `incineration` | 焚烧 | `HARMFUL` | 焚烧持续火焰 DOT（燃烧瓶芯片、风之弩、穿甲/爆裂弹触发） |
| `plague` | 瘟疫 | `NEUTRAL` | `Shield0Procedure` 监听死亡：目标死亡时孵化 `round(maxHP / 15)` 只友方 `plague_silverfish` 瘟疫蠹虫 |
| `blood_curse` | Blood Curse | `NEUTRAL` | 血咒标记（血魔法/暴君系吸血与增伤协同） |
| `soul_burning` | 灵魂灼烧 | `NEUTRAL` | 周期性灵魂灼烧伤害 `amp / 8.0`；`SoulBurnKillProcedure` 监听死亡，生成 `hijacked_soul` 飞回噬魂弩并按 `reclaim * maxHP * (1+vampire)` 回复生命与伤害吸收 |
| `parasitism` | Parasitism | `NEUTRAL` | 每刻施加 `makeStuckInBlock(AIR, (0.25, 0.05, 0.25))` 强力蛛网级减速定身 |
| `ancient_virus_0` | 远古病毒 | `HARMFUL` | 每 15 刻造成 `(amp / 3.0) * techDmg` 伤害，配合 `AncientVirusEntity` 在周围生物间传染（注意原版 NBT 键末尾多了一个空格 `"ancientVirus "`！） |

## 4. 9 项游戏规则 (`GameRules`) 与位打包编码规范

| 规则名 | 类型 | 默认值 | 解码规则与含义 |
| :--- | :--- | :-: | :--- |
| `turretDamage` | `IntegerValue` | `100180` | 炮台伤害：前 3 位数 = 当前攻击力提升(%)，后 3 位数 = 提升上限(%) |
| `turretAttackSpeed` | `IntegerValue` | `100160` | 炮台攻速：前 3 位数 = 当前攻速提升(%)，后 3 位数 = 提升上限(%) |
| `turretHealth` | `IntegerValue` | `2000` | 炮台最大生命值：前 2 位数 = 上限，后 2 位数 = 当前提升，实际增量 `(0~99) × 4` |
| `turretHeal` | `IntegerValue` | `200000` | 炮台每秒回血：前 3 位数/100 = 上限，后 3 位数/100 = 当前每秒回血 |
| `turretRange` | `IntegerValue` | `2400` | 炮台射程：前 2 位数 = 上限(+24)，后 2 位数 = 当前射程加成 |
| `hostileFireworkLauncher` | `BooleanValue` | `true` | 允许野外敌对烟花发射器自然生成 |
| `hostileAmethystCannon` | `BooleanValue` | `true` | 允许野外敌对紫水晶加农炮自然生成 |
| `hostileSentryGun` | `BooleanValue` | `true` | 允许野外敌对哨戒炮自然生成 |
| `mute` | `BooleanValue` | `false` | 全局炮台静音开关 |

## 5. 4 个全局事件钩子 (`@EventBusSubscriber`)

| 过程类 | 监听事件 | 职责 |
| :--- | :--- | :--- |
| `EnterWorldProcedure` | `PlayerLoggedInEvent` | 首次进服同步 Config 默认科技值到 GameRule、刷新杂货铺库存（存在 `TURRET_HEALTH <= 0` 误写重置 `TURRET_ATTACK_SPEED` 的 Bug） |
| `YouShangProcedure` | `LivingAttackEvent` | 取消炮台友伤、销毁 `baton_*` 探针伤害、处理 `energyShield` 与 `magicShield` 耐久抵伤与反击 |
| `Shield0Procedure` | `LivingHurtEvent` | 处理 `DAMAGE_DISPLAY` 聊天伤害显示、`FRAILTY` 易伤二次扣血、`PLAGUE` 死亡孵化瘟疫蠹虫 |
| `SoulBurnKillProcedure` | `LivingDeathEvent` | 处理 `SOUL_BURNING` 目标死亡生成 `hijacked_soul` 灵魂回流 |

## 6. 原版已确认代码缺陷清单（重构必须修复）
1. **`DCP2siProcedure.java:214`**：NBT 键拼写为 `"tAromr"`，导致 4 级铜质尖刺强化护甲死亡不掉落。
2. **`DCP2siProcedure.java:237`**：分支条件重复写了 `7.0 == tArmor` 漏掉 `8.0`，导致 4 级铁质尖刺强化护甲死亡不掉落。
3. **`EnterWorldProcedure.java:33`**：检查 `TURRET_HEALTH <= 0` 时却重置 `TURRET_ATTACK_SPEED`。
4. **`AncientVirus0XiaoGuoChiXuShiMeiKeFaShengProcedure.java:25`**：NBT 键名 `"ancientVirus "` 末尾含多余空格。
5. **`SWDJ1Procedure.java:30-39`**：无容器变更事件，强行注册 4 个延迟任务（+40/+100/+200/+600 tick）重复刷新芯片属性。
6. **`Range3Procedure.java:68-87`**：以生成实体箭矢替代视线射线检测，高密度炮台阵严重拖垮服务器 TPS。
7. **`data/forge/tags/`**：同时打包 `entity_type`/`entity_types`、`item`/`items` 两套目录，且单数目录残留已改名的旧 ID（如 `electromagnetic_railgun`、`sentry_gun`）。
8. **配置项共计 337 项**（完整键值对可通过反编译 `Configuration1Configuration.java` 查看，涵盖所有炮台伤害/射程/血量、6 大工作站配方消耗、敌我实体名名单）。

# 02. 方块、物品、工作站、配方与成长路线全表

> 共逆向解析 **73** 个方块（12 个功能/机关/占位方块 + 61 个炮台底座方块）、**66** 个方块实体、**345** 个物品、**196** 个数据包配方 + 酿造配方、**15** 个进度节点。

## 1. 12 个功能/机关方块与 6 大工作站体系

| 注册 ID | 中文名 | 类名 | 容器槽数 | 关联 GUI | 功能机制 |
| :--- | :--- | :--- | :-: | :--- | :--- |
| `tesla_electric_tower` | 特斯拉电塔 | `TSL2Block` | 9 | `None` | 纯方块电塔（需置于 `tesla_electric_tower_base` 上），对 8 格敌怪执行反残血电击与麻痹 |
| `core_upgrade_table` | 核心升级台 | `HXsjBlock` | 12 | `HXshengjiMenu` | 核心升级台：消耗低级核心 + 2种材料 + 全局/计数器击杀数，升级驱动/酸蚀/下界核心 |
| `maintenance_station` | 维修站 | `WXZBlock` | 5 | `WXZguiMenu` | 维修站（下半主块）：消耗对应金属锭（铁/铜/金）修复残损炮台放置器或纳米护甲 |
| `vending_machine_2` | 售货机 | `NDBlock` | 3 | `NDguiMenu` | 售货机（下半主块）：将钻石/金锭/多余小道具/科技碎片兑换为交易币，并购买机械/酸蚀/电磁系芯片与道具 |
| `maintenance_station2` | 维修站 | `WXZ2Block` | 0 | `-` | 维修站（上半装饰块，右键转发至主块，联动破坏） |
| `vending_machine_3` | 售货机 | `ND2Block` | 0 | `-` | 售货机（上半装饰块，右键转发至主块） |
| `variety_store` | 杂货铺 | `ZHPBlock` | 1 | `ZHPguiMenu` | 杂货铺：使用下界疣菌酱购买下界/灵魂系道具，定时刷新（登录与冷却自动刷新 `ZHPrefresh0`） |
| `research_table` | 研究台 | `ResearchTableBlock` | 9 | `RTableGUIMenu` | 研究台：投入材料 + 击杀数 + 等待研究时间（60~120s），产出小型科技碎片或将多余道具拆解为精密元件（小） |
| `laborartory` | 实验室 | `LaborartoryBlock` | 12 | `LaborartoryGUI1Menu` | 实验室（原版拼写 `laborartory`）：12 槽位高级合成台，制作重型/纳米/荆棘/血肉/凋零/紫水晶/噬魂等特种护甲与道具盲盒 |
| `trap_copper_bulb` | Trap Growstone | `TrapCopperBulbBlock` | 0 | `-` | 伪装铜灯陷阱：受红石控制开关，未关闭时向 12.5 格内敌怪发射 4 伤害弹丸 |
| `support_block` | Core Upgrade Table | `SupportBlockBlock` | 12 | `How3Menu` | MCreator 多页 GUI 占位方块（用于打开 `How3Menu` 说明/辅助界面，可被替换） |
| `support_block_2` | Core Upgrade Table | `SupportBlock2Block` | 12 | `RTableGUI2Menu` | MCreator 多页 GUI 占位方块 2（用于研究台第二页 `RTableGUI2Menu`） |

### 1.1 炮台底座方块（共 61 个）
所有底座方块均为炮台实体提供坐标锚定、存储 `tArmor` 护甲视觉编号，并分 4 套底座 Tick 过程维护周期性护甲/芯片效果：

- `DZgenxinK1Procedure`：物理/机械系底座（能量护盾恢复、护盾发生器、重型护甲吸收、纳米自修、坚固零件抗性、紧急维修、力量芯片3/4衰减）
- `DZgenxinK2Procedure`：酸蚀系底座
- `DZgenxinK3Procedure`：下界/灵魂系底座（额外处理 `healnum` 治疗积累与 `speed2` 攻速加成）
- `DZgenxinK4Procedure`：电磁/等离子系底座
- `HddzGengXinKProcedure`：黑洞发生器底座（3 槽位 + 额外 `mod` 模式开关）
- 机器人兵营底座（A/S/C 型）：定时生成弓箭/炸弹/酸液安保机器人。

## 2. 核心物品 (`cores`)（11 项）

| 注册 ID | 中文名 | 英文名 | 标签 | 说明/数值（源自语言文件） |
| :--- | :--- | :--- | :--- | :--- |
| `acid_core_1` | 酸蚀核心（1级） | Acid Core (level1) | `-` | 酸蚀系初始核心 |
| `acid_core_2` | 酸蚀核心（2级） | Acid Core (level2) | `-` | 核心升级台合成（需铜锭+粘液球+8击杀） |
| `acid_core_3` | 酸蚀核心（3级） | Acid Core (level3) | `-` | 核心升级台合成（需铜锭+粘液球+10击杀） |
| `driving_core_1` | 驱动核心（1级） | Driving Core (level1) | `-` | 机械/电磁系初始核心 |
| `driving_core_2` | 驱动核心（2级） | Driving Core (level2) | `-` | 核心升级台合成（需铁锭+资源堆+0击杀） |
| `driving_core_3` | 驱动核心（3级） | Driving Core (level3) | `-` | 核心升级台合成（需铁锭+资源堆+10击杀） |
| `driving_core_4` | 驱动核心（4级） | Driving Core (level4) | `-` | 核心升级台合成（需铁锭+资源堆+8击杀） |
| `nether_core_1` | 下界核心（1级） | Nether Core (level1) | `-` | 下界/灵魂系初始核心 |
| `nether_core_2` | 下界核心（2级） | Nether Core (level2) | `-` | 核心升级台合成（需金锭+下界疣菌酱+4击杀） |
| `nether_core_3` | 下界核心（3级） | Nether Core (level3) | `-` | 核心升级台合成（需金锭+下界疣菌酱+6击杀） |
| `nether_core_4` | 下界核心（4级） | Nether Core (level4) | `-` | 核心升级台合成（需金锭+下界疣菌酱+10击杀） |

## 3. 全局科技物品 (`technology`)（10 项）

| 注册 ID | 中文名 | 英文名 | 标签 | 说明/数值（源自语言文件） |
| :--- | :--- | :--- | :--- | :--- |
| `technology_damage_1` | 科技：攻击力 | Technology:Attack Damage | `-` | 右键使用 / 攻击力+4% |
| `technology_damage_2` | 科技：攻击力 (小) | Technology:Attack Damage (small) | `-` | 仅作为合成材料 |
| `technology_heal_1` | 科技：治疗 | Technology:Heal | `-` | 治疗+0.1/s / 右键使用 |
| `technology_heal_2` | 科技：治疗 (小) | Technology:Heal (small) | `-` | 仅作为合成材料 |
| `technology_health_1` | 科技：生命值 | Technology:Health | `-` | 最大生命值+4 / 右键使用 |
| `technology_health_2` | 科技：生命值 (小) | Technology:Health (small) | `-` | 仅作为合成材料 |
| `technology_range_1` | 科技：射程 | Technology:Range | `-` | 射程+1 / 右键使用 |
| `technology_range_2` | 科技：射程 (小) | Technology:Range (small) | `-` | 只能通过击杀获取 / 仅作为合成材料 |
| `technology_speed_1` | 科技：攻速 | Technology:Attack Speed | `-` | 右键使用 / 攻速 +3% |
| `technology_speed_2` | 科技：攻速 (小) | Technology:Attack Speed (small) | `-` | 仅作为合成材料 |

## 4. 工具、维修、收纳与盲盒 (`tools_utilities`)（12 项）

| 注册 ID | 中文名 | 英文名 | 标签 | 说明/数值（源自语言文件） |
| :--- | :--- | :--- | :--- | :--- |
| `baton_projectile_1` | Baton Projectile 1 | Baton Projectile 1 | `-` | 指挥棒攻击模式内部投射物物品 |
| `baton_projectile_2` | Baton Projectile 2 | Baton Projectile 2 | `-` | 指挥棒停火模式内部投射物物品 |
| `blind_box_1` | 道具盲盒 | Blind Box | `-` | 实验室合成，随机开出机械/酸蚀/电系小道具 |
| `blind_box_2` | 下界道具盲盒 | Nether Blind Box | `-` | 实验室合成，随机开出下界系小道具 |
| `counter_1` | 计数器 | Counter | `-` | 装入炮台 0 号槽：击杀数 ×1 |
| `counter_2` | 超级计数器 | Super Counter | `-` | 科技奖励掉落×1.5 / 击杀数×2 |
| `gloves` | 手套 | Glove | `-` | 潜行右键设置炮台攻击目标 / 右键存储、放置最多 3 座完整炮台 |
| `hammer` | 拆解锤 | Hammer | `-` | 右键拆解满血炮台 |
| `test_tool` | 测试工具 | Test tool | `-` | 调试用测试工具 |
| `testtool_2` | 测试工具2 | Test Tool 2 | `-` | 潜行右键打开 `T2guiMenu` 测试面板 |
| `welding_torch` | 简易的焊枪 | Simple Welding Torch | `-` | 右键修复炮台（包括副手上的炮台） / 消耗副手铜锭、铁锭恢复耐久（不含下界系） |
| `welding_torch_2` | 焊枪 | Welding Torch | `-` | 右键修复炮台（包括副手上的炮台） / 消耗副手铜锭、铁锭或金锭恢复耐久 |

## 5. 炮台护甲与强化护甲 (`turret_armor`)（31 项）

| 注册 ID | 中文名 | 英文名 | 标签 | 说明/数值（源自语言文件） |
| :--- | :--- | :--- | :--- | :--- |
| `amethyst_armor_1` | 紫水晶护甲（1级） | Amethyst Armor (level1) | `strengthened_armor` | 冷却：3秒 / 保护：40% |
| `amethyst_armor_2` | 紫水晶护甲（2级） | Amethyst Armor (level2) | `strengthened_armor` | 保护：56% / 冷却：3秒 |
| `armor_piercing_cartridge_1` | 穿甲弹（1级） | Armor-Piercing Cartridge (level1) | `props` | 攻击力+15% / 穿透+1 |
| `armor_piercing_cartridge_2` | 穿甲弹（2级） | Armor-Piercing Cartridge (level2) | `props` | 击退+2 / 穿透+2 |
| `armor_piercing_cartridge_3` | 穿甲弹（3级） | Armor-Piercing Cartridge (level3) | `props` | 攻击力+20% / 穿透+2 / 击退+2 |
| `bronze_armor_1` | 铜质护甲 | Bronze Armor | `turret_armor` | 保护：20% |
| `bronze_armor_2` | 铜质护甲（已强化） | Bronze Armor (Enhanced) | `turret_armor, strengthened_armor` | 保护：20% / 右键打开GUI |
| `bronze_armor_3` | 铜质尖刺护甲 | Bronze Spike Armor | `turret_armor` | 保护：20% / 荆棘：1 |
| `bronze_armor_4` | 铜质尖刺护甲（已强化） | Bronze Spike Armor (Enhanced) | `turret_armor, strengthened_armor` | 右键打开GUI / 保护：20% / 荆棘：1 |
| `diamond_armor_1` | 钻石护甲 | Diamond Armor | `turret_armor` | 保护：48% |
| `diamond_armor_2` | 钻石护甲（已强化） | Diamond Armor (Enhanced) | `turret_armor, strengthened_armor` | 右键打开GUI / 保护：48% |
| `energized_enclosure_1` | 通电外壳（1级） | Energized Enclosure (level1) | `strengthened_armor` | 保护：40% / 总伤害:30 / 近距离反伤 |
| `energized_enclosure_2` | 通电外壳（2级） | Energized Enclosure (level2) | `strengthened_armor` | 总伤害:45 / 保护：48% / 近距离反伤 |
| `flesh_armor_1` | 血肉之甲（1级） | Flesh Armor (level1) | `strengthened_armor` | 最大生命值+28 / 保护：0% / 吸血+80% / 吸血荆棘:1 |
| `flesh_armor_2` | 血肉之甲（2级） | Flesh Armor (level2) | `strengthened_armor` | 吸血+100% / 最大生命值+48 / 吸血荆棘:1.2 / 保护：0% |
| `heavy_armor_1` | 重型护甲（1级） | Heavy Armor (level1) | `strengthened_armor` | 保护：56% |
| `heavy_armor_2` | 重型护甲（2级） | Heavy Armor (level2) | `props, strengthened_armor` | 冷却时间：8秒 / 伤害吸收Ⅰ / 保护：56% |
| `iron_armor_1` | 铁质护甲 | Iron Armor | `turret_armor` | 保护：32% |
| `iron_armor_2` | 铁质护甲（已强化） | Iron Armor (Enhanced) | `turret_armor, strengthened_armor` | 右键打开GUI / 保护：32% |
| `iron_armor_3` | 铁质尖刺护甲 | Iron Spike Armor | `turret_armor` | 荆棘：2 / 保护：32% |
| `iron_armor_4` | 铁质尖刺护甲（已强化） | Iron Spike Armor (Enhanced) | `turret_armor, strengthened_armor` | 荆棘：2 / 保护：32% / 右键打开GUI |
| `nano_armor` | 纳米护甲 | Nano Armor | `class1, strengthened_armor` | 保护：52% / 可在“维修站”修复 / 每 3 秒恢复 1 点耐久 |
| `nano_armor_0` | 耐久度 | Durability | `-` | 纳米护甲内部耐久占位图标物品 |
| `netherite_armor_1` | 下界合金护甲 | Netherite Armor | `strengthened_armor` | 攻速+20% / 攻击力+20% / 保护：56% |
| `slime_armor_1` | 史莱姆护甲（1级） | Slime Armor (level1) | `strengthened_armor` | 保护：40% / 击退：2 |
| `slime_armor_2` | 史莱姆护甲（2级） | Slime Armor (level2) | `strengthened_armor` | 保护：56% / 击退：3 |
| `soul_eater_1` | 噬魂甲（1级） | Soul Eater (level1) | `strengthened_armor` | 保护：28% / 击杀目标后吸取其40%的生命值 |
| `soul_eater_2` | 噬魂甲（2级） | Soul Eater (level2) | `strengthened_armor` | 击杀目标后吸取其50%的生命值 / 保护：40% |
| `thorn_armor_1` | 荆棘护甲（1级） | Thorn Armor (level1) | `strengthened_armor` | 荆棘：4 / 保护：40% |
| `thorn_armor_2` | 荆棘护甲（2级） | Thorn Armor (level2) | `strengthened_armor` | 荆棘：5.5 / 保护：52% |
| `wither_armor_1` | 凋零护甲（1级） | Wither Armor (level1) | `strengthened_armor` | 保护：24% / 凋零、虚弱Ⅰ |
| `wither_armor_2` | 凋零护甲（2级） | Wither Armor (level2) | `strengthened_armor` | 保护：40% / 凋零、虚弱Ⅰ |

## 6. 炮台芯片 / 小道具全表 (`#forge:props`)（106 项）

| 注册 ID | 中文名 | 英文名 | 说明/数值（源自语言文件） |
| :--- | :--- | :--- | :--- |
| `advanced_part` | 强化零件 | Advanced Part | 保护:12% / 攻击力+20% |
| `aluminum_part` | 铝制零件 | Aluminum Part | 保护:12% / 攻速+15% |
| `ancient_virus_1` / `2` | 远古病毒（1~2级） | Ancient Virus | 具有传染性 |
| `arcane_missiles_1` / `2` | 奥术飞弹（1~2级） | Arcane Missiles | 总伤害：50 / 80 |
| `arrogance` | 配件：傲慢 | Parts:Arrogance | 当生命值>50% 获得"抗性提升Ⅰ" |
| `ball_lightning_1` / `2` | 球状闪电（1~2级） | Ball Lightning | 附加球状闪电触发 |
| `battery_1` / `2` | 电池（1~2级） | Battery | 攻速+20%~60%（能量未耗尽+60%）；Lv2 额外攻击力+20% |
| `blood_arrow_1` / `2` | 血箭（1~2级） | Blood Arrow | 伤害 2×3(吸血1×3) / 3.2×3(吸血1.8×3)，击退2 |
| `blood_magic_1` / `2` | 血魔法（1~2级） | Blood Magic | 伤害 2.5(吸血2) / 3.6(吸血2.9) |
| `bloodthirsty_soul_1` / `2` / `3` | 嗜血的灵魂（1~3级） | Bloodthirsty Soul | 吸血荆棘 0.5/0.7/1 + 命中范围吸血；Lv2/3 吸血+70%/+100% |
| `bouncy_ball` | 弹力球 | Bouncy Ball | 弹射物弹跳 |
| `brand_new_1` / `2` / `3` | 崭新出厂（1~3级） | Brand New | 生命值越高伤害越高（+0%~40% / 60% / 80%） |
| `bursts_1` | 连发 | Bursts | 攻速-40%，单轮连射多发 |
| `cold_wind_1` / `2` / `3` | 寒风刺骨（1~3级） | Cold Wind | 冻伤 + 缓慢 II/III/IV + 脆弱 15% / ++15%(<60%) / ++25%(<100%) |
| `cruel_soul_1` / `2` / `3` | 残暴的灵魂（1~3级） | Cruel Soul | 攻击时自伤2/3点，增伤+100% / +120%~240% / +150%~300%（血越低越高） |
| `dry_ice_1` ~ `4` | 干冰（1~4级） | Dry Ice | 附加冻伤与缓慢 |
| `electric_arc_1` | 电弧 | Electric Arc | 攻击力-15% / 近距离反伤 |
| `electric_field_diffusion` | 电场扩散 | Electric Field Diffusion | 伤害范围+2 |
| `emergency_maintenance_1` / `2` | 配件：紧急维修（1~2级） | Parts:Emergency Maintenance | 血量 ≤50% 时触发紧急回复/护盾 |
| `energy_shield` | 能量护盾 | Energy Shield | 消耗耐久 100% 吸收伤害，底座回充 |
| `enmity` / `enmity_2` / `enmity_3` | 配件：仇恨（1~3级） | Parts:Enmity | 荆棘 2.5/3.5/4；Lv2/3 受击附加脆弱++20%(<100%)/++30%(<150%) |
| `explosives_1` / `2` / `3` | 易爆物（1~3级） | Explosives | 造成攻击力 20% / 30% / 40% 的爆炸伤害 |
| `fracture_1` / `2` / `3` | 配件：骨折（1~3级） | Parts:Fracture | 缓慢 II + 虚弱 I/II/III；Lv2/3 附加脆弱 25% |
| `frightened_soul` | 惊恐的灵魂 | Frightened Soul | 攻击力-20% / 攻速+100% |
| `fury_chip_1` / `2` | 狂暴芯片（1~2级） | Fury Chip | 攻速与攻击各 +20%/+30%，击退+1 |
| `impact_1` / `2` | 冲击！（1~2级） | Impact | 攻击力 ×(1.2~1.6 / 1.2~1.8)，击退+1，距离越近伤害越高 |
| `impatient_soul_1` / `2` | 急躁的灵魂（1~2级） | Impatient Soul | Lv1 攻速+20%；Lv2 攻速逐渐提升 +0%~80% |
| `large_container` | 配件：大容器 | Parts:Large Container | 扩展储量/持续类道具容量 |
| `large_fireworks_1` / `2` | 大型烟花（1~2级） | Large Fireworks | 额外发射大型烟花弹 伤害 2×(1~2) / 3.2×(1~2) |
| `leakage` | 泄漏 | Leakage | 酸蚀/电系泄漏扩展效果 |
| `lightning_chain_1` / `2` / `3` | 闪电链（1~3级） | Lightning Chain | 额外对 1/2/2 个目标造成 50% 伤害；Lv3 麻痹+40% |
| `living_lightning_1` | 活体闪电 | Living Lightning | 召唤追踪活体闪电实体 |
| `magic_shield` / `2` / `3` | 魔法护盾 / 高级魔法护盾 | Magic Shield | 免除全部伤害(>1)；高级版反击击退 2/3 |
| `molotov_cocktail_1` / `2` / `3` | 燃烧瓶（1~3级） | Molotov Cocktail | 附加递增焚烧效果（1/5/8） |
| `multishot_1` | 配件：多重射击 | Parts:Multishot | 攻击力-30%，同时向左右偏角齐射 3 发 |
| `overclock` | 超频 | Overclock | 攻速+60% / 生命值-0.5/s |
| `overload_1` / `2` | 过载（1~2级） | Overload | 麻痹+100% / +160% |
| `pact_of_blood_1` / `2` / `3` | 鲜血契约（1~3级） | Pact of Blood | 生命窃取+5；Lv2/3 攻击自伤1，受击反吸 4/6 HP |
| `particle_barrier_1` / `2` | 粒子屏障（1~2级） | Particle Barrier | 兼具能量护盾 + 攻击力+0%~68% / +0%~84% |
| `plague_silverfish_1` / `2` | 瘟疫蠹虫（1~2级） | Plague Silverfish | 攻击力-25%，附加瘟疫死亡孵化蠹虫（Lv2 仅创造） |
| `poison_gas_1` | 毒雾 | Poison Gas | 酸蚀范围毒雾扩展 |
| `power_chip_1` ~ `4` | 力量芯片（1~4级） | Power Chip | Lv1 +25%，Lv2 +40%，Lv3/4 充能渐进 ×(1.2~1.8 / 1.2~2.0) |
| `pulse` | 脉冲 | Pulse | 攻速×0.7 / 麻痹+50% / 攻击力×1.85 |
| `quick_loading_1` / `2` | 快速装填（1~2级） | Quick Loading | 攻速+20% / +35% |
| `rubber_band_1` / `2` / `3` | 橡皮筋（1~3级） | Rubber Band | 攻速×0.7，攻击力 ×1.85 / ×2.0 / ×2.3，击退+1/+2/+2 |
| `shield_generator_1` / `2` | 护盾发生器（1~2级） | Shield Generator | 冷却 12s / 8s 自动充能护盾 |
| `soul_container_1` / `2` / `3` | 配件：灵魂容器（1~3级） | Parts:Soul Container | 击杀吸取目标 50% 生命值；Lv2/3 附加伤害吸收 I / II |
| `speed_force_1` / `2` | 神速力（1~2级） | Speed Force | 攻速乘区 ×1.4 / ×1.6 |
| `strafing_1` | 扫射 | Strafing | 攻速+100% / 散射角度+12° |
| `strong_acidity_1` / `2` | 强酸（1~2级） | Strong Acidity | 酸蚀伤害++8%/++12%，伤害上限+40%/+60% |
| `sturdy_part_1` | 坚固零件（可合成） | Sturdy Part | 抗性提升Ⅲ / 攻击力×0.75~0.8 / 攻速×0.75~0.8 |
| `tactical_chip_1` / `2` | 战术芯片（1~2级） | Tactical Chip | 击退+1 / +2 |
| `weeping_soul_1` / `2` / `3` | 配件：哭泣的灵魂（1~3级） | Parts:Weeping Soul | 虚弱 I；Lv2/3 冷却 2s 低血高反伤（3~12 / 4.8~19.2） |

## 7. 炮台部署物品 / 放置器 (`*_p`) 与推进器（62 项）
- **`#forge:class1`（铁锭维修，41 项）**：加农炮 Lv1~4、箭塔 Lv1~4 + 超级箭塔、风之弩 Lv1~2、重弩、冰雪加农炮 Lv1~3、飞镖发射器 Lv1、巨型飞镖发射器 Lv1~2、哨戒炮 Lv1~2、糖果炮 Lv1~2、烟花发射器、生物干扰装置、潜艇、弓箭/炸弹机器人工厂、闪击炮 Lv1~2、球状闪电发生器、黑洞发生器、等离子炮、等离子轨道炮 Lv1~2、治疗光塔 Lv1~4、纳米护甲、推进器 (`thruster_1`)、多功能推进器 (`multi_functional_thruster_1`)。
- **`#forge:class2`（铜锭维修，9 项）**：酸蚀炮台 Lv1~3、酸蚀箭塔 Lv1~2、酸蚀迫击炮 Lv1~2、飞镖发射器 Lv2、酸液机器人工厂。
- **`#forge:class3`（金锭维修，10 项）**：地狱塔 Lv1~4、噬魂弩 Lv1~2、粘性炸弹炮台、紫水晶加农炮、暴君加农炮 Lv1~2、浮云炮。

## 8. 工作站自定义配方总表（JEI 数据包 + 酿造配方）

| 工作站类型 | 配方 ID | 原料 | 产出 |
| :--- | :--- | :--- | :--- |
| `jei_core_upgrade_table` | `jei_core_12` ~ `14` | `driving_core_1` + `iron_ingot` + `pile_of_materials_1` + 击杀数(0/10/8) | `driving_core_2` / `3` / `4` |
| `jei_core_upgrade_table` | `jei_core_22` ~ `23` | `acid_core_1` + `copper_ingot` + `slime_ball` + 击杀数(8/10) | `acid_core_2` / `3` |
| `jei_core_upgrade_table` | `jei_core_32` ~ `34` | `nether_core_1` + `gold_ingot` + `nether_wart_sauce` + 击杀数(4/6/10) | `nether_core_2` / `3` / `4` |
| `jei_laborartory` | `jei_laborartory_1` | `iron_armor_1` + `reinforcement_materials_1` ×10 | `heavy_armor_1` ×1 |
| `jei_laborartory` | `jei_laborartory_2` | `iron_armor_1` + `reinforcement_materials_2` ×1 + `driving_core_3` ×1 | `nano_armor` ×1 |
| `jei_laborartory` | `jei_laborartory_3` | `iron_armor_1` + `reinforcement_materials_1` ×6 + `diamond` ×2 | `thorn_armor_1` ×1 |
| `jei_laborartory` | `jei_laborartory_4` | `iron_armor_1` + `mutton` ×36 + `soul` ×3 | `flesh_armor_1` ×1 |
| `jei_laborartory` | `jei_laborartory_5` | `iron_armor_1` + `coal` ×64 + `soul` ×3 | `wither_armor_1` ×1 |
| `jei_laborartory` | `jei_laborartory_6` | `bronze_armor_1` + `amethyst_shard` ×18 + `soul` ×3 | `amethyst_armor_1` ×1 |
| `jei_laborartory` | `jei_laborartory_7` | `iron_armor_1` + `soul_container_1` ×1 + `soul` ×2 | `soul_eater_1` ×1 |
| `jei_laborartory` | `jei_laborartory_8` | `precision_components_2` ×2 | `blind_box_1` ×1 |
| `jei_laborartory` | `jei_laborartory_9` | `soul` ×2 | `blind_box_2` ×1 |
| `jei_research_table` | `jei_research_table_1` | `flint` ×4 + `iron_ingot` ×4 + 8击杀 (60s) | `technology_damage_2` ×4 |
| `jei_research_table` | `jei_research_table_2` | `precision_components_2` ×1 + `iron_ingot` ×4 + 8击杀 (60s) | `technology_speed_2` ×4 |
| `jei_research_table` | `jei_research_table_3` | `soul` ×1 + `gold_ingot` ×2 + 10击杀 (120s) | `technology_heal_2` ×4 |
| `jei_research_table` | `jei_research_table_4` | `pile_of_materials_1` ×3 + 8击杀 (120s) | `technology_health_2` ×4 |
| `jei_research_table` | `jei_research_table_5` | `#forge:props` ×1 | `precision_components_1` ×1 |
| `brewing` | `nether_wart_sauce` | `nether_wart_jar` + `minecraft:nether_wart` | `nether_wart_sauce` ×1 |

## 9. 进度树（15 个进度节点，完整定义主线引导顺序）

| 进度 ID | 父节点 | 标题 | 描述 |
| :--- | :--- | :--- | :--- |
| `progress_0` | `ROOT` | 炮台 | 核心、击杀数、小道具、科技 |
| `progress_1` | `progress_0` | 驱动核心（1级） | 在工作台合成一个“驱动核心（1级）” |
| `progress_11` | `progress_1` | 守住这片区域！ | 放置一个炮台 |
| `progress_111` | `progress_11` | 军备竞赛 | 在工作台合成一个“核心升级台” |
| `progress_1111` | `progress_111` | 驱动核心（2级） | 在核心升级台合成一个“驱动核心（2级）” |
| `progress_11111` | `progress_1111` | 驱动核心（3级） | 在工作台合成一个“驱动核心（3级）” |
| `progress_111111` | `progress_11111` | 提升科技 | 在工作台合成一个“研究台” |
| `progress_1111111` | `progress_111111` | 精密元件（大） | 在研究台获取“精密元件（小）”并将其合成为“精密元件（大）” |
| `progress_1111112` | `progress_111111` | 超级计数器 | 在工作台合成一个“超级计数器” |
| `progress_111112` | `progress_11111` | 实验室 | 在工作台合成一个“实验室” |
| `progress_1112` | `progress_111` | 酸蚀核心（1级） | 在工作台合成一个“酸蚀核心（1级）” |
| `progress_112` | `progress_11` | 售货机 | 在工作台合成一个“售货机” |
| `progress_113` | `progress_11` | 杂货铺 | 在工作台合成一个“杂货铺” |
| `progress_114` | `progress_11` | 加固 | 为炮台装备任意一个护甲 |
| `progress_12` | `progress_1` | 加入一点......魔法 | 在工作台合成一个“下界核心（1级）” |

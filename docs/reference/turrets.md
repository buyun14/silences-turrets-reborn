# 全炮台数值与配方图鉴（自动生成）

> 本文档由 `scripts/generate_docs.py` 直接解析 `TurretDefinitions.java`、`recipe/*.json` 与本地化文件自动生成，与代码保持 100% 同步。

## 驱动 / 机械阵营 (`driving`)（共 30 座）

| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| <img class="ing-icon" src="../../assets/icons/turrets/cannon_level1.png" alt=""> [**加农炮 (1级)**](../turrets/cannon_level1.md) | `cannon_level1` | T1 | 20 | 10 | 4 | 44 | 16 | 铁锭×3 + 石砖×3 + 驱动核心 (1级) + 发射器 |
| <img class="ing-icon" src="../../assets/icons/turrets/cannon_level2.png" alt=""> [**加农炮 (2级)**](../turrets/cannon_level2.md) | `cannon_level2` | T2 | 26 | 15 | 7 | 44 | 16 | 铁块×2 + 驱动核心 (2级)×2 + 加农炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/cannon_level3.png" alt=""> [**加农炮 (3级)**](../turrets/cannon_level3.md) | `cannon_level3` | T3 | 32 | 20 | 9 | 44 | 17 | 驱动核心 (3级)×2 + 钻石 + 加农炮 (2级) + 铁块 |
| <img class="ing-icon" src="../../assets/icons/turrets/cannon_level4.png" alt=""> [**加农炮 (4级)**](../turrets/cannon_level4.md) | `cannon_level4` | T4 | 40 | 24 | 11 | 44 | 18 | 驱动核心 (4级)×2 + 下界合金碎片 + 加农炮 (3级) + 钻石 |
| <img class="ing-icon" src="../../assets/icons/turrets/crossbow_turret_level1.png" alt=""> [**箭塔 (1级)**](../turrets/crossbow_turret_level1.md) | `crossbow_turret_level1` | T1 | 16 | 10 | 2 | 20 | 18 | 橡木木板×3 + 铁锭×2 + 弩 + 驱动核心 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/crossbow_turret_level2.png" alt=""> [**箭塔 (2级)**](../turrets/crossbow_turret_level2.md) | `crossbow_turret_level2` | T2 | 20 | 14 | 3 | 20 | 20 | 驱动核心 (2级)×2 + 弩 + 箭塔 (1级) + 铁锭 |
| <img class="ing-icon" src="../../assets/icons/turrets/crossbow_turret_level3.png" alt=""> [**箭塔 (3级)**](../turrets/crossbow_turret_level3.md) | `crossbow_turret_level3` | T3 | 30 | 20 | 3.3 | 30 | 20 | 驱动核心 (3级)×2 + 钻石 + 箭塔 (2级) + 铁块 |
| <img class="ing-icon" src="../../assets/icons/turrets/crossbow_turret_level4.png" alt=""> [**箭塔 (4级)**](../turrets/crossbow_turret_level4.md) | `crossbow_turret_level4` | T4 | 40 | 22 | 5 | 30 | 22 | 钻石×2 + 驱动核心 (4级)×2 + 箭塔 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/super_crossbow_turret.png" alt=""> [**超级箭塔**](../turrets/super_crossbow_turret.md) | `super_crossbow_turret` | T5 | 100 | 30 | 3.5 | 10 | 30 | 下界合金锭×4 + 钻石块×2 + 驱动核心 (4级)×2 + 箭塔 (4级) |
| <img class="ing-icon" src="../../assets/icons/turrets/heavy_crossbow_turret.png" alt=""> [**重弩**](../turrets/heavy_crossbow_turret.md) | `heavy_crossbow_turret` | T3 | 80 | 18 | 35 | 90 | 22 | 铁块×3 + 驱动核心 (3级)×3 + 弩×2 + 箭塔 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/hurricane_ballista_level1.png" alt=""> [**风之弩 (1级)**](../turrets/hurricane_ballista_level1.md) | `hurricane_ballista_level1` | T2 | 30 | 15 | 3 → **12** | 30 | 20 | 羽毛×2 + 驱动核心 (2级)×2 + 箭塔 (1级) + 铁锭 |
| <img class="ing-icon" src="../../assets/icons/turrets/hurricane_ballista_level2.png" alt=""> [**风之弩 (2级)**](../turrets/hurricane_ballista_level2.md) | `hurricane_ballista_level2` | T3 | 40 | 17 | 4.5 → **18** | 30 | 24 | 风弹×2 + 驱动核心 (3级)×2 + 风之弩 (1级) + 钻石 |
| <img class="ing-icon" src="../../assets/icons/turrets/ice_cannon_level1.png" alt=""> [**冰雪加农炮 (1级)**](../turrets/ice_cannon_level1.md) | `ice_cannon_level1` | T1 | 26 | 14 | 5 | 50 | 16 | 浮冰×3 + 驱动核心 (1级)×2 + 加农炮 (1级) + 铁锭 |
| <img class="ing-icon" src="../../assets/icons/turrets/ice_cannon_level2.png" alt=""> [**冰雪加农炮 (2级)**](../turrets/ice_cannon_level2.md) | `ice_cannon_level2` | T2 | 30 | 18 | 5.5 | 48 | 17 | 蓝冰×3 + 驱动核心 (2级)×2 + 冰雪加农炮 (1级) + 铁锭 |
| <img class="ing-icon" src="../../assets/icons/turrets/ice_cannon_level3.png" alt=""> [**冰雪加农炮 (3级)**](../turrets/ice_cannon_level3.md) | `ice_cannon_level3` | T3 | 40 | 20 | 7.5 | 46 | 18 | 蓝冰×3 + 驱动核心 (3级)×2 + 钻石 + 冰雪加农炮 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/dart_launcher_level1.png" alt=""> [**飞镖发射器 (1级)**](../turrets/dart_launcher_level1.md) | `dart_launcher_level1` | T1 | 20 | 8 | 1.5 | 40 | 15 | 箭×3 + 圆石×3 + 铁锭×2 + 驱动核心 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/giant_dart_launcher_level1.png" alt=""> [**巨型飞镖发射器 (1级)**](../turrets/giant_dart_launcher_level1.md) | `giant_dart_launcher_level1` | T2 | 36 | 16 | 2 → **12** | 80 | 16 | 铁锭×6 + 驱动核心 (2级)×2 + 飞镖发射器 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/sentry_gun_level1.png" alt=""> [**哨戒炮 (1级)**](../turrets/sentry_gun_level1.md) | `sentry_gun_level1` | T2 | 28 | 20 | 3 → **5** | 30 | 17 | 铁锭×5 + 红石块×2 + 驱动核心 (2级) + 铁块 |
| <img class="ing-icon" src="../../assets/icons/turrets/sentry_gun_level2.png" alt=""> [**哨戒炮 (2级)**](../turrets/sentry_gun_level2.md) | `sentry_gun_level2` | T3 | 36 | 20 | 4 → **7** | 30 | 18 | 钻石×3 + 驱动核心 (3级)×2 + 铁块×2 + 哨戒炮 (1级) + 红石块 |
| <img class="ing-icon" src="../../assets/icons/turrets/candy_turret_level1.png" alt=""> [**糖果炮 (1级)**](../turrets/candy_turret_level1.md) | `candy_turret_level1` | T2 | 24 | 17 | 9 | 44 | 17 | 糖×3 + 萤石粉×3 + 驱动核心 (2级)×2 + 加农炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/candy_turret_level2.png" alt=""> [**糖果炮 (2级)**](../turrets/candy_turret_level2.md) | `candy_turret_level2` | T3 | 34 | 22 | 13 | 44 | 17 | 蜂蜜瓶×3 + 钻石×3 + 驱动核心 (3级)×2 + 糖果炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/firework_launcher.png" alt=""> [**烟花发射器**](../turrets/firework_launcher.md) | `firework_launcher` | T3 | 40 | 18 | 6 | 55 | 18 | 烟花火箭×3 + 火药×3 + 驱动核心 (3级)×2 + 加农炮 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/biological_jamming_device.png" alt=""> [**生物干扰装置**](../turrets/biological_jamming_device.md) | `biological_jamming_device` | T2 | 30 | 18 | 0 | 80 | 15 | 平滑石头×3 + 末影珍珠×2 + 红石火把×2 + 驱动核心 (2级) + 铁块 |
| <img class="ing-icon" src="../../assets/icons/turrets/air_sweeper.png" alt=""> [**空气推进炮**](../turrets/air_sweeper.md) | `air_sweeper` | T2 | 34 | 14 | 2 | 50 | 14 | 铁锭×3 + 旋风棒×2 + 铜锭×2 + 风弹 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/log_launcher.png" alt=""> [**荆棘滚木发射器**](../turrets/log_launcher.md) | `log_launcher` | T2 | 38 | 16 | 10 | 70 | 13 | 石砖×3 + 铁锭×2 + 活塞×2 + 橡木原木 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/glaive_ricochet_turret.png" alt=""> [**回旋弹射刃塔**](../turrets/glaive_ricochet_turret.md) | `glaive_ricochet_turret` | T3 | 40 | 16 | 7.5 → **22.5** | 34 | 18 | 铁锭×5 + 海晶碎片×2 + 钻石 + 驱动核心 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/clockwork_barracks.png" alt=""> [**发条卫兵营**](../turrets/clockwork_barracks.md) | `clockwork_barracks` | T2 | 44 | 16 | 6 | 60 | 12 | 石砖×3 + 铁锭×2 + 盾牌×2 + 铁剑 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/spike_factory.png" alt=""> [**路障钉刺工厂**](../turrets/spike_factory.md) | `spike_factory` | T2 | 36 | 14 | 4 | 55 | 7 | 铁栏杆×3 + 金锭×3 + 漏斗×2 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/eagle_artillery.png" alt=""> [**天鹰火炮**](../turrets/eagle_artillery.md) | `eagle_artillery` | T4 | 120 | 24 | 28 → **84** | 130 | 48 | 黑曜石×3 + 金块×2 + 烟花火箭×2 + 下界之星 + 驱动核心 (4级) |
| <img class="ing-icon" src="../../assets/icons/turrets/eagle_artillery_level2.png" alt=""> [**天鹰火炮 II（星辉神鹰）**](../turrets/eagle_artillery_level2.md) | `eagle_artillery_level2` | T5 | 180 | 30 | 38 → **152** | 110 | 54 | 下界合金锭×2 + 紫水晶块×2 + 哭泣的黑曜石×2 + 下界之星 + 天鹰火炮 + 驱动核心 (4级) |

## 电弧 / 等离子阵营 (`electric`)（共 10 座）

| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| <img class="ing-icon" src="../../assets/icons/turrets/giant_dart_launcher_level2.png" alt=""> [**巨型飞镖发射器 (2级)**](../turrets/giant_dart_launcher_level2.md) | `giant_dart_launcher_level2` | T3 | 40 | 16 | 3.6 → **10.5** | 18 | 20 | 铜块×3 + 钻石×3 + 驱动核心 (3级)×2 + 巨型飞镖发射器 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/rapid_electro_turret_level1.png" alt=""> [**闪击炮 (1级)**](../turrets/rapid_electro_turret_level1.md) | `rapid_electro_turret_level1` | T2 | 30 | 16 | 3.6 | 16 | 20 | 铜块×3 + 铜锭×2 + 铁锭×2 + 避雷针 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/rapid_electro_turret_level2.png" alt=""> [**闪击炮 (2级)**](../turrets/rapid_electro_turret_level2.md) | `rapid_electro_turret_level2` | T3 | 40 | 18 | 3.6 | 16 | 20 | 钻石×3 + 红石块×3 + 驱动核心 (3级)×2 + 闪击炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/ball_lightning_generator.png" alt=""> [**球状闪电发生器**](../turrets/ball_lightning_generator.md) | `ball_lightning_generator` | T3 | 30 | 18 | 5.5 | 70 | 18 | 驱动核心 (3级)×3 + 铜块×3 + 末影之眼×2 + 特斯拉电塔 |
| <img class="ing-icon" src="../../assets/icons/turrets/plasma_turret.png" alt=""> [**等离子炮**](../turrets/plasma_turret.md) | `plasma_turret` | T3 | 40 | 18 | 12 | 80 | 20 | 钻石×3 + 末地烛×3 + 驱动核心 (3级)×2 + 闪击炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/plasma_rail_turret.png" alt=""> [**等离子轨道炮**](../turrets/plasma_rail_turret.md) | `plasma_rail_turret` | T3 | 40 | 18 | 25 | 70 | 30 | 末地烛×3 + 钻石块×3 + 驱动核心 (3级)×2 + 等离子炮 |
| <img class="ing-icon" src="../../assets/icons/turrets/plasma_rail_turret_2.png" alt=""> [**等离子轨道炮 (强化)**](../turrets/plasma_rail_turret_2.md) | `plasma_rail_turret_2` | T4 | 100 | 30 | 25 | 30 | 30 | 钻石块×3 + 下界合金锭×2 + 驱动核心 (4级)×2 + 下界之星 + 等离子轨道炮 |
| <img class="ing-icon" src="../../assets/icons/turrets/black_hole_generator.png" alt=""> [**黑洞发生器**](../turrets/black_hole_generator.md) | `black_hole_generator` | T4 | 36 | 16 | 3 | 120 | 18 | 哭泣的黑曜石×4 + 驱动核心 (4级)×2 + 末影之眼 + 球状闪电发生器 + 钻石块 |
| <img class="ing-icon" src="../../assets/icons/turrets/sparky_cannon.png" alt=""> [**电磁蓄能重炮**](../turrets/sparky_cannon.md) | `sparky_cannon` | T4 | 60 | 20 | 48 | 90 | 18 | 黑曜石×3 + 红石块×2 + 避雷针×2 + 钻石块 + 驱动核心 (4级) |
| <img class="ing-icon" src="../../assets/icons/turrets/magnetic_disarmer.png" alt=""> [**磁力剥甲塔**](../turrets/magnetic_disarmer.md) | `magnetic_disarmer` | T2 | 36 | 16 | 5 → **15** | 70 | 13 | 深板岩砖×3 + 铁锭×2 + 红石块 + 青金石块 + 驱动核心 (2级) |

## 酸蚀阵营 (`acid`)（共 8 座）

| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_eater_level1.png" alt=""> [**酸蚀炮台 (1级)**](../turrets/acid_eater_level1.md) | `acid_eater_level1` | T1 | 32 | 10 | 1 | 80 | 16 | 酸蚀核心 (1级)×4 + 粘液球×3 + 铜锭×2 |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_eater_level2.png" alt=""> [**酸蚀炮台 (2级)**](../turrets/acid_eater_level2.md) | `acid_eater_level2` | T2 | 48 | 10 | 1 | 80 | 17 | 粘液块×3 + 铜块×3 + 酸蚀核心 (2级)×2 + 酸蚀炮台 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_eater_level3.png" alt=""> [**酸蚀炮台 (3级)**](../turrets/acid_eater_level3.md) | `acid_eater_level3` | T3 | 64 | 14 | 1 | 80 | 18 | 钻石×3 + 粘液块×3 + 酸蚀核心 (3级)×2 + 酸蚀炮台 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/dart_launcher_level2.png" alt=""> [**飞镖发射器 (2级)**](../turrets/dart_launcher_level2.md) | `dart_launcher_level2` | T2 | 26 | 12 | 2 | 40 | 15 | 粘液球×3 + 铜锭×3 + 酸蚀核心 (2级)×2 + 飞镖发射器 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_crossbow_turret_level1.png" alt=""> [**酸蚀箭塔 (1级)**](../turrets/acid_crossbow_turret_level1.md) | `acid_crossbow_turret_level1` | T1 | 30 | 16 | 1.5 | 30 | 18 | 酸蚀核心 (1级)×2 + 粘液球 + 箭塔 (1级) + 铜锭 |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_crossbow_turret_level2.png" alt=""> [**酸蚀箭塔 (2级)**](../turrets/acid_crossbow_turret_level2.md) | `acid_crossbow_turret_level2` | T2 | 32 | 20 | 3 | 30 | 18 | 酸蚀核心 (2级)×2 + 粘液块 + 酸蚀箭塔 (1级) + 铜块 |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_mortar_level1.png" alt=""> [**酸蚀迫击炮 (1级)**](../turrets/acid_mortar_level1.md) | `acid_mortar_level1` | T2 | 40 | 10 | 2 | 80 | 24 | 石砖×3 + 粘液块×2 + 铜块×2 + 酸蚀核心 (2级) + 酸蚀炮台 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/acid_mortar_level2.png" alt=""> [**酸蚀迫击炮 (2级)**](../turrets/acid_mortar_level2.md) | `acid_mortar_level2` | T3 | 50 | 14 | 2 | 80 | 24 | 钻石×3 + 粘液块×3 + 酸蚀核心 (3级)×2 + 酸蚀迫击炮 (1级) |

## 下界 / 灵魂阵营 (`nether`)（共 12 座）

| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| <img class="ing-icon" src="../../assets/icons/turrets/hellraiser_level1.png" alt=""> [**地狱塔 (1级)**](../turrets/hellraiser_level1.md) | `hellraiser_level1` | T1 | 24 | 12 | 3 → **28.5** | 4 | 16 | 黑石×3 + 烈焰棒×2 + 下界砖×2 + 金锭 + 下界核心 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/hellraiser_level2.png" alt=""> [**地狱塔 (2级)**](../turrets/hellraiser_level2.md) | `hellraiser_level2` | T2 | 32 | 15 | 4 → **42** | 4 | 17 | 烈焰棒×3 + 金块×3 + 下界核心 (2级)×2 + 地狱塔 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/hellraiser_level3.png" alt=""> [**地狱塔 (3级)**](../turrets/hellraiser_level3.md) | `hellraiser_level3` | T3 | 42 | 18 | 5 → **57.5** | 4 | 18 | 钻石×3 + 黑曜石×3 + 下界核心 (3级)×2 + 地狱塔 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/hellraiser_level4.png" alt=""> [**地狱塔 (4级)**](../turrets/hellraiser_level4.md) | `hellraiser_level4` | T4 | 56 | 22 | 6.5 → **81.25** | 4 | 19 | 下界合金碎片×3 + 金块×3 + 下界核心 (4级)×2 + 地狱塔 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/soul_ballista_level1.png" alt=""> [**噬魂弩 (1级)**](../turrets/soul_ballista_level1.md) | `soul_ballista_level1` | T2 | 32 | 18 | 1 → **9** | 30 | 17 | 灵魂沙×3 + bone_block×3 + 下界核心 (2级)×2 + 箭塔 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/soul_ballista_level2.png" alt=""> [**噬魂弩 (2级)**](../turrets/soul_ballista_level2.md) | `soul_ballista_level2` | T3 | 40 | 20 | 1 → **16** | 30 | 18 | 灵魂灯笼×3 + 钻石×3 + 下界核心 (3级)×2 + 噬魂弩 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/sticky_bomb_battery.png" alt=""> [**粘性炸弹炮台**](../turrets/sticky_bomb_battery.md) | `sticky_bomb_battery` | T2 | 36 | 15 | 2.4 → **12** | 60 | 20 | 金锭×3 + 粘液球×2 + 岩浆膏×2 + TNT + 下界核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/amethyst_cannon.png" alt=""> [**紫水晶加农炮**](../turrets/amethyst_cannon.md) | `amethyst_cannon` | T3 | 40 | 18 | 2 | 60 | 18 | 紫水晶碎片×3 + 金块×3 + 下界核心 (3级)×2 + 加农炮 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/tyrant_cannon_level1.png" alt=""> [**暴君加农炮 (1级)**](../turrets/tyrant_cannon_level1.md) | `tyrant_cannon_level1` | T2 | 40 | 15 | 9 → **12** | 60 | 16 | 金块×3 + 黑曜石×3 + 下界核心 (2级)×2 + 加农炮 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/tyrant_cannon_level2.png" alt=""> [**暴君加农炮 (2级)**](../turrets/tyrant_cannon_level2.md) | `tyrant_cannon_level2` | T3 | 50 | 18 | 9 → **15** | 50 | 16 | 钻石×3 + 哭泣的黑曜石×3 + 下界核心 (3级)×2 + 暴君加农炮 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/cloud_cannon.png" alt=""> [**浮云炮**](../turrets/cloud_cannon.md) | `cloud_cannon` | T3 | 50 | 16 | 7.5 → **9.75** | 60 | 16 | white_wool×3 + 金块×3 + 下界核心 (3级)×2 + 加农炮 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/scattershot_turret.png" alt=""> [**熔岩投石炮**](../turrets/scattershot_turret.md) | `scattershot_turret` | T3 | 52 | 18 | 14 → **28** | 64 | 20 | 黑石×3 + 烈焰棒×2 + 下界砖×2 + 岩浆块 + 下界核心 (3级) |

## 支援与光环阵营 (`support`)（共 6 座）

| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| <img class="ing-icon" src="../../assets/icons/turrets/healing_pylon_level1.png" alt=""> [**治疗光塔 (1级)**](../turrets/healing_pylon_level1.md) | `healing_pylon_level1` | T1 | 150 | 10 | 治疗池 12 (×1.3) | 70 | 15 | golden_apple×3 + 铁锭×3 + 紫水晶碎片×2 + 驱动核心 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/healing_pylon_level2.png" alt=""> [**治疗光塔 (2级)**](../turrets/healing_pylon_level2.md) | `healing_pylon_level2` | T2 | 250 | 18 | 治疗池 20 (×1.5) | 70 | 20 | golden_apple×3 + 铁块×3 + 驱动核心 (2级)×2 + 治疗光塔 (1级) |
| <img class="ing-icon" src="../../assets/icons/turrets/healing_pylon_level3.png" alt=""> [**治疗光塔 (3级)**](../turrets/healing_pylon_level3.md) | `healing_pylon_level3` | T3 | 400 | 18 | 治疗池 20 (×1.7) | 70 | 25 | 钻石×3 + 金块×3 + 驱动核心 (3级)×2 + 治疗光塔 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/healing_pylon_level4.png" alt=""> [**治疗光塔 (4级)**](../turrets/healing_pylon_level4.md) | `healing_pylon_level4` | T4 | 600 | 18 | 治疗池 20 (×2) | 70 | 25 | 钻石块×3 + emerald_block×2 + 驱动核心 (4级)×2 + glistering_melon_slice + 治疗光塔 (3级) |
| <img class="ing-icon" src="../../assets/icons/turrets/alchemist_brew_tower.png" alt=""> [**炼金蒸馏塔**](../turrets/alchemist_brew_tower.md) | `alchemist_brew_tower` | T2 | 48 | 14 | 4 | 75 | 10 | 铁块×3 + 酿造台×2 + 金锭×2 + 萤石粉 + 驱动核心 (2级) |
| <img class="ing-icon" src="../../assets/icons/turrets/tactical_radar_tower.png" alt=""> [**战术雷达塔**](../turrets/tactical_radar_tower.md) | `tactical_radar_tower` | T3 | 60 | 18 | 0 | 30 | 11 | 深板岩砖×3 + 铁锭×2 + 末影之眼×2 + 红石块 + 驱动核心 (3级) |

## 野外敌对改装炮台与测试木桩（共 4 座）

| 名称 | ID | 类型 | HP | 护甲 | 伤害 | 冷却 (t) | 射程 |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: |
| <img class="ing-icon" src="../../assets/icons/turrets/modified_firework_launcher.png" alt=""> [**被改装的烟花发射器（敌对）**](../turrets/modified_firework_launcher.md) | `modified_firework_launcher` | 敌对改装 | 40 | 12 | 6 | 55 | 18 |
| <img class="ing-icon" src="../../assets/icons/turrets/modified_amethyst_cannon.png" alt=""> [**被改装的紫水晶加农炮（敌对）**](../turrets/modified_amethyst_cannon.md) | `modified_amethyst_cannon` | 敌对改装 | 40 | 16 | 2.5 | 60 | 18 |
| <img class="ing-icon" src="../../assets/icons/turrets/modified_sentry_gun.png" alt=""> [**被改装的哨戒炮（敌对）**](../turrets/modified_sentry_gun.md) | `modified_sentry_gun` | 敌对改装 | 28 | 12 | 3 | 30 | 17 |
| <img class="ing-icon" src="../../assets/icons/turrets/test_robot.png" alt=""> [**测试机器人（DPS木桩）**](../turrets/test_robot.md) | `test_robot` | DPS 测试木桩 | 200 | 0 | 0 | 200 | 0 |

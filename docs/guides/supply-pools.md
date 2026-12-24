# 分类补给数据包与测试（26.3）

在 `data/<namespace>/supply_pools/<path>.json` 定义一页。优先使用稳定的资源 ID，替换同名文件可修改原池，改名会创建新进度。标题可以是语言键或直接显示的文本。完整示例见[常规军需](https://github.com/buyun14/silences-turrets-reborn/blob/master/common/src/main/resources/data/silence_turrets/supply_pools/armory.json)。

```json
{
  "title": "工程补给",
  "price": 5,
  "pity": 10,
  "entries": [
    {"item":"silence_turrets:repair_supplies","count":3,"weight":95,"rarity":0,"buy":3},
    {"item":"silence_turrets:precision_components_2","weight":5,"rarity":2,"buy":28,"recycle":4}
  ]
}
```

- `price` 每抽 1–999 枚交易币，`pity` 1–10000 抽。可选 `requires` 填单个模组 ID，未安装时忽略该页。服主可执行 `/reload`。已打开的旧页面会拒绝按旧价格结算并刷新。
- `entries` 每页 1–6 个不同物品。数量 `count` 默认 1，不能超过物品堆叠上限或 64。权重 `weight` 为 0–100000。权重 0 的条目仅供直购或回收。稀有度 `rarity` 为 0、1、2，至少一项 2 档权重为正。保底抽只用 2 档权重计算。
- `buy` 是整组价格（0–9999），`recycle` 是单件返币数（0–64），省略或 0 表示禁用对应操作。禁用交易币、钻石和金锭作为条目。检查所有已启用池的最高单件回收价，芯片还要考虑原商店 1 币回收。直购价和单抽价都必须高于相应整组回收价值。物品不存在、缺少保底奖励或价格不合规时跳过该池。配方拆解、其他模组的交易与兑换链需整合包另行检查。
- 保底数据写入主世界的 `silence_turrets/supply_pity_v1.dat`。服务端记录玩家、奖池、操作、从零开始的行号、抽取序列和未出金次数。自动补给不调用商店。

## 可安装示例

将 [engineering 文件夹](https://github.com/buyun14/silences-turrets-reborn/tree/master/examples/p7/engineering) 整体放入测试世界的 `datapacks` 目录，确认 `datapacks/engineering/pack.mcmeta` 存在。在测试服执行 `/reload`，用 `/datapack list enabled` 查看启用状态，重新打开分类补给会多一页「工程补给」。该示例与上方 JSON 一致。停用示例后保留已有进度，重新以相同 ID 启用可继续累计。

## 开发回归

使用 JDK 25 和独立运行目录 `neoforge/build/p6-worlds`。执行 `./gradlew -I scripts/p6.gradle :neoforge:runClient`，首次启动完成辅助功能引导。分别在空 mods 目录和装有 Unbound 0.18.2 及其依赖的目录运行，确认分别加载 3 和 4 个池。测试会新建独立世界并临时替换内存中的首池，勿在常用存档运行。

检查三组 `P6 PASS`。服务端测试余额、空间、重放、直购、回收、回收价、旧报价拒绝、跨池保底和十连期间的多次保底。客户端通过终端按钮发出请求，跳过展示后核对只扣 40 枚。跨进程重登、双人隔离、真实数据包热重载和第三方经济系统需另测。

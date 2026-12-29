# 1.21.1 无人机升级与回退

本页适用于将 Minecraft 1.21.1 存档升级到 v0.5.1。P1 至 P7 的开发包可能同名，请比对 SHA-256。不要在同一实例混放不同阶段的包，也不要拿 1.21.1 的文件替换其他 Minecraft 版本。

## 升级前

1. 让玩家退出 FPV、停止交易与自动补给，召回正在跨维移动的无人机。记录代表玩家的无人机、芯片、货舱、交易币、基站库存与船体耐久。
2. 正常关闭服务器，复制整个实例或至少保存完整世界目录（含各维度、玩家数据、数据包和 serverconfig）、mods、config、启动参数和加载器版本。客户端另存 `config/silence-turrets-flight.properties` 和按键设置。核对备份文件大小与校验和，先在另一个端口从副本启动验证。
3. 在隔离副本中只替换 Turrets。NeoForge 和 Fabric 二选一，客户端和服务端使用对应的同一正式构建。保持已有飞船、能源、队伍等模组版本。新加入或移除这些模组应另做一次存档测试。

## 第一次启动

- 启动后检查物品、实体、数据包、网络注册和存档解码日志。旧版没有的基站选项使用默认值。按需把[示例](https://github.com/buyun14/silences-turrets-reborn/blob/master/examples/p7/silence_turrets-stations.properties)中的键合并到世界的 `serverconfig/silence_turrets-stations.properties`，保留原配置，重启生效。
- 开始时保持背包取料、自动兑换、战时抢修关闭。测试基站配对、供电、单架驻守与召回，再逐项授权。星际补给需要 Unbound。打开分类补给时检查服务端的 `Supply pools loaded`，用少量物品验证直购和回收。
- 重启核对物品、配件、无人机数量、补给格、配对、权限和个人保底。新数据包括主世界存档数据目录下的 `silence_turrets_drone_transit_v1.dat`、`silence_turrets_drone_stations_v1.dat`、`silence_turrets_supply_pity_v1.dat`。文件按需生成，尚未使用功能时可能不存在。
- 一旦发现丢物、重复实体、保底异常或无法登录，停止试用并保留日志与问题存档。通过新建测试世界不代表旧整合包存档已通过迁移验收。

## 回退

停服后把试用实例移到单独目录，恢复同一时间点的完整备份和原客户端模组配置。在隔离环境核对玩家背包、世界、无人机、飞船及登录情况，再恢复服务。回退会舍弃备份后的进度。不要只换回旧 JAR，也不要只覆盖保底或基站数据，玩家背包、实体和跨维迁移记录可能因此失去一致性。

## 操作资料

[无人机与 FPV](../manual/drones.md) · [基站与维修](../manual/drone-stations.md) · [军需终端](../manual/workstation-terminal.md) · [奖池数据包](supply-pools.md)

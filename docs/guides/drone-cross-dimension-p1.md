# 26.3 跨维度随行与船外编队测试

适用环境为 JDK 25、Gradle 9.9.0、NeoForge 26.3.0.119。实验存档由测试入口在独立的开发目录创建，不要在生产游戏实例运行。正式包不加载测试入口。

## 复测步骤

在项目根目录依次运行。第二条命令重新启动游戏，用第一条命令保存的检查点打开同一个世界。

```sh
gradle -PenableFabric=false -I scripts/p1.gradle :neoforge:runClient
gradle -PenableFabric=false -Pp1Resume -I scripts/p1.gradle :neoforge:runClient
```

飞船测试需在 `neoforge/build/p1-ship/mods` 中放入 Unbound 0.18.2 和 GeckoLib 5.5.7 的 26.3 NeoForge 包。首次进入如有辅助功能页，先进入主菜单。只认日志中的对应 PASS 行，单独构建成功不代表游戏测试通过。

```sh
gradle -PenableFabric=false -Pp1Ship -I scripts/p1.gradle :neoforge:runClient
```

## 覆盖场景

- 生成一组静默伴飞的三机蜂群和一架定点悬停的蜂鸟。玩家背包已满，三架蜂群成员各装一枚火力芯片，生命值分别为 9、10、11。测试直接向每架机的 12 个内部货格写入 64 个钻石，用来检查序列化，实际机型的可用格数以玩法配置为准。
- 进入下界时用 NeoForge 加入世界事件拒绝第二个成员。检查三个原始实体都在来源、目标没有已加入的副本，再解除拒绝。往返主世界和下界两次，每次比对机组 UUID、成员 UUID、编队编号、血量、命令、芯片和货物总数。驻守机回访时仍需保持原 UUID 和指令。
- 独立测试退出前将蜂群改为定点悬停，机主前往下界。重开存档后回到主世界，检查四架无人机、原有物资和第四次迁移的代次。日志依次出现 `P1 rollback OK`、`P1 round trips OK`、`P1 PASS standalone`、`P1 PASS restart`。
- 飞船测试生成真实 Unbound 飞船并让玩家登船，模拟横移 35 格、转向 90 度，检查无人机在船体碰撞箱外。随后提升飞船高度，由 Unbound 自己判定是否进入太空。

## 实测结果

纯 Turrets 通过拒绝第二架入场、重试、往返和跨进程读档。安装 Unbound 后复测，首次下界实体区块准备曾超过 40 刻，导致来源区块先卸载。加入有上限的续期后通过同一测试。另一次使用载人飞船直接传送到下界也通过了编队检查。

最终测试中，载人 swift 飞船在主世界 Y=430 触发 Unbound 原生离开地球流程。日志显示 `P1 PASS ship turn and passenger jump to ResourceKey[minecraft:dimension / unbound:solar_system]`。在太阳系检查三机身份、代次、耐久、货物和船外位置。此项使用脚本操纵真实游戏实体，未测人工驾驶手感、返回大气层、多人同时登船或独立服务器。Fabric 只验证构建。

## 存档与恢复边界

旧实体没有迁移代次时按 0 处理。每次交接先在目标维度加入整组，确认成功后写入主世界的 `silence_turrets:drone_transit_v1` 并移除来源。拒绝加入时撤销临时实体，保留原组。未加载的驻守机不持续申请区块。普通换维使用带超时的临时区块票，每 20 刻可续一次，最多续到第 180 刻，最后一张票还可存活 40 刻。未到达时会在原区块重新加载后继续尝试。

测试覆盖正常存盘和重新启动。不同维度的实体区块与 SavedData 分别写盘，尚未验证写入途中强制断电、进程崩溃或单独回滚某个维度。升级前请备份完整存档，回退时同时恢复对应版本与全部维度。

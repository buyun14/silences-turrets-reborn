# 信号基站验证记录 P2

玩家使用方法见[信号基站手册](../manual/drone-stations.md)。基线为 MC 26.3、NeoForge 26.3.0.119、JDK 25、Gradle 9.9.0。所有测试在隔离的开发副本运行，常规构建不包含实验入口。

## 纯 Turrets

```sh
gradle -PenableFabric=false -I scripts/p2.gradle :neoforge:runClient
gradle -PenableFabric=false -Pp2Resume -I scripts/p2.gradle :neoforge:runClient
```

第一条新建测试世界，保存后自动退出。第二条读取测试目录里的 p2-checkpoint.txt，用另一个客户端进程重开同一存档。首次启动若有辅助功能页，进入标题画面即可。检查对应的 P2 PASS 日志。

| 测试 | 检查项 |
| --- | --- |
| 燃料和 FE | 煤炭充入 8000 FE。中止 1000 FE 插入后仍为 8000，提交后为 9000。外部提取返回零 |
| 分权 | 默认拒绝，允许 signal 不开放 pilot，个人拒绝覆盖允许 |
| 跨维配对 | 主世界与下界安装模块，按机主身份建立可用通信路径 |
| 负载 | 2 架同区块驻守，已配对端点每 20 刻计费 27 FE。重叠站点不重复计费 |
| 断供 | 第一站耗尽后第二站接管，全部断供后查询实际区块票确认已释放 |
| 配额 | 分别将所有者配额和全服配额置零，确认拒绝请求、显示限额并停止加载计费 |
| 离线 | 使用另一名离线站主的授权，向调度器注入离线 30 分钟前一毫秒和到期时刻，检查停止续期。单独验证撤权 |
| 驻守 | 玩家在下界，主世界拾荒机收取 7 个钻石。备用站拆除时还掉落了通信模块，所以按物品类型核验钻石数 |
| 恢复 | 重启重建实际区块票，检查电量、配对与货舱。拆除基站后确认区块票释放、另一端解绑 |

## 可选模组

在 neoforge/build/p2-compat/mods 放入 Unbound 0.18.2、GeckoLib 5.5.7 和 Mekanism 26.3-10.8.0.homebaked。参数使用 Unbound 外层包中提取的 unbound_pack.jar。

```sh
gradle -PenableFabric=false -Pp2Compat=/path/to/unbound_pack.jar -I scripts/p2.gradle :neoforge:runClient
```

测试调用 Unbound 自带的测试成员接口，将同一 UUID 加入 Mekanism 信任名单。验证两种权限合并、个人拒绝优先、撤销信任后保留队伍权限、踢出队伍后不再授权。检查日志中有 `P2 PASS Unbound and Mekanism grants, deny, remove trust, leave team`。

## 边界

测试使用集成服务器，直接驱动服务端逻辑和能量接口。未覆盖真实多玩家争抢时的公平性、物理电缆连接、独立服务器长时间离线或 Fabric 游戏运行。离线时限按墙钟计算，暂停服务器不会继续执行任务。P2 只提供跨维通信路径判定，未开启跨维度图传。

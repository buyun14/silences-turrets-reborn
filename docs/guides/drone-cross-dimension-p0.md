# 无人机跨维度验证 P0

适用基线为 MC 26.3、NeoForge 26.3.0.119、Turrets 0.5.0-alpha.1、JDK 25 和 Gradle 9.9.0。所有场景都使用新建的开发世界。普通构建不加载实验源码，玩家版功能保持原状。

## 主世界操控下界蜂鸟

1. 在主世界生成一架普通蜂鸟，检查它仍在机主附近，调用现有遥控入口接入，断开并回收，确认机组记录清空。
2. 在下界 (0, 0) 区块高度 180 建造 16×8×16 测试室。服务端保留机主在主世界，创建独立实验蜂鸟，绑定发送者、会话和递增输入序号。实验机沿用 Flight.step 和实体碰撞，使用脚本输入前进、转向 90°、继续前进。
3. 每两个服务端刻向机主单播一次方块快照和姿态。客户端把最近一次快照投影到 96×54 的 HUD，检查机主世界和相机归属、两个方向的位移及画面变化。结束后清空缓存、移除实验机、释放强加载并检查本体视角。

双客户端实测中，机主收到 80 帧、执行 77 次绘制。Z 从 4.50 增至 7.57，转向后 X 从 8.50 降至 5.43。旁观客户端在线 218 个客户端刻，没有收到私有帧。两端 Gradle 任务均成功退出。单客户端独立复测收到 79 帧。帧数随启动和调度变化，不能据此推断帧率或公网延迟。

每帧固定 2,076 字节有效载荷，在 20 TPS 下约 20.3 KiB/s。仅适用于测试室。正式远端场景还需增量更新、区块订阅、实体和光照同步、真实键鼠输入、完整预测与重连。机主使用集成服务器内存连接，旁观者使用回环 TCP，尚未验证独立服务器上的远程驾驶。

## 两处回收逻辑

首次实验仅替换了 CompanionDroneEntity.tick，输入确认到 11 后实验机被回收。CompanionDroneManager.tickLevel 也会每 10 刻检查机主维度。实验版把临时机组从普通登记表移出，结束时自行销毁。正式实现需要让实体、机组管理器和玩家换维事件共同读取任务与迁移状态，保留普通失联回收。不能直接沿用实验版的移出登记方式。

## 复测

在独立工作副本运行，先确保 NeoForge 的开发资源已经准备好。首次启动如有辅助功能页面，完成引导后进入标题画面。测试自动建档并退出。只在实验时传入初始化脚本。

```sh
gradle -PenableFabric=false :common:flightReplay :neoforge:build
gradle -PenableFabric=false -I scripts/p0.gradle :neoforge:runClient
```

双客户端验证使用空闲的本机端口。运行第一条后，等日志出现 `P0 loopback ready`，在第二个终端运行第二条。仅临时测试世界在等待开发访客时使用离线模式，监听 127.0.0.1，访客就绪即恢复身份验证。请在隔离环境运行。

```sh
gradle -PenableFabric=false -I scripts/p0.gradle -Pp0Port=37629 :neoforge:runClient
gradle -PenableFabric=false -I scripts/p0.gradle -Pp0Port=37629 :neoforge:runP0Observer
```

同时检查机主日志的 `P0 PASS` 和 `ticket released`，以及访客的 `observer ready` 和 `no private frames`。普通构建的主包与源码包已检查，无实验类。

## Unbound 0.18.2

从本地 Unbound 包的 META-INF/jarjar 提取 unbound_pack.jar。JDK 25 直接执行以下探针，参数均指向同一内层包。

```sh
java -cp /path/to/unbound_pack.jar scripts/UnboundProbe.java /path/to/unbound_pack.jar
```

已校验到达回调、卫星查询、维修判定与执行、鱼雷拦截的方法签名。实际调用 MK1 至 MK4 的 SatPlan，验证负坐标、部署前、首行、末行解锁与边界外。覆盖按扫描进度变化，应使用 Math.floorDiv(方块坐标, plan.span()) 转换两轴，再调用 covers。覆盖判定之外还需验证卫星归属和队伍授权。

ShipUpkeep.repair 会自行消耗非创造玩家的材料，调用前需检查 repairs。常规维修和残骸恢复应分开处理，避免后勤层再次扣料。鱼雷由 Torpedoes 私有集合维护，shoot 为包内方法。优先申请上游公开拦截接口，未接入时不宣称支持鱼雷拦截。

### 加载模组后的实测

将 Unbound 0.18.2 外层包和 GeckoLib 5.5.7 NeoForge 包放入 `neoforge/build/p0-unbound/mods`，编译参数指向提取的内层包。单独运行此项，不与双客户端选项混用。

```sh
gradle -PenableFabric=false -I scripts/p0.gradle -Pp0Unbound=/path/to/unbound_pack.jar :neoforge:runClient
```

实测得到 `P0 Unbound OK` 和 `P0 PASS frames=78 renders=57 body=overworld`。在同一个测试世界中完成了以下检查。

- 用无驾驶员的测试船调用真实 TravelHooks.ship，收到 ENTER_WORLD 回调，源为下界，目标为主世界。P1 仍需驾驶实船跨越高度边界，确认抵达时机、驾驶员身份和新旧实体映射。
- 写入临时卫星，再用 GpsData.find 读取并检查负坐标覆盖。未执行火箭部署流程。
- 针对测试船实际调用维修接口，船体板 unbound:hull_plate 增加耐久，船架 unbound:ship_frame 清除残骸状态。创造模式未验证消耗、库存事务和多人竞争。
- 调用 Torpedoes.launch 后观察到一枚在飞鱼雷。没有调用非公开方法，未验证命中和拦截。

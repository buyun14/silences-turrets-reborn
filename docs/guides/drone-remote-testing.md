# 跨维度遥控回归（26.3，P3 第一阶段）

在仓库根目录使用 JDK 25 执行 `./gradlew -I scripts/p3.gradle :neoforge:runClient`。测试入口只在指定初始化脚本时加载，在 neoforge/build/p3-worlds 下新建独立世界。需要图形环境，首次启动出现辅助功能引导时先进入标题页。

1. 在主世界区块边缘布置驻守机，机主进入下界并配对两端基站。测试通过服务端接口发起遥控，客户端按正常流程发送飞行输入。
2. 检查玩家仍在下界，镜头实体及可读取的基站方块位于独立的主世界场景。模拟按住前进键 24 个客户端刻，要求载机跨过区块边界，场景有已渲染区段。服务器放置钻石块后，客户端应收到新区块内容。
3. 遥控约 155 个服务端刻后检查飞行步数及已确认输入序号均超过 110。单看画面更新会漏掉无人机移出模拟区后停止飞行的问题。
4. 切断下界端供电，确认镜头恢复，再供电重连并手动断开。日志应有 `P3 PASS power loss and restored camera` 和构建成功提示。

可在测试目录的 mods 文件夹中加入 Unbound、GeckoLib 和 Mekanism 重跑。此场景验证共存下的原版维度通信，不涉及飞船、卫星或星球降落。图传预算按单路区块原始数据计，未包含遥测、标记或协议开销。独立服务器的实测带宽、高延迟及多人并发、光影兼容性和 Fabric 客户端仍需验证。

## Unbound 中继与侦察回归（P3b）

使用独立运行目录 `neoforge/build/p3b-worlds`。在 mods 下安装 Unbound 0.18.2、GeckoLib 5.5.7 和兼容的 Mekanism。给 `p3Unbound` 传入该版本内含的 unbound_pack.jar 作为测试编译依赖。普通构建不需要这个文件。

```powershell
./gradlew -I scripts/p3b.gradle "-Pp3Unbound=E:\ProjectCollection\2026_12\unbound\tools\unbound_pack.jar" :neoforge:runClient
```

- 使用真实 GpsData 写入测试卫星，验证部署前、测绘后、越界和非机主判定。移除目标端基站，改由主世界卫星和下界单站配合，复测飞行、断电和重连。
- 移动到太阳系地球上方，生成飞船并让玩家驾驶。无模块时拒绝轨道中继，在货舱放入模块后核对投影，远离地球后失效。等太阳系区块进入模拟状态再生成随行机。跨维立即生成的实体可能尚未进入服务器可查询的实体列表。
- 清空目标附近的卫星覆盖，拒绝范围外的航点和重复派遣，派往 (16, -16)。验证目标世界有且只有原 UUID 的探险机。恢复地面卫星并取出舰载模块，确认卫星能维持驻守。移走卫星后检查原机返回太阳系并恢复跟随，主世界不留副本。
- 检查日志中出现 `P3b PASS dispatch`、`P3b PASS satellite handoff`、`P3b PASS scout returned`。测试通过游戏内服务端方法派遣，尚未验证生存玩家的锁定行星、背包已满时的回收重试及跨进程重启。

不安装 Unbound 时，仍用上面的 p3.gradle 测试双端基站。

## 无人机攻击特效

26.3 NeoForge 开发环境可用 `-I scripts/effects.gradle :neoforge:runClient` 在独立测试存档查看效果。测试挂载在 `neoforge/src/effects`，不会进入发行包。

测试会固定视角并分行展示棱镜蓄能、护航光迹、宙斯盾拦截、极寒喷雾与实体弹丸。检查客户端日志出现 `FX PASS`，确认收到不同攻击类型、识别弹丸来源并清除过期效果。此测试直接触发视觉事件，不验证实际伤害或敌舰 AI。

## 舰队护航与接管（P4）

使用与 P3b 相同的依赖版本，放入 `neoforge/build/p4-worlds/mods`。单独执行以下测试。

```powershell
./gradlew -I scripts/p4.gradle "-Pp3Unbound=E:\ProjectCollection\2026_12\unbound\tools\unbound_pack.jar" :neoforge:runClient
```

1. 在太阳系驾驶飞船，向地球派出探险机，读取首份雷达报告并接入地表 FPV。模拟按住前进，检查无人机位置变化及 Unbound 的飞船输入。
2. 测试在服务端直接设置船体耐久。75% 时客户端应收到受损通知，仍在 FPV。25% 时应退出，摄像机回到玩家，禁止在危急状态再次接入，探险机保持悬停。
3. 恢复船体，调用 Unbound 发射一枚掠夺舰鱼雷，检查宙斯盾防御后计数器 `shot=1`。瞄准掠夺舰并调用集火方法，验证攻击降低船体耐久。使它瘫痪，再加入一艘普通飞船，验证护航逻辑停止射击。
4. 将同一掠夺舰依次移到驾驶员前方 120、144、172 格。检查 120 格可标记、突击机远距伤害衰减，144 格蜂鸟超距而棱镜机仍能命中，172 格两者均超距。检查静默伴飞、关闭护航，以及母舰中心 21 格处的鱼雷拦截。测试会预加载靶场区块，实战不为射击强加载区块。
5. 检查日志中的 `P4 PASS` 和 Gradle 构建结果。战斗检查直接调用服务端护航逻辑，未模拟多人长时间交火、自动驾驶航线中断或真实网络延迟。船体伤害不用于推断攻击者，玩家受袭反击见下节。

测试使用 NeoForge 集成服务器和图形客户端。无需 Unbound 的双端基站回归仍使用 p3.gradle。

## 双客户端交战回归（P4b）

只在独立测试目录运行。脚本在本机回环地址开放临时测试端口，允许第二个开发客户端连接。测试玩家进入后恢复认证。请勿使用正式存档。两个运行目录为 `neoforge/build/p4b-host` 和 `neoforge/build/p4b-guest`。

先运行第一条，在日志显示 `P4b loopback ready` 后，在另一终端使用相同的空闲端口运行第二条。

```powershell
./gradlew -I scripts/p4b.gradle -Pp4bPort=35871 :neoforge:runClient
./gradlew -I scripts/p4b.gradle -Pp4bPort=35871 :neoforge:runP4bGuest
```

主机在新建生存世界中使用服务端伤害调用模拟玩家近战。测试覆盖双方默认中立、设备免疫、机主受伤后的炮塔与无人机反击、切换队伍、关闭 PvP、静默伴飞、停火和反击超时。最后在测试世界临时切换内存配置，测试设备受击开关。检查主机日志中 `P4b PASS` 各项和两个 Gradle 进程的退出结果。

Unbound 和 Mekanism 关系使用[基站兼容测试](drone-station-testing.md)的 p2Compat 场景，检查 `P4b PASS Unbound and Mekanism protection`。这项测试使用模拟队友身份，独立于双客户端原版队伍回归。

## 医疗机与后勤（P5）

将与 P3b 相同版本的依赖放入 `neoforge/build/p5-worlds/mods`，运行以下命令创建独立测试世界。

```powershell
./gradlew -I scripts/p5.gradle "-Pp3Unbound=E:\ProjectCollection\2026_12\unbound\tools\unbound_pack.jar" :neoforge:runClient
```

检查日志中三组 `P5 PASS`。测试使用实际 Unbound 飞船和货舱，服务端直接调用维修逻辑，模拟基站运行与配对连接状态，覆盖双机冷却、轻伤免费、船舱、背包授权、自动兑换、跨维成品优先、离座救援、断链、禁用救援、原装零件、恢复后继续维修、保留量、旧库存快照拒扣和退款。检查日志中物资扣除与船体变化一致。

手工复测建议用生存模式操作装卸、跨服重启前后检查库存和个人设置。用第二名玩家测试单独授予 signal 时不能取走补给，再授予 supply 后才能使用。开启 field 后让怪物击伤另一架无人机，确认战时抢修消耗物资，脱战后只触发免费自愈。

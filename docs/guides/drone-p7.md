# 26.3 独立服双人回归（P7）

基线为 Turrets 0.5.0-alpha.1、Minecraft 26.3、JDK 25、Gradle 9.9.0。正式构建和运行测试使用不同的工作目录。此次测试使用开发环境启动，两个交付 JAR 只做构建和内容校验。升级前请阅读[迁移与回退](drone-upgrade.md)。

## 验收边界

| 环境 | 本轮验证 |
| --- | --- |
| NeoForge 纯 Turrets | 构建、飞行回放、独立服双人跨维、双人重登 |
| NeoForge + Mekanism | 独立服启动，示例数据包启用后共 4 池 |
| NeoForge + Unbound、GeckoLib | 独立服启动，示例数据包启用后共 5 池，含星际池 |
| NeoForge + 上述全部依赖 | 双人独立服跨维、断流与重登 |
| Fabric Loader 0.20.1 + Fabric API 0.169.4+26.3 | 构建、客户端与内置服军需回归。独立服测试目录无 EULA 记录，未进入世界 |

Fabric 首次离线启动未找到 Loom 要求的旧索引。复测使用同一 Minecraft 26.3 已缓存的 NeoForm 资源目录和索引 34，仅在临时启动配置中指定该路径。无音频设备，未验证声音。未对 JEI、TheAbyss 和完整整合包做本轮双人回归。此前阶段的[医疗与救援](drone-remote-testing.md)、[基站](drone-station-testing.md)和[迁移](drone-cross-dimension-p1.md)记录另列。

NeoForge 和 Fabric 的 JAR 分别包含 249 和 248 个模组类，与各自的编译输出清单一致，未打入测试入口。两份 JAR 的 SHA-256 均与 P6 相同，P7 只补测试、示例和交付资料。单项兼容测试是服务端启动与数据包检查，没有单独验证每一项联动玩法。

## Alpha 1 发布前补测

合入防御战扩展接口和可选 Fzzy Config 后，分别在 NeoForge 与 Fabric 启动客户端并新建世界。两端测试均从战术终端打开 Fzzy 的 ConfigScreen，读取 2.5 倍水平灵敏度、水平反转、450 毫秒长按和关闭动画的配置，完成十连并核对余额。未安装 Fzzy 的 NeoForge 客户端也通过军需回归。

- NeoForge 使用 Fzzy Config 0.7.7+fix3+26.3+neoforge 和 KotlinLangForge 2.20.2。自动化测试目录关闭 NeoForge 启动警告页，以免旧版 logoFile 元数据提示挡住标题页。
- Fabric 使用 Fzzy Config 0.7.7+fix3+26.3 和 Fabric Language Kotlin 1.14.4。
- P7 双人结果来自合并前的构建。尚未用 FusionWorld 实际触发增援、捕获和清场，也未自动化验证在设置界面逐项修改并保存。

## 覆盖范围

- NeoForge 26.3.0.119 的独立服务端和两名客户端分别运行在三个 JVM 中。纯 Turrets 与 Unbound 0.18.2、GeckoLib 5.5.7、Mekanism 10.8.0.homebaked 组合各跑一轮。驾驶员在下界，观察者和驻守机在主世界。
- 服务端通过商店处理函数验证跨账号报价拒绝，驾驶员单抽，观察者直购。验证只有信号权不能取料，授予补给权后可用本地站，拒绝后立即失效。配对两端各存入 7 份物资，记录玩家余额和保底。
- 跨维接管使用实际客户端输入和 TCP 图传。驾驶端在远端场景模拟前进 24 个客户端刻，检测区段渲染、位移和视角恢复。观察者未获得遥控会话。
- 只有驾驶员经过本机回环链路，普通阶段不增加延迟，固定延迟阶段每方向增加 75 ms，抖动阶段每方向随机增加 50–100 ms 并保持 TCP 顺序，同时把服务器目标速率从 20 降至 10 TPS。恢复 20 TPS 后暂停双向转发约 1 秒和 4 秒。测试验证短断流出现保护状态且恢复输入确认，长断流结束会话并在原维度驻守。
- 第二次完整启动读取相同存档，两人重新登录。核对驾驶员 UUID、交易币和保底，观察者 62 币且保底为零。核对两站库存、配对与自动兑换偏好，并重新执行授权测试。

## 运行采样

下表记录服务端输入确认序号和飞行平滑步长，序号随客户端调度变化，不能换算为实际 RTT。抖动期间 10 TPS 是主动设置的速率，不等同于服务器 CPU 过载。

| 场景 | 普通 | 增加 150 ms | 抖动与 10 TPS | 短断流恢复 | 远端相机帧数 |
| --- | --- | --- | --- | --- | --- |
| 纯 Turrets | 59 / 50.2 ms | 118 / 49.6 ms | 179 / 100.2 ms | 269 / 49.9 ms | 335 |
| 三模组组合 | 59 / 50.6 ms | 117 / 50.4 ms | 180 / 100.0 ms | 270 / 50.0 ms | 337 |

实际帧数为客户端刻回调中的相机命中次数。未测公网丢包、第三方代理、光影、长期并发、全套存档升级与异常断电。无人机离开本地维度后的长断流保护为原地驻守，和本地机体返航不同。

## 复跑 NeoForge

在全新的 Linux 工作副本准备 JDK 25、Gradle、Python 3 和 xvfb-run。仅在隔离环境使用，脚本创建离线身份的本机测试服，保留白名单，只绑定 IPv4 回环地址。运行目录中已有世界或服务器配置时会拒绝覆盖。不要将端口转发到外部网络。

```bash
GRADLE=/path/to/gradle bash scripts/p7.sh 36471
```

需要连续两个空闲端口。第一个用于测试服和观察者，第二个用于驾驶员。检查两轮服务端和四份客户端日志均成功退出，且输出 `P7 PASS`。如需测试组合，在另一份新副本的 `neoforge/build/p7-server/mods`、`p7-Pilot/mods`、`p7-Observer/mods` 放入相同依赖。存档写入慢时留足关服时间。

## 单项兼容测试

在新的工作副本中把待测依赖单独放在 `neoforge/build/p7-server/mods`，把示例目录复制到 `neoforge/build/p7-server/p7-world/datapacks/engineering`。在同一运行目录的 `server.properties` 设置 `server-ip=127.0.0.1`、`server-port=36531`、`white-list=true` 和 `level-name=p7-world`。启动后测试入口会检查工程池、星际池条件和总数，自动关服。检查 `P7 PASS example and optional pools`。

```bash
gradle -PenableFabric=false -I scripts/p7.gradle -Pp7Pilot=36532 -Pp7Observer=36531 -Pp7Phase=3 :neoforge:runServer
```

## 复跑 Fabric 内置服务器

使用另一份临时源码副本，脚本只改动新建目录。使用 Python 3.12+、JDK 25 和可用的 26.3 游戏资源。以下归档只需构建输入，不包含任何运行目录。不要从带临时入口的副本打发布包。

```bash
tar -cf sources.tar build.gradle settings.gradle gradle.properties gradle common/src common/build.gradle neoforge/src neoforge/build.gradle fabric/src fabric/build.gradle scripts
python3 scripts/p7-fabric.py fabric-test sources.tar
cd fabric-test
xvfb-run -a gradle -PenableFabric=true :fabric:runClient
```

通过 Fabric 事件复用[军需回归](supply-pools.md)。验证建档、基础池、回收、直购、独立保底、客户端十连和跳过展示。该场景不验证 Fabric 双人跨维遥控。

# 原版僵尸素材、行为参考与离线复现

> 最新已在原18张图集上增加两套持旗死亡，当前20张；死亡画布320×220、锚点(200,175)。详见[双关卡与解锁讲解](双关卡与植物解锁讲解.md)。下文保留最初18张图集的构成说明。

查阅和接入日期：2026-10-30。原版角色美术与动画来自PopCap《Plants vs. Zombies》。本轮使用公开拆分素材生成状态图集，游戏运行无需联网。

## 网上核对的来源

- [原版拆分素材公开镜像](https://github.com/FregD156/PvZ_Assets/tree/main/reanim)：本轮使用Zombie.reanim、Zombie_flagpole.reanim和相关PNG部件。
- [完整路障Zombie_cone1.png](https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_cone1.png)、[折弯受损Zombie_cone2.png](https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_cone2.png)、[重度破损Zombie_cone3.png](https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_cone3.png)。
- [左上臂断口Zombie_outerarm_upper2.png](https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_outerarm_upper2.png)：原版左臂断口轮廓。
- [公开反编译实现Zombie.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp)：参考SetupReanimForLostArm、TakeHelmDamage、UpdateAnimSpeed和UpdateZombieWalking，核对状态替换与地面运动的关系。
- [原版拆分素材清单](https://www.spriters-resource.com/pc_computer/plantsvszombies/asset/29115/)：用于交叉核对文件名称；实际接入文件取自上述GitHub镜像。

本项目数值仍为身体100、路障护甲140、平均速度13等课设规则；只参考原版状态与动作，未改成原版难度或完整游戏。公开反编译项目是行为参考，不是官方开发文档，其C++实现未加入运行项目。

## 随项目交付什么

- tools/zombie-reference：44个原版PNG/骨骼数据文件，共约0.8MB，用于离线复现。
- tools/zombie-reference-sha256.json：各原始文件SHA-256校验值。
- tools/BakeZombieSprites.java：本项目的JDK开发工具，解析轨道、应用位置/旋转/缩放并生成完整帧。
- resources/graphics/Zombies/Original：18张PNG图集和motion.properties，游戏实际读取这些已生成文件。
- docs/原版状态与行走讲解.md：本轮状态切换、走路和类职责讲解。

18张图集包括14个完整角色状态及4个掉落部件：普通/旗帜各有行走、啃食、断左臂行走、断左臂啃食；路障有三种帽子状态的行走/啃食；另有左前臂和最终破帽的行走/啃食部件。

完整帧为166×160，脚底锚点(107,155)。旧GIF仍用于部分已有资源与倒地动画，采用各自画布和锚点。两者映射至同一草坪地面，不能按各自包围框重新拉伸。

## 离线重新生成

正常演示只运行run.cmd，不需要本节。若要查看或修改烘焙工具，在内层项目目录使用JDK17+执行：

~~~powershell
java tools\BakeZombieSprites.java tools\zombie-reference resources\graphics\Zombies\Original
.\build.cmd
~~~

工具生成PNG和属性文件；预览保存在out/native-zombie-preview.png，不需要第三方库或图片编辑器。原始输入目录不修改。

motion.properties记录图集尺寸、帧数、地面轨道和周期位移。WalkMotion中的同一条曲线用于模型移动。行走每周期64个采样帧、啃食48帧；这些帧完整保留原版部件，不在运行时裁空身体。

原素材与生成文件均随项目交付，IDE或脚本通过类路径读取；不访问用户桌面素材路径，也不在运行时下载图片。

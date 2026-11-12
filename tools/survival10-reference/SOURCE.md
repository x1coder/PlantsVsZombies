# 十天生存参考素材

日期：2026-11-02。游戏离线读取resources，不在运行时访问桌面、不联网、不解析reanim或使用OGG库。

原件来自公开原作素材镜像 https://github.com/FregD156/PvZ_Assets/tree/main ：

- reanim/Cornpult.reanim 与所有Cornpult_*.png。
- reanim/Melonpult.reanim 与所有Melonpult_*.png。
- reanim/Zombie_zamboni.reanim、Zombie_zamboni_*.png、Zombie_zambonidriver_*.png。
- 共用的Cabbagepult_basket.png、Cabbagepult_basket_overlay.png。
- 共用普通僵尸头/下颌来自原有tools/zombie-reference；豌豆叶片来自原有tools/plant-reference。
- sounds/throw.ogg、kernelpult.ogg、kernelpult2.ogg、butter.ogg、melonimpact.ogg、melonimpact2.ogg、zamboni.ogg。bonk.ogg仅留参考，没有拿它替代玉米命中声。

本目录保留原件。下载清单downloads.txt与FetchSurvivalReference.java仅用于开发，可并发读取公开文件，正常游戏无需这些工具。

原始规范参考社区代码重建，不是官方发布源码：

- 原有tools/survival-reference/Plant.cpp、Projectile.cpp、Zombie.cpp来自 https://github.com/Patoke/re-plants-vs-zombies/tree/main/Lawn 。
- 本目录TodFoley.cpp来自 https://github.com/Patoke/re-plants-vs-zombies/blob/main/Sexy.TodLib/TodFoley.cpp 。

核对FOLEY_THROW为throw/throw2，FOLEY_KERNEL_SPLAT为kernelpult/kernelpult2，BUTTER为butter，MELONIMPACT为melonimpact/2，ZAMBONI为zamboni，SQUISH为chomp/chomp2。本项目取各映射中的一段原声，分别转成lobthrow/kernelhit/butterhit/melonhit/zamboni/crush PCM16 WAV；crush复用原有chomp PCM，事件与啃食分开。

用户原件来自`D:/桌面/植物大战僵尸素材/各项目素材/植物大战僵尸/graphics/Zombies/Zomboni/`：1.gif、ice.png、ice_cap.png原样复制到项目同名目录。

生成8组原骨骼图集、两张投手肖像和15组黑橄榄球完整状态：

```powershell
java tools/BakeZombieSprites.java --survival10 tools/zombie-reference tools/survival10-reference resources/graphics/Actors10
java tools/BakeSurvivalCards.java
```

运行图集保留统一脚底锚点。黑橄榄球基于已修好的football完整图集，只改变红色装备像素为黑色，不删除任何身体或透明度；肩部不能代替整件球衣。血量按用户指定头盔1400×4=5600、本体270×4=1080。两档受损车辆使用原作对应damage1/2部件；玉米黄油状态使用原黄油部件。

两张新卡片使用原有seeds.png普通种子袋底板与新生成的投手肖像离线合成。新运行资源均随项目交付。开发工具用JDK自带XML/ImageIO，音频转换使用已有NVorbis脚本，Java游戏没有第三方运行依赖。

原件和本轮运行文件校验见sha256.json。普通/黑橄榄球断臂图集的alpha逐像素相同，已加入检查。后续冰车与投手校准新增原粒子部件/音频和共享连接点，详见[本轮记录](../zamboni-polish-reference/SOURCE.md)。关卡数量、四倍黑橄榄球、时间节奏和混编为课程设计；粒子以原始PNG在Java2D实现，不是完整原作粒子引擎。素材与音频归原权利人所有。

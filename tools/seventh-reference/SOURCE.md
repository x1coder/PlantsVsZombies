# 第七关原版规则与素材来源

接入日期：2026-11-01。美术与声音归原权利人所有；游戏离线读取resources，不读取桌面或本目录。

用户素材原样复制：Plants/Chomper/1.gif、Plants/Repeater/1.gif、Cards/card_chomper.png；Cards/card_repeaterpea.png在运行目录命名为card_repeater.png。audio/newspaper_rarrgh2.ogg转换为paperrage.wav。

为保持头盔、报纸、身体、断臂和死亡的画布一致，从原作素材公开镜像下载骨骼与部件：

- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_football.reanim
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_paper.reanim
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Chomper.reanim
- 同目录对应Zombie_football_*.png、Zombie_paper_*.png、Chomper_*.png和Zombie_pupils.png。

所有原件保留在本目录。共用的普通僵尸部件继续使用tools/zombie-reference。离线生成36张完整动画图集（增加断臂惊讶）、角色各自的_ground位移曲线与seventh.properties：

```powershell
java tools/BakeZombieSprites.java --seventh tools/zombie-reference tools/seventh-reference resources/graphics/Actors7
```

包括三阶段头盔/报纸、失去护甲后的身体破损与断臂、站立、啃食、运动服/西装死亡、读报惊讶、以及大嘴花待机/咬合/咀嚼/吞咽。掉臂使用各自原版袖子/红手套部件。运行不解析reanim、不执行开发工具。

声音：sounds/bigchomp.ogg、newspaper_rip.ogg、paper.ogg来自同一公开镜像，使用tools/Convert-Gulp.ps1转成bigchomp.wav、paperrip.wav、paperhit.wav；原作newspaper_rarrgh2为愤怒声。四段PCM文件另在tools/audio-reference保留，Convert-Audio.ps1可离线复制。

机制核对来自社区原PC游戏源码重建，并非官方发布的源码：

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp ：CHOMPER 150/750厘秒；UpdateChomper 70厘秒咬合、4000厘秒消化，吞掉普通可吞目标而不扣护甲；REPEATER 200/750厘秒、两颗20伤害，额外25厘秒发射节拍。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp ：橄榄球1400头盔+270本体；报纸150盾+270本体，破报后anim_gasp、NEWSPAPER_RIP，再NEWSPAPER_RARRGH和快速行走；报纸作为盾牌不传递寒冷，伤害溢出打到身体时可以受寒。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Sexy.TodLib/TodFoley.cpp ：BIGCHOMP、NEWSPAPER_RIP、NEWSPAPER_RARRGH、PAPER声音映射。

主菜单对照检索：https://steamcommunity.com/sharedfiles/filedetails/?id=2516985159 。使用用户MainMenu.png石碑表面的原有斑驳和明暗，StoneSurface在真实轮廓上绘制厚度、边缘和字的凹刻阴影；不在按钮中央覆盖平滑纯色面。四个入口仍沿用既有原作按钮轮廓。

简化范围：新增护甲、价格、消化时间、双发节奏按原版关键规则实现；移动速度换算到本项目节奏（普通13、橄榄球32、愤怒42），原有普通/路障生命保持课程版数值。没有本项目尚未实现的巨人/BOSS吞咬分支。掉臂、掉盔等粒子轨迹由Java2D绘制，不是原作完整粒子引擎。关卡与同时奖励两卡是本项目的设计。

本次再次核对Zombie.cpp的SetupReanimForLostArm：读报僵尸断臂时同时隐藏Zombie_paper_hands和Zombie_paper_leftarm_lower，使用LEFTARM_UPPER2断袖；保留hands2另一只手。已更新失去报纸后的走路、啃食、惊讶和死亡图集，增加paper-gasp-lost。

后续修复橄榄球断臂图集：原Zombie_football.reanim中的upperbody、upperbody2、upperbody3是独立的完整球衣与肩部轨道，不是三张可互换的完整躯干。删除错误的整躯干替换，保留原轨道；只对左臂使用断袖替换及前臂/手掌隐藏。断臂走路、啃食、重伤和死亡已重新生成，并更新运行图集SHA-256。原素材文件没有修改。

当前八关奖励分开：第六关大嘴花，第七关双发，第八关奖杯；这仍为课程关卡设计。原件和运行资源共128条SHA-256见sha256.json；tree.json只用于开发时核对公开镜像文件路径。

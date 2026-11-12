# 第六关素材与规则来源

日期：2026-11-01。本目录为开发参考，运行只读取resources，无需网络或外部解码库。

用户素材目录中的Plants/SnowPea/1.gif、Cards/card_snowpea.png原样复制；audio/frozen.ogg保留原件，用tools/Convert-Gulp.ps1转为resources/audio/frozen.wav。

公开原作素材镜像补充：

- https://github.com/FregD156/PvZ_Assets/blob/main/images/ProjectileSnowPea.png → resources/graphics/Plants/IcePea.png
- https://github.com/FregD156/PvZ_Assets/blob/main/sounds/snow_pea_sparkles.ogg → iceshoot.wav
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_screendoor2.png
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_screendoor3.png

完整铁门Zombie_screendoor1.png、握门手臂和Zombie.reanim取自已经打包的tools/zombie-reference。开发阶段烘焙9张图集：

PB10.gif、PB11.gif仅是用户素材中的排错对照样本，没有用于游戏冰弹；冰弹明确使用原作ProjectileSnowPea.png。

```powershell
java tools/BakeZombieSprites.java --door tools/zombie-reference resources/graphics/Zombies/ScreenDoor resources/graphics/Zombies/ScreenDoor
```

包括三种破损的行走/啃食6张、站立待机1张、独立掉门2张。身体、握门的手和铁门共用骨骼，不在普通图片前覆盖固定门板。所有图集已交付，不需要用户重新生成。

规则、声音核对来自社区原PC版源码重建，并非PopCap官方发布的源码：

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp ：SEED_SNOWPEA价格175、750厘秒冷却、射击间隔150厘秒，发射追加FOLEY_SNOW_PEA_SPARKLES。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp ：门1100耐久、身体270；GetShieldDamageIndex有两档破损；ApplyChill(false)为1000厘秒，第一次受寒播放FOLEY_FROZEN，刷新不重复播放；门伤害处理不施加寒冷，溢出身体伤害可施加寒冷。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Projectile.cpp ：冰豌豆20伤害、DAMAGE_FREEZE、金属命中及原作蓝色子弹。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Sexy.TodLib/TodFoley.cpp ：对应冰晶、受寒声音。

草坪对照检索到原PC版1-1截图：https://charlieharrison2013gad.blogspot.com/2015/05/ba6-research-plants-vs-zombies.html 。实际使用的仍是此前交付的原版sod1row、sod3row颜色与透明遮罩，保留原始草叶形状、细微抗锯齿和轻接地阴影，不重新生成波浪轮廓。完整草坪仍用用户map0.jpg。

本项目为简化版，沿用既有阳光、普通僵尸生命、行走与啃食节奏。寒冰的移动/啃食减速比例、时间、门盾阻挡、破损、原作声音和美术已实现；冰碎粒子和掉门轨迹由Java2D绘制，非原作完整粒子系统。原素材版权归原权利人。SHA-256见sha256.json。

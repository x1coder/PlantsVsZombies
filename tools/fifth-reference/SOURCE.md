# 第五关：坚果与铁桶的素材和规则来源

接入日期：2026-11-01。游戏离线读取resources，不读取此目录或桌面素材。

用户提供的graphics目录中，Plants/WallNut/1.gif、Wallnut_cracked1.gif、Wallnut_cracked2.gif及Cards/card_wallnut.png原样复制到resources/graphics对应目录。完整、受损、重度受损使用同一套原版动画。

铁桶三张原图来自公开原作素材镜像：

- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_bucket1.png
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_bucket2.png
- https://github.com/FregD156/PvZ_Assets/blob/main/reanim/Zombie_bucket3.png

身体骨骼和已有部件来自tools/zombie-reference。以下命令烘焙9张完整动作或脱落部件图集，已经打包交付，运行无需烘焙工具：

```powershell
java tools/BakeZombieSprites.java --bucket tools/zombie-reference tools/fifth-reference resources/graphics/Zombies/Bucket
```

shieldhit.ogg复制自用户graphics/audio目录，由tools/Convert-Gulp.ps1离线解码为resources/audio/metalhit.wav；同一PCM文件保存在tools/audio-reference，Convert-Audio.ps1也可以复制它。

规则参考社区对原PC游戏的源码重建（不是PopCap官方发布的源码）：

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp ：坚果50阳光、30秒冷却、4000生命，两个破损阶段，不攻击。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp ：铁桶1100护甲，本体270生命；先扣护甲，破甲后溢出伤害扣身体，累计350/700伤害换受损桶，1100后脱落。

Java实现复用项目普通僵尸的步态、移动速度和啃食节奏；本项目原有普通僵尸生命100，铁桶新类型保留270本体，并不把全游戏难度改成原作。桶的掉落轨迹由Java2D计算，非原作完整粒子引擎。原作品素材权利归原权利人。原件与运行文件的SHA-256见sha256.json。

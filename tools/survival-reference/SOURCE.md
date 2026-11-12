# 生存与选卡参考来源

日期：2026-11-02。开发时联网核对，正常游戏离线读取resources；没有新运行依赖。

用户提供素材：`D:/桌面/植物大战僵尸素材/各项目素材/植物大战僵尸/graphics/`。

- `Plants/GatlingPea/GatlingPea.gif`、`Plants/Torchwood/Torchwood.gif`原样复制为运行目录各自`1.gif`。
- `audio/tap.ogg`用已有NVorbis开发脚本转换为`resources/audio/seedremove.wav`。卡片入槽和退回都按原作`SOUND_TAP`映射；战斗拿起卡片仍为原有`seedlift`。
- 树桩点火使用已有`firepea`音效，与`Projectile::ConvertToFireball()`映射一致。`ignite`不是这一步的映射，未代替firepea。

从 https://github.com/FregD156/PvZ_Assets/tree/main 原作素材公开镜像读取：

- `images/SeedChooser_Background.png`、`images/SeedChooser_Button.png`，复制到`resources/graphics/Screen/SeedChooser*.png`。
- `images/seeds.png`、`images/packet_plants.png`，原件保留本目录；后者仅作核对，不在运行中加载。
- `reanim/FirePea.png`、`reanim/FirePea_flame1.png`至`3.png`，原件保留本目录，运行副本位于`resources/graphics/Plants/`。

普通/紫色种子袋使用`seeds.png`两种底板，结合用户原植物GIF离线合成。复现：`java tools/BakeSurvivalCards.java`。运行时无需执行这个工具。

选卡音乐使用公开项目原作录音：
https://github.com/philsarisk/Plants-Vs-Zombies/blob/master/sounds/chooseyourseeds.mp3

原MP3保留本目录，WinRT离线转PCM16 WAV交付。原作曲作者的名称核对：
https://laurashigihara.bandcamp.com/track/choose-your-seeds-in-game

开发复现转换（Windows PowerShell）：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/Convert-Audio.ps1 -SourceDirectory tools/survival-reference -TrackNames choose
```

关键规则参考社区原PC版源码重建 `Patoke/re-plants-vs-zombies`，不是官方发布源码。Plant.cpp、Projectile.cpp、Widget/SeedChooserScreen.cpp、System/Music.cpp、Challenge.cpp、Zombie.cpp的下载副本保留本目录，原始链接基于：
https://github.com/Patoke/re-plants-vs-zombies/tree/main/Lawn

核对：175/7.5秒树桩；250/50秒机枪，升级双发；四连发约16/17厘秒间隔；冰先融化、同树桩不重复转换；火球40及同行溅射；门的耐火特性、报纸与身体同受溅射；选卡tap、飞卡及升级依赖；普通生存5旗并在旗帜间重选卡。

生存出怪数量与混编是课程设计配置，使用项目已有八类僵尸。两株动画用用户GIF，机枪吐出沿用本项目同株形变；火球火焰采用原部件简化播放，不是原作完整reanim/粒子引擎。素材与音乐归原权利人所有。

本阶段源文件与运行副本SHA-256见同目录`sha256.json`。

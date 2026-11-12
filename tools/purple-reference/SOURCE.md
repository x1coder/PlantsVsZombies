# 选卡、两种紫卡与红眼读报参考

2026-11-03。游戏仍只用JDK，离线读取resources，不访问桌面原目录或下载网站。

原件来自[原作素材镜像](https://github.com/FregD156/PvZ_Assets/tree/main)，文件与下载目标见downloads.txt：WinterMelon/CobCannon的reanim和PNG部件、冰瓜9格碎片、5格爆米花、瞄准标记、装填shoop/发射coblaunch/爆炸doomshroom、BlastMark和原始粒子定义。选卡沿用已有原木框与种子袋，补齐原禁用按钮；声音沿用原tap和Choose Your Seeds音乐。

行为核对项目已有社区PC版重建副本：

- [Plant.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp)：冰瓜200/50秒升级西瓜、玉米炮500/50秒升级相邻两个玉米；原始准备500厘秒，射后等待3000厘秒，装填/开火轨道12fps，手动瞄准；冰瓜投射带原冰晶声。
- [Projectile.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Projectile.cpp)：冰瓜80直击/26溅射及寒冷，玉米炮升空落向指定点，PopcornSplash、BlastMark与doomshroom爆炸样本。C++副本位于tools/survival-reference。
- [SeedChooserScreen.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Widget/SeedChooserScreen.cpp)：选卡列表、飞入飞回、升级依赖提示。
- 原生WinterMelonImpact为15粒/9种碎片，PopcornSplash为50粒/5种爆米花，BlastMark为1秒地面层。Java2D按相同种类与时序绘制，不移植整个原作粒子引擎。

这些重建代码不是官方发布源码。红眼读报是用户指定的本项目强化变种：原读报150报纸×3=450，270本体×10=2700。使用原骨骼的三档报纸、愤怒、断臂及死亡，纸张局部放大18%/12%并叠厚页，瞳孔发红，原白眼球和本体比例保留；不冒称原PC版已有此种类。第5天起混编，总数量仍20..74、十天470只。

重建步骤（开发用，位于内层项目目录）：

```powershell
java tools/FetchSurvivalReference.java tools/purple-reference/downloads.txt
java tools/BakeZombieSprites.java --purple tools/zombie-reference tools/purple-reference resources/graphics/Purple
java tools/BakeSurvivalCards.java
.\tools\Convert-Gulp.ps1 -InputFile tools/purple-reference/shoop.ogg -OutputFile resources/audio/cobload.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/purple-reference/coblaunch.ogg -OutputFile resources/audio/coblaunch.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/purple-reference/doomshroom.ogg -OutputFile resources/audio/cobboom.wav
.\build.cmd
```

生成器复用已有植物叶片、普通僵尸头与读报部件，仅输出Purple目录；未替换原始GIF。6组紫卡动画（96帧待机、72帧动作）、17组红眼完整状态、两张肖像、连接点及9张部件在该目录。新卡用原seeds.png紫色底板，输出两张Cards PNG。音频是离线转换的PCM16，游戏运行不需要OGG解码库。

模型保留课程版的攻击节奏与既有场景坐标，冰瓜3秒投掷、10秒半速；玉米炮用两格唯一左锚点、原装填/发射阶段与1800邻近三行范围伤害，飞行和粒子是本项目适配实现，不宣称逐像素或逐物理参数完全复刻。所有素材归原权利人所有。参考原件、运行资源及相关代码校验见sha256.json。

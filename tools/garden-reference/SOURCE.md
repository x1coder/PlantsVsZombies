# 金盏花、舞王与选卡参考

2026-11-03。运行完全离线，只读resources；本目录为开发期参考。

- 骨骼、部件和声音来自[原作素材镜像](https://github.com/FregD156/PvZ_Assets/tree/main)。下载清单82项：Marigold、Zombie_Jackson、Zombie_dancer、SeedChooser原木框/按钮、DancerRise、dancer和gravestone_rumble。原始文件及运行产物见sha256.json。
- 土堆、舞王和伴舞掉头GIF来自用户给出的本地素材：`graphics/Zombies/BackupDancer/Mound.gif`、`DancingZombie/Head.gif`、`BackupDancer/Head.gif`，复制到运行目录Garden。
- 行为核对[社区PC版重建Zombie.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp)：舞王500、伴舞270、入场300厘秒、point动画24fps、保持200厘秒、上下及前后100像素召唤、伴舞150厘秒钻出、23×20厘秒节拍、缺员补召、领队关系。项目已有副本位于tools/survival-reference。
- [SeedChooserScreen.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Widget/SeedChooserScreen.cpp)与项目TodFoley副本用于核对选卡飞牌、原声音和舞王/出土音效。社区重建不是官方发布源码。

金盏花的自动收阳光为用户指定的新机制，未声称原PC版金盏花会自动收阳光。十五天的综合强度排序、混编权重和课程版移动参数为本项目配置。角色原骨骼与独立掉头/掉臂保持完整，原白色可染花瓣在生成时着为金橙色。

```powershell
java tools/FetchSurvivalReference.java tools/garden-reference/downloads.txt
java tools/BakeZombieSprites.java --garden tools/zombie-reference tools/garden-reference resources/graphics/Garden
java tools/BakeSurvivalCards.java
.\tools\Convert-Gulp.ps1 -InputFile tools/garden-reference/dancer.ogg -OutputFile resources/audio/dancer.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/garden-reference/gravestone_rumble.ogg -OutputFile resources/audio/dancerrise.wav
.\test.cmd ui
```

Garden为31组原生动作图集、三张肖像、两段头部GIF和土堆。卡片在Cards。开发生成/转换工具不参与正常运行，全部素材归原权利人所有，仅用于课程演示。

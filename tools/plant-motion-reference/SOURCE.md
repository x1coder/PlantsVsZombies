# 植物动作补间记录

2026-11-03后续：新增原作镜像reanim/SunFlower.reanim、SnowPea.reanim、PeaShooterSingle.reanim、GatlingPea.reanim，下载清单downloads.txt。双发使用已有tools/plant-reference/PeaShooter.reanim。类型映射核对 https://github.com/Patoke/re-plants-vs-zombies/blob/main/Sexy.TodLib/Reanimator.cpp ，发射/产阳光核对 https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp ，黄油参考既有Zombie.cpp的DrawButter。这些C++来自社区重建，不是官方发布源码。

原件下载自 https://github.com/FregD156/PvZ_Assets/tree/main/reanim 。`java tools/BakeShooterMotion.java`提取四类头部/嘴部相对运动，生成SmoothMotion/shooting.properties。运行ShooterMotion将轨迹适配课程版释放时刻，并平滑减幅；PlantArt作用在同一株已有GIF上，不叠另一株植物。向日葵只保留原摆动与渐亮退光，SunFlower.reanim用作核对，无需新增整株动作图集。旧GIF和9张补帧图集不改。

重新下载/生成（开发者操作）：`java tools/FetchSurvivalReference.java tools/plant-motion-reference/downloads.txt`，`java tools/BakeShooterMotion.java`，`.\build.cmd`。原部件轨迹按本项目素材和坐标小幅适配，不声称完整原作引擎或逐像素复刻。以下是上一轮补帧记录。

2026-11-02。保留现有植物设计，无新增第三方运行库。游戏运行时不联网、不生成补帧。

使用项目已有的用户素材GIF：`resources/graphics/Plants/`下Peashooter/1.gif、SnowPea/1.gif、Repeater/1.gif、GatlingPea/1.gif、SunFlower/1.gif、WallNut的1.gif与两档裂纹GIF、Torchwood/1.gif。原GIF保持不变。

`tools/BakePlantMotion.java`离线读取原GIF，以头部/花盘的透明度重心及尺寸对齐相邻帧，再按预乘透明度补间；下部逐渐减弱位移。火炬不做头部对齐，仅补顺火焰。生成9个120帧PNG图集与motion.properties，位于`resources/graphics/Plants/SmoothMotion/`。不使用先前已退役的另一套射手图集。

玉米/西瓜、大嘴花仍用已有原作reanim部件，来自`tools/survival10-reference`及`tools/seventh-reference`。按更多时间采样原骨骼姿态：投手待机96帧、攻击60帧，大嘴花四组动作各72帧；僵尸分组不变。原骨骼来源、权利说明沿用相应目录SOURCE.md。

重新生成（仅开发者需要，工作目录为内层项目）：

```powershell
.\build.cmd
javac -encoding UTF-8 --release 17 -cp out -d out tools/BakePlantMotion.java
java -cp out pvz.ui.BakePlantMotion
java tools/BakeZombieSprites.java --seventh tools/zombie-reference tools/seventh-reference resources/graphics/Actors7
java tools/BakeZombieSprites.java --survival10 tools/zombie-reference tools/survival10-reference resources/graphics/Actors10
javac -encoding UTF-8 --release 17 -cp out -d out tools/BakePoleHeadPoints.java
java -cp out pvz.ui.BakePoleHeadPoints
.\build.cmd
```

后坐使用同一原植物帧的轻微连续水平变形，脚底不额外旋转。补间与形变是本课设的Java2D实现，不宣称逐像素复刻原作动画引擎。原GIF、修改后的图集、生成工具及运行代码的校验见sha256.json；关联清单同步刷新。素材归原权利人所有。

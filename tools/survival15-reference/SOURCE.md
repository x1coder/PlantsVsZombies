# 巨人、小丑、小鬼与炮口校准来源

2026-11-03。运行完全离线，仅使用项目resources；本目录为开发期参考，清单见downloads.txt。

原骨骼、PNG与OGG来自[原作素材镜像](https://github.com/FregD156/PvZ_Assets/tree/main)。巨人、巨人烧焦、小丑、小鬼四组reanim，电线杆/破衣/断臂部件，Sproing、JackExplode，以及lowgroan、gargantuar_thump、swing、gargantudeath、imp/2、boing、jack_surprise/2、jackinthebox。音频离线转为PCM16 WAV，运行时由JDK Java Sound直接播放。

行为核对[社区PC版重建Zombie.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp)、[Board.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Board.cpp)及项目已有TodFoley副本：3000血巨人、1500以下且未到左段投小鬼一次、杆击摧毁植物、小鬼270、小丑500、摇盒随机/少量提前开盒、1.1秒开盒与惊叫、附近植物爆炸。它们是社区重建代码，不是官方发布源码。本项目15天配置、混编比例、坐标/速度换算、抛物线和Java2D粒子为课程版实现。

```powershell
java tools/FetchSurvivalReference.java tools/survival15-reference/downloads.txt
java tools/BakeZombieSprites.java --fifteen tools/zombie-reference tools/survival15-reference resources/graphics/Actors15
java tools/BakeZombieSprites.java --purple tools/zombie-reference tools/purple-reference resources/graphics/Purple
.\build.cmd
.\test.cmd ui
```

Actors15包含39组动作图集和三张原生肖像；不同状态统一脚底，使用原_ground曲线推进，头顶黄油和巨人投出小鬼均导出原生连接点。巨人保留完整身体，损坏只替换对应破衣/头/脚图，不挖掉身体。多只小丑共享一条原盒子旋律，动作声与旋律分别控制。Purple中玉米炮画布向上扩展，炮弹尺寸、位置及角度取原出弹帧。

全部素材归原权利人所有，仅供本课程演示。sha256.json记录本阶段参考原件与运行产物的SHA-256。

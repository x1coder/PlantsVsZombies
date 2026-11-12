# 第一关地图素材

来源：PopCap《Plants vs. Zombies》原版美术公开镜像，2026-10-30接入。

- resources/graphics/Map/background-unsodded.jpg：https://github.com/FregD156/PvZ_Assets/blob/main/images/background1unsodded.jpg
- sod3row.jpg：https://github.com/FregD156/PvZ_Assets/blob/main/images/sod3row.jpg
- sod3row-mask.png：https://github.com/FregD156/PvZ_Assets/blob/main/images/sod3row_.png

JPG颜色与PNG透明边缘在开发阶段由JDK工具合成：

```powershell
java tools\BakeThreeRowLawn.java tools\level-reference\sod3row.jpg tools\level-reference\sod3row-mask.png resources\graphics\Map\three-row-lawn.png
```

正常运行只使用已生成的地图资源，不下载、不执行烘焙工具。校验值见sha256.json。

2026-10-31追加原版领奖页背景：resources/graphics/Screen/AwardScreen_Back.jpg，来自 https://github.com/FregD156/PvZ_Assets/blob/main/images/AwardScreen_Back.jpg ，原样保留，Java绘制中文标题、植物卡片及属性说明。

三关更新追加单行草坪：sod1row.jpg与sod1row-mask.png来自同一公开镜像的images/sod1row.jpg与images/sod1row_.png。使用相同JDK合成工具生成resources/graphics/Map/one-row-lawn.png。

用户原素材中的Plants/CherryBomb/1.gif、Boom.gif、Cards/card_cherrybomb.png、Zombies/Zombie/BoomDie.gif与Screen/ZombiesWon.png原样复制到resources/graphics对应路径，作为樱桃、爆炸、卡片、烧焦和食脑画面。校验值均记入sha256.json。

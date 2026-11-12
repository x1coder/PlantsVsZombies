# 夜间第三关的素材来源

- `downloads.txt`：从 [PvZ_Assets](https://github.com/FregD156/PvZ_Assets) 保存的原版 FumeShroom、GloomShroom、Coffeebean 骨骼和图片，以及 FumeCloud / GloomCloud 发射器参数。它们供开发阶段参照。
- `local-gifs`：用户提供素材中的同角色 GIF，供比对；游戏使用原版骨骼生成的图集。
- `resources/audio/{fume,coffee,wakeup}.wav`：从用户素材中同名 OGG 以 `tools/Convert-Gulp.ps1` 转为 PCM，运行时由 Java Sound 直接读取。
- 粒子贴图使用项目已交付的 `Night2/PuffShroom_puff1.png`，原版两个 XML 发射器也使用这张贴图。Swing 的组合和屏幕位置按本项目的画面坐标重建。
- 初代价格、冷却、喷雾分段时序及咖啡豆规则参照 [Plant.cpp](https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp) 的植物配置、`UpdateShooting`、`DoRowAreaDamage`、`Fire` 和咖啡豆特殊状态。

在项目根目录执行：

```powershell
java tools/BakeZombieSprites.java --night3 tools/zombie-reference tools/night3-reference resources/graphics/Fumes
java tools/BakeSurvivalCards.java
```

原版素材归其权利人所有。此处记录的是本课程项目使用的来源和转换步骤。

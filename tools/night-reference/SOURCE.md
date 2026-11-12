# 夜间角色参考与资源

资源镜像：[FregD156/PvZ_Assets](https://github.com/FregD156/PvZ_Assets)。`downloads.txt` 保存每个原始下载链接与对应本地路径，`sha256.json` 保存本目录参考文件和输出资源的 SHA-256。

- `SunShroom.reanim`、身体/头部/睡眠/眨眼：原阳光菇，12 fps，idle 5..16、sleep 17..26、grow 27..38、bigidle 39..50、bigsleep 51..62。
- `Wallnut.reanim`、完整/两档破裂/眨眼图：原坚果骨骼，附着在普通僵尸身上生成完整坚果头僵尸，不在运行时擦除头部像素。
- `background2.jpg`：夜间草坪。
- `plantgrow.ogg`：原成长声，开发阶段用现有 `Convert-Gulp.ps1` 转成 `resources/audio/shroomgrow.wav`；正常运行仅用 JDK Java Sound。
- 阳光菇卡片来自用户提供素材 `graphics/Cards/card_sunshroom.png`。

行为参照本项目 `tools/survival-reference/Plant.cpp`、`Zombie.cpp`：阳光菇价格 25、冷却 750 tick、成长 12000 tick、小阳光 15/正常 25；植物僵尸坚果头使用 1100 护甲、普通 270 本体，护甲约 2/3、1/3 时切换破裂图。课程游戏的初始经济、普通僵尸生命和教学关卡安排沿用项目规则，不宣称整个关卡与原游戏完全一致。

图集重建（开发工具，无需运行游戏时执行）：

```powershell
java tools/BakeZombieSprites.java --night tools/zombie-reference tools/night-reference resources/graphics/Night
```

所有参考文件仅为课程项目素材/行为核对，游戏及角色版权归原权利人。

# 冰车与投手修正参考

日期2026-11-02。全部文件只供开发核对，游戏离线运行。

- `Board.cpp`来自 https://raw.githubusercontent.com/Patoke/re-plants-vs-zombies/main/Lawn/Board.cpp 。核对DrawIce：原生150像素纹理固定从右边拼接、首片裁切、iceMinX+13开始、端帽盖在前端。模型保留30秒冰道，末尾0.1游戏秒消隐。
- 原有 `tools/survival-reference/Zombie.cpp`：CheckSquish、CanTargetPlant的DRIVE_OVER分支、UpdateZamboni、ZamboniDeath、TakeBodyDamage、DrawButter。
- 原有 `Plant.cpp`：Squish的四分之一纵向缩放、500厘秒残留、樱桃等瞬间植物与已武装地雷特殊处理；FireLobbedProjectile的释放时机。
- 原有 `Projectile.cpp`：西瓜80/26/182溅射、原生黄油0.8倍、弹种命中处理。
- 原有 `tools/survival10-reference/TodFoley.cpp`：SHIELD_HIT对应shieldhit/2；EXPLOSION对应explosion。之前樱桃使用的cherrybomb资源没有替换。

上述代码来自社区PC版重建 https://github.com/Patoke/re-plants-vs-zombies ，不是官方发布源码。

本目录以下原件来自 https://github.com/FregD156/PvZ_Assets/tree/main ：

- `particles/ZamboniExplosion.xml`和`ZamboniExplosion2.xml`：普通爆炸与另一种损坏分支参考。当前没有地刺，本项目使用普通爆炸部件组成。
- `images/ZamboniSmoke.png`保留参考；实际烟团按普通爆炸定义使用原有`ExplosionCloud.png`，蓝灰着色。
- `images/Zomboss_particles.png`，五格金属部件，复制到运行资源 `graphics/Zombies/Zomboni/parts.png`。
- `particles/melonimpact.xml`和`images/Melonpult_particles.png`，15粒/9种瓜皮瓜肉碎片；原图复制到运行资源 `graphics/Plants/Melonpult_particles.png`。
- `sounds/shieldhit.ogg`、`shieldhit2.ogg`、`explosion.ogg`，由已有 `tools/Convert-Gulp.ps1`离线转成PCM16，分别为 `vehiclehit1.wav`、`vehiclehit2.wav`、`vehicleexplode.wav`。Java运行不使用OGG库。

车盖、车轮、刷子来自已有 `tools/survival10-reference/Zombie_zamboni_1_damage1.png`、`Zombie_zamboni_wheel.png`、`Zombie_zamboni_brush.png`，原样复制到运行目录hood/wheel/brush.png。

`tools/BakeZombieSprites.java --survival10`现在按玉米/西瓜本体居中，输出完整图集及 `Actors10/attachments.properties` 的释放点/头部连接点。`tools/BakeSurvivalCards.java`同步更新肖像和卡片。生成命令沿用上一阶段SOURCE.md。

撑杆实战使用旧GIF；`tools/BakePoleHeadPoints.java`离线提取各帧最大连通肤色区域的头顶点，并按相同的球衣横移补偿换算跳跃连接点，合并到上述数字文件。生成器执行后补跑（普通玩家无需执行）：

```powershell
.\build.cmd
javac -encoding UTF-8 --release 17 -cp out -d out tools/BakePoleHeadPoints.java
java -cp out pvz.ui.BakePoleHeadPoints
.\build.cmd
```

原版冰车和部分金属盾牌会共用shieldhit样本，因此第一段受击PCM与旧metalhit相同是正确的。本轮修复各攻击途径漏声，并增加原版第二变体，不为“不同”而换成错误音频。

粒子用原始PNG在Java2D绘制，参考原始粒子种类、数量与时序；速度/重力按本课设坐标调整，未移植完整Tod粒子解释器。无新增第三方运行依赖。素材与声音归原权利人所有。

`sha256.json`列出本轮参考原件与受影响的运行资源；上一阶段清单也已刷新受影响的图集和卡片。

# 原版石碑、待机和爆炸参考

接入日期：2026-10-31。素材来源为PopCap《Plants vs. Zombies》原版美术公开镜像，声音仍沿用项目原有WAV。此处仅供开发与来源核对，正常运行不访问网络、不解析骨骼。

## 主菜单

网上核对原版菜单截图与原版按钮素材：

- https://www.mobygames.com/game/40621/plants-vs-zombies/screenshots/windows/368043/ （截图索引；页面抓取受站点限制）
- https://github.com/FregD156/PvZ_Assets/tree/main/reanim
- SelectorScreen_Adventure_button.png
- SelectorScreen_Challenges_button.png
- SelectorScreen_Survival_button.png
- SelectorScreen_Vasebreaker_button.png

运行使用其中三块按钮的边沿与缺口轮廓，复制为Screen/NativeMini.png、NativePuzzle.png、NativeSurvival.png；冒险按钮沿用用户提供的中文Adventure_0.png。StoneSurface从透明边界生成轮廓，以原石边和统一暗石面绘制中文刻字，不显示原英文模式文字。参考原版黑色凹刻、粗糙缺口与轻薄侧面，去掉上一版密集凹坑和金属般亮边。

## 街道待机

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp
- Zombie::ZombieInitialize中，不在战场的僵尸选择anim_idle或anim_idle2。
- 沿用tools/zombie-reference的原版Zombie.reanim、Zombie_flagpole.reanim和部件；本轮只新增四套待机图集，未重烘焙战斗步态。

## 烧焦与爆炸

公开镜像： https://github.com/FregD156/PvZ_Assets/tree/main/reanim 和 https://github.com/FregD156/PvZ_Assets/tree/main/particles

Zombie_charred.reanim及其16张部件，原版15fps、43帧，包含白眼、眨眼、身体塌成灰堆和头部下落；Powie.xml、ExplosionCloud.png、ExplosionPowie.png描述与提供原版大小烟团及文字。源码Zombie::ApplyBurn和Plant::DoSpecial分别核对烧焦与爆炸流程。

```powershell
java tools\BakeZombieSprites.java --stage tools\zombie-reference tools\stage-reference resources\graphics\Zombies\Stage
```

输出normal-idle、normal-idle2、cone-idle、flag-idle各48帧，charred共43帧。StageArt读取已烘焙图集，使用固定缩放和脚底锚点；烧焦位置进行一次固定校准，不逐帧拉伸。ExplosionArt使用原版烟团色调与扩散、减速、收缩、淡出；短暂白闪与震动，最后显示灰堆。

原文件与运行文件SHA-256见sha256.json。主菜单原始参考保留在tools/menu-reference。

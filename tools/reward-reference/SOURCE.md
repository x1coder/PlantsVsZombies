# 原版领奖、地雷与撑杆待机素材

接入日期：2026-10-31。公开原版美术镜像：https://github.com/FregD156/PvZ_Assets 。此目录只用于开发和来源核对，不是运行依赖。

包含reanim/PotatoMine.reanim及其部件、reanim/Zombie_polevaulter.reanim及其部件，以及images/Sunflower_trophy.png。撑杆头、下颌等共用原有tools/zombie-reference内的原版僵尸部件。

开发时烘焙命令：

    java tools/BakeZombieSprites.java --reward tools/zombie-reference tools/reward-reference resources/graphics/Reward

生成mine-buried（1帧）、mine-rise、mine-armed、mine-flash、pole-idle（后四套各48帧）。地雷固定96×96画布，撑杆固定348×218，正常运行不逐帧重新裁边、不解析XML。

Sunflower_trophy.png原图为银、金两列，运行文件Screen/SunflowerTrophy.png保留原图，绘制时只取左列银色奖杯，透明背景保持不变。没有使用原先临时画的通用金色杯。

规则参考社区原版源码重建：

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Coin.cpp 的UpdateCollected：奖励向中央移动并放大。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Plant.cpp 的UpdatePotato：出土与待命灯。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp 的街道idle。
- https://akamai.cdn.ea.com/eadownloads/u/f/manuals/GAME-PVZ/en_US_readme.html 的进度与奖杯说明。

素材归原权利人所有，仅用于课程设计和原版行为参考。原始文件和运行图集的校验值见sha256.json。

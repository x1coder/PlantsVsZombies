# 原版碾压与不留尸体参考

日期：2026-11-01。原始美术与动画来自 https://github.com/FregD156/PvZ_Assets ，原作权利归原权利人所有，仅供课程设计与来源核对。

LawnMoweredZombie.reanim提供8帧locator旋转、平移和压缩；运行按原版Zombie.MowDown指定的8fps播放。Puff.reanim与部件烘焙为mower-puff.png。MoweredZombieHead、MoweredZombieArm和MowerCloud的XML用于核对粒子寿命与动作。头、手、路障三阶段、旗帜和杆复制到resources/graphics/Death。SeedPacketGlow用于领奖柔和光晕。

开发工具为tools/BakeZombieSprites.java的--death分支；运行只读取生成的mowed.properties和PNG，不解析XML、不联网。

规则参考社区源码重建：

- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Zombie.cpp 的MowDown、UpdateMowered及DAMAGE_DOESNT_LEAVE_BODY处理。
- https://github.com/Patoke/re-plants-vs-zombies/blob/main/Lawn/Board.cpp 的KillAllZombiesInRadius。

地雷不生成普通掉头倒地尸体；碾压不是普通倒地。身体使用原版曲线，粒子飞行由Java2D近似。原件与运行文件校验值见sha256.json。

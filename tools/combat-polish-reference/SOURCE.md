# 战斗声音与性能修正记录

2026-11-02。素材归原权利人所有；课程项目离线运行。

本目录原作OGG来自用户目录 `D:/桌面/植物大战僵尸素材/各项目素材/植物大战僵尸/graphics/audio/`：splat1/2/3、plastichit、ignite/2、firepea、chompsoft、kernelpult2。下载补充plastichit2、throw2和melonimpact2的地址见downloads.txt，来自公开原作素材镜像 https://github.com/FregD156/PvZ_Assets/tree/main/sounds 。

机制核对社区PC版重建 https://github.com/Patoke/re-plants-vs-zombies ：

- Sexy.TodLib/TodFoley.cpp：SPLAT三个变体、THROW的3:1权重、CHOMP两个变体、CHOMP_SOFT、PLASTIC_HIT、SHIELD_HIT、KERNEL_SPLAT、MELONIMPACT、IGNITE和FIREPEA。已有副本在tools/survival10-reference。
- Lawn/Plant.cpp：普通射手与投手使用THROW，寒冰额外SNOW_PEA_SPARKLES。
- Lawn/Projectile.cpp：命中材质与弹种的声音；火球点燃为FIREPEA，火焰命中为IGNITE；DoImpact先播放命中声，目标提前消失时仍有落地反馈。
- Lawn/Zombie.cpp：坚果用CHOMP_SOFT，其余普通植物CHOMP；这些文件保留于tools/survival-reference。

社区代码重建不是官方发布源码。Java版在此基础上控制声音并发、音量与队列，未移植原作整个声音引擎或音高处理。

复用已有tools/survival10-reference/throw.ogg，配合本目录原件，`tools/PrepareCombatAudio.ps1`调用已有NVorbis离线转换工具生成13份PCM16 WAV：shoot/hit更新，以及hit2、hit3、plastichit/2、ignite/2、firepea、throw2、kernelhit2、melonhit2、bitesoft新增，共增加11份，运行音频总数66。

`tools/audio-reference/pea-throw.wav`是新shoot.wav的原样副本；原Convert-Audio.ps1也使用这份文件，防止重新运行旧转换工具又将普通豌豆发射错配成firepea。正常Java游戏不需要转换器、OGG、网络或用户桌面目录。

运行音频、开发原件及源文件校验见sha256.json。原有音频清单刷新变更项，图片素材没有新增或替换。

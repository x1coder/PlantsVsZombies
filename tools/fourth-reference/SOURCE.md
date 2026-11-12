# 第四关素材与规则来源

日期：2026-10-31。此目录用于来源记录，游戏不读取这里的文件。

用户提供目录：D:/桌面/植物大战僵尸素材/各项目素材/植物大战僵尸/graphics/。

- Zombies/PoleVaultingZombie：持杆、丢杆走、啃食、两段跳跃、倒地、掉头7个GIF，复制到resources/graphics相同相对目录。
- Plants/PotatoMine：1.gif、PotatoMine_mashed.gif、ExplosionSpudow.gif，及Cards/card_potatomine.png。
- audio/polevault.ogg、potato_mine.ogg、dirt_rise.ogg：保留原件到tools/audio-reference，用Convert-Gulp.ps1转为PCM16 WAV；此脚本名称沿用早期工具，实际可转换所有Vorbis OGG。

素材目录没有第二种chomp音效，公开镜像补齐：

- https://github.com/FregD156/PvZ_Assets/blob/main/sounds/chomp2.ogg
- https://github.com/FregD156/PvZ_Assets/blob/main/particles/PotatoMine.xml
- https://github.com/FregD156/PvZ_Assets/blob/main/particles/Powie.xml

chomp2的OGG原件保留为tools/audio-reference/chomp2.ogg，PCM为bite2.wav。地雷粒子XML保留在tools/stage-reference/PotatoMine.xml，运行用Java2D近似实现。

规则核对：社区原PC版源码重建 https://github.com/Patoke/re-plants-vs-zombies ，重点查看Lawn/Plant.cpp的UpdatePotato/DoSpecial、Lawn/Zombie.cpp的UpdateZombiePolevaulter、Sexy.TodLib/TodFoley.cpp的CHOMP参数和近10厘秒合并检查，及Lawn/Coin.cpp、Board.cpp的奖励收集与过场。

仅作为原作行为参考，未将C++代码引入JDK运行环境。原作品美术与声音归原权利人所有。本轮相关原件与运行文件的SHA-256见sha256.json；原有来源记录继续保留。

# 夜间第二关与雪橇车队参考

本轮素材镜像：[FregD156/PvZ_Assets](https://github.com/FregD156/PvZ_Assets)。43 项骨骼、部件、车体、孢子与头部图片逐项链接见 `downloads.txt`，当前文件校验见 `sha256.json`。

用户提供：`graphics/Cards/card_puffshroom.png` 和 `graphics/audio/puff.ogg`。后者用已有 NVorbis 开发转换脚本生成 16 位 PCM 的 `resources/audio/puff.wav`，不增加运行解码库。

曲名核对：作曲者 [Moongrains](https://laurashigihara.bandcamp.com/track/moongrains) 页面。原音乐模块：

https://raw.githubusercontent.com/FregD156/PvZ_Assets/main/sounds/mainmusic.mo3

原 PC 行为对照来自社区重建 [Patoke/re-plants-vs-zombies](https://github.com/Patoke/re-plants-vs-zombies/tree/main/Lawn)，副本为 `tools/survival-reference/Plant.cpp`、`Zombie.cpp`、`Music.cpp`，并在线复核[另一重建版本 Zombie.cpp](https://github.com/ruslan831/PlantsVsZombies-decompilation/blob/master/Lawn/Zombie.cpp)。这不是官方发布源码。

- `Music::PlayMusic` 中夜间 `MUSIC_TUNE_NIGHT_MOONGRAINS` 从 `0x30` 开始。转出 order 48—75 到再次回到 48，约 111.92 秒、44100 Hz、16 位立体声。保留普通循环音乐，不模拟原引擎的大波鼓点动态分轨。
- `Plant` 定义：小喷菇 0 阳光、750 tick 冷却、150 tick 攻击间隔；喷射 29 tick，13 帧动作按 35 fps；白天睡眠，孢子有短射程、puff 与 throw 声音。
- `Zombie::UpdateZombieBobsled`：领队及三名成员，雪橇 300，推车 500 tick，jump 按 20 fps，现存冰面至少保持 500 tick，越过冰道边缘损坏；`BobsledCrash` 处理各成员下车。
- `CanBeChilled` 排除冰车与仍坐在雪橇上的车队；下车后恢复普通互动。
- `ApplyBurn` 独立于普通死亡；巨人倒地声在普通死亡路径，灰烬路径不播放该声音。
- 坚果头改为 4000 护甲是用户指定强化，不是原版坚果头的 1100。

开发工具采用[官方 libopenmpt 0.8.10](https://lib.openmpt.org/libopenmpt/download/) Windows amd64 包：

https://lib.openmpt.org/files/libopenmpt/dev/libopenmpt-0.8.10+release.dev.windows.vs2022.zip

离线转换脚本使用64位PowerShell 7，仅用于开发时转出 WAV，相关许可证保留在 `openmpt/LICENSE.txt` 等文件中。正常游戏无需运行以下开发命令：

```powershell
java tools/BakeZombieSprites.java --night2 tools/zombie-reference tools/night2-reference resources/graphics/Night2
pwsh -File tools/Render-NightMusic.ps1
```

角色、图片与音乐版权归原权利人；本项目为课程演示用途。

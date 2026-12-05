# 原4-10暴风雨资源核对

`downloads.txt` 记录本次取得的原素材URL、项目内相对路径和原文件SHA-256。图片直接使用原夜间水面和Rain贴图；夜间院子复用已有 `resources/graphics/Credits/background4.jpg`。

音频来源为rain.ogg和thunder.ogg，未合成或替换为其他音效。开发时使用已有 `tools/Convert-Gulp.ps1` 和NVorbis离线转为16位PCM WAV：

```powershell
.\tools\Convert-Gulp.ps1 -InputFile tools/storm-reference/rain.ogg -OutputFile resources/audio/rain.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/storm-reference/thunder.ogg -OutputFile resources/audio/thunder.wav
```

游戏运行只使用JDK Java Sound，不需要OGG解码器。原始OGG留作校对，不在运行时读取。

机制核对资料：本项目已有 `tools/survival-reference/Challenge.cpp` 中的冒险40关卡组、僵尸允许表与天气更新／绘制，以及 `tools/survival10-reference/TodFoley.cpp` 的FOLEY_RAIN、FOLEY_THUNDER原声对应表。社区重建上游为 https://github.com/Patoke/re-plants-vs-zombies ，资源镜像为 https://github.com/FregD156/PvZ_Assets 。

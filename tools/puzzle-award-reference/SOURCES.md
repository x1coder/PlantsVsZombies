# Original reward references

Images, XML particle parameters and the diamond/lightfill/tap2 sounds:
https://github.com/FregD156/PvZ_Assets

The supplied original seedlift.ogg is retained for reproducibility. Offline conversion:

```powershell
.\tools\Convert-Gulp.ps1 -InputFile tools/puzzle-award-reference/diamond.ogg -OutputFile resources/audio/diamond.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/puzzle-award-reference/lightfill.ogg -OutputFile resources/audio/lightfill.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/puzzle-award-reference/tap2.ogg -OutputFile resources/audio/tap2.wav
.\tools\Convert-Gulp.ps1 -InputFile tools/puzzle-award-reference/seedlift.ogg -OutputFile resources/audio/seedlift.wav
```

Only generated PCM WAV files are loaded by the Java game; NVorbis is a development tool, not a runtime dependency.

The daytime roof adaptation uses the original 5-9 Zomboss warning letter rather than a trophy. The original letter ink, ink alpha grid and paper alpha grid are listed with hashes in roof-downloads.txt. The existing original paper JPEG is reused; loading composites the two original layers only once. Reference copies AwardScreen.cpp and resources.xml document the original image keys and positions. No new illustration or handwriting was generated.

Timing and award behavior were checked against:
https://github.com/ruslan831/PlantsVsZombies-decompilation/blob/master/Lawn/Coin.cpp
https://github.com/ruslan831/PlantsVsZombies-decompilation/blob/master/Lawn/Board.cpp
https://github.com/ruslan831/PlantsVsZombies-decompilation/blob/master/Lawn/Widget/AwardScreen.cpp

Original PC updates at 100 Hz. Collecting a trophy uses a 350-frame ease-out move, a 400-frame scale to 2x, a 600-frame end sequence with white fade over its final 200 frames, and lightfill at frame 300. Notes disappear over 15 frames and use a 500-frame end sequence, black fade and the original note page. The award page fades in for 180 frames. Trophy pickup emits Starburst and one diamond; Vasebreaker emits five gold coins. The existing win WAV is reused at pickup.

@echo off
setlocal
cd /d "%~dp0"
call build.cmd
if errorlevel 1 exit /b 1
>out\test-sources.txt (
    for /r tests %%f in (*.java) do (
        set "pvzSourcePath=%%f"
        setlocal EnableDelayedExpansion
        echo "!pvzSourcePath:\=/!"
        endlocal
    )
)
javac -encoding UTF-8 --release 17 -Xlint:all -cp out -d out @out\test-sources.txt
if errorlevel 1 exit /b 1
if /i "%~1"=="polish" goto polish_checks
if /i "%~1"=="source" goto source_checks
if not exist "resources\graphics\" goto source_checks
if not exist "resources\audio\" goto source_checks
java -Djava.awt.headless=true -cp out pvz.garden.GardenTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.garden.CanalTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.garden.GardenStoreTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NurseryPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NurseryPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.AssetLoaderTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.BattleInteractionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PlantingRulesTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalRosterTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.LawnChallengeTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.NightConveyorTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PoolConveyorTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.StormConveyorTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.RoofConveyorTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PlantingEffectsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.SunCollectionConcurrencyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SunMotionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.UiSoundReliabilityTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.CrazyDaveTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.VasebreakerTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.IZombieChallengeTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.TenSlotTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.ExpertIZombieTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.AdvancedIZombieTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.ExpertVaseTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.AdvancedVaseAndAshTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalThreePlantsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.VehicleAndSignTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalExtensionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.RoofSurvivalTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalRoundFlowTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalBalanceAndReplantTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PlantAttachmentConsistencyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.BowlingModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.AdvancedColumnTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.ColumnChallengeTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.BossBattleTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalLateRosterTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SeventyDayPlantsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SpikerockCactusBalanceTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.HypnoBloverTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.AquaticPlantsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.OriginalMapRulesTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.MixedWavesAndShootersTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalMixedProgressionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CrazyDavePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.VasebreakerPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.IZombieAndVehiclePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.AdvancedVasePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalThreePlantsPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.ToolAndSeedPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalBalancePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.RoofPlantConsistencyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SeedSelectionAndPotTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SuppliedAssetsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.OriginalMapPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.HypnoBloverPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.HypnoBloverNativePoseTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.AquaticPlantsPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalSeedOrderPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.OriginalPlantScaleAndPoseTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.GameModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ImitaterTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.RoofDefenseTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PoolDefenseTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.HordeAndTallZombieTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.JalapenoTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.JalapenoPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.JalapenoPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.CannonConcurrencyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.HordePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.HordePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CraterPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.CraterPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PoolDefensePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PoolDefensePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PlantPlacementTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PlantPlacementTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.BattleRenderingTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.BattleRenderingTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.RoofThreatPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.RoofThreatPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.RandomHordeTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.ImitaterPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.ImitaterPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.CampaignModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.CherryBombTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.FourthLevelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.FifthLevelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SixthLevelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SeventhLevelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.EighthProgressionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ProgressiveWavesTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.RandomSpawnsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.LadderZombieTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.LadderPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.LadderPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SurvivalThirtyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalThirtyPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.SurvivalThirtyPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SurvivalModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SurvivalExpansionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.PurpleUpgradeTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SurvivalFifteenTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.GardenModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.NightGardenTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.NightTwoModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.NightThreeModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NightFourTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.IceShroomAndRedGiantTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.NightSixTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PumpkinTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PoolSurvivalTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NightFourTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NightThreePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NightThreePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NightTwoPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NightTwoPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.TintBoundsTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NightGardenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NightGardenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CompactAtlasTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.GardenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.GardenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalFifteenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.SurvivalFifteenPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PurplePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PurplePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.ZamboniPolishTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.CombatFeedbackTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CombatRenderTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.NaturalPlantMotionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.OriginalActionPolishTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.GameConvenienceTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SaveGameTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SaveReliabilityTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.RewardFlowTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.AssetLoadingTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.AssetLoadingTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CharacterMotionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.BattlePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.CampaignPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.FourthPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.RewardPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.FinalPolishTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.FifthPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SixthPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SeventhPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.EighthPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.InteractionPolishTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.SurvivalExpansionPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.SurvivalExpansionPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.DefensePresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.PolishPresentationTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.UiSmokeTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.BattleControlsWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.NurseryWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.BowlingWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.ColumnWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.audio.disabled=true -cp out pvz.CampaignUiTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.NightTwoWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.audio.disabled=true -Dpvz.assets.disabled=true -cp out pvz.SaveUiTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.DisplayModeTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.audio.disabled=true -cp out pvz.ui.PurplePresentationTest ui
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.audio.disabled=true -cp out pvz.ui.SurvivalPresentationTest ui
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.AudioManagerTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.CrazyDaveAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.VasebreakerAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.RoofSurvivalAudioTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.RoofSurvivalWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.RoofSurvivalAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.VasebreakerWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.NewPuzzleWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.VasebreakerAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -cp out pvz.ui.CrazyDaveWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.CrazyDaveAudioTest play
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.CombatAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.PurpleAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.SurvivalFifteenAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.GardenAudioTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.NightTwoAudioTest
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.AudioManagerTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.CombatAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.PurpleAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.SurvivalFifteenAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.GardenAudioTest play
if errorlevel 1 exit /b 1
if /i "%~1"=="audio" java -cp out pvz.audio.NightTwoAudioTest play
if errorlevel 1 exit /b 1
exit /b 0

:source_checks
rem These checks run with only the Java source files and the JDK.
java -Djava.awt.headless=true -cp out pvz.garden.GardenTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.garden.CanalTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.garden.GardenStoreTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.NurseryPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.ui.AssetLoaderTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.BattleInteractionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.PlantingRulesTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SurvivalRosterTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.JalapenoTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.JalapenoPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.CraterPresentationTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.NightSixTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PlantPlacementTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.GameModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.CampaignModelTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.HordeAndTallZombieTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SaveGameTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.SaveReliabilityTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.AssetLoadingTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.HordePresentationTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.assets.disabled=true -Dpvz.audio.disabled=true -cp out pvz.UiSmokeTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.assets.disabled=true -cp out pvz.ui.BowlingWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.assets.disabled=true -cp out pvz.ui.ColumnWindowTest
if errorlevel 1 exit /b 1
if /i "%~1"=="ui" java -Dpvz.assets.disabled=true -cp out pvz.DisplayModeTest
if errorlevel 1 exit /b 1
exit /b 0

:polish_checks
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.ExpertIZombiePresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.ActorTransparencyTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.AdvancedIZombiePresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.audio.disabled=true -cp out pvz.ui.PlantingPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.audio.disabled=true -Dpvz.assets.disabled=true -cp out pvz.ui.PlantingPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.AdvancedColumnPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.RoofConveyorPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.RoofConveyorPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.StormPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.StormPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.PoolFeedbackAndStreetTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PoolFeedbackAndStreetTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.PoolConveyorPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.PoolConveyorPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.ConveyorEntryTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -Dpvz.assets.disabled=true -cp out pvz.ui.ConveyorEntryTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.PoolHoverFeedbackTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.LawnPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.RenderingCacheTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.SunCollectionConcurrencyTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.model.SunMotionTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.UiSoundReliabilityTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.PresentationPolishTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.ControlsAndHudPresentationTest
if errorlevel 1 exit /b 1
java -Xmx1800m -cp out pvz.ui.StoneMenuSoundWindowTest
if errorlevel 1 exit /b 1
java -Xmx1800m -Djava.awt.headless=true -cp out pvz.ui.RoofPlantConsistencyTest
if errorlevel 1 exit /b 1
java -Xmx1800m -cp out pvz.ui.WindowRestoreAndDaveTest
if errorlevel 1 exit /b 1
java -Xmx1800m -cp out pvz.ui.CrazyDaveWindowTest
if errorlevel 1 exit /b 1
java -Xmx1800m -cp out pvz.ui.NewPuzzleWindowTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp out pvz.audio.AudioManagerTest
if errorlevel 1 exit /b 1
exit /b 0

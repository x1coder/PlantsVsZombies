package pvz.ui;

import java.awt.Graphics2D;
import pvz.model.PlantPlacement;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

/** 界面资源集中加载和缓存，不参与生命、碰撞或出怪规则。 */
final class GameAssets {
    // 素材已经整体预载，解码中间数据留在内存，避免PNG临时磁盘缓存与文件系统停顿。
    static { javax.imageio.ImageIO.setUseCache(false); }
    enum Key {
        SCAREDY_SHROOM("SurvivalPlants/scaredy-portrait.png"),SCAREDY_CARD("ProvidedCharacters/Cards/card_scaredyshroom.png"),
        PLANTERN("SurvivalPlants/plantern-portrait.png"),PLANTERN_CARD("ProvidedCharacters/Cards/card_plantern.png"),
        SPLIT_PEA("SurvivalPlants/split-portrait.png"),SPLIT_CARD("ProvidedCharacters/Cards/card_splitpea.png"),
        HYPNO("Plants/HypnoShroom/HypnoShroom.gif"),HYPNO_SLEEP("Plants/HypnoShroom/HypnoShroomSleep.gif"),
        HYPNO_CARD("Cards/card_hypnoshroom.png"),BLOVER("Plants/Blover/Blover.gif"),
        TANGLE_KELP("ProvidedCharacters/Plants/TangleKlep/0.gif"),SEA_SHROOM("ProvidedCharacters/Plants/SeaShroom/0.gif"),
        ROOF_BACKGROUND("Column/background5.jpg"), ROOF_POT("Column/Pot_top.png"),
        ROOF_MAGNET("Column/magnet-portrait.png"),
        CABBAGE("Boss/cabbagepult_head.png"), CABBAGE_BALL("Boss/cabbagepult_cabbage.png"),
        ROOF_SEED_PACKET("Bowling/seeds.png"),
        ZOMBOSS("Boss/zombie_bossdriver_face.png"), POGO("Boss/zombie_pogo_head.png"), POGO_DROP("Boss/pogo-drop.png"),
        TALL_NUT_ZOMBIE("TallNutZombie/portrait.png"),
        TALL_NUT("PoolDefense/tallnut-portrait.png"),TALL_CARD("Cards/card_tallnut.png"),DOLPHIN("PoolDefense/dolphin-portrait.png"),
        UMBRELLA("RoofThreats/umbrella-portrait.png"),SQUASH("RoofThreats/squash-portrait.png"),
        CATAPULT("RoofThreats/catapult-portrait.png"),BUNGEE("RoofThreats/bungee-portrait.png"),
        UMBRELLA_CARD("Cards/card_umbrella.png"),SQUASH_CARD("Cards/card_squash.png"),
        IMITATER("Imitater/portrait.png"),IMITATER_CARD("Imitater/seed.png"),
        LADDER_ZOMBIE("Ladder/portrait.png"),LADDER_PLACED("Ladder/placed.png"),
        CATTAIL("Survival30/cattail-portrait.png"),CATTAIL_CARD("Cards/card_cattail.png"),BALLOON("Survival30/balloon-portrait.png"),DIGGER("Survival30/digger-portrait.png"),SPIKE("Survival30/spike.png"),
        LILY_PAD("Pool/lily.gif"), LILY_CARD("Cards/card_lily.png"), POOL_BACKGROUND("Pool/background3.jpg"),
        POOL_WATER("Pool/pool_base.jpg"), STORM_BACKGROUND("Credits/background4.jpg"),
        POOL_NIGHT_WATER("Pool/pool_night.jpg"), STORM_RAIN("Pool/Rain.png"), PLANTING_WATER("AquaticPlants/waterparticle.png"),
        PUMPKIN("Pumpkin/portrait.gif"), PUMPKIN_CARD("Cards/card_pumpkin.png"),
        PUMPKIN_BACK("Pumpkin/back.gif"), PUMPKIN_FRONT("Pumpkin/front.gif"),
        PUMPKIN_DAMAGED("Pumpkin/damaged.gif"), PUMPKIN_CRACKED("Pumpkin/cracked.gif"),
        ICE_SHROOM("IceShroom/IceShroom.gif"), ICE_SHROOM_SLEEP("IceShroom/IceShroomSleep.gif"), ICE_SHROOM_CARD("Cards/card_iceshroom.png"),
        DOOM_SHROOM("DoomShroom/DoomShroom.gif"), DOOM_SLEEP("DoomShroom/Sleep.gif"),
        DOOM_FUSE("DoomShroom/BeginBoom.gif"), DOOM_CLOUD("DoomShroom/Boom.png"), DOOM_CARD("Cards/card_doomshroom.png"),
        JALAPENO("Jalapeno/portrait.png"), JALAPENO_IDLE("Jalapeno/idle.png"), JALAPENO_FUSE("Jalapeno/explode.png"),
        JALAPENO_FLAMES("Jalapeno/fire.png"), JALAPENO_CARD("Cards/card_jalapeno.png"),
        CRATER_GROUND("DoomShroom/crater.png"), CRATER_FADING("DoomShroom/crater_fading.png"),
        CRATER_WATER_DAY("DoomShroom/crater_water_day.png"), CRATER_WATER_NIGHT("DoomShroom/crater_water_night.png"),
        ICE_TRAP("IceShroom/icetrap.png"), ICE_TRAP_BACK("IceShroom/icetrap2.png"), ICE_TRAP_PARTICLES("IceShroom/icetrap_particles.png"),
        SNOWFLAKES("IceShroom/snowflakes.png"),
        RED_GARG("Actors15/red-garg-portrait.png"),
        SIGN_GARG("Actors15/sign-garg-portrait.png"),
        RED_SIGN_GARG("Actors15/red-sign-garg-portrait.png"),
        GRAVE_BUSTER("Graves/buster-portrait.png"), GRAVE_BUSTER_CARD("Cards/card_gravebuster.png"),
        TOMBSTONES("Graves/stones.png"), TOMBSTONE_MOUNDS("Graves/mounds.png"),
        GRAVE_ROCK_CHIPS("Graves/RockSmall.png"), GRAVE_DIRT_CHIPS("Graves/dirtsmall.png"),
        FUME_SHROOM("Fumes/fume-portrait.png"), GLOOM_SHROOM("Fumes/gloom-portrait.png"), COFFEE_BEAN("Fumes/coffee-portrait.png"),
        FUME_CARD("Cards/card_fumeshroom.png"), GLOOM_CARD("Cards/card_gloomshroom.png"), COFFEE_CARD("Cards/card_coffeebean.png"),
        PUFF_SHROOM("Night2/puff-portrait.png"),PUFF_CARD("Cards/card_puffshroom.png"),PUFF_BALL("Night2/PuffShroom_puff1.png"),BOBSLED("Night2/bobsled-portrait.png"),
        SUN_SHROOM("Night/shroom-portrait.png"),SHROOM_CARD("Cards/card_sunshroom.png"),NUT_ZOMBIE("Night/nut-portrait.png"),NIGHT_LAWN("Night/background2.jpg"),
        MARIGOLD("Garden/marigold-portrait.png"),MARIGOLD_CARD("Cards/card_marigold.png"),DANCER("Garden/dancer-portrait.png"),BACKUP("Garden/backup-portrait.png"),
        GARG("Actors15/garg-portrait.png"), JACK("Actors15/jack-portrait.png"), IMP("Actors15/imp-portrait.png"), JACK_WORD("Actors15/Sproing.png"),
        WINTER("Purple/winter-portrait.png"), COB("Purple/cob-portrait.png"),
        WINTER_CARD("Cards/card_wintermelon.png"), COB_CARD("Cards/card_cobcannon.png"),
        WINTER_BALL("Purple/WinterMelon_projectile.png"), WINTER_PARTS("Purple/WinterMelon_particles.png"),
        COB_BALL("Purple/CobCannon_cob.png"), POPCORN("Purple/CobCannon_popcorn.png"),
        COB_TARGET("Purple/CobCannon_target.png"), COB_SHADOW("Purple/CobCannon_target_shadow.png"),
        BLAST_MARK("Purple/BlastMark.png"),
        RED_PAPER("Purple/redpaper-head.png"), CHOOSER_GLOW("Purple/SeedChooser_Button_Glow.png"), CHOOSER_DISABLED("Purple/SeedChooser_Button_Disabled.png"),
        CORN("Actors10/corn-portrait.png"), MELON("Actors10/melon-portrait.png"),
        CORN_CARD("Cards/card_kernelpult.png"), MELON_CARD("Cards/card_melonpult.png"),
        KERNEL("Plants/Cornpult_kernal.png"), BUTTER("Plants/Cornpult_butter.png"), BUTTER_SPLAT("Plants/Cornpult_butter_splat.png"), MELON_BALL("Plants/Melonpult_melon.png"),
        MELON_PARTS("Plants/Melonpult_particles.png"),
        ZAMBONI("Zombies/Zomboni/1.gif"), ICE_TRAIL("Zombies/Zomboni/ice.png"), ICE_CAP("Zombies/Zomboni/ice_cap.png"),
        CAR_HOOD("Zombies/Zomboni/hood.png"), CAR_WHEEL("Zombies/Zomboni/wheel.png"), CAR_BRUSH("Zombies/Zomboni/brush.png"), CAR_PARTS("Zombies/Zomboni/parts.png"),
        BLACK_HELMET("Actors10/blackfootball-helmet.png"),
        GATLING("Plants/GatlingPea/1.gif"), GATLING_CARD("Cards/card_gatlingpea.png"),
        TORCHWOOD("Plants/Torchwood/1.gif"), TORCH_CARD("Cards/card_torchwood.png"), FIRE_PEA("Plants/FirePea.png"),
        FIRE_FLAME1("Plants/FirePea_flame1.png"), FIRE_FLAME2("Plants/FirePea_flame2.png"), FIRE_FLAME3("Plants/FirePea_flame3.png"),
        SEED_CHOOSER("Screen/SeedChooser.png"), SEED_CHOOSER_BUTTON("Screen/SeedChooserButton.png"),
        PEASHOOTER("Plants/Peashooter/1.gif"),
        CHOMPER("Plants/Chomper/1.gif"), CHOMPER_CARD("Cards/card_chomper.png"), REPEATER("Plants/Repeater/1.gif"), REPEATER_CARD("Cards/card_repeater.png"), FOOTBALL_HELMET("Actors7/football-helmet.png"), PAPER_ICON("Actors7/paper-icon.png"),
        SNOW_PEA("Plants/SnowPea/1.gif"), SNOW_CARD("Cards/card_snowpea.png"), ICE_PEA("Plants/IcePea.png"),
        DOOR1("Zombies/ScreenDoor/Zombie_screendoor1.png"), DOOR2("Zombies/ScreenDoor/Zombie_screendoor2.png"), DOOR3("Zombies/ScreenDoor/Zombie_screendoor3.png"),
        CARD("Cards/card_peashooter.png"),
        ZOMBIE_WALK("Zombies/Zombie/Zombie.gif"),
        ZOMBIE_ATTACK("Zombies/Zombie/ZombieAttack.gif"),
        SUN("Screen/Sun.gif"),
        PEA("Plants/PB00.gif"),
        LAWN("Map/map0.jpg"), DIRT_GARDEN("Map/background-unsodded.jpg"), THREE_ROW_LAWN("Map/three-row-lawn.png"),
        MENU("Screen/MainMenu.png"),
        SEED_BANK("Screen/ChooserBackground.png"),
        SUNFLOWER("Plants/SunFlower/1.gif"),
        SUNFLOWER_CARD("Cards/card_sunflower.png"),
        CHERRY("Plants/CherryBomb/1.gif"), CHERRY_CARD("Cards/card_cherrybomb.png"),
        POTATO("Plants/PotatoMine/1.gif"), POTATO_CARD("Cards/card_potatomine.png"),
        POTATO_MASHED("Plants/PotatoMine/PotatoMine_mashed.gif"), POTATO_WORD("Plants/PotatoMine/ExplosionSpudow.gif"),
        WALL_NUT("Plants/WallNut/1.gif"), WALL_CRACK1("Plants/WallNut/Wallnut_cracked1.gif"),WALL_CRACK2("Plants/WallNut/Wallnut_cracked2.gif"),WALL_CARD("Cards/card_wallnut.png"),
        BUCKET1("Zombies/Bucket/Zombie_bucket1.png"),BUCKET2("Zombies/Bucket/Zombie_bucket2.png"),BUCKET3("Zombies/Bucket/Zombie_bucket3.png"),
        TROPHY("Screen/SunflowerTrophy.png"),
        SEED_GLOW("Screen/SeedPacketGlow.png"), MOWED_HEAD("Death/ZombieHead.png"), MOWED_ARM("Death/ZombieArm.png"),
        CONE_PROP1("Death/cone1.png"), CONE_PROP2("Death/cone2.png"), CONE_PROP3("Death/cone3.png"),
        FLAG_PROP("Death/flag.png"), POLE_PROP("Death/pole.png"),
        POLE_RUN("Zombies/PoleVaultingZombie/PoleVaultingZombie.gif"),
        POLE_WALK("Zombies/PoleVaultingZombie/PoleVaultingZombieWalk.gif"),
        POLE_EAT("Zombies/PoleVaultingZombie/PoleVaultingZombieAttack.gif"),
        POLE_JUMP("Zombies/PoleVaultingZombie/PoleVaultingZombieJump.gif"),
        POLE_LAND("Zombies/PoleVaultingZombie/PoleVaultingZombieJump2.gif"),
        POLE_DEATH("Zombies/PoleVaultingZombie/PoleVaultingZombieDie.gif"),
        POLE_HEAD("Zombies/PoleVaultingZombie/PoleVaultingZombieHead.gif"),
        EXPLOSION("Plants/CherryBomb/Boom.gif"), CHARRED("Zombies/Zombie/BoomDie.gif"),
        EXPLOSION_CLOUD("Plants/CherryBomb/ExplosionCloud.png"), EXPLOSION_WORD("Plants/CherryBomb/ExplosionPowie.png"),
        ZOMBIES_WON("Screen/ZombiesWon.png"), ONE_ROW_LAWN("Map/one-row-lawn.png"),
        CONE_WALK("Zombies/ConeheadZombie/ConeheadZombie.gif"),
        CONE_ATTACK("Zombies/ConeheadZombie/ConeheadZombieAttack.gif"),
        ZOMBIE_DEATH("Zombies/Zombie/ZombieDie.gif"),
        ZOMBIE_HEAD("Zombies/Zombie/ZombieHead.gif"),
        FLAG_WALK("Zombies/FlagZombie/FlagZombie.gif"),
        FLAG_ATTACK("Zombies/FlagZombie/FlagZombieAttack.gif"),
        MOWER("Screen/car.png"), SHOVEL("Screen/shovel.png"), SHOVEL_SLOT("Screen/shovelSlot.png"),
        FLAG_METER("Screen/FlagMeter.png"), FLAG_PARTS("Screen/FlagMeterParts.png"),
        FLAG_LABEL("Screen/FlagMeterLevelProgress.png"), AWARD_BACKGROUND("Screen/AwardScreen_Back.jpg"),
        GARLIC(null), SPIKEWEED(null), SPIKEROCK(null), CACTUS(null),THREEPEATER(null),STARFRUIT(null),STAR_BALL("Plants/Starfruit/Star.gif"), TWIN_SUNFLOWER(null), SNORKEL(null),
        SPIKEWEED_CARD("Cards/card_spikeweed.png");

        private final String path;
        Key(String path) { this.path = path; }
    }

    // 原始僵尸素材共用166×144画布，脚底Y=143、身体中心X=107。
    // 活体和倒地统一缩放，不能分别裁边后再各自撑满一个显示框。
    private static final double ZOMBIE_SCALE = 0.92;
    private final Map<Key, Sprite> sprites = new EnumMap<>(Key.class);
    private final Map<Key,BufferedImage> smallShots=new EnumMap<>(Key.class);
    private final Map<Key, BufferedImage> lawnPatches = new EnumMap<>(Key.class);
    final LocalCharacterArt localCharacters;
    private final ZombieArt zombieArt;
    private final StageArt stageArt;
    private final RewardArt rewardArt;
    private final BucketArt bucketArt;
    private final ScreenDoorArt doorArt;
    private final AdvancedArt advancedArt;
    private final SurvivalArt survivalArt;
    private final VehicleDeathArt vehicleDeaths;
    private final PlantMotion plantMotion;
    private final UpgradeArt upgradeArt;
    private final HeavyZombieArt heavyArt;
    private final GardenArt gardenArt;
    private final NightArt nightArt;
    private final NightTwoArt nightTwoArt;
    final SurvivalThirtyArt thirtyArt;
    final ImitaterArt imitaterArt;
    final FlowerPotArt flowerPotArt=new FlowerPotArt();
    final RoofThreatArt roofArt;
    final PoolDefenseArt poolDefense;
    final LadderArt ladderArt;
    final CrazyDaveArt crazyDaveArt;
    final VaseArt vaseArt;
    final MenuSelectorArt menuSelector;
    private final SunArt sunArt;
    boolean drawPuff(Graphics2D g,pvz.model.PuffShroom plant,int x,int y){return nightTwoArt.puff(g,plant,x,y);}
    boolean drawPuffPreview(Graphics2D g,int x,int y,double time){return nightTwoArt.puffPose(g,x,y,time,-1,false);}
    boolean drawSunShroom(Graphics2D g,pvz.model.SunShroom plant,int x,int y){return nightArt.mushroom(g,plant,x,y);}
    boolean drawSunShroomPreview(Graphics2D g,int x,int y,double time){return nightArt.mushroomPreview(g,x,y,time);}
    boolean drawNutShellDrop(Graphics2D g,pvz.model.VisualEffect effect,double baseline){return nightArt.shellDrop(g,effect,baseline);}
    boolean drawMarigold(Graphics2D g,pvz.model.Marigold plant,int x,int y){return gardenArt.marigold(g,plant,x,y);}
    int heavyStateCount(){return heavyArt.stateCount();}
    boolean drawHeavyEffect(Graphics2D g,pvz.model.VisualEffect effect,double x,double baseline,boolean death){return poolDefense.effect(g,effect,x,baseline,death) || roofArt.effect(g,effect,x,baseline,death) || ladderArt.effect(g,effect,x,baseline,death) || thirtyArt.effect(g,effect,x,baseline,death) || nightTwoArt.effect(g,effect,x,baseline,death) || gardenArt.effect(g,effect,x,baseline,death) || heavyArt.effect(g,effect,x,baseline,death);}
    int smoothPlantCount(){return plantMotion.count();}
    BufferedImage plantFrame(Key key,double time){BufferedImage smooth=plantMotion.frame(key,time);Sprite sprite=sprites.get(key);return smooth!=null?smooth:sprite==null?null:sprite.frameAt(time);}
    int survivalStateCount(){return survivalArt.stateCount();}
    int blackStateCount(){return advancedArt.blackStateCount();}
    final BossArt bossArt;
    boolean drawPult(Graphics2D g,pvz.model.PlantType type,int x,int y,double time,double action,boolean butter){
        if(type==pvz.model.PlantType.CABBAGE_PULT){return bossArt.cabbage(g,x,y,time,action);}
        return type==pvz.model.PlantType.WINTER_MELON?upgradeArt.winter(g,x,y,time,action):survivalArt.pult(g,type,x,y,time,action,butter);
    }
    boolean drawCannon(Graphics2D g,pvz.model.CobCannon cannon,int x,int y){return upgradeArt.cannon(g,cannon,x,y);}
    boolean drawCannonPreview(Graphics2D g,int x,int y,double time){return upgradeArt.cannonPreview(g,x,y,time);}
    void drawCarDeath(Graphics2D g,pvz.model.VisualEffect effect,double baseline){vehicleDeaths.draw(this,g,effect,baseline);}
    int advancedStateCount(){return advancedArt.stateCount();}
    boolean drawChomper(Graphics2D g,pvz.model.Chomper plant,int x,int y){return advancedArt.drawChomper(g,plant,x,y);}
    boolean drawAdvancedDeath(Graphics2D g,pvz.model.VisualEffect effect,double x,double baseline){return bossArt.pogoEffect(g,effect,x,baseline,true) || poolDefense.effect(g,effect,x,baseline,true) || roofArt.effect(g,effect,x,baseline,true) || ladderArt.effect(g,effect,x,baseline,true) || thirtyArt.effect(g,effect,x,baseline,true) || nightTwoArt.effect(g,effect,x,baseline,true) || gardenArt.effect(g,effect,x,baseline,true) || heavyArt.effect(g,effect,x,baseline,true) || advancedArt.drawEffect(g,effect,x,baseline,true);}
    boolean drawAdvancedArm(Graphics2D g,pvz.model.VisualEffect effect,double baseline){return poolDefense.arm(g,effect,baseline) || ladderArt.arm(g,effect,baseline) || thirtyArt.arm(g,effect,baseline) || nightTwoArt.arm(g,effect,baseline) || gardenArt.arm(g,effect,baseline) || advancedArt.drawArm(g,effect,baseline);}
    BufferedImage advancedHead(pvz.model.VisualEffect effect){return advancedArt.head(effect);}
    void drawDoorDrop(Graphics2D g,pvz.model.VisualEffect e,double baseline){doorArt.drop(g,e,baseline);}
    void drawBucketDrop(Graphics2D g,pvz.model.VisualEffect e,double baseline){bucketArt.drop(g,e,baseline);}
    int rewardStateCount() { return rewardArt.stateCount(); }
    boolean drawMine(Graphics2D g, pvz.model.PotatoMine mine, int x, int y) { return rewardArt.drawMine(g,mine,x,y); }
    boolean drawSilverTrophy(Graphics2D g, int x, int y, int width, int height) {
        Sprite sprite=sprites.get(Key.TROPHY);if(sprite==null){return false;}
        BufferedImage trophy=sprite.canvasAt(0,false);
        g.drawImage(trophy,x,y,x+width,y+height,0,0,trophy.getWidth()/2,trophy.getHeight(),null);return true;
    }
    private final Map<BufferedImage, Double> jumpAnchors = new java.util.WeakHashMap<>();

    final FumeArt fumes;
    final MagnetShroomArt magnetArt;
    final GraveArt graves;
    final IceShroomArt iceShroom;
    final PoolArt pool;
    final CobArt cobArt;
    private MelonImpactArt melonImpact, winterMelonImpact;
    GameAssets() { this(value -> { }); }

    GameAssets(java.util.function.IntConsumer progress) {
        // 大图集先入队，短任务填补空闲线程。依赖主素材表的构造留到批次结束后。
        try (AssetLoader loader = new AssetLoader(progress)) {
            var heavyArtTask = loader.submit(HeavyZombieArt::new);
            var thirtyArtTask = loader.submit(SurvivalThirtyArt::new);
            var localCharactersTask = loader.submit(LocalCharacterArt::new);
            var zombieArtTask = loader.submit(ZombieArt::new);
            var advancedArtTask = loader.submit(AdvancedArt::new);
            var ladderArtTask = loader.submit(LadderArt::new);
            var roofArtTask = loader.submit(RoofThreatArt::new);
            var survivalArtTask = loader.submit(SurvivalArt::new);
            var upgradeArtTask = loader.submit(UpgradeArt::new);
            var gardenArtTask = loader.submit(GardenArt::new);
            var nightArtTask = loader.submit(NightArt::new);
            var nightTwoArtTask = loader.submit(NightTwoArt::new);
            var poolDefenseTask = loader.submit(PoolDefenseArt::new);
            var vehicleDeathsTask = loader.submit(VehicleDeathArt::new);
            var bossArtTask = loader.submit(BossArt::new);
            var stageArtTask = loader.submit(StageArt::new);
            var rewardArtTask = loader.submit(RewardArt::new);
            var bucketArtTask = loader.submit(BucketArt::new);
            var doorArtTask = loader.submit(ScreenDoorArt::new);
            var plantMotionTask = loader.submit(PlantMotion::new);
            var imitaterArtTask = loader.submit(ImitaterArt::new);
            var crazyDaveArtTask = loader.submit(CrazyDaveArt::new);
            var vaseArtTask = loader.submit(VaseArt::new);
            var menuSelectorTask = loader.submit(MenuSelectorArt::new);
            var sunArtTask = loader.submit(SunArt::new);

            zombieArt = loader.take(zombieArtTask);
            advancedArt = loader.take(advancedArtTask);
            ladderArt = loader.take(ladderArtTask);
            roofArt = loader.take(roofArtTask);
            survivalArt = loader.take(survivalArtTask);
            upgradeArt = loader.take(upgradeArtTask);
            thirtyArt = loader.take(thirtyArtTask);
            localCharacters = loader.take(localCharactersTask);
            gardenArt = loader.take(gardenArtTask);
            nightArt = loader.take(nightArtTask);
            nightTwoArt = loader.take(nightTwoArtTask);
            poolDefense = loader.take(poolDefenseTask);
            vehicleDeaths = loader.take(vehicleDeathsTask);
            bossArt = loader.take(bossArtTask);
            stageArt = loader.take(stageArtTask);
            rewardArt = loader.take(rewardArtTask);
            bucketArt = loader.take(bucketArtTask);
            doorArt = loader.take(doorArtTask);
            plantMotion = loader.take(plantMotionTask);
            imitaterArt = loader.take(imitaterArtTask);
            crazyDaveArt = loader.take(crazyDaveArtTask);
            vaseArt = loader.take(vaseArtTask);
            menuSelector = loader.take(menuSelectorTask);
            sunArt = loader.take(sunArtTask);
            heavyArt = loader.take(heavyArtTask);
        }
        loadSprites(progress);
        fumes=new FumeArt(image(Key.PUFF_BALL));
        magnetArt=new MagnetShroomArt();
        graves=new GraveArt(image(Key.TOMBSTONES),image(Key.TOMBSTONE_MOUNDS),
                image(Key.GRAVE_ROCK_CHIPS),image(Key.GRAVE_DIRT_CHIPS));
        cobArt=new CobArt(image(Key.POPCORN),trimmedImage(Key.COB_BALL));
        iceShroom=new IceShroomArt(this);
        pool=new PoolArt(this);
    }
    private void loadSprites(java.util.function.IntConsumer progress){
        // 用此开关验证完全没有素材时的回退，不必删除或挪动任何文件。
        if (Boolean.getBoolean("pvz.assets.disabled")) { return; }
        Key[] keys=Key.values();
        for (Key key : keys) {
            progress.accept(72 + 11 * key.ordinal() / keys.length);
            if(key.path==null){continue;}
            Sprite suppliedCard=localCharacters.card(key);
            if(suppliedCard!=null){sprites.put(key,suppliedCard);continue;}
            if(key.path.startsWith("Plants/") || key.path.startsWith("Zombies/") || key.path.startsWith("Cards/")){
                Sprite supplied=localCharacters.load(key.path);
                if(supplied!=null){
                    if(key==Key.ZOMBIE_HEAD){supplied.preparePieces();}
                    sprites.put(key,supplied);
                    continue;
                }
            }
            URL resource = GameAssets.class.getResource("/graphics/" + key.path);
            if (resource == null) { continue; }
            try {
                Sprite sprite = Sprite.load(resource);
                if (key == Key.ZOMBIE_HEAD) { sprite.preparePieces(); }
                sprites.put(key, sprite);
            } catch (IOException | RuntimeException e) {
                System.err.println("素材无法读取，将使用绘图替代：" + key.path + "（" + e.getMessage() + "）");
            }
        }
    }

    boolean has(Key key) { return sprites.containsKey(key); }
    void prepareGameplay(){
        VehicleExplosionArt.prepare(image(Key.EXPLOSION_CLOUD));
        prepareMelonImpacts();
        heavyArt.prepareDisarmedJack();
        for(Key key:new Key[]{Key.POLE_JUMP,Key.POLE_LAND}){
            Sprite sprite=sprites.get(key);
            if(sprite==null){continue;}
            for(BufferedImage frame:sprite.preparationFrames()){poleAnchor(frame, ZOMBIE_SCALE, ZOMBIE_SCALE);}
        }
        for(Key key:new Key[]{Key.ONE_ROW_LAWN,Key.THREE_ROW_LAWN}){
            Sprite sprite=sprites.get(key);if(sprite!=null){lawnPatches.put(key,LawnPatch.soften(sprite.canvasAt(0,false)));}
        }
        for(Key key:new Key[]{Key.PEASHOOTER,Key.SNOW_PEA,Key.REPEATER,Key.GATLING}){
            Sprite sprite=sprites.get(key);if(sprite==null){continue;}
            java.util.List<BufferedImage> smooth=plantMotion.frames(key);
            for(BufferedImage frame:smooth.isEmpty()?sprite.preparationFrames():smooth){PlantArt.prepare(frame);}
        }
    }
    private void prepareMelonImpacts(){
        if(melonImpact==null){melonImpact=new MelonImpactArt(image(Key.MELON_PARTS));}
        if(winterMelonImpact==null){winterMelonImpact=new MelonImpactArt(image(Key.WINTER_PARTS));}
    }
    void drawMelonImpact(Graphics2D g,int x,int y,double age,boolean ice){
        prepareMelonImpacts();
        (ice?winterMelonImpact:melonImpact).draw(g,x,y,age);
    }
    int nativeStateCount() { return zombieArt.stateCount(); }
    int stageStateCount() { return stageArt.stateCount(); }
    BufferedImage image(Key key) { Sprite sprite = sprites.get(key);return sprite == null ? null : sprite.canvasAt(0, false); }
    /** 图鉴和种子袋共用原角色头像；缺少整身图的护甲键仍交给原角色组合绘制。 */
    BufferedImage characterPortrait(Key key){
        BufferedImage supplied=localCharacters.portrait(key);if(supplied!=null){return supplied;}
        return switch(key){
            case CORN,MELON,WINTER,COB,MARIGOLD,CATTAIL,IMITATER,UMBRELLA,ROOF_POT,ROOF_MAGNET,
                    GARG,RED_GARG,SIGN_GARG,RED_SIGN_GARG,JACK,IMP,DANCER,BACKUP,BALLOON,DIGGER,LADDER_ZOMBIE,CATAPULT,
                    BUNGEE,DOLPHIN,TALL_NUT_ZOMBIE,BOBSLED,NUT_ZOMBIE -> trimmedImage(key);
            case CABBAGE -> bossArt.cabbageIcon();
            default -> null;
        };
    }
    void drawPumpkinLayer(Graphics2D g,int x,int y,double time,int damage,boolean rear){
        Key key=rear?Key.PUMPKIN_BACK:damage==2?Key.PUMPKIN_CRACKED:damage==1?Key.PUMPKIN_DAMAGED:Key.PUMPKIN_FRONT;
        Sprite sprite=sprites.get(key);
        if(sprite!=null){
            // GIF前后层画布不同：分别居中，共用开口高度和前层底沿，不能把细后缘当成完整外壳定位。
            Graphics2D shell=(Graphics2D)g.create();
            // 使用同一个比例，保留原南瓜的厚度；前后层共享底沿，不能横向拉宽、纵向压扁。
            BufferedImage frame=sprite.canvasAt(time,false);double size=.88;
            shell.translate(x-frame.getWidth()*size/2,rear?y+2:y+48-frame.getHeight()*size);shell.scale(size,size);
            SpriteBlitter.draw(shell,frame);shell.dispose();return;
        }
        if(rear){g.setColor(new java.awt.Color(160,75,22));g.fillOval(x-43,y+1,86,28);return;}
        g.setColor(new java.awt.Color(damage==0?245:210,112,23));g.fillRoundRect(x-44,y+11,88,36,15,15);
        g.setColor(new java.awt.Color(98,44,20));g.fillOval(x-21,y+18,11,8);g.fillOval(x+10,y+18,11,8);g.drawArc(x-15,y+22,30,14,180,180);
        if(damage>0){g.drawLine(x-39,y+13,x-30,y+29);}
        if(damage==2){g.drawLine(x+33,y+12,x+27,y+31);}
    }
    BufferedImage trimmedImage(Key key) { Sprite sprite = sprites.get(key);return sprite == null ? null : sprite.frameAt(0); }
    void drawIceTrail(Graphics2D graphics,double start,int row,double remaining){
        BufferedImage tile=image(Key.ICE_TRAIL),cap=image(Key.ICE_CAP);
        int x=(int)Math.floor(start),y=row*pvz.model.GameConfig.CELL_HEIGHT+16,height=59,right=pvz.model.GameConfig.LAWN_WIDTH;
        if(x>=right){return;}
        Graphics2D g=(Graphics2D)graphics.create();g.clipRect(0,row*pvz.model.GameConfig.CELL_HEIGHT,right,pvz.model.GameConfig.CELL_HEIGHT);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER,(float)Math.min(1,remaining/.1)));
        if(tile!=null){
            // 从右边固定拼接原图；前端只裁切，绝不把一张冰面拉伸成整条冰道。
            int left=x+13,first=Math.floorMod(right-left,tile.getWidth());if(first==0){first=tile.getWidth();}
            if(left<right){g.drawImage(tile,left,y,left+first,y+height,tile.getWidth()-first,0,tile.getWidth(),tile.getHeight(),null);}
            for(int at=left+first;at<right;at+=tile.getWidth()){g.drawImage(tile,at,y,tile.getWidth(),height,null);}
            if(cap!=null){g.drawImage(cap,x,y,cap.getWidth(),height,null);}
        }else{g.setColor(new java.awt.Color(172,221,240));g.fillRoundRect(x,y,right-x+15,height,25,25);}
        g.dispose();
    }
    boolean drawIdleZombie(Graphics2D g, pvz.model.Zombie zombie, double baseline, double time, int index) {
        if(zombie instanceof pvz.model.PogoZombie pogo){return bossArt.pogo(g,pogo,(int)zombie.getX(),(int)baseline);}
        if(poolDefense.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(roofArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(ladderArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(thirtyArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(nightTwoArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(nightArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(gardenArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(heavyArt.zombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(zombie instanceof pvz.model.Zomboni car){return survivalArt.car(g,car,baseline,time,true);}
        if(advancedArt.drawZombie(g,zombie,baseline,time+index*.37,true)){return true;}
        if(zombie instanceof pvz.model.ScreenDoorZombie door && door.getShield()>0){return doorArt.draw(g,door,baseline,time+index*.37,true);}
        if(zombie instanceof pvz.model.BucketheadZombie bucket && bucket.getArmor()>0){return bucketArt.draw(g,bucket,baseline,time+index*.37,true);}
        if(zombie instanceof pvz.model.PoleVaultingZombie){return rewardArt.drawPoleIdle(g,zombie,baseline,time,index);}
        return stageArt.drawIdle(g, zombie, baseline, time, index);
    }
    boolean drawCharred(Graphics2D g, double x, double baseline, double age) { return stageArt.drawCharred(g, x, baseline, age); }

    boolean drawRegion(Key key, Graphics2D g, int x, int y, int w, int h, int sx, int sy, int sw, int sh) {
        Sprite sprite = sprites.get(key);
        if (sprite == null) { return false; }
        g.drawImage(SpriteBlitter.plantColor(g,sprite.canvasAt(0,false)),x,y,x+w,y+h,sx,sy,sx+sw,sy+sh,null);
        return true;
    }

    boolean drawBattleBackground(Graphics2D g, int width, int height) {
        return drawBattleBackground(g, width, height, false);
    }
    boolean drawBattleBackground(Graphics2D g, int width, int height, boolean firstLevel) {
        return drawBattleBackground(g, width, height, firstLevel, 0);
    }
    boolean drawBattleBackground(Graphics2D g, int width, int height, boolean firstLevel, int housePan) {
        return drawBattleBackground(g,width,height,firstLevel,housePan,false);
    }
    boolean drawBattleBackground(Graphics2D g,int width,int height,boolean firstLevel,int housePan,boolean night){
        Sprite sprite = sprites.get(night?Key.NIGHT_LAWN:firstLevel ? Key.DIRT_GARDEN : Key.LAWN);
        if (sprite == null && firstLevel) { sprite = sprites.get(Key.LAWN); }
        if (sprite == null) { return false; }
        BufferedImage background = sprite.frameAt(0);
        int top = GamePanel.LAWN_Y, bottom = GamePanel.lawnViewY(pvz.model.GameConfig.LAWN_HEIGHT);
        // 向左看房屋时，背景和草坪使用同一平移量，不能只把僵尸拖到屏幕外。
        int shift = (int) Math.round(housePan * (double)PlantPlacement.LAWN_SOURCE_WIDTH / width);
        int sourceLeft = PlantPlacement.LAWN_SOURCE_LEFT - shift, sourceRight = sourceLeft + PlantPlacement.LAWN_SOURCE_WIDTH;
        g.drawImage(background, 0, 0, width, top, sourceLeft, 0, sourceRight, PlantPlacement.LAWN_SOURCE_TOP, null);
        g.drawImage(background, 0, top, width, bottom, sourceLeft, PlantPlacement.LAWN_SOURCE_TOP, sourceRight, PlantPlacement.LAWN_SOURCE_BOTTOM, null);
        g.drawImage(background, 0, bottom, width, height, sourceLeft, PlantPlacement.LAWN_SOURCE_BOTTOM, sourceRight, PlantPlacement.BACKGROUND_HEIGHT, null);
        return true;
    }
    boolean drawThreeRowLawn(Graphics2D g) {
        if (!has(Key.DIRT_GARDEN) || !has(Key.THREE_ROW_LAWN)) { return false; }
        Sprite sprite = sprites.get(Key.THREE_ROW_LAWN);
        g.drawImage(lawnPatches.computeIfAbsent(Key.THREE_ROW_LAWN,k->LawnPatch.soften(sprite.canvasAt(0,false))), -14, pvz.model.GameConfig.CELL_HEIGHT - 12,
                pvz.model.GameConfig.LAWN_WIDTH + 28, pvz.model.GameConfig.CELL_HEIGHT * 3 + 24, null);
        return true;
    }
    boolean drawLimitedLawn(Graphics2D g, pvz.model.LevelConfig level) {
        if (level == pvz.model.LevelConfig.SECOND) { return drawThreeRowLawn(g); }
        if (level != pvz.model.LevelConfig.FIRST || !has(Key.DIRT_GARDEN) || !has(Key.ONE_ROW_LAWN)) { return false; }
        g.drawImage(lawnPatches.computeIfAbsent(Key.ONE_ROW_LAWN,k->LawnPatch.soften(sprites.get(k).canvasAt(0,false))), -14,
                pvz.model.GameConfig.CELL_HEIGHT * 2 - 12, pvz.model.GameConfig.LAWN_WIDTH + 28,
                pvz.model.GameConfig.CELL_HEIGHT + 24, null);
        return true;
    }
    boolean drawPhase(Key key, Graphics2D graphics, int x, int y, int width, int height, double progress) {
        Sprite sprite = sprites.get(key);
        if (sprite == null) { return false; }
        graphics.drawImage(SpriteBlitter.plantColor(graphics,sprite.canvasPhase(Math.min(.999999, Math.max(0, progress)))), x, y, width, height, null);
        return true;
    }

    boolean drawPeashooter(Graphics2D g, int x, int y, double idleTime, double actionAge) {
        return drawPeashooter(g,x,y,idleTime,actionAge,false);
    }
    boolean drawPeashooter(Graphics2D g,int x,int y,double idleTime,double actionAge,boolean ice){
        return drawPeashooter(g,x,y,idleTime,actionAge,ice?pvz.model.PlantType.SNOW_PEA:pvz.model.PlantType.PEASHOOTER);
    }
    boolean drawPeashooter(Graphics2D g,int x,int y,double idleTime,double actionAge,pvz.model.PlantType type){
        Sprite sprite = sprites.get(type==pvz.model.PlantType.GATLING_PEA?Key.GATLING:type==pvz.model.PlantType.REPEATER?Key.REPEATER:type==pvz.model.PlantType.SNOW_PEA?Key.SNOW_PEA:Key.PEASHOOTER);
        if (sprite == null) { return false; }
        Key key=type==pvz.model.PlantType.GATLING_PEA?Key.GATLING:type==pvz.model.PlantType.REPEATER?Key.REPEATER:type==pvz.model.PlantType.SNOW_PEA?Key.SNOW_PEA:Key.PEASHOOTER;
        PlantArt.pea(g, plantFrame(key,idleTime), x, y, idleTime, actionAge,type);
        return true;
    }
    double peaShotY(pvz.model.Projectile shot,double centerY) {
        Sprite sprite=sprites.get(shot.getSourceType()==pvz.model.PlantType.GATLING_PEA?Key.GATLING:shot.getSourceType()==pvz.model.PlantType.REPEATER?Key.REPEATER:shot.getSourceType()==pvz.model.PlantType.SNOW_PEA?Key.SNOW_PEA:Key.PEASHOOTER);
        Key key=shot.getSourceType()==pvz.model.PlantType.GATLING_PEA?Key.GATLING:shot.getSourceType()==pvz.model.PlantType.REPEATER?Key.REPEATER:shot.getSourceType()==pvz.model.PlantType.SNOW_PEA?Key.SNOW_PEA:Key.PEASHOOTER;
        return sprite==null?centerY+35+(-5-35)*PlantArt.SCALE*pvz.model.ActorGeometry.plantSize(shot.getSourceType())
                :PlantArt.muzzleY(plantFrame(key,shot.getPoseTime()),shot.getSourceX(),centerY,shot.getPoseTime(),shot.getActionAge(),shot.getSourceType());
    }

    boolean drawPlantGlow(Graphics2D g, int x, int y, double time, double glow) {
        Sprite sprite = sprites.get(Key.SUNFLOWER);
        if (sprite == null) { return false; }
        PlantArt.flower(g, plantFrame(Key.SUNFLOWER,time), x, y, glow);
        return true;
    }

    boolean drawStretch(Key key, Graphics2D graphics, int x, int y, int width, int height) {
        Sprite sprite = sprites.get(key);
        if (sprite == null) { return false; }
        graphics.drawImage(SpriteBlitter.plantColor(graphics,sprite.frameAt(0)), x, y, width, height, null);
        return true;
    }

    boolean draw(Key key, Graphics2D graphics, int x, int y, int width, int height, double seconds) {
        if(key==Key.SUN && sunArt.draw(graphics,x,y,width,height,seconds)){return true;}
        Sprite sprite = sprites.get(key);
        if (sprite == null) { return false; }
        BufferedImage image = SpriteBlitter.plantColor(graphics,plantFrame(key,seconds));
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        graphics.drawImage(image, x + (width - w) / 2, y + (height - h) / 2, w, h, null);
        return true;
    }
    /** 同类小弹丸共用已缩好的图，移动只改变绘制坐标。 */
    boolean drawSmallShot(Key key,Graphics2D graphics,int x,int y,int width,int height){
        if(!has(key)){return false;}
        BufferedImage image=smallShots.computeIfAbsent(key,k->{
            BufferedImage tile=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=tile.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            draw(k,g,0,0,width,height,0);g.dispose();return tile;
        });
        SpriteBlitter.drawAt(graphics,image,x,y);return true;
    }

    boolean drawLawn(Graphics2D graphics, int x, int y, int width, int height) {
        Sprite sprite = sprites.get(Key.LAWN);
        if (sprite == null) { return false; }
        BufferedImage image = sprite.frameAt(0);
        if (image.getWidth() < 990 || image.getHeight() < 575) { return false; }
        // 原图包含房屋和道路，仅取草地区域，铺满逻辑的 5×9 战场。
        graphics.drawImage(image, x, y, x + width, y + height, 250, 85, 990, 575, null);
        return true;
    }

    boolean drawGarden(Graphics2D graphics, int x, int y, int width, int height) {
        Sprite sprite = sprites.get(Key.LAWN);
        if (sprite == null) { return false; }
        graphics.drawImage(sprite.frameAt(0), x, y, x + width, y + height, 107, 70, 1080, 590, null);
        return true;
    }

    boolean drawOnce(Key key, Graphics2D graphics, int x, int y, int width, int height, double seconds) {
        Sprite sprite = sprites.get(key);
        if (sprite == null) { return false; }
        BufferedImage image = SpriteBlitter.plantColor(graphics,sprite.frameOnce(seconds));
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int w = (int) Math.round(image.getWidth() * scale);
        int h = (int) Math.round(image.getHeight() * scale);
        graphics.drawImage(image, x + (width - w) / 2, y + (height - h) / 2, w, h, null);
        return true;
    }

    boolean drawZombiePose(Key key, Graphics2D graphics, double centerX, double baselineY,
            double seconds, boolean armLost, boolean eating, boolean cone) {
        double period = eating ? pvz.model.WalkMotion.EAT_SECONDS : pvz.model.WalkMotion.STRIDE / 13;
        return zombieArt.draw(graphics, key, centerX, baselineY, seconds / period, armLost, eating, cone ? 0 : 3);
    }

    boolean drawZombie(Graphics2D graphics, pvz.model.Zombie zombie, double baseline, double time) {
        if(zombie instanceof pvz.model.PogoZombie pogo){return bossArt.pogo(graphics,pogo,(int)zombie.getX(),(int)baseline);}
        if(poolDefense.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(roofArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(ladderArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(thirtyArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(nightTwoArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(nightArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(gardenArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(heavyArt.zombie(graphics,zombie,baseline,time,false)){return true;}
        if(zombie instanceof pvz.model.Zomboni car){return survivalArt.car(graphics,car,baseline,time,false);}
        if(advancedArt.drawZombie(graphics,zombie,baseline,time,false)){return true;}
        if(zombie instanceof pvz.model.ScreenDoorZombie door && door.getShield()>0){return doorArt.draw(graphics,door,baseline,time,false);}
        if(zombie instanceof pvz.model.BucketheadZombie bucket && bucket.getArmor()>0){return bucketArt.draw(graphics,bucket,baseline,time,false);}
        if (zombie instanceof pvz.model.PoleVaultingZombie pole) {
            return drawPole(graphics, zombie.getX(), baseline, pole.hasPole(), pole.isEating(),
                    pole.isJumping() ? pole.getJumpProgress() : -1, zombie.getAnimationPhase(),zombie.isChilled());
        }
        boolean flag = zombie instanceof pvz.model.FlagZombie;
        int stage = zombie instanceof pvz.model.ConeheadZombie cone ? cone.getConeStage() : 3;
        Key key = flag ? (zombie.isEating() ? Key.FLAG_ATTACK : Key.FLAG_WALK)
                : stage < 3 ? (zombie.isEating() ? Key.CONE_ATTACK : Key.CONE_WALK)
                : (zombie.isEating() ? Key.ZOMBIE_ATTACK : Key.ZOMBIE_WALK);
        return zombieArt.draw(graphics, key, zombie.getX(), baseline, zombie.getAnimationPhase(), zombie.isArmLost(),
                zombie.isEating(), stage,zombie.isChilled());
    }

    boolean drawLastPose(Graphics2D graphics, pvz.model.VisualEffect effect, double x, double baseline) {
        if(bossArt.pogoEffect(graphics,effect,x,baseline,false)){return true;}
        if(poolDefense.effect(graphics,effect,x,baseline,false)){return true;}
        if(roofArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(ladderArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(thirtyArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(nightTwoArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(gardenArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(heavyArt.effect(graphics,effect,x,baseline,false)){return true;}
        if(advancedArt.drawEffect(graphics,effect,x,baseline,false)){return true;}
        if (effect.wasPoleVaulter()) {
            return drawPole(graphics, x, baseline, effect.carriedPole(), effect.wasEating(), effect.getJumpProgress(), effect.getPosePhase());
        }
        Key key = effect.wasFlag() ? (effect.wasEating() ? Key.FLAG_ATTACK : Key.FLAG_WALK)
                : (effect.wasEating() ? Key.ZOMBIE_ATTACK : Key.ZOMBIE_WALK);
        return zombieArt.draw(graphics, key, x, baseline, effect.getPosePhase(), effect.wasArmLost(),
                effect.wasEating(), 3);
    }
    boolean drawMowedPose(Graphics2D g,pvz.model.VisualEffect effect,double x,double baseline) {
        if(gardenArt.effect(g,effect,x,baseline,false)){return true;}
        if(heavyArt.effect(g,effect,x,baseline,false)){return true;}
        if(advancedArt.drawEffect(g,effect,x,baseline,false)){return true;}
        if(effect.wasPoleVaulter()){return drawPole(g,x,baseline,false,effect.wasEating(),-1,effect.getPosePhase());}
        return zombieArt.draw(g,Key.ZOMBIE_WALK,x,baseline,effect.getPosePhase(),effect.wasArmLost(),effect.wasEating(),3);
    }

    boolean drawPole(Graphics2D graphics, double x, double baseline, boolean pole, boolean eating, double jump, double phase) {
        return drawPole(graphics,x,baseline,pole,eating,jump,phase,false);
    }
    private boolean drawPole(Graphics2D graphics,double x,double baseline,boolean pole,boolean eating,double jump,double phase,boolean chilled){
        Key key = jump >= 0 ? (jump < .42 ? Key.POLE_JUMP : Key.POLE_LAND)
                : eating ? Key.POLE_EAT : pole ? Key.POLE_RUN : Key.POLE_WALK;
        Sprite sprite = sprites.get(key);if (sprite == null) { return false; }
        BufferedImage frame = sprite.canvasPhase(jump >= 0 ? Math.min(.99999, jump < .42 ? jump / .42 : (jump - .42) / .58) : phase);
        if (jump >= 0) {
            // 原GIF两段跳跃带有横移，横移已由模型负责。用球衣中心抵消素材自身位移，避免叠加或接段回跳。
            var transform = graphics.getTransform();
            double anchor = poleAnchor(frame, ZOMBIE_SCALE * transform.getScaleX(), ZOMBIE_SCALE * transform.getScaleY());
            var pose = new java.awt.geom.AffineTransform();
            pose.translate(x - anchor * ZOMBIE_SCALE, baseline - 200 * ZOMBIE_SCALE);
            // 球衣中心仍跟随每帧变化，动画帧缩放后的像素可以在不同僵尸之间复用。
            pose.scale(ZOMBIE_SCALE, ZOMBIE_SCALE);SpriteBlitter.draw(graphics,chilled?sprite.cold(frame):frame,pose);
        } else { drawPoleCanvas(graphics, chilled?sprite.cold(frame):frame, x, baseline); }
        return true;
    }
    private double poleAnchor(BufferedImage frame, double sx, double sy) {
        if (sx <= 0 || sy <= 0 || sx > 4 || sy > 4 || Boolean.getBoolean("pvz.render.cache.disabled")) {
            return jumpAnchors.computeIfAbsent(frame, this::poleTorsoX);
        }
        // 双线性采样会改变轮廓边缘。用最终像素测量锚点，避免换帧时球衣左右抖动。
        var rendered = SpriteBlitter.scaled(frame, sx, sy);
        double center = jumpAnchors.computeIfAbsent(rendered.image(), this::poleTorsoX);
        return (rendered.left() + center) / sx;
    }

    private double poleTorsoX(BufferedImage frame) {
        int width=frame.getWidth(),height=frame.getHeight();
        int[] pixels=frame.getRGB(0,0,width,height,null,0,width);
        long sum=0,count=0;
        for(int y=0;y<height;y++){for(int x=0;x<width;x++){
            int pixel=pixels[y*width+x],r=pixel>>16&255,green=pixel>>8&255,blue=pixel&255;
            if((pixel>>>24)>150 && r>95 && r>green*1.5 && r>blue*1.4){sum+=x;count++;}
        }}
        return count==0?236:sum/(double)count;
    }
    boolean drawPoleDeath(Graphics2D g, double x, double baseline, double seconds) {
        Sprite body = sprites.get(Key.POLE_DEATH), head = sprites.get(Key.POLE_HEAD);
        if (body == null) { return false; }
        drawPoleCanvas(g, body.canvasAt(seconds, true), x, baseline);
        if (head != null) { drawPoleCanvas(g, head.canvasAt(seconds, true), x, baseline); }
        return true;
    }
    private void drawPoleCanvas(Graphics2D g, BufferedImage frame, double x, double baseline) {
        // 所有动作共用348×218画布与脚底锚点，不能逐帧裁边后撑满。
        var transform = new java.awt.geom.AffineTransform();
        transform.translate(x - 236 * ZOMBIE_SCALE, baseline - 200 * ZOMBIE_SCALE);
        transform.scale(ZOMBIE_SCALE, ZOMBIE_SCALE);SpriteBlitter.draw(g,frame,transform);
    }

    boolean drawFallingPart(Graphics2D graphics, pvz.model.VisualEffect effect, double baseline, boolean arm) {
        Sprite.Piece piece = arm ? zombieArt.arm(effect.wasEating(), effect.getPosePhase())
                : zombieArt.cone(effect.wasEating(), effect.getPosePhase());
        if (piece == null) { return false; }
        double startX = effect.getX() + (piece.centerX() - 107) * ZOMBIE_SCALE;
        double startY = baseline + (piece.centerY() - ZombieArt.ANCHOR_Y) * ZOMBIE_SCALE;
        double age = effect.getAge();
        double release = age;
        double tilt = arm ? -1.2 : -3.8;
        double restHalf = ZOMBIE_SCALE * (Math.abs(piece.image().getWidth() * Math.sin(tilt))
                + Math.abs(piece.image().getHeight() * Math.cos(tilt))) * .5;
        double floor = baseline - Math.max(4, restHalf + 2);
        double launchY = arm ? -12 : -65;
        double landingTime = (-launchY + Math.sqrt(launchY * launchY + 720 * Math.max(0, floor - startY))) / 360;
        double falling = Math.min(release, landingTime);
        double sinceLanding = Math.max(0, release - landingTime);
        double bounce = release > landingTime ? 3 * Math.abs(Math.sin(sinceLanding * 16)) * Math.exp(-sinceLanding * 9) : 0;
        double x = startX + (arm ? -22 : -30) * falling;
        double y = Math.min(floor, startY + launchY * falling + 180 * falling * falling) - bounce;
        double angle = tilt * Math.min(1, release / Math.max(.15, landingTime));
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(new java.awt.Color(42, 58, 29, (int) (34 * Math.min(1, release / Math.max(.1, landingTime)))));
        g.fillOval((int) x - 10, (int) baseline - 3, 22, 5);
        if (sinceLanding > 0 && sinceLanding < .28) {
            g.setColor(new java.awt.Color(181, 165, 100, (int) (85 * (1 - sinceLanding / .28))));
            for (int i = 0; i < 4; i++) {
                int dx = (int) ((i - 1.5) * (7 + sinceLanding * 30));
                g.fillOval((int) x + dx, (int) baseline - 4 - i % 2 * 2, 4, 3);
            }
        }
        g.translate(x, y); g.rotate(angle);
        g.scale(ZOMBIE_SCALE, ZOMBIE_SCALE);
        g.drawImage(piece.image(), -piece.image().getWidth() / 2, -piece.image().getHeight() / 2, null);
        g.dispose();
        return true;
    }

    boolean drawDeathBody(Graphics2D graphics, double centerX, double baselineY, double seconds) {
        Sprite sprite = sprites.get(Key.ZOMBIE_DEATH);
        if (sprite == null) { return false; }
        Graphics2D body = zombieCanvas(graphics, centerX, baselineY);
        sprite.drawAt(body,seconds,true);
        body.dispose();
        return true;
    }
    boolean drawFlagDeath(Graphics2D g, double x, double baseline, double seconds, boolean armLost) {
        return zombieArt.drawFlagDeath(g, x, baseline, seconds, armLost);
    }

    boolean drawDeathHead(Graphics2D graphics, double centerX, double baselineY, double seconds) {
        Sprite sprite = sprites.get(Key.ZOMBIE_HEAD);
        if (sprite == null) { return false; }
        Sprite.Piece first = sprite.pieceOnce(0);
        Sprite.Piece frame = sprite.pieceOnce(seconds);
        double headX = centerX + (87.5 - 107) * ZOMBIE_SCALE
                + (frame.centerX() - first.centerX()) * ZOMBIE_SCALE;
        // 保留素材的上抛/滚动轨迹，把竖直位移映射到草坪地面，避免掉到下一行。
        double headY = baselineY + (45.5 - 143) * ZOMBIE_SCALE
                + (frame.centerY() - first.centerY()) * 0.55;
        int w = (int) Math.round(frame.image().getWidth() * ZOMBIE_SCALE);
        int h = (int) Math.round(frame.image().getHeight() * ZOMBIE_SCALE);
        graphics.drawImage(frame.image(), (int) Math.round(headX - w / 2.0),
                (int) Math.round(headY - h / 2.0), w, h, null);
        return true;
    }

    private Graphics2D zombieCanvas(Graphics2D graphics, double centerX, double baselineY) {
        Graphics2D body = (Graphics2D) graphics.create();
        body.translate(centerX - 107 * ZOMBIE_SCALE, baselineY - 143 * ZOMBIE_SCALE);
        body.scale(ZOMBIE_SCALE, ZOMBIE_SCALE);
        return body;
    }

}

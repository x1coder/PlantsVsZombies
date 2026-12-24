package pvz;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import pvz.CampaignModelTest;
import pvz.model.BlackFootballZombie;
import pvz.model.GameEvent;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.KernelPult;
import pvz.model.LevelConfig;
import pvz.model.LobbedProjectile;
import pvz.model.MelonPult;
import pvz.model.NewspaperZombie;
import pvz.model.NormalZombie;
import pvz.model.PlantType;
import pvz.model.PoleVaultingZombie;
import pvz.model.ScreenDoorZombie;
import pvz.model.VisualEffect;
import pvz.model.WaveManager;
import pvz.model.Zombie;
import pvz.model.Zomboni;
import pvz.persistence.GameSaveStore;

/** 生存数量、投手/冰车、黄油与旧五天存档接续的独立规则检查。 */
public final class SurvivalExpansionTest {
    private SurvivalExpansionTest() {
    }

    public static void main(String[] stringArray) throws Exception {
        SurvivalExpansionTest.waves();
        SurvivalExpansionTest.pults();
        SurvivalExpansionTest.butter();
        SurvivalExpansionTest.car();
        SurvivalExpansionTest.save();
        System.out.println("PASS: seventy increasing days/66195 scheduled enemies, day-8 Zomboni/day-11 black-football gates, horde rest and warning pacing, corn/butter/melon arcs and shields, ice crush/expiry/pause, butter actions, saved flights/ice/actors and legacy day-6 continuation");
    }

    private static void waves() throws Exception {
        int n = 0;
        int n2 = 0;
        for (int i = 1; i <= GameModel.SURVIVAL_ROUNDS; ++i) {
            GameModel gameModel = GameModel.survival(42L);
            SurvivalExpansionTest.set(gameModel, "survivalRound", i);
            WaveManager waveManager = new WaveManager(LevelConfig.EIGHTH, i, GameModel.survivalWaveCounts(i));
            SurvivalExpansionTest.set(gameModel, "waves", waveManager);
            gameModel.start();
            SurvivalExpansionTest.check(waveManager.getTotalZombies() > n, "每一天总数严格增加");
            n = waveManager.getTotalZombies();
            n2 += n;
            Set<Zombie> set = Collections.newSetFromMap(new IdentityHashMap<>());
            int n3 = 0;
            int n4 = 0;
            int n5 = 0;
            double lastBatchAt = -1;
            int lastBatchSize = 0, warnings = 0;
            for (int j = 0; j < 90000 && !waveManager.isFinished(); ++j) {
                for (Zombie zombie : gameModel.getZombies()) {
                    zombie.takeDamage(100000.0);
                }
                int spawnedBefore=waveManager.getSpawned();
                gameModel.update(0.02);
                int spawnedNow=waveManager.getSpawned()-spawnedBefore;
                if(spawnedNow>0){lastBatchAt=gameModel.getElapsed();lastBatchSize=spawnedNow;}
                for (Zombie zombie : gameModel.getZombies()) {
                    if (!set.add(zombie)) continue;
                    if (zombie instanceof BlackFootballZombie) {
                        ++n3;
                    }
                    if (!(zombie instanceof Zomboni)) continue;
                    ++n4;
                }
                for (GameEvent gameEvent : gameModel.drainEvents()) {
                    if (gameEvent == GameEvent.HUGE_WAVE) {
                        warnings++;
                        SurvivalExpansionTest.check(lastBatchSize>=2 && Math.abs(gameModel.getElapsed()-lastBatchAt-12)<.05,
                                "每次预警前都有小队跟进，清场后留十二秒补种，day="+i+",flag="+warnings);
                    }
                    if (gameEvent != GameEvent.FINAL_WAVE) continue;
                    ++n5;
                }
            }
            SurvivalExpansionTest.check(waveManager.isFinished() && set.size() == waveManager.getTotalZombies(), "完整生成，旗帜包含在总数内");
            SurvivalExpansionTest.check(warnings==waveManager.getHugeWaveCount(),"旗帜前小队不增删旗帜");
            SurvivalExpansionTest.check((i >= 11 || n3 == 0) && (i >= 8 || n4 == 0)
                    && (i != 11 || n3 > 0) && (i != 8 || n4 > 0),"解锁日登场，之后随机出现");
            SurvivalExpansionTest.check(n5 == (i == GameModel.SURVIVAL_ROUNDS ? 1 : 0), "仅第七十天最后一波专用音效");
        }
        SurvivalExpansionTest.check(n2 == 66195, "七十天基线合计66195，投出的小鬼另计");
        BlackFootballZombie blackFootballZombie = new BlackFootballZombie(2, 600.0);
        SurvivalExpansionTest.check(blackFootballZombie.getArmor() == 5600.0 && blackFootballZombie.getHealth() == 1080.0, "头盔与本体各四倍");
        blackFootballZombie.takeDamage(1900.0);
        SurvivalExpansionTest.check(blackFootballZombie.getHelmetStage() == 1 && blackFootballZombie.getHealth() == 1080.0, "三档按更大护甲计算");
        blackFootballZombie.takeDamage(4060.0);
        SurvivalExpansionTest.check(blackFootballZombie.isArmLost() && blackFootballZombie.getHealth() == 720.0, "破盔后按比例断臂");
    }

    public static GameModel deck() {
        GameModel gameModel = GameModel.survival(42L);
        gameModel.startIntro();
        SurvivalExpansionTest.step(gameModel, 3.6);
        for (PlantType plantType : new PlantType[]{PlantType.SUNFLOWER, PlantType.PEASHOOTER, PlantType.REPEATER, PlantType.TORCHWOOD, PlantType.GATLING_PEA, PlantType.WALL_NUT, PlantType.KERNEL_PULT, PlantType.MELON_PULT}) {
            SurvivalExpansionTest.check(gameModel.toggleSeed(plantType), "选择包含投手的牌组");
        }
        SurvivalExpansionTest.check(pvz.SeedTestSupport.confirm(gameModel), "确认投手牌组");
        CampaignModelTest.finishIntro(gameModel);
        return gameModel;
    }

    private static void pults() throws Exception {
        GameModel gameModel = SurvivalExpansionTest.deck();
        SurvivalExpansionTest.check(gameModel.getSelectablePlants().size() == PlantType.values().length
                && java.util.EnumSet.copyOf(gameModel.getSelectablePlants()).equals(java.util.EnumSet.allOf(PlantType.class))
                && gameModel.getSeedDeck().size()==10,"生存全部植物可选，固定十槽");
        SurvivalExpansionTest.check(gameModel.plant(PlantType.KERNEL_PULT, 2, 0), "100阳光玉米投手");
        ScreenDoorZombie screenDoorZombie = new ScreenDoorZombie(2, 620.0);
        gameModel.addZombie(screenDoorZombie);
        SurvivalExpansionTest.step(gameModel, 2.0);
        SurvivalExpansionTest.check(screenDoorZombie.getHealth() < 270.0 && screenDoorZombie.getShield() == 1100.0, "玉米/黄油越过铁门击中身体");
        GameModel gameModel2 = SurvivalExpansionTest.deck();
        int n = 0;
        for (int i = 0; i < 10000; ++i) {
            if (!gameModel2.rollButter()) continue;
            ++n;
        }
        SurvivalExpansionTest.check(n > 2300 && n < 2700, "四分之一黄油概率");
        GameModel gameModel3 = SurvivalExpansionTest.deck();
        NormalZombie normalZombie = new NormalZombie(2, 500.0);
        NormalZombie normalZombie2 = new NormalZombie(1, 520.0);
        NormalZombie normalZombie3 = new NormalZombie(0, 500.0);
        gameModel3.addZombie(normalZombie);
        gameModel3.addZombie(normalZombie2);
        gameModel3.addZombie(normalZombie3);
        LobbedProjectile lobbedProjectile = new LobbedProjectile(new MelonPult(2, 0), normalZombie, LobbedProjectile.Kind.MELON);
        gameModel3.addLobbedProjectile(lobbedProjectile);
        double d = lobbedProjectile.getHeight();
        SurvivalExpansionTest.step(gameModel3, 0.4);
        SurvivalExpansionTest.check(lobbedProjectile.getHeight() > d + 35.0, "真实抛物线先升高");
        SurvivalExpansionTest.step(gameModel3, 0.7);
        SurvivalExpansionTest.check(normalZombie.getHealth() == 20.0 && normalZombie2.getHealth() == 74.0 && normalZombie3.getHealth() == 100.0, "西瓜80主目标/26相邻行/不跨两行");
        SurvivalExpansionTest.check(gameModel3.getEffects().stream().anyMatch(visualEffect -> visualEffect.getKind() == VisualEffect.Kind.MELON_HIT), "西瓜有独立破裂碎块");
        NewspaperZombie newspaperZombie = new NewspaperZombie(2, 600.0);
        newspaperZombie.hitByLobbed(20.0, false);
        SurvivalExpansionTest.check(newspaperZombie.getPaper() == 150.0 && newspaperZombie.getHealth() == 250.0, "玉米越过报纸");
        newspaperZombie.hitByLobbed(80.0, true);
        SurvivalExpansionTest.check(newspaperZombie.getPaper() == 70.0 && newspaperZombie.getHealth() == 170.0, "西瓜同时损坏报纸和身体");
    }

    private static void butter() {
        GameModel gameModel = SurvivalExpansionTest.deck();
        NormalZombie normalZombie = new NormalZombie(2, 500.0);
        gameModel.addZombie(normalZombie);
        normalZombie.applyButter();
        double d = normalZombie.getX();
        double d2 = normalZombie.getAnimationPhase();
        SurvivalExpansionTest.step(gameModel, 3.98);
        SurvivalExpansionTest.check(normalZombie.getX() == d && normalZombie.getAnimationPhase() == d2, "黄油冻结位置和行走动作");
        normalZombie.applyButter();
        SurvivalExpansionTest.check(normalZombie.getButterSeconds() == 4.0, "重复黄油刷新");
        gameModel.togglePause();
        SurvivalExpansionTest.step(gameModel, 1.0);
        SurvivalExpansionTest.check(normalZombie.getButterSeconds() == 4.0, "暂停冻结黄油计时");
        gameModel.togglePause();
        SurvivalExpansionTest.step(gameModel, 4.04);
        SurvivalExpansionTest.check(!normalZombie.isButtered() && normalZombie.getX() < d, "四秒结束恢复");
        GameModel gameModel2 = SurvivalExpansionTest.deck();
        gameModel2.plantPeashooter(2, 2);
        NormalZombie normalZombie2 = new NormalZombie(2, 280.0);
        gameModel2.addZombie(normalZombie2);
        normalZombie2.applyButter();
        SurvivalExpansionTest.step(gameModel2, 0.1);
        SurvivalExpansionTest.check(gameModel2.getPlant(2, 2).getHealth() == 120.0, "定身期间不偷啃第一口");
        GameModel gameModel3 = SurvivalExpansionTest.deck();
        gameModel3.plantPeashooter(2, 3);
        PoleVaultingZombie poleVaultingZombie = new PoleVaultingZombie(2, 380.0);
        gameModel3.addZombie(poleVaultingZombie);
        SurvivalExpansionTest.step(gameModel3, 0.3);
        SurvivalExpansionTest.check(poleVaultingZombie.isJumping(), "撑杆进入跳跃");
        poleVaultingZombie.applyButter();
        double d3 = poleVaultingZombie.getJumpProgress();
        SurvivalExpansionTest.step(gameModel3, 1.0);
        SurvivalExpansionTest.check(poleVaultingZombie.getJumpProgress() == d3, "黄油连跳跃也暂停");
    }

    private static void car() {
        Zomboni zomboni = new Zomboni(2, 570.0);
        SurvivalExpansionTest.check(zomboni.getHealth() == 1350.0 && !zomboni.canBeDevoured(), "冰车属性与不可吞噬");
        zomboni.applyButter();
        zomboni.hitByProjectile(20.0, true);
        SurvivalExpansionTest.check(!zomboni.isButtered() && !zomboni.isChilled() && zomboni.getHealth() == 1330.0, "冰与黄油免疫，仍受伤");
        GameModel gameModel = SurvivalExpansionTest.deck();
        gameModel.plantSunflower(2, 5);
        gameModel.addZombie(zomboni);
        gameModel.drainEvents();
        gameModel.update(0.02);
        SurvivalExpansionTest.check(gameModel.getPlant(2, 5) == null && !zomboni.isEating(), "不停下啃食，直接碾压");
        SurvivalExpansionTest.check(gameModel.getEffects().stream().anyMatch(visualEffect -> visualEffect.getKind() == VisualEffect.Kind.CRUSHED_PLANT), "碾压植物单独压扁动画");
        SurvivalExpansionTest.check(!gameModel.drainEvents().contains((Object)GameEvent.PLANT_EATEN), "不能播放吞植物音效");
        SurvivalExpansionTest.check(gameModel.isIced(2, 8) && !gameModel.isIced(1, 8) && !gameModel.plantPeashooter(2, 8), "车后冰道阻种，只影响本行");
        double d = gameModel.getIceRemaining(2);
        gameModel.togglePause();
        SurvivalExpansionTest.step(gameModel, 2.0);
        SurvivalExpansionTest.check(gameModel.getIceRemaining(2) == d, "暂停冻结冰道");
        gameModel.togglePause();
        zomboni.takeDamage(100000.0);
        gameModel.update(0.02);
        SurvivalExpansionTest.check(gameModel.getEffects().stream().anyMatch(visualEffect -> visualEffect.getKind() == VisualEffect.Kind.ZAMBONI_DEATH), "冰车使用车辆死亡，不生成僵尸躯干");
        SurvivalExpansionTest.step(gameModel, 29.8);
        SurvivalExpansionTest.check(gameModel.isIced(2, 8), "冰道仍有剩余");
        SurvivalExpansionTest.step(gameModel, 0.3);
        SurvivalExpansionTest.check(!gameModel.isIced(2, 8) && gameModel.plantPeashooter(2, 8), "约30秒后恢复可种植");
    }

    private static void save() throws Exception {
        GameModel gameModel = SurvivalExpansionTest.deck();
        gameModel.addZombie(new BlackFootballZombie(1, 650.0));
        gameModel.addZombie(new Zomboni(3, 650.0));
        gameModel.layIce(3, 700.0);
        NormalZombie normalZombie = new NormalZombie(0, 600.0);
        normalZombie.applyButter();
        gameModel.addZombie(normalZombie);
        gameModel.addLobbedProjectile(new LobbedProjectile(new KernelPult(0, 0), normalZombie, LobbedProjectile.Kind.BUTTER));
        SurvivalExpansionTest.step(gameModel, 0.2);
        Path path = Path.of("out/survival10-check.dat", new String[0]);
        try (GameSaveStore store = new GameSaveStore(path, true)){
            store.save(gameModel, true);
        }
        try (GameSaveStore store = new GameSaveStore(path, true)) {
            GameModel gameModel2 = store.load().orElseThrow().model();
            SurvivalExpansionTest.check(gameModel2.getState() == GameState.PAUSED && gameModel2.getLobbedProjectiles().size() == 1, "读档保留飞行投掷物且暂停");
            SurvivalExpansionTest.check(gameModel2.getIceRemaining(3) == gameModel.getIceRemaining(3) && gameModel2.getZombies().get(0) instanceof BlackFootballZombie && gameModel2.getZombies().get(1) instanceof Zomboni && gameModel2.getZombies().get(2).isButtered(), "冰道、黑橄榄球、车辆与黄油都序列化");
        }
        GameModel legacy = GameModel.survival(42L);
        SurvivalExpansionTest.set(legacy, "survivalRound", 5);
        SurvivalExpansionTest.set(legacy, "survivalRevision", 0);
        SurvivalExpansionTest.set(legacy, "state", GameState.WON);
        legacy.prepareToResume();
        SurvivalExpansionTest.check(legacy.getSurvivalRound() == 6 && legacy.getState() == GameState.PAUSED, "原五天通关存档接着第六天");
        legacy.togglePause();
        SurvivalExpansionTest.step(legacy, 3.6);
        SurvivalExpansionTest.check(legacy.isChoosingSeeds() && legacy.getPreviewZombies().stream().anyMatch(zombie -> zombie instanceof pvz.model.DancingZombie), "第六天有正确的新角色预览");
    }

    private static void set(Object object, String string, Object object2) throws Exception {
        Field field = object.getClass().getDeclaredField(string);
        field.setAccessible(true);
        field.set(object, object2);
    }

    private static void step(GameModel gameModel, double d) {
        for (int i = 0; i < (int)Math.round(d / 0.02); ++i) {
            gameModel.update(0.02);
        }
    }

    private static void check(boolean bl, String string) {
        if (!bl) {
            throw new AssertionError((Object)string);
        }
    }
}

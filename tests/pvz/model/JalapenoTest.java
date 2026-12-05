package pvz.model;

import java.nio.file.Files;
import java.nio.file.Path;
import pvz.persistence.GameSaveStore;

/** 验证整行火焰、引信、状态清理、莲叶和白色模仿者。 */
public final class JalapenoTest {
    public static void main(String[] args) throws Exception {
        fuseProtection();
        GameModel game=GameModel.survival(17);
        game.startIntro();
        step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.JALAPENO,PlantType.WALL_NUT,PlantType.PEASHOOTER,
                PlantType.SUNFLOWER,PlantType.TALL_NUT,PlantType.SQUASH,PlantType.CHERRY_BOMB,PlantType.MARIGOLD}){
            check(game.toggleSeed(type),"真实选卡");
        }
        check(pvz.SeedTestSupport.confirm(game),"确认八张卡");
        step(game,4.4);
        check(game.getState()==GameState.RUNNING,"进入战斗");
        check(game.plant(PlantType.WALL_NUT,2,4) && game.placeLadder(game.getPlant(2,4)),"同排梯子");
        var waveTimer=WaveManager.class.getDeclaredField("timer");
        waveTimer.setAccessible(true);waveTimer.setDouble(game.getWaves(),100000);
        step(game,30.02);
        check(game.plant(PlantType.WALL_NUT,1,6) && game.placeLadder(game.getPlant(1,6)),"隔壁排梯子");
        game.layIce(2,490);game.layIce(1,500);
        check(!game.canPlantAt(PlantType.JALAPENO,2,6),"结冰格不能直接种植");
        int sunshine=game.getSunshine();
        check(game.plant(PlantType.JALAPENO,2,2),"合法空格可种");
        check(game.getSunshine()==sunshine-125 && game.getPlantCooldown(PlantType.JALAPENO)==50,"当场扣费并开始冷却");
        check(game.drainEvents().contains(GameEvent.BOMB_ARM),"蓄力音效");
        Zombie armored=new TallNutZombie(2,665);
        Zombie flying=new BalloonZombie(2,525);
        Zombie miner=new DiggerZombie(2,810);
        Zombie giant=new RedEyeGargantuarZombie(2,310);
        Zombie outside=new NormalZombie(2,GameConfig.LAWN_WIDTH+100);
        Zombie other=new BucketheadZombie(1,550);
        giant.hitByIceShroom(0);
        other.hitByIceShroom(0);
        for(Zombie z:new Zombie[]{armored,flying,miner,giant,outside,other}){game.addZombie(z);}
        step(game,.98);
        check(armored.isAlive() && flying.isAlive() && miner.isUnderground(),"引信结束前无伤害");
        game.togglePause();step(game,2);
        check(game.getPlant(2,2) instanceof Jalapeno && armored.isAlive(),"暂停冻结引信");
        game.togglePause();step(game,.02);
        check(armored.isBurned() && flying.isBurned() && miner.isBurned(),"整行覆盖护甲、气球和地下矿工");
        check(giant.getHealth()==RedEyeGargantuarZombie.HEALTH-Jalapeno.DAMAGE-20 && !giant.isChilled() && !giant.isFrozen(),"红眼受2700伤害并解冻");
        check(other.isAlive() && other.isFrozen() && outside.isAlive(),"其他行、尚未入场的僵尸不受影响");
        check(!game.isIced(2,8) && game.isIced(1,8) && game.getLadderAt(2,4)==null && game.getLadderAt(1,6)!=null,
                "整行清冰与梯子");
        check(game.getPlant(2,2)==null && !game.hasCraterAt(2,2) && game.getPlant(2,4)!=null,"辣椒用完消失，其他植物保留");
        check(game.drainEvents().stream().filter(e->e==GameEvent.JALAPENO_FIRE).count()==1,"只爆炸一次");
        check(game.getEffects().stream().anyMatch(e->e.getPlantType()==PlantType.JALAPENO && e.getKind()==VisualEffect.Kind.EXPLOSION),
                "整行特效事件");

        GameModel pool=GameModel.poolSurvival(7);
        pool.startIntro();step(pool,3.6);
        check(pool.chooseImitater(PlantType.JALAPENO),"指定复制火爆辣椒");
        for(PlantType type:new PlantType[]{PlantType.JALAPENO,PlantType.LILY_PAD,
                PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.MARIGOLD}){
            check(pool.toggleSeed(type),"泳池选卡");
        }
        check(pvz.SeedTestSupport.confirm(pool),"可带本体及复制卡");
        step(pool,4.4);
        check(!pool.canPlantAt(PlantType.JALAPENO,2,2),"水路需要莲叶");
        check(pool.plant(PlantType.LILY_PAD,2,2) && pool.plant(PlantType.IMITATER,2,2),"复制体种于莲叶");
        step(pool,3.5);
        check(pool.getPlant(2,2) instanceof Jalapeno pepper && pepper.getFuse()>0,"变身后才启动引信");
        Path file=Files.createTempDirectory(Path.of("out"),"jalapeno-").resolve("game.dat");
        try(GameSaveStore save=new GameSaveStore(file,true)){save.save(pool,true);}
        try(GameSaveStore save=new GameSaveStore(file,true)){pool=save.load().orElseThrow().model();}
        pool.togglePause();
        step(pool,.8);
        check(pool.getPlant(2,2)==null && pool.getLilyPad(2,2)!=null,"读档续引信，爆炸保留莲叶");
        check(!new GameModel(LevelConfig.FOURTEENTH).isPlantAvailable(PlantType.JALAPENO),"保持生存专属");
        System.out.println("PASS: Jalapeno eight-slot pick, fuse/pause/save/imitater, whole-row ash, giant damage, airborne and miner, ice/ladder, lily and sound");
    }

    private static void fuseProtection() throws Exception {
        for(boolean roof:new boolean[]{false,true}){
            for(Plant plant:new Plant[]{new CherryBomb(2,2),new Jalapeno(2,2),new IceShroom(2,2),new DoomShroom(2,2)}){
                GameModel game=roof?GameModel.bossChallenge(25):new GameModel(LevelConfig.FOURTEENTH,25);
                game.start();
                placeForDamageTest(game,plant);
                NormalZombie eater=new NormalZombie(2,plant.getX()+29);
                game.addZombie(eater);
                step(game,.22);
                check(eater.isEating() && plant.getHealth()==plant.getMaxHealth(),"引信期间阻挡僵尸且不会被吃 "+plant.getName());
                game.smashPlant(new GargantuarZombie(2,plant.getX()+38));
                Zomboni car=new Zomboni(2,0);car.setX(plant.getX()-VehicleGeometry.front(car,game));game.crushPlants(car,car.getX()+2);
                if(roof){game.crushRoofArea(2,2,2,2);}
                check(game.getPlant(2,2)==plant && plant.isAlive()
                        && game.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.CRUSHED_PLANT),
                        "经过敲砸、碾压后仍在蓄力 "+plant.getName());
                if(roof){check(game.getFlowerPot(2,2)!=null,"受保护植物仍托在花盆上");}
                step(game,.9);
                check(game.getPlant(2,2)==null,"引信结束后正常触发并移除 "+plant.getName());
            }
        }
        GameModel day=GameModel.survival(31);day.start();
        Plant sleeping=new DoomShroom(2,2);placeForDamageTest(day,sleeping);
        day.addZombie(new NormalZombie(2,sleeping.getX()+29));step(day,.22);
        check(sleeping.isAsleep() && sleeping.getHealth()<sleeping.getMaxHealth(),"休眠的毁灭菇还没有开始引信，仍可啃食");
    }

    private static void placeForDamageTest(GameModel game,Plant plant)throws Exception{
        var field=GameModel.class.getDeclaredField("plants");field.setAccessible(true);
        ((Plant[][])field.get(game))[plant.getRow()][plant.getCol()]=plant;
    }

    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

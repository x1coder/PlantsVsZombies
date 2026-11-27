package pvz.model;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import pvz.persistence.GameSaveStore;

public final class NightSixTest {
    public static void main(String[] args) throws Exception {
        GameModel game = new GameModel(LevelConfig.FOURTEENTH, 42);
        game.start();
        check(game.plant(PlantType.DOOM_SHROOM,2,2),"2-6 默认可种毁灭菇");
        check(game.getSunshine()==175 && game.getPlantCooldown(PlantType.DOOM_SHROOM)==50,"价格与冷却");
        Zombie target = new BucketheadZombie(1,430);
        Zombie far = new NormalZombie(2,800);
        Zombie giant = new GargantuarZombie(2,430);
        game.addZombie(target);
        game.addZombie(far);
        game.addZombie(giant);
        step(game,.98);
        check(target.isAlive() && !game.hasCraterAt(2,2),"蓄力一秒前不爆炸");
        game.togglePause();
        step(game,1);
        check(target.isAlive(),"暂停冻结蓄力");
        game.togglePause();
        step(game,.02);
        check(target.isBurned() && far.isAlive() && giant.getHealth()==GargantuarZombie.HEALTH-DoomShroom.DAMAGE,"范围、烧焦、巨人2700伤害");
        check(game.getPlant(2,2)==null && game.hasCraterAt(2,2) && !game.canPlantAt(PlantType.PEASHOOTER,2,2),"弹坑占格");
        check(game.drainEvents().stream().filter(e->e==GameEvent.DOOM_EXPLOSION).count()==1,"独立爆炸声音");
        game=save(game);
        check(Math.abs(game.getCraterRemaining(2,2)-180)<.01,"弹坑随存档保留");
        set(game,"elapsed",game.getElapsed()+180);
        check(game.canPlantAt(PlantType.PEASHOOTER,2,2),"180秒后恢复");

        GameModel water=GameModel.poolSurvival(42);
        water.start();
        set(water,"seedDeck",new ArrayList<>(Arrays.asList(PlantType.values())));
        check(water.plant(PlantType.LILY_PAD,2,1) && water.plant(PlantType.DOOM_SHROOM,2,1),"毁灭菇可以上莲叶");
        step(water,2);
        check(water.getPlant(2,1).isAsleep() && !water.hasCraterAt(2,1),"白天睡眠不触发");
        set(water,"sunshine",1000);
        check(water.plant(PlantType.PUMPKIN,2,1) && water.plant(PlantType.COFFEE_BEAN,2,1),"咖啡豆唤醒");
        step(water,3.04);
        check(water.hasCraterAt(2,1) && water.getLilyPad(2,1)==null && water.getPumpkin(2,1)==null,"水面爆心清除各层");

        GameModel grave = new GameModel(LevelConfig.TWELFTH,42);
        grave.start();
        check(grave.plant(PlantType.PEASHOOTER,0,4),"候选格先种植物");
        grave.growGrave();
        check(grave.hasGraveAt(0,4) && grave.getPlant(0,4)==null,"有植物的格子可冒墓碑并移除植物");
        var fresh=grave.getGraves().get(grave.getGraves().size()-1);
        check(grave.getGraveRise(fresh)==0,"新墓从地下起步");
        step(grave,.4);
        grave.scheduleGraveRise(false);
        grave=save(grave);
        check(Math.abs(grave.getGraveRise(fresh)-.4)<.001,"破土进度可读档");
        step(grave,3);
        check(grave.getGraveSpawned()==0,"暂停时不出墓");
        grave.togglePause();
        step(grave,2.12);
        int first=grave.getGraveSpawned();
        check(first>=1 && first<=2,"非末波随机出墓");
        grave.scheduleGraveRise(true);
        step(grave,2.12);
        check(grave.getGraveSpawned()==first+grave.getGraves().size(),"末波全部成熟墓碑各出一只");
        System.out.println("PASS: Doom-shroom unlock deck, fuse, burn and radius, coffee, water layers, 180s crater save, growing grave and ambush save");
    }

    private static void step(GameModel game,double time) {
        for(int i=0;i<Math.round(time/.02);i++){game.update(.02);}
    }
    private static GameModel save(GameModel game) throws Exception {
        Path file=Files.createTempDirectory(Path.of("out"),"night-six-").resolve("game.dat");
        try(var store=new GameSaveStore(file,true)){store.save(game,false);}
        try(var store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}
    }
    private static void set(GameModel game,String name,Object value) throws Exception {
        var field=GameModel.class.getDeclaredField(name);field.setAccessible(true);field.set(game,value);
    }
    private static void check(boolean ok,String message) { if(!ok){throw new AssertionError(message);} }
}

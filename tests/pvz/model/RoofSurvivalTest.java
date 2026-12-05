package pvz.model;

import java.nio.file.*;
import java.util.*;
import pvz.persistence.GameSaveStore;

public final class RoofSurvivalTest {
    private RoofSurvivalTest(){ }
    static final PlantType[] DECK={PlantType.SUNFLOWER,PlantType.FLOWER_POT,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.PEASHOOTER,PlantType.WALL_NUT,PlantType.UMBRELLA_LEAF};
    public static void main(String[] args)throws Exception{
        rules();progression();disk();
        System.out.println("PASS: roof 40-day map, 25 starting pots, ten-card chooser, costs/cooldown, pot-first placement, slope vs lobs, roof catapult, retained field, growing waves and separate disk resume");
    }
    static GameModel board()throws Exception{GameModel g=GameModel.roofSurvival(42);g.startIntro();step(g,3.6);check(g.isChoosingSeeds(),"独立十槽选卡");for(PlantType p:DECK){check(g.toggleSeed(p),"植物可选");}check(pvz.SeedTestSupport.confirm(g),"十槽开战");step(g,3.4);set(g,"sunshine",100000);set(g.getWaves(),"timer",100000.0);return g;}
    private static void rules()throws Exception{
        GameModel g=board();check(g.isRoof() && !g.isPool() && !g.isNight() && g.isSurvival() && g.getColumnChallenge()==null && g.getSurvivalRounds()==GameModel.ROOF_SURVIVAL_ROUNDS,"真实屋顶生存，不使用传送带规则");
        int pots=0;for(int r=0;r<5;r++){for(int c=0;c<9;c++){if(g.getFlowerPot(r,c)!=null){pots++;}}}check(pots==25 && g.getMowers().size()==5,"五列起始花盆、五辆屋顶清洁车");
        check(!g.plant(PlantType.CABBAGE_PULT,0,7),"裸屋面不能种植");int sun=g.getSunshine();check(g.plant(PlantType.FLOWER_POT,0,7) && g.getSunshine()==sun-25,"花盆正常收费");
        check(g.plant(PlantType.CABBAGE_PULT,0,7) && g.getSunshine()==sun-125,"花盆上种卷心菜并收费");check(!g.plant(PlantType.FLOWER_POT,1,7),"卡片有独立冷却");
        check(g.plant(PlantType.PEASHOOTER,1,0),"坡下种射手");NormalZombie far=new NormalZombie(1,740);g.addZombie(far);step(g,12);check(far.getHealth()==far.getMaxHealth(),"坡下平射弹被屋面挡住");
        check(g.plant(PlantType.MELON_PULT,2,0),"坡下种投手");NormalZombie lobbed=new NormalZombie(2,740);g.addZombie(lobbed);step(g,6);check(lobbed.getHealth()<lobbed.getMaxHealth() || !lobbed.isAlive(),"投射弹可以越过坡面");
        check(g.plant(PlantType.UMBRELLA_LEAF,3,0),"保护伞沿用现有类");CatapultZombie car=new CatapultZombie(3,CatapultZombie.STOP_X);g.addZombie(car);step(g,1.6);check(!g.getBasketballs().isEmpty(),"屋顶投篮车发射");
        check(g.getBasketballs().get(0).getY()<500,"篮球使用屋面发射点");
        g.shovel(0,7);check(g.getFlowerPot(0,7)!=null && g.getPlant(0,7)==null,"第一铲保留花盆");g.shovel(0,7);check(g.getFlowerPot(0,7)==null,"第二铲移走空盆");
    }
    private static void progression()throws Exception{
        GameModel g=board();g.plant(PlantType.WALL_NUT,0,0);Plant kept=g.getPlant(0,0);FlowerPot pot=g.getFlowerPot(0,0);int lastTotal=0,lastFlags=0;
        for(int day=1;day<=GameModel.ROOF_SURVIVAL_ROUNDS;day++){
            set(g.getWaves(),"timer",0.0);int total=g.getWaves().getTotalZombies(),flags=g.getWaves().getHugeWaveCount();check(total>lastTotal && flags>=lastFlags && flags<=15,"数量和波数逐关增长");lastTotal=total;lastFlags=flags;
            int guard=0;while(g.getState()==GameState.RUNNING && guard++<160000){for(Zombie z:g.getZombies()){z.takeDamage(Double.MAX_VALUE);}g.update(.1);}
            check(guard<160000,"有限波次能结束");
            if(day<GameModel.ROOF_SURVIVAL_ROUNDS){check(g.getSurvivalRound()==day+1 && g.getState()==GameState.INTRO,"清场进入下一天预览");check(g.getPlant(0,0)==kept && g.getFlowerPot(0,0)==pot,"阵地和花盆保留");step(g,3.6);check(g.isChoosingSeeds() && g.getBankPlants().size()==GameModel.SEED_CAPACITY,"每关可重新选十张");check(pvz.SeedTestSupport.confirm(g),"保留原牌组可继续");step(g,3.4);}
        }
        check(g.getState()==GameState.WON && g.getSurvivalRound()==GameModel.ROOF_SURVIVAL_ROUNDS && g.hasEndlessCertification() && g.isRewardPacketVisible(),"第40关结束出现认证奖杯");
        check(g.collectRewardPacket(),"领取最终奖品");
    }
    private static void disk()throws Exception{
        Path directory=Files.createTempDirectory(Path.of("out"),"roof-save-");GameModel g=board();g.plant(PlantType.CABBAGE_PULT,2,1);g.addZombie(new BucketheadZombie(2,600));step(g,.4);g.cycleSpeed();
        Path file=directory.resolve("roof-adventure.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(g,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){GameModel loaded=store.load().orElseThrow().model();check(loaded.isRoof() && loaded.getState()==GameState.PAUSED && loaded.getSurvivalRounds()==GameModel.ROOF_SURVIVAL_ROUNDS && loaded.getSpeedMultiplier()==2,"独立屋顶续玩");check(loaded.getFlowerPot(2,1)!=null && loaded.getPlant(2,1) instanceof CabbagePult && loaded.getZombies().size()==1,"保留花盆、植物和僵尸");loaded.togglePause();loaded.update(.02);}
        GameModel profile=new GameModel();profile.completeVasebreaker();Path profileFile=directory.resolve("adventure.dat");try(GameSaveStore s=new GameSaveStore(profileFile,true)){s.save(profile,false);}try(GameSaveStore s=new GameSaveStore(profileFile,true)){check(s.load().orElseThrow().model().isVasebreakerCompleted(),"砸罐子通关标记写入未开始的冒险档");}
    }
    public static void step(GameModel g,double s){for(int i=0;i<(int)Math.ceil(s/.02);i++){g.update(.02);}}
    static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

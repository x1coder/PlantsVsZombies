package pvz;
import java.io.*;
import java.util.*;
import pvz.model.*;

/** 检查跨关、夜间资源、成长/存档、护甲溢出和生存空档，直接驱动真实模型。 */
public final class NightGardenTest {
    private NightGardenTest(){ }
    public static void main(String[] args)throws Exception{
        night();nut();pacing(false);pacing(true);collector();legacy();
        System.out.println("PASS: 8 -> Sun-shroom -> night 2-1, no sky sun, 15/25 growth and sleep/save, nut stages/overflow/debut, adaptive survival rest, plant-directed pickup and exactly-once saved arrival");
    }
    private static void night()throws Exception{
        check(LevelConfig.EIGHTH.getReward()==PlantType.SUN_SHROOM && LevelConfig.EIGHTH.next()==LevelConfig.NINTH,"白天第八关获得阳光菇进入夜间");
        GameModel g=new GameModel(LevelConfig.NINTH,42L);g.start();check(g.isNight() && g.getSeedDeck().size()==8 && g.getSeedDeck().contains(PlantType.SUN_SHROOM),"夜间默认八张含阳光菇");
        set(g,"waves",new WaveManager(LevelConfig.NINTH,42L,new int[]{999}));set(g.getWaves(),"timer",10000.0);
        check(g.plant(PlantType.SUN_SHROOM,2,0),"种植新植物");SunShroom m=(SunShroom)g.getPlant(2,0);step(g,6.1);
        check(g.getSuns().size()==1 && g.getSuns().get(0).getValue()==15 && g.getSuns().get(0).getScale()<1,"小菇产小阳光");
        for(Sun s:new ArrayList<>(g.getSuns())){g.collectSun(s.getX(),s.getY());}
        step(g,114);check(m.isGrowing(),"约120秒原地成长");check(g.drainEvents().contains(GameEvent.SHROOM_GROW),"只在成长时播放原生声音");
        GameModel copy=copy(g);check(copy.getPlant(2,0) instanceof SunShroom && ((SunShroom)copy.getPlant(2,0)).isGrowing(),"成长中的存档");
        step(g,2);check(m.isMature(),"成长完毕");step(g,5.4);check(g.getSuns().stream().anyMatch(s->s.getValue()==25),"大菇产正常阳光");
        g.shovel(2,0);for(Sun s:new ArrayList<>(g.getSuns())){g.collectSun(s.getX(),s.getY());}step(g,12);check(g.getSuns().isEmpty(),"夜间没有天空掉落");
        SunShroom day=new SunShroom(2,0);GameModel daylight=new GameModel(LevelConfig.FIRST,42L);day.update(130,daylight);check(day.isAsleep() && day.getAge()==0,"白天睡眠不生产和长大");
    }
    private static void nut(){
        WallNutZombie z=new WallNutZombie(2,500);check(z.getNutStage()==0,"完整坚果");z.takeDamage(1400);check(z.getNutStage()==1 && z.getHealth()==270,"第一档裂纹");z.takeDamage(1400);check(z.getNutStage()==2,"第二档裂纹");
        z.takeDamage(1240);check(z.getArmor()==0 && z.getHealth()==230 && z.getNutStage()==3,"破壳伤害溢出到身体");check(z.consumeNutBreak() && !z.consumeNutBreak(),"护甲只破一次");z.takeDamage(60);check(z.isArmLost(),"普通身体受伤断臂");z.takeDamage(170);check(!z.isAlive(),"身体死亡");
        check(!SurvivalRoster.unlocked(11).contains(SurvivalRoster.Kind.WALL_NUT) && SurvivalRoster.newest(12)==SurvivalRoster.Kind.WALL_NUT,"第十二天新类型");
    }
    private static void pacing(boolean crowded)throws Exception{
        GameModel g=GameModel.survival(42L);g.start();WaveManager w=new WaveManager(LevelConfig.EIGHTH,42L,new int[]{3,10});double age=0,last=0,warning=0;
        if(crowded){for(int i=0;i<15;i++){g.addZombie(new NormalZombie(i%5,800));}}
        for(int n=0;n<5000;n++){int before=w.getSpawned();w.update(.02,g);age+=.02;if(w.getSpawned()!=before){last=age;}
            if(!crowded){for(Zombie z:g.getZombies()){z.takeDamage(10000);}}
            if(w.isHugeWaveWarning()){warning=age;break;}}
        double rest=warning-last;check(Math.abs(rest-(crowded?18:12))<.05,"清场留12秒，拥挤时留18秒 "+rest);
        set(w,"survivalRest",false);set(w,"warnedWave",-1);set(w,"timer",70.0);w.update(.02,g);check((double)get(w,"timer")<(crowded?18:12),"旧存档长空档缩短");
    }
    private static void collector()throws Exception{
        GameModel g=GameModel.survival(42L);g.start();Marigold flower=new Marigold(3,2);Sunflower source=new Sunflower(1,5);g.addPlantSun(source);step(g,.9);int initial=g.getSunshine();
        check(g.collectSunAutomatically(flower),"金盏花取走已有阳光");SunPickup fly=g.getSunPickups().get(0);check(fly.isPlantTarget() && fly.getTargetX()==flower.getX() && fly.getTargetY()==(3.5)*GameConfig.CELL_HEIGHT-17,"飞行目标是收集者本身");
        check(g.getSunshine()==initial && !g.collectSunAutomatically(new Marigold(0,0)),"到达前未计钱、不重复收集");
        GameModel loaded=copy(g);step(loaded,.6);check(loaded.getSunshine()==initial+25 && loaded.getSunPickups().isEmpty(),"读档后到达才一次结算");step(loaded,.8);check(loaded.getSunshine()==initial+25,"不重复计钱");
    }
    private static void legacy()throws Exception{
        GameModel old=new GameModel(LevelConfig.EIGHTH,42L);set(old,"campaignRevision",8);set(old,"state",GameState.WON);set(old,"campaignCompleted",true);set(old,"rewardCollected",true);set(old,"victoryTime",7.0);
        GameModel loaded=copy(old);loaded.prepareToResume();check(loaded.isCampaignCompleted() && loaded.isLevelSelectionUnlocked() && loaded.isUnlocked(PlantType.SUN_SHROOM),"旧八关已完成保留奖杯并补发阳光菇");check(loaded.advanceLevel() && loaded.getLevel()==LevelConfig.NINTH,"旧结算能接夜间");
    }
    private static GameModel copy(GameModel g)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();try(ObjectOutputStream o=new ObjectOutputStream(b)){o.writeObject(g);}try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)in.readObject();}}
    private static Object get(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double t){for(int n=0;n<Math.round(t/.02);n++){g.update(.02);}}
    private static void check(boolean v,String message){if(!v){throw new AssertionError(message);}}
}

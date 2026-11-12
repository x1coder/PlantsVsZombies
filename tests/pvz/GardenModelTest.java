package pvz;
import pvz.model.*;
import pvz.persistence.GameSaveStore;
import java.nio.file.*;
import java.util.*;
/** 新解锁表、真实收集/飞行、四人召唤/补员及循环引用存档。 */
public final class GardenModelTest {
    private GardenModelTest(){ }
    public static void main(String[] args)throws Exception{roster();collection();dancing();save();System.out.println("PASS: basic-only day one, cumulative daily roster/preview/debut gates, marigold existing-sun value/pickup/pause/death/no double count, dancer four-way rise/refill/group stop/orphan/border and shared saved group identities");}
    private static GameModel game(){GameModel g=GameModel.survival(42L);g.start();return g;}
    private static Plant[][] plants(GameModel g)throws Exception{var f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);return (Plant[][])f.get(g);}
    private static void roster()throws Exception{
        for(int day=1;day<=GameModel.SURVIVAL_ROUNDS;day++){
            GameModel g=game();set(g,"survivalRound",day);if(day>=13){for(int row=0;row<5;row++){g.layIce(row,400);}}WaveManager waves=new WaveManager(LevelConfig.EIGHTH,42L,new int[]{GameModel.survivalPrelude(day),GameModel.survivalHorde(day)});for(int n=0;n<26000 && !waves.isFinished();n++){waves.update(.02,g);}check(waves.isFinished(),"每一天完整出怪");Set<String> names=new HashSet<>();for(Zombie z:g.getZombies()){names.add(z.getName());}
            Set<String> allowed=new HashSet<>();for(var kind:SurvivalRoster.unlocked(day)){allowed.add(SurvivalRoster.name(kind));}if(day>1){allowed.add("旗帜僵尸");}check(allowed.containsAll(names),"随机大波不能越级出怪 "+day);
            if(day==1){check(names.size()==3 && !names.contains("旗帜僵尸"),"第一天只有三种基础僵尸");}
        }
    }
    private static void collection()throws Exception{
        GameModel g=game();set(g,"sunTimer",10000.0);plants(g)[2][0]=new Marigold(2,0);g.addPlantSun(new Sunflower(2,1));int initial=g.getSunshine();step(g,.6);check(g.getSunshine()==initial,"保留新生阳光短暂出现");step(g,.4);check(g.getSunshine()==initial && g.getSuns().isEmpty() && !g.getSunPickups().isEmpty(),"原25阳光飞向金盏花，到达后入账");
        double progress=g.getSunPickups().get(0).getProgress();g.togglePause();step(g,1);check(g.getSunPickups().get(0).getProgress()==progress,"暂停收集飞行");g.togglePause();step(g,.7);check(g.getSunPickups().isEmpty() && g.getSunshine()==initial+25,"飞行到达只结算一次");
        plants(g)[3][0]=new Marigold(3,0);g.addPlantSun(new Sunflower(3,1));step(g,1.8);check(g.getSunshine()==initial+50,"两株不能重复收同一份");g.shovel(2,0);g.shovel(3,0);g.addPlantSun(new Sunflower(3,1));step(g,1.5);check(g.getSunshine()==initial+50 && g.getSuns().size()==1,"金盏花全部移除后停止自动收集");
        check(PlantType.MARIGOLD.getCost()==50 && PlantType.MARIGOLD.getCooldown()==30,"卡片价格与冷却");
    }
    private static void dancing()throws Exception{
        GameModel g=game();DancingZombie d=new DancingZombie(2,780);g.addZombie(d);step(g,3.5);check(count(g)==4,"上下前后四名伴舞");for(int i=0;i<4;i++){check(d.getFollower(i)!=null && d.getFollower(i).isRising(),"先从地下钻出");}step(g,2.2);check(!d.getFollower(0).isRising(),"钻出完成");
        BackupDancerZombie frozen=d.getFollower(0);frozen.applyButter();double x=d.getX();step(g,.4);check(d.getX()==x,"同队定身时停止队伍前进");step(g,4.2);
        BackupDancerZombie lost=d.getFollower(1);lost.takeDamage(270);step(g,6);check(count(g)==4 && d.getFollower(1)!=lost,"只补缺位，不无限增加");d.takeDamage(500);step(g,6);check(count(g)<=4 && g.getZombies().stream().filter(z->z instanceof BackupDancerZombie).allMatch(z->((BackupDancerZombie)z).getLeader()==null),"领队死亡后独立行动，不补召");
        GameModel border=game();DancingZombie edge=new DancingZombie(0,780);border.addZombie(edge);step(border,3.5);check(count(border)==3 && edge.getFollower(0)==null,"边缘只有三个合法位置");
    }
    private static void save()throws Exception{
        GameModel g=game();set(g,"sunTimer",10000.0);DancingZombie d=new DancingZombie(2,780);g.addZombie(d);step(g,3.5);plants(g)[0][0]=new Marigold(0,0);g.addPlantSun(new Sunflower(0,1));step(g,1);Path file=Path.of("out/garden-check.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(g,false);}try(GameSaveStore store=new GameSaveStore(file,true)){GameModel loaded=store.load().orElseThrow().model();DancingZombie leader=(DancingZombie)loaded.getZombies().stream().filter(z->z instanceof DancingZombie).findFirst().orElseThrow();check(loaded.getPlant(0,0) instanceof Marigold,"存储金盏花");for(int i=0;i<4;i++){check(loaded.getZombies().contains(leader.getFollower(i)) && leader.getFollower(i).getLeader()==leader,"同队共享引用正确恢复");}check(!loaded.getSunPickups().isEmpty(),"收集飞行可恢复");loaded.togglePause();step(loaded,2);check(count(loaded)==4,"恢复不会再叠加四人");}
    }
    private static long count(GameModel g){return g.getZombies().stream().filter(z->z instanceof BackupDancerZombie && z.isAlive()).count();}
    private static void set(Object o,String n,Object v)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    private static void step(GameModel g,double t){for(int i=0;i<(int)Math.round(t/.02);i++){g.update(.02);}}
    private static void check(boolean v,String text){if(!v){throw new AssertionError(text);}}
}

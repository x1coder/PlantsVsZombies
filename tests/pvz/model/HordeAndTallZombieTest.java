package pvz.model;

import java.io.*;
import java.util.*;

/** 观察真实一帧的新增名单，验证大波不是把旧单只出怪仅改名。 */
public final class HordeAndTallZombieTest {
    private HordeAndTallZombieTest() { }
    public static void main(String[] args)throws Exception {
        armor();waves();cannonEvents();
        System.out.println("PASS: 8000 Tall-nut armor/270 body/cracks/overflow/drop/control/devour/gates/save; same-frame mixed horde groups, later days larger groups and counts, 2s flag lead, exact totals and deterministic mid-burst save; every cannon impact event retained");
    }
    private static void armor()throws Exception {
        TallNutZombie tall=new TallNutZombie(2,600);check(tall.getArmor()==8000 && tall.getHealth()==270,"高坚果护甲与植物一样厚");
        tall.takeDamage(2700);check(tall.getNutStage()==1,"第一档裂纹");tall.takeDamage(2700);check(tall.getNutStage()==2,"第二档裂纹");tall.takeDamage(2700);
        check(tall.getArmor()==0 && tall.getHealth()==170 && tall.consumeNutBreak() && !tall.consumeNutBreak(),"破壳溢出100给身体，整壳只掉一次");check(tall.hitByProjectile(20,true) && tall.isChilled(),"可减速");tall.applyButter();check(tall.isButtered() && tall.canBeDevoured(),"黄油与大嘴花照常有效");
        GameModel g=GameModel.survival(42);g.start();set(g.getWaves(),"timer",100000.0);TallNutZombie fresh=new TallNutZombie(2,600);g.addZombie(fresh);fresh.takeDamage(8000);g.update(.02);
        check(g.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.NUT_DROP && e.getPlantType()==PlantType.TALL_NUT),"掉落的是高坚果外壳");
        GameModel restored=copy(g);check(restored.getZombies().get(0) instanceof TallNutZombie && ((TallNutZombie)restored.getZombies().get(0)).getArmor()==0,"存档保留具体类型与破壳状态");
        check(!SurvivalRoster.unlocked(19,true).contains(SurvivalRoster.Kind.TALL_NUT) && SurvivalRoster.unlocked(20,false).contains(SurvivalRoster.Kind.TALL_NUT) && SurvivalRoster.unlocked(20,true).contains(SurvivalRoster.Kind.TALL_NUT),"第20天两张生存地图都加入");
        for(int i=0;i<300;i++){Zombie z=SurvivalRoster.spawn(30,1,i,2,920,new Random(i),true,true);check(!(z instanceof TallNutZombie) || ! (z.getRow()==2 || z.getRow()==3),"高坚果头只走陆地");}
        check(ActorGeometry.zombieSize(new DolphinRiderZombie(2,500))==1.15 && ActorGeometry.zombieSize(new DancingZombie(2,500))==1.10 && ActorGeometry.zombieSize(new NormalZombie(2,500))==1,"只改指定比例");
    }
    private static void waves()throws Exception {
        int early=exercise(1,false),late=exercise(20,false),pool=exercise(30,true);check(late>early && pool>=late,"后期同批出现更多，数量不倒退");
        int previous=0;for(int day=1;day<=30;day++){int count=Arrays.stream(GameModel.survivalWaveCounts(day)).sum();check(count>previous,"逐日总数继续增加");previous=count;}
    }
    private static int exercise(int day,boolean pool)throws Exception {
        GameModel g=pool?GameModel.poolSurvival(42):GameModel.survival(42);g.start();set(g,"survivalRound",day);WaveManager waves=new WaveManager(LevelConfig.EIGHTH,71,new int[]{3,45});set(g,"waves",waves);
        Set<Zombie> seen=Collections.newSetFromMap(new IdentityHashMap<>());double leader=-1;int maximum=0,groups=0,warnings=0;boolean saved=false;
        for(int frame=0;frame<10000 && !waves.isFinished();frame++){
            int plannedBefore=waves.getSpawned();waves.update(.02,g);int planned=waves.getSpawned()-plannedBefore;List<Zombie> added=g.getZombies().stream().filter(z->!seen.contains(z)).toList();
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){warnings++;}}
            if(waves.getCurrentWave()==2 && !added.isEmpty()){
                if(leader<0){leader=frame*.02;check(added.size()==1 && (day==1 || added.get(0) instanceof FlagZombie),"领队单独先出");}
                else{check(frame*.02-leader>=1.98,"旗帜领先两秒");if(planned>1){groups++;maximum=Math.max(maximum,planned);check(added.stream().map(Zombie::getClass).distinct().count()>1 || added.size()<3,"同一帧有多种随机僵尸");}}
            }
            seen.addAll(added);
            if(!saved && groups==1){
                GameModel clone=copy(g);for(int i=0;i<120;i++){waves.update(.02,g);clone.getWaves().update(.02,clone);}
                check(g.getWaves().getSpawned()==clone.getWaves().getSpawned() && signature(g).equals(signature(clone)),"群发过程中读档保留相同随机序列");seen.addAll(g.getZombies());saved=true;
            }
            for(Zombie z:g.getZombies()){z.takeDamage(Double.MAX_VALUE);}
        }
        check(waves.isFinished() && waves.getSpawned()==48 && warnings==1 && maximum>=3,"不丢、不重复计划出怪，预警一次");return maximum;
    }
    private static String signature(GameModel g){return g.getZombies().stream().map(z->z.getClass().getSimpleName()+":"+z.getRow()+":"+z.getX()).toList().toString();}
    private static void cannonEvents()throws Exception{
        GameModel g=GameModel.survival(42);g.start();set(g.getWaves(),"timer",100000.0);g.drainEvents();
        @SuppressWarnings("unchecked") List<CobProjectile> shots=(List<CobProjectile>)field(g,"cobProjectiles");
        for(int i=0;i<6;i++){shots.add(new CobProjectile(new CobCannon(i%5,0),350+i*45,(i%5+.5)*82));}
        for(int i=0;i<101;i++){g.update(.02);}
        check(g.drainEvents().stream().filter(e->e==GameEvent.COB_EXPLOSION).count()==6,"同一帧六发落地保留六次声音事件");
    }
    private static GameModel copy(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object v)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,v);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

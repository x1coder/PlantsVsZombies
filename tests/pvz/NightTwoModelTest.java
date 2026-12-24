package pvz;
import java.io.*;
import java.util.*;
import pvz.model.*;

/** 用真实模型检查原版关键机制，不通过减少敌人或直接加阳光来伪造通关。 */
public final class NightTwoModelTest {
    private NightTwoModelTest(){ }
    public static void main(String[] args)throws Exception{nut();giant();puff();sled();pairing();selection();System.out.println("PASS: 4000 nut armor/legacy ratio, silent charred giant vs normal death, 2-2 puff unlock/free short-range spores/day sleep, four native sled members/ice/boarding/crash/independent survivors/group blast/mower/mine/save, actual wave pairs with Zomboni ice, all survival choices");}
    private static GameModel game(){GameModel g=GameModel.survival(42L);g.start();try{set(g.getWaves(),"timer",10000.0);}catch(Exception e){throw new IllegalStateException(e);}return g;}
    private static void nut()throws Exception{
        WallNutZombie z=new WallNutZombie(2,600);check(z.getArmor()==WallNut.HEALTH,"坚果头与坚果植物同为4000");z.takeDamage(1400);check(z.getNutStage()==1 && z.getHealth()==270,"第一档不伤身体");z.takeDamage(1400);check(z.getNutStage()==2,"第二档裂纹");z.takeDamage(1250);check(z.getArmor()==0 && z.getHealth()==220,"破壳溢出");
        WallNutZombie old=new WallNutZombie(2,500);set(old,"durabilityRevision",0);set(old,"armor",550.0);WallNutZombie loaded=copy(old);check(loaded.getArmor()==2000,"旧存档保持半甲比例");set(old,"armor",0.0);check(copy(old).getArmor()==0,"已破壳不复活");
    }
    private static void giant(){
        GameModel g=game();GargantuarZombie z=new GargantuarZombie(2,700);g.addZombie(z);z.burn(1800);check(z.isAlive(),"一次樱桃不能炸死满血巨人");z.burn(1800);g.update(.02);check(!g.drainEvents().contains(GameEvent.GARG_DEATH) && g.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.CHARRED),"烧成灰烬没有普通倒地叫声");
        GameModel n=game();GargantuarZombie body=new GargantuarZombie(2,700);n.addZombie(body);body.takeDamage(3000);n.update(.02);check(n.drainEvents().contains(GameEvent.GARG_DEATH),"普通倒地仍有独立声音");
    }
    private static void puff()throws Exception{
        legacy();
        check(LevelConfig.NINTH.getReward()==PlantType.PUFF_SHROOM && LevelConfig.NINTH.next()==LevelConfig.TENTH && LevelConfig.TENTH.getName().equals("2-2"),"2-1奖励，2-2使用");
        GameModel g=new GameModel(LevelConfig.TENTH,42L);g.start();int money=g.getSunshine();check(g.plant(PlantType.PUFF_SHROOM,2,0) && g.getSunshine()==money,"零阳光种植");PuffShroom p=(PuffShroom)g.getPlant(2,0);g.addZombie(new BucketheadZombie(2,740));step(g,2);check(g.getProjectiles().isEmpty() && p.getActionAge()<0,"远处不空喷");
        g.addZombie(new BucketheadZombie(2,280));step(g,.4);check(g.getProjectiles().stream().anyMatch(Projectile::isPuff) || g.drainEvents().contains(GameEvent.PUFF_SHOOT),"进入范围才喷射");
        Projectile shot=Projectile.fromPuff(p);check(!shot.passTorch(2) && !shot.isFire(),"孢子不会点燃");shot.move(10);check(shot.isExpired() && shot.getX()==p.getX()+PuffShroom.RANGE,"真实射程上限");
        GameModel day=game();PuffShroom sleeping=new PuffShroom(2,0);sleeping.update(500,day);check(sleeping.isAsleep() && sleeping.getActionAge()<0 && sleeping.isAlive(),"白天睡觉，一代不会限时枯萎");
    }
    private static void sled()throws Exception{
        GameModel g=game();check(g.chooseSledRow(new Random(1))==-1,"无冰不能生成车队");g.layIce(2,300);check(g.chooseSledRow(new Random(1))==2,"与冰车同一条冰道");BobsledZombie z=new BobsledZombie(2,900);g.addZombie(z);check(g.getZombies().size()==4,"四人而非一只僵尸贴车图");
        z.hitByProjectile(100,true);check(z.getSledHealth()==200 && z.getHealth()==270 && !z.isChilled(),"乘车护甲保护");step(g,5.1);check(z.getSledState()==BobsledZombie.State.BOARDING,"先推车再跳入");step(g,1.3);check(z.getSledState()==BobsledZombie.State.RIDING,"落入车中滑行");
        GameModel restored=copy(g);BobsledZombie root=(BobsledZombie)restored.getZombies().get(0);check(restored.getZombies().size()==4 && root.getRiders().stream().allMatch(r->r.getLeader()==root && restored.getZombies().contains(r)),"存档恢复共享车体与四个成员，不重复生人");
        step(g,6.3);check(z.getSledState()==BobsledZombie.State.WALKING && g.getZombies().stream().filter(Zombie::isAlive).count()==4,"冰面末端破车后各自步行");z.hitByProjectile(20,true);check(z.isChilled() && z.canBeButtered() && z.canBeDevoured(),"下车后寒冰黄油吞噬正常");
        GameModel fallen=game();fallen.layIce(2,100);BobsledZombie deadLeader=new BobsledZombie(2,700);fallen.addZombie(deadLeader);deadLeader.takeDamage(1000);step(fallen,2);check(fallen.getZombies().stream().allMatch(s->((BobsledZombie)s).getSledState()==BobsledZombie.State.WALKING),"领队先死，其他人不会永远冻结在破车状态");
        for(int cause=0;cause<3;cause++){
            GameModel hit=game();BobsledZombie team=new BobsledZombie(2,700);hit.addZombie(team);if(cause==0){team.burn(1800);}else if(cause==1){team.mowDown();}else{team.hitByMine(1800);}hit.update(.02);
            check(hit.getZombies().isEmpty() && hit.getDefeated()==4,"全队被范围灰烬/碾压/地雷清除 "+cause);check(hit.getEffects().stream().filter(VisualEffect::isZombieDeath).count()==1,"全队死亡特效只画一次 "+cause);
        }
        check(SurvivalRoster.newest(13)==SurvivalRoster.Kind.BOBSLED && !SurvivalRoster.unlocked(12).contains(SurvivalRoster.Kind.BOBSLED),"第十三天解锁");
    }
    private static void pairing()throws Exception{
        boolean paired=false;
        for(long seed=1;seed<=32;seed++){
            GameModel g=GameModel.survival(seed);set(g,"survivalRound",13);set(g,"waves",new WaveManager(LevelConfig.EIGHTH,seed,GameModel.survivalWaveCounts(13)));g.start();BobsledZombie team=null;
            // 冰道可在铺路的冰车离场后继续存在。记录曾经铺冰的道路，核验每辆车队入场时的冰面。
            boolean[] icy = new boolean[g.getBoardRows()];
            for (int i=0; i<6500 && team==null && g.getState()==GameState.RUNNING; i++) {
                g.update(.02);
                for (Zombie zombie : g.getZombies()) {
                    if (zombie instanceof Zomboni) { icy[zombie.getRow()] = true; }
                    if (zombie instanceof BobsledZombie sled) {
                        team = sled;
                        check(icy[team.getRow()] && g.getIceRemaining(team.getRow()) > 0
                                && g.getIceStartX(team.getRow()) < GameConfig.LAWN_WIDTH-40, "雪橇必须沿冰车铺好的有效冰道进场");
                        paired = true;
                    }
                }
            }
        }
        check(paired,"多组随机波次能实际生成冰车与雪橇配合，不要求每一小波固定出雪橇");
    }
    private static void legacy()throws Exception{
        GameModel old=new GameModel(LevelConfig.NINTH,42L);set(old,"campaignRevision",9);set(old,"state",GameState.WON);set(old,"campaignCompleted",true);set(old,"rewardCollected",true);set(old,"victoryTime",7.0);
        GameModel loaded=copy(old);loaded.prepareToResume();check(loaded.isCampaignCompleted() && loaded.isUnlocked(PlantType.PUFF_SHROOM),"旧夜间通关保留奖杯并补发小喷菇");check(loaded.advanceLevel() && loaded.getLevel()==LevelConfig.TENTH,"旧结算可进入2-2");
    }
    private static void selection(){
        GameModel g=GameModel.survival(42L);g.startIntro();step(g,3.6);check(g.getSelectablePlants().size()==PlantType.values().length && java.util.EnumSet.copyOf(g.getSelectablePlants()).equals(java.util.EnumSet.allOf(PlantType.class)),"生存植物无需冒险解锁");
        for(PlantType type:List.of(PlantType.SUN_SHROOM,PlantType.PUFF_SHROOM,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.SNOW_PEA,PlantType.POTATO_MINE)){check(g.toggleSeed(type),"可携带 "+type);}
        check(pvz.SeedTestSupport.confirm(g),"蘑菇可以带入白天");step(g,3.4);check(g.plant(PlantType.SUN_SHROOM,2,0) && g.plant(PlantType.PUFF_SHROOM,2,1),"蘑菇可种");step(g,.1);check(((SunShroom)g.getPlant(2,0)).isAsleep() && ((PuffShroom)g.getPlant(2,1)).isAsleep(),"仍保留原版昼夜区别");
    }
    private static <T> T copy(T value)throws Exception{ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(ObjectOutputStream out=new ObjectOutputStream(bytes)){out.writeObject(value);}try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){@SuppressWarnings("unchecked") T result=(T)in.readObject();return result;}}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean v,String message){if(!v){throw new AssertionError(message);}}
}

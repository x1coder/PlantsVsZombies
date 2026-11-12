package pvz;
import java.util.*;
import pvz.model.*;
/** 随机大波允许重复，不再规定每种都出现；固定种子仍可重现。 */
public final class RandomHordeTest {
    private RandomHordeTest(){}
    public static void main(String[] args)throws Exception{
        boolean repeated=false,many=false;Set<String> orders=new HashSet<>();
        for(int day=1;day<=30;day++){
            Set<String> allowed=new HashSet<>();for(var kind:SurvivalRoster.unlocked(day)){allowed.add(SurvivalRoster.name(kind));}
            Set<String> aggregate=new HashSet<>();
            for(int seed=0;seed<100;seed++){
                var random=new Random(seed);String previous=null;int consecutive=0;StringBuilder order=new StringBuilder();
                for(int i=1;i<=80;i++){
                    String name=SurvivalRoster.spawn(day,1,i,2,900,random).getName();check(allowed.contains(name),"不能越级");aggregate.add(name);
                    consecutive=name.equals(previous)?consecutive+1:1;if(consecutive>=2){repeated=true;}if(consecutive>=4){many=true;}previous=name;order.append(name).append('/');
                }if(day==20){orders.add(order.toString());}
            }check(aggregate.containsAll(allowed),"多种随机种子合起来覆盖全部已解锁类型，包括稀有红眼巨人");
        }
        check(repeated && many && orders.size()>90,"大波可以连续重复、多只同种，不是固定顺序");
        check(plan(100).equals(plan(100)) && !plan(100).equals(plan(101)),"冒险大波按种子复现、不同局混编不同");
        DiggerZombie miner=new DiggerZombie(2,31);GameModel g=GameModel.survival(1);g.start();g.addZombie(miner);g.update(.1);
        check(miner.getDiggerState()==DiggerZombie.State.RISING && miner.isFacingRight() && !miner.isWalkingRight(),"出土已转向，尚未行走");
        for(int i=0;i<50;i++){g.update(.1);}check(miner.isWalkingRight() && miner.isFacingRight(),"眩晕后向右行走");
        miner.takeDamage(10000);check(VisualEffect.zombieDeath(miner,0).wasFacingRight(),"尸体保留正确朝向");
        System.out.println("PASS: 30-day gates, 100 seeds/day, random replacement/repetition/rare types, adventure seeded random mix, Digger rise/dizzy/walk/death facing");
    }
    private static String plan(long seed){GameModel g=new GameModel(LevelConfig.EIGHTH,seed);g.start();StringBuilder s=new StringBuilder();for(int i=0;i<30000 && g.getState()==GameState.RUNNING;i++){g.update(.02);for(Zombie z:g.getZombies()){if(z.isAlive()){if(g.getWaves().getCurrentWave()>1){s.append(z.getName()).append('/');}z.takeDamage(10000);}}}return s.toString();}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

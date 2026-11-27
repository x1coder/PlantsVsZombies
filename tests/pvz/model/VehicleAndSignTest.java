package pvz.model;

import java.io.*;
import java.util.*;

/** 验证不同地图上车头触碰、扎胎延迟与巨人的独立生命/投掷行为。 */
public final class VehicleAndSignTest {
    private VehicleAndSignTest(){ }
    public static void main(String[] args)throws Exception{
        for(int map=0;map<3;map++){
            for(boolean catapult:new boolean[]{false,true}){
                GameModel g=board(map);int row=map==1?0:2,col=4;Plant p=new WallNut(row,col);plants(g)[row][col]=p;
                Zombie car=catapult?new CatapultZombie(row,500):new Zomboni(row,500);
                // 车身中后部不能隔空压掉植物；只有前缘扫过植物才判定碾压。
                car.setX(p.getX()-VehicleGeometry.front(car,g)-VehicleGeometry.width(car,g)-60);g.crushPlants(car,car.getX());check(g.getPlant(row,col)==p,"尚未接触车头：map="+map);
                car.setX(p.getX()-VehicleGeometry.front(car,g));g.crushPlants(car,car.getX());check(g.getPlant(row,col)==null,"车头接触即压倒：map="+map);
                for(boolean rock:new boolean[]{false,true}){
                    g=board(map);Plant spike=rock?new Spikerock(row,col):new Spikeweed(row,col);plants(g)[row][col]=spike;
                    car=catapult?new CatapultZombie(row,500):new Zomboni(row,500);car.setX(spike.getX()-VehicleGeometry.tire(car,g));g.addZombie(car);g.drainEvents();
                    g.crushPlants(car,car.getX());check(!car.isAlive() && car.isTirePopped(),"两种车前轮触刺即爆胎");
                    check((rock && spike.isAlive() && spike.getHealth()==Spikerock.HEALTH-Spikerock.HEAVY_DAMAGE) || (!rock && !spike.isAlive()),"地刺王承受一次重击，普通地刺消失");
                    check(g.drainEvents().contains(GameEvent.TIRE_POP),"爆胎声及时触发");g.update(.02);
                    VisualEffect e=g.getEffects().stream().filter(VisualEffect::wasTirePopped).findFirst().orElseThrow();double x=e.getX();
                    check(e.getMonsterKind().equals(catapult?"catapult":"zamboni"),"各自保留原车辆动作");check(!g.drainEvents().contains(GameEvent.VEHICLE_HIT),"扎胎不额外误播子弹打车声");g.togglePause();step(g,.8);check(e.getAge()==0,"暂停也冻结爆胎过程");g.togglePause();
                    GameModel saved=copy(g);step(g,2.7);check(!g.drainEvents().contains(GameEvent.VEHICLE_EXPLOSION) && e.getX()==x,"先原地停留冒烟，不提前爆炸");
                    step(g,.14);check(Collections.frequency(g.drainEvents(),GameEvent.VEHICLE_EXPLOSION)==1,"2.8秒后仅爆炸一次");step(g,.7);check(!g.drainEvents().contains(GameEvent.VEHICLE_EXPLOSION),"后续帧不重复爆炸声");
                    step(saved,2.84);check(saved.drainEvents().contains(GameEvent.VEHICLE_EXPLOSION),"存读档继续同一段扎胎死亡");
                }
            }
        }
        GameModel sounds=board(0);sounds.drainEvents();sounds.recordEvent(GameEvent.TIRE_POP);sounds.recordEvent(GameEvent.TIRE_POP);check(Collections.frequency(sounds.drainEvents(),GameEvent.TIRE_POP)==2,"同时爆两只轮胎不丢声音");
        SignGargantuarZombie giant=new SignGargantuarZombie(2,650);check(giant.getHealth()==5000 && giant.getMaxHealth()==5000,"告示牌巨人5000生命");
        check(!SurvivalRoster.unlocked(12).contains(SurvivalRoster.Kind.SIGN_GARGANTUAR) && SurvivalRoster.unlocked(13).contains(SurvivalRoster.Kind.SIGN_GARGANTUAR),"第13天加入各生存地图陆路随机阵容");
        check(SurvivalRoster.create(SurvivalRoster.Kind.SIGN_GARGANTUAR,2,650,new Random(1)) instanceof SignGargantuarZombie,"生存工厂创建正确子类");
        GameModel g=board(0);g.addZombie(giant);giant.takeDamage(2501);step(g,2);check(!giant.carriesImp() && g.getZombies().stream().anyMatch(z->z instanceof ImpZombie),"半血照常投掷小鬼");
        giant.takeDamage(5000);g.update(.02);check(g.getEffects().stream().anyMatch(VisualEffect::isSignGargantuar),"死亡画面保留告示牌标记");
        System.out.println("PASS: both original vehicle tire deaths/front contact on lawn/pool/roof, pause/save/delayed sounds, independent 5000HP sign giant/roster/imp/death");
    }
    private static GameModel board(int map)throws Exception{GameModel g=map==1?GameModel.poolSurvival(4):map==2?GameModel.roofSurvival(4):GameModel.survival(4);set(g,"state",GameState.RUNNING);return g;}
    private static Plant[][] plants(GameModel g)throws Exception{return (Plant[][])get(g,"plants");}
    private static Object get(Object o,String n)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String n,Object v)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var o=new ObjectOutputStream(b)){o.writeObject(g);}try(var i=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)i.readObject();}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

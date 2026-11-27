package pvz.model;

import java.io.*;
import java.util.*;

/** 真实原规则与自然资源通关；不向玩家注入阳光，也不替玩家消灭防守植物。 */
public final class IZombieChallengeTest {
    private IZombieChallengeTest(){ }
    public static void main(String[] args)throws Exception{
        GameModel g=GameModel.iZombie(42);var c=g.getIZombieChallenge();check(g.isNight() && g.getMowers().isEmpty() && g.getGraves().isEmpty() && g.getSunshine()==150,"夜间第一题150阳光，无小推车或墓碑");
        EnumMap<PlantType,Integer> count=new EnumMap<>(PlantType.class);for(int r=0;r<5;r++){for(int col=0;col<9;col++){Plant p=g.getPlant(r,col);if(col<4){check(p!=null && p.getMaxHealth()==300,"四列原版纸板生命");count.merge(p.getType(),1,Integer::sum);}else{check(p==null,"红线右侧为部署区");}}}
        check(count.get(PlantType.SUNFLOWER)==9 && count.get(PlantType.SQUASH)==3 && count.get(PlantType.PEASHOOTER)==6 && count.get(PlantType.SNOW_PEA)==2,"第一题20株原阵容");
        step(g,20);check(g.getSuns().isEmpty() && g.getZombies().isEmpty() && g.getState()==GameState.RUNNING,"纸板和天空不会自动产阳光，也没有自动出怪");
        check(c.select(IZombieChallenge.Card.NORMAL,g) && !c.deploy(g,2,3) && g.getSunshine()==150,"红线左侧不能放僵尸且不扣款");check(c.deploy(g,2,4) && g.getSunshine()==100 && c.getSelected()==null,"部署一只后卡片放回");check(!g.plant(PlantType.PEASHOOTER,2,6),"玩家不能往关卡里种植物");
        Plant flower=g.getPlant(3,3);flower.takeDamage(80);g.update(.02);check(g.getSuns().stream().mapToInt(Sun::getValue).sum()==50,"向日葵每损失40生命掉25阳光");
        GameModel saved=copy(g);double elapsed=saved.getElapsed();saved.togglePause();step(saved,1);check(saved.getElapsed()==elapsed,"暂停冻结脑子和进攻");saved.togglePause();for(int i=0;i<100;i++){g.update(.02);saved.update(.02);}check(signature(g).equals(signature(saved)),"序列化保留纸板、僵尸、掉阳光和脑子状态");
        GameModel clear=GameModel.iZombie(4);Plant[][] plants=(Plant[][])field(clear,"plants");for(Plant[] row:plants){Arrays.fill(row,null);}for(int r=0;r<5;r++){clear.addZombie(new NormalZombie(r,IZombieChallenge.BRAIN_X+40));}step(clear,1.2);check(clear.getState()==GameState.WON && clear.getIZombieChallenge().getBrainsEaten()==5,"五个脑子都被真实啃完才胜利");
        GameModel poor=GameModel.iZombie(8);set(poor,"sunshine",0);poor.update(.02);check(poor.getState()==GameState.LOST,"无僵尸无资源时判失败");
        for(long seed:new long[]{42,71,117}){natural(seed);}
        System.out.println("PASS: I-Zombie original first roster/cards/150sun/night/five brains, bite-only sunflower drops, red-line placement, shared combat/pause/save/loss and three natural-resource wins");
    }
    private static void natural(long seed){
        GameModel g=GameModel.iZombie(seed);var c=g.getIZombieChallenge();
        for(int tick=0;tick<100000 && g.getState()==GameState.RUNNING;tick++){
            for(Sun sun:g.getSuns().toArray(Sun[]::new)){g.collectSun(sun.getX(),sun.getY());}
            if(tick%25==0){
                Integer[] rows={2,3,0,1,4};Arrays.sort(rows,Comparator.comparingInt(r->front(g,r) instanceof Sunflower?0:1));
                for(int row:rows){if(c.getBrainHealth(row)<=0 || g.getZombies().stream().anyMatch(z->z.isEnemy() && z.getRow()==row && z.getX()>IZombieChallenge.BRAIN_X)){continue;}
                    Plant front=front(g,row);var type=front instanceof Squash || g.getSunshine()<175?IZombieChallenge.Card.NORMAL:IZombieChallenge.Card.FOOTBALL;
                    if(c.select(type,g)){check(c.deploy(g,row,4),"正常部署");break;}
                }
            }
            g.update(.02);
        }
        check(g.getState()==GameState.WON,"自然资源策略需要吃完五个脑子：seed="+seed+",state="+g.getState()+",brains="+c.getBrainsEaten()+",sun="+g.getSunshine());
        System.out.printf(Locale.ROOT,"I-Zombie seed%d: five brains in %.2fs, %d sun left%n",seed,g.getElapsed(),g.getSunshine());
    }
    private static Plant front(GameModel g,int row){for(int col=3;col>=0;col--){Plant p=g.getPlant(row,col);if(p!=null && p.isAlive()){return p;}}return null;}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static Object field(Object o,String n)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String n,Object value)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    private static GameModel copy(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
    private static String signature(GameModel g){return g.getIZombieChallenge().getBrainsEaten()+":"+g.getSunshine()+":"+g.getZombies().stream().map(z->z.getClass()+":"+z.getX()+":"+z.getHealth()).toList()+":"+g.getSuns().stream().map(s->s.getX()+":"+s.getY()+":"+s.getValue()).toList();}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

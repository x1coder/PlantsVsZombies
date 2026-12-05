package pvz.model;

import java.io.*;
import java.util.*;

/** 2.0的卡片范围、公共角色、经济、随机阵地、版本恢复及真实资源通关。 */
public final class AdvancedIZombieTest {
    private AdvancedIZombieTest(){ }
    public static void main(String[] args)throws Exception{
        roster();cards();snapshots();for(long seed:new long[]{42,71,117,2026}){natural(seed);}
        System.out.println("PASS: I-Zombie 2.0 five columns/25 plants/11 types/eight shared zombie cards, real costs and bounds, base mode isolation, no auto sun, pause/save/old version/reset and four natural-resource wins");
    }
    private static void roster(){
        GameModel g=GameModel.iZombie(42,2);var c=g.getIZombieChallenge();check(c.version()==2 && c.name().equals("我是僵尸2.0") && c.plantColumns()==5 && c.cards().size()==8,"2.0版本与卡片");
        check(g.isNight() && g.getSunshine()==150 && g.getMowers().isEmpty() && g.getGraves().isEmpty(),"基础经济与夜间地图");
        Map<PlantType,Integer> counts=new EnumMap<>(PlantType.class);
        for(int r=0;r<5;r++){for(int col=0;col<9;col++){Plant p=g.getPlant(r,col);if(col<5){check(p!=null,"五列满阵");counts.merge(p.getType(),1,Integer::sum);check(p.getMaxHealth()==(p instanceof WallNut?WallNut.HEALTH:300),"纸板血量与坚果耐久");}else{check(p==null,"右四列部署区");}}}
        check(counts.size()==11 && counts.get(PlantType.SUNFLOWER)==10,"十一种25株，包括十株向日葵");
        for(PlantType type:List.of(PlantType.REPEATER,PlantType.WALL_NUT,PlantType.MAGNET_SHROOM,PlantType.KERNEL_PULT,PlantType.FUME_SHROOM,PlantType.SPLIT_PEA,PlantType.CACTUS)){check(counts.containsKey(type),"新增的防守植物："+type);}
        check(g.getPlant(1,4) instanceof Sunflower && g.getPlant(3,4) instanceof Sunflower,"起手经济目标");step(g,20);check(g.getSuns().isEmpty() && g.getZombies().isEmpty(),"不自动生产阳光或刷怪");
        check(layout(GameModel.iZombie(42,2)).equals(layout(GameModel.iZombie(42,2))) && !layout(GameModel.iZombie(42,2)).equals(layout(GameModel.iZombie(71,2))),"同种子确定，不同局随机");
        GameModel base=GameModel.iZombie(42);check(base.getIZombieChallenge().cards().size()==3 && base.getIZombieChallenge().plantColumns()==4,"基础题保持3卡4列");
        for(var type:GameModel.iZombie(71,2).getIZombieChallenge().cards()){if(!base.getIZombieChallenge().cards().contains(type)){check(!base.getIZombieChallenge().select(type,base),"基础题不能选隐藏的新卡");}}
    }
    private static void cards()throws Exception{
        for(var type:GameModel.iZombie(71,2).getIZombieChallenge().cards()){
            GameModel g=GameModel.iZombie(71,2);var c=g.getIZombieChallenge();var funds=GameModel.class.getDeclaredField("sunshine");funds.setAccessible(true);funds.setInt(g,1150);
            int money=g.getSunshine();check(c.select(type,g) && !c.deploy(g,2,4) && g.getSunshine()==money && c.getSelected()==type,"红线左侧不扣钱不吞卡");
            check(c.deploy(g,2,5) && c.getSelected()==null && g.getSunshine()==money-type.getCost(),"合法部署只扣一次费用");
            Zombie z=g.getZombies().get(0);boolean shared=switch(type){case NORMAL->z instanceof NormalZombie;case BUCKET->z instanceof BucketheadZombie;case FOOTBALL->z instanceof FootballZombie;
                case CONE->z instanceof ConeheadZombie;case POLE->z instanceof PoleVaultingZombie;case DOOR->z instanceof ScreenDoorZombie;case LADDER->z instanceof LadderZombie;case JACK->z instanceof JackInTheBoxZombie;default->false;};check(shared,"使用公共僵尸子类："+type);
            check(!c.deploy(g,2,5),"部署后需要再次拿卡");c.select(type,g);c.cancel();check(c.getSelected()==null,"右键取消");
        }
        GameModel poor=GameModel.iZombie(42,2);check(!poor.getIZombieChallenge().select(IZombieChallenge.Card.FOOTBALL,poor),"175卡初始买不起");
        Plant flower=poor.getPlant(1,4);flower.takeDamage(80);poor.update(.02);check(poor.getSuns().stream().mapToInt(Sun::getValue).sum()==50,"啃食经济共用向日葵掉阳光");
    }
    private static void snapshots()throws Exception{
        GameModel g=GameModel.iZombie(42,2);g.getIZombieChallenge().select(IZombieChallenge.Card.LADDER,g);GameModel loaded=copy(g);
        check(loaded.getIZombieChallenge().version()==2 && loaded.getIZombieChallenge().getSelected()==IZombieChallenge.Card.LADDER,"保存版本和选卡");
        loaded.togglePause();double t=loaded.getElapsed();step(loaded,2);check(loaded.getElapsed()==t,"暂停冻结");loaded.togglePause();
        String previous=layout(loaded);loaded.reset();loaded.start();check(loaded.getIZombieChallenge().version()==2 && !layout(loaded).equals(previous) && loaded.getSunshine()==150,"重开仍是2.0并随机换阵");
        GameModel old=GameModel.iZombie(42);var f=IZombieChallenge.class.getDeclaredField("version");f.setAccessible(true);f.setInt(old.getIZombieChallenge(),0);check(copy(old).getIZombieChallenge().version()==1,"旧版字段兼容");
    }
    private static void natural(long seed){
        GameModel g=GameModel.iZombie(seed,2);var c=g.getIZombieChallenge();
        for(int tick=0;tick<75000 && g.getState()==GameState.RUNNING;tick++){
            for(Sun sun:g.getSuns().toArray(Sun[]::new)){g.collectSun(sun.getX(),sun.getY());}
            if(tick%25==0){
                Integer[] rows={1,3,0,2,4};Arrays.sort(rows,Comparator.comparingInt(r->front(g,r) instanceof Sunflower?0:1));
                for(int row:rows){
                    if(c.getBrainHealth(row)<=0 || g.getZombies().stream().filter(z->z.isEnemy() && z.getRow()==row && z.getX()>IZombieChallenge.BRAIN_X).count()>=(g.getSunshine()>=175?2:1)){continue;}
                    Plant first=front(g,row);boolean piercing=false;for(int col=0;col<5;col++){Plant p=g.getPlant(row,col);if(p!=null && p.isAlive() && (p instanceof FumeShroom || p instanceof KernelPult)){piercing=true;}}IZombieChallenge.Card card=first instanceof WallNut?IZombieChallenge.Card.POLE:first instanceof Squash?IZombieChallenge.Card.NORMAL:piercing?IZombieChallenge.Card.FOOTBALL:IZombieChallenge.Card.DOOR;
                    if(g.getSunshine()<card.getCost()){card=IZombieChallenge.Card.NORMAL;}
                    if(c.select(card,g)){check(c.deploy(g,row,5),"正常资源部署");break;}
                }
            }
            g.update(.02);
        }
        check(g.getState()==GameState.WON,"自然资源五脑通关：seed="+seed+", state="+g.getState()+", brains="+c.getBrainsEaten()+",sun="+g.getSunshine());
        System.out.println("I-Zombie 2.0 seed="+seed+" won at "+Math.round(g.getElapsed())+"s, remaining sun="+g.getSunshine());
    }
    private static Plant front(GameModel g,int row){for(int col=4;col>=0;col--){Plant p=g.getPlant(row,col);if(p!=null && p.isAlive()){return p;}}return null;}
    private static String layout(GameModel g){StringBuilder s=new StringBuilder();for(int r=0;r<5;r++){for(int c=0;c<5;c++){Plant p=g.getPlant(r,c);s.append(p==null?"-":p.getType()).append(',');}}return s.toString();}
    private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(b)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)in.readObject();}}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
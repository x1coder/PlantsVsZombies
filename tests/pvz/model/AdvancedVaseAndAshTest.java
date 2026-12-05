package pvz.model;

import java.io.*;
import java.util.*;

/** 进阶罐子的真实部署/对战、共用伤害和红眼告示牌巨人的回归检查。 */
public final class AdvancedVaseAndAshTest {
    private AdvancedVaseAndAshTest(){ }
    public static void main(String[] args)throws Exception{
        GameModel g=GameModel.vasebreaker(42,true);var c=g.getVaseChallenge();
        check(c.isAdvanced() && c.vases().size()==30 && c.vases().stream().filter(VaseChallenge.Vase::green).count()==4,"进阶30罐4绿罐");
        check(c.vases().stream().map(VaseChallenge.Vase::plant).filter(Objects::nonNull).distinct().count()==9,"九种共用植物");
        check(c.vases().stream().map(VaseChallenge.Vase::enemy).filter(Objects::nonNull).distinct().count()==7,"七种共用僵尸");
        check(c.vases().stream().allMatch(v->v.col()>=3 && (!v.green() || v.plant()!=null)),"左三列可布防，绿罐只装植物");
        check(!c.vases().equals(GameModel.vasebreaker(43,true).getVaseChallenge().vases()),"每局重新随机");
        var plant=c.vases().stream().filter(v->v.plant()!=null).findFirst().orElseThrow();smash(g,plant);var packet=c.packets().get(0);check(c.pick(packet.x(),packet.y()),"实际拾取免费卡");
        double age=packet.age();g.togglePause();step(g,2);check(packet.age()==age,"暂停不丢进阶卡");g.togglePause();GameModel clone=copy(g);check(clone.getVaseChallenge().isAdvanced() && clone.getVaseChallenge().selected()==clone.getVaseChallenge().packets().get(0),"存档保留题型、选卡引用和内容");clone.reset();check(clone.getVaseChallenge().isAdvanced() && clone.getVaseChallenge().vases().size()==30,"重新开始仍为进阶");
        for(VaseChallenge.Enemy enemy:List.of(VaseChallenge.Enemy.NORMAL,VaseChallenge.Enemy.CONE,VaseChallenge.Enemy.BUCKET,VaseChallenge.Enemy.PAPER,VaseChallenge.Enemy.POLE,VaseChallenge.Enemy.FOOTBALL,VaseChallenge.Enemy.JACK)){
            g=GameModel.vasebreaker(8,true);var vase=g.getVaseChallenge().vases().stream().filter(v->v.enemy()==enemy).findFirst().orElseThrow();smash(g,vase);
            Zombie z=g.getZombies().get(0);boolean correct=switch(enemy){case NORMAL->z instanceof NormalZombie;case CONE->z instanceof ConeheadZombie;case BUCKET->z instanceof BucketheadZombie;case PAPER->z instanceof NewspaperZombie;case POLE->z instanceof PoleVaultingZombie;case FOOTBALL->z instanceof FootballZombie;case JACK->z instanceof JackInTheBoxZombie;default->false;};check(correct,"释放原有僵尸子类："+enemy);
        }
        ashDamage();redSign();for(long seed:new long[]{42,71,117,2026}){natural(seed);}
        System.out.println("PASS: advanced 30-vase/9-plant/7-zombie/free packets/pause/save/reset and four natural combat wins; all five burst plants 2700 on three maps; 15000HP red sign giant/roster/imp/death");
    }
    private static void ashDamage(){
        for(int map=0;map<3;map++){for(PlantType type:List.of(PlantType.CHERRY_BOMB,PlantType.JALAPENO,PlantType.DOOM_SHROOM,PlantType.POTATO_MINE,PlantType.SQUASH)){
            GameModel g=map==0?GameModel.survival(5):map==1?GameModel.poolSurvival(5):GameModel.roofSurvival(5);Plant p=type.create(0,3);var target=new RedEyeSignGargantuarZombie(0,p.getX());var outside=new RedEyeSignGargantuarZombie(4,p.getX());g.addZombie(target);g.addZombie(outside);
            switch(type){case CHERRY_BOMB->g.explode((CherryBomb)p);case JALAPENO->g.burnLane((Jalapeno)p);case DOOM_SHROOM->g.explode((DoomShroom)p);case POTATO_MINE->g.explode((PotatoMine)p);case SQUASH->g.squashImpact((Squash)p,p.getX());default->throw new AssertionError();}
            check(target.getHealth()==12300 && outside.getHealth()==15000,"三地图实际结算2700，范围外无伤害："+type+"/"+map);
        }}
    }
    private static void redSign()throws Exception{
        var giant=new RedEyeSignGargantuarZombie(2,650);check(giant instanceof RedEyeGargantuarZombie && giant.getHealth()==15000,"继承红眼巨人且15000生命");
        check(!SurvivalRoster.unlocked(15).contains(SurvivalRoster.Kind.RED_SIGN_GARGANTUAR) && SurvivalRoster.unlocked(16).contains(SurvivalRoster.Kind.RED_SIGN_GARGANTUAR),"第16天加入随机阵容");
        check(SurvivalRoster.create(SurvivalRoster.Kind.RED_SIGN_GARGANTUAR,2,650,new Random(1)) instanceof RedEyeSignGargantuarZombie,"工厂实际创建新巨人");
        GameModel g=GameModel.iZombie(1);giant.takeDamage(7501);giant.update(.02,g);check(giant.getGargantuarState()==GargantuarZombie.State.THROWING,"按自身7500半血触发投小鬼");for(int i=0;i<80;i++){giant.update(.02,g);}check(!giant.carriesImp(),"只投掷一次");
        VisualEffect effect=VisualEffect.zombieDeath(giant,0);check(effect.isRedGargantuar() && effect.isSignGargantuar(),"死亡同时保留红眼与告示牌");
        GameModel saved=GameModel.survival(3);saved.addZombie(giant);check(copy(saved).getZombies().get(0) instanceof RedEyeSignGargantuarZombie,"新子类可序列化");
    }
    private static void natural(long seed){
        GameModel g=GameModel.vasebreaker(seed,true);var c=g.getVaseChallenge();Map<PlantType,Integer> used=new EnumMap<>(PlantType.class);
        for(var v:List.copyOf(c.vases())){
            if(v.plant()==null || EnumSet.of(PlantType.SQUASH,PlantType.CHERRY_BOMB,PlantType.HYPNO_SHROOM).contains(v.plant())){continue;}
            smash(g,v);var p=c.packets().get(c.packets().size()-1);check(c.pick(p.x(),p.y()),"拾取防守卡");int i=used.merge(p.type(),1,Integer::sum)-1;
            int row=switch(p.type()){case THREEPEATER,STARFRUIT->i==0?1:3;case REPEATER,SNOW_PEA->i*2;case FUME_SHROOM->2;default->new int[]{1,3,0,4}[i];};
            int col=switch(p.type()){case THREEPEATER,REPEATER->0;case SNOW_PEA->1;case STARFRUIT,FUME_SHROOM->2;default->row==1 || row==3?1:2;};
            check(g.plant(p.type(),row,col),"零阳光正常布防："+p.type()+"/"+row+"/"+col);
        }
        var enemies=new ArrayList<>(c.vases().stream().filter(v->v.enemy()!=null).toList());enemies.sort(Comparator.comparingInt(v->v.enemy()==VaseChallenge.Enemy.FOOTBALL?0:v.enemy()==VaseChallenge.Enemy.BUCKET?1:v.enemy()==VaseChallenge.Enemy.JACK?2:3));
        for(var v:enemies){
            if(c.at(v.row(),v.col())==null){continue;}smash(g,v);
            if(v.enemy()==VaseChallenge.Enemy.FOOTBALL || v.enemy()==VaseChallenge.Enemy.BUCKET || v.enemy()==VaseChallenge.Enemy.JACK){
                var aid=c.vases().stream().filter(s->s.plant()==PlantType.CHERRY_BOMB || s.plant()==PlantType.SQUASH).findFirst().orElseThrow();smash(g,aid);var p=c.packets().get(c.packets().size()-1);check(c.pick(p.x(),p.y()) && g.plant(p.type(),v.row(),v.col()),"真实使用救场卡");
            }
            for(int i=0;i<1800 && !g.getZombies().isEmpty() && g.getState()==GameState.RUNNING;i++){g.update(.02);}check(g.getState()!=GameState.LOST,"真实植物守住："+seed);
        }
        for(var v:List.copyOf(c.vases())){smash(g,v);}step(g,15);check(g.getState()==GameState.WON,"进阶实际战斗通关："+seed);System.out.println("Advanced vases seed"+seed+": won at "+Math.round(g.getElapsed())+"s");
    }
    private static void smash(GameModel g,VaseChallenge.Vase v){check(g.getVaseChallenge().open(g,v.row(),v.col()),"挥锤");step(g,.22);}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var o=new ObjectOutputStream(b)){o.writeObject(g);}try(var i=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)i.readObject();}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

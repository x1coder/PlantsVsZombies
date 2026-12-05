package pvz.model;

import java.io.*;
import java.util.*;

/** 真实选卡、种植、咖啡、模仿、前后弹道与目标遮挡；不靠界面动画判断功能。 */
public final class SurvivalThreePlantsTest {
    private static final List<PlantType> NEW=List.of(PlantType.SCAREDY_SHROOM,PlantType.PLANTERN,PlantType.SPLIT_PEA);
    private SurvivalThreePlantsTest(){ }
    public static void main(String[] args)throws Exception{
        availability();planting();scaredy();split();reverseHits();save();
        System.out.println("PASS: three original survival-only plants, 48 ordered cards, all maps/supports/costs/recharge/coffee/imitater; scaredy range/hide/recover/bites, split 1+2/side targets/reverse nearest/torch/expiry, plantern light/sound and saved actions");
    }
    private static void availability(){
        for(int map=0;map<3;map++){GameModel g=fresh(map);check(g.getSelectablePlants().size()==48 && g.getSelectablePlants().containsAll(NEW),"三张生存地图均有48张卡");}
        for(LevelConfig level:LevelConfig.values()){check(Collections.disjoint(new GameModel(level,1).getSelectablePlants(),NEW),"冒险不加入新卡");}
        for(GameModel g:List.of(GameModel.vasebreaker(1),GameModel.vasebreaker(1,true),GameModel.iZombie(1),GameModel.columnChallenge(1),GameModel.bossChallenge(1))){check(Collections.disjoint(g.getSeedDeck(),NEW),"小游戏不加入新卡");}
        check(PlantType.SCAREDY_SHROOM.originalSeedOrder()==13 && PlantType.PLANTERN.originalSeedOrder()==25 && PlantType.SPLIT_PEA.originalSeedOrder()==28,"原版种子顺序");
    }
    private static void planting()throws Exception{
        for(int map=0;map<3;map++){for(PlantType type:NEW){
            GameModel g=board(map,type);int row=2,col=3;if(map==1){check(!g.plant(type,row,col),"普通植物水中先要莲叶");check(g.plant(PlantType.LILY_PAD,row,col),"真实种莲叶");}
            int sun=g.getSunshine();check(g.plant(type,row,col) && g.getSunshine()==sun-type.getCost(),"真实扣款部署："+type+"/"+map);Plant p=g.getPlant(row,col);check(p.getHealth()==300 && g.getPlantCooldown(type)>0,"生命与独立冷却");
            g.addZombie(new BucketheadZombie(row,850));step(g,.8);
            if(type==PlantType.SCAREDY_SHROOM){check(p.isAsleep() && g.getProjectiles().isEmpty(),"白天睡眠不射击");check(g.plant(PlantType.COFFEE_BEAN,row,col),"真实种咖啡");step(g,2.1);check(!p.isAsleep() && p.getCoffee()==null,"咖啡唤醒后工作");step(g,.5);check(!g.getProjectiles().isEmpty(),"三个地图实际吐出孢子");}
            if(type==PlantType.PLANTERN){check(g.getProjectiles().isEmpty() && g.isCellIlluminated(row,col) && g.isCellIlluminated(row+1,col+2) && !g.isCellIlluminated(row+2,col+3),"无攻击、原周围雾格范围和切角");check(g.drainEvents().contains(GameEvent.PLANTERN),"原种植音效事件");}
            GameModel copy=board(map,type);if(map==1){copy.plant(PlantType.LILY_PAD,row,col);}check(copy.plant(PlantType.IMITATER,row,col),"三个地图均能模仿新植物");check(copy.getPlant(row,col).isTransforming(),"真实变身等待");if(type==PlantType.PLANTERN){check(!copy.isCellIlluminated(row,col),"未变身完成不提前照明");}step(copy,4.1);check(copy.getPlant(row,col).getType()==type && copy.getPlant(row,col).isImitated() && !copy.getPlant(row,col).isTransforming(),"保持白色复制属性与原植物类型");
        }}
    }
    private static void scaredy()throws Exception{
        GameModel g=night();var p=new ScaredyShroom(2,1);plants(g)[2][1]=p;BucketheadZombie far=new BucketheadZombie(2,800);g.addZombie(far);step(g,3);
        check(far.getHealth()<far.getMaxHealth() || far.getArmor()<1100,"超过小喷射程仍真实命中");check(g.getProjectiles().stream().allMatch(s->s.isPuff() && !s.passTorch(7)),"20伤害长程孢子，不受火炬点燃");
        NormalZombie near=new NormalZombie(1,p.getX()+50);g.addZombie(near);step(g,.8);check(p.getScaredState()!=ScaredyShroom.State.READY,"邻排敌人触发缩下");step(g,1.5);check(p.getScaredState()==ScaredyShroom.State.HIDDEN,"原缩下动作结束后持续躲藏");
        near.takeDamage(9999);step(g,.05);check(p.getScaredState()==ScaredyShroom.State.RAISING,"危险解除后站起");step(g,2.7);check(p.getScaredState()==ScaredyShroom.State.READY,"站起后恢复攻击");
        GameModel bite=night();p=new ScaredyShroom(2,3);plants(bite)[2][3]=p;bite.addZombie(new NormalZombie(2,p.getX()+28));step(bite,2.5);check(p.getScaredState()==ScaredyShroom.State.HIDDEN && p.getHealth()<300,"躲藏仍会被啃食，不获得无敌");
    }
    private static void split()throws Exception{
        for(int mode=0;mode<4;mode++){
            GameModel g=night();SplitPea p=new SplitPea(2,4);if(mode==0 || mode==2){g.addZombie(new NormalZombie(2,p.getX()+250));}if(mode==1 || mode==2){g.addZombie(new NormalZombie(2,p.getX()-200));}
            for(int i=0;i<40;i++){p.advanceAnimation(.02);p.update(.02,g);}long front=g.getProjectiles().stream().filter(s->s.getDirection()>0).count(),rear=g.getProjectiles().stream().filter(s->s.getDirection()<0).count();check(front==(mode==0 || mode==2?1:0) && rear==(mode==1 || mode==2?2:0),"前头1后头2，独立找目标："+mode);
            check(g.getProjectiles().stream().allMatch(s->s.getSourceType()==PlantType.SPLIT_PEA && s.getDamage()==20),"每颗20，不用40弹假装双发");
        }
    }
    private static void reverseHits()throws Exception{
        GameModel g=night();SplitPea p=new SplitPea(2,5);NormalZombie nearer=new NormalZombie(2,p.getX()-120),farther=new NormalZombie(2,p.getX()-190);g.addZombie(farther);g.addZombie(nearer);g.addProjectile(Projectile.fromSplit(p,true));step(g,.6);check(nearer.getHealth()==80 && farther.getHealth()==100,"后弹与插入顺序无关，先命中最近敌人");
        g=night();p=new SplitPea(2,6);NormalZombie target=new NormalZombie(2,p.getX()-260);g.addZombie(target);plants(g)[2][5]=new Torchwood(2,5);plants(g)[2][4]=new Torchwood(2,4);g.addProjectile(Projectile.fromSplit(p,true));step(g,.9);check(target.getHealth()==60,"反向依次经过火炬，伤害40不重复点燃");
        g=night();p=new SplitPea(2,6);target=new NormalZombie(2,p.getX()-50);g.addZombie(target);plants(g)[2][5]=new Torchwood(2,5);g.addProjectile(Projectile.fromSplit(p,true));step(g,.2);check(target.getHealth()==80 && !g.drainEvents().contains(GameEvent.IGNITE),"目标挡在火炬前时先命中，不被身后的火炬点燃");
        g=night();g.addProjectile(Projectile.fromSplit(new SplitPea(2,1),true));step(g,2);check(g.getProjectiles().isEmpty(),"后弹离开左边界会移除");
    }
    private static void save()throws Exception{
        GameModel g=night();SplitPea split=new SplitPea(2,4);plants(g)[2][4]=split;g.addZombie(new BucketheadZombie(2,160));g.addZombie(new BucketheadZombie(2,760));step(g,.12);GameModel copy=copy(g);g.togglePause();double age=split.getRearAge();step(g,.8);check(split.getRearAge()==age,"暂停冻结两个头的连发计时");g.togglePause();for(int i=0;i<150;i++){g.update(.02);copy.update(.02);}check(signature(g).equals(signature(copy)),"存档保留前后弹方向、待发射计时和原连接点");
    }
    private static GameModel fresh(int map){return map==0?GameModel.survival(31):map==1?GameModel.poolSurvival(31):GameModel.roofSurvival(31);}
    private static GameModel board(int map,PlantType imitater)throws Exception{GameModel g=fresh(map);g.startIntro();step(g,3.6);for(PlantType t:List.of(PlantType.SCAREDY_SHROOM,PlantType.PLANTERN,PlantType.SPLIT_PEA,PlantType.LILY_PAD,PlantType.COFFEE_BEAN,PlantType.SUNFLOWER,PlantType.TORCHWOOD)){check(g.toggleSeed(t),"真实选新卡");}check(g.chooseImitater(imitater) && pvz.SeedTestSupport.confirm(g),"选满8张并开始");step(g,3.4);set(g,"sunshine",10000);set(g.getWaves(),"timer",10000.0);g.drainEvents();return g;}
    private static GameModel night()throws Exception{GameModel g=new GameModel(LevelConfig.NINTH,23);g.start();set(g.getWaves(),"timer",10000.0);return g;}
    private static Plant[][] plants(GameModel g)throws Exception{var f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);return (Plant[][])f.get(g);}
    private static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var o=new ObjectOutputStream(b)){o.writeObject(g);}try(var i=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)i.readObject();}}
    private static String signature(GameModel g){return g.getProjectiles().stream().map(s->s.getX()+":"+s.getDirection()).toList()+":"+g.getZombies().stream().map(z->z.getHealth()+":"+z.getX()).toList();}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

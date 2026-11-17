package pvz.model;

import java.io.*;
import java.util.*;

/** 高坚果与原版海豚流程，以及投石车/蹦极的两种死亡分流。 */
public final class PoolDefenseTest {
    private PoolDefenseTest() { }
    public static void main(String[] args)throws Exception {
        tallNut();poolEdgeBiting();dolphin();roster();deaths();
        System.out.println("PASS: Tall-nut 125/30/8000/cracks/lily/imitater/pumpkin/pole/ladder; full pool lanes and bite after entry; Dolphin 500/entry/one jump/empty lily/tall block/swim/bite/chill/pause/save/water-only day20; normal catapult explosion vs charred, bungee no invented falling corpse, fixed ordinary size");
    }
    private static GameModel game(boolean pool)throws Exception {
        GameModel g=pool?GameModel.poolSurvival(42):GameModel.survival(42);g.start();set(g,"seedDeck",new ArrayList<>(List.of(PlantType.values())));set(g,"sunshine",50000);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static void poolEdgeBiting()throws Exception {
        GameModel g=game(true);
        var field=GameModel.class.getDeclaredField("plantCooldowns");field.setAccessible(true);
        var cooldowns=(Map<?,?>)field.get(g);
        for(int row=2;row<=3;row++){
            for(int col=0;col<GameConfig.COLS;col++){
                cooldowns.clear();
                check(g.plant(PlantType.LILY_PAD,row,col) && g.plant(PlantType.WALL_NUT,row,col),"水路每格都种满");
            }
        }
        int edge=GameConfig.COLS-1;
        Zombie swimmer=new NormalZombie(2,GameConfig.POOL_ENTRY_X+12);
        g.addZombie(swimmer);
        Plant outerNut=g.getPlant(2,edge);
        int entries=0;
        boolean sawEntry=false;
        for(int i=0;i<300 && !swimmer.isEating();i++){
            g.update(.02);
            for(GameEvent event:g.drainEvents()){if(event==GameEvent.ZOMBIE_SPLASH){entries++;}}
            if(swimmer.isEnteringWater()){sawEntry=true;}
            if(!g.isSwimming(swimmer) || swimmer.isEnteringWater()){
                check(!swimmer.isEating() && outerNut.getHealth()==outerNut.getMaxHealth(),"岸上和入水途中都不能啃右端坚果");
            }
        }
        check(sawEntry && entries==1 && g.isSwimming(swimmer) && swimmer.getWaterDepth(true)==1
                && swimmer.isEating() && outerNut.getHealth()<outerNut.getMaxHealth(),"完全入水后有一次入水声，并啃最右格");
        double biteX=outerNut.getContactX()+swimmer.getAttackReach();
        check(Math.abs(swimmer.getX()-biteX)<8,"最右格保留正常啃咬距离，僵尸不会游到坚果背后才停");
        for(int row=2;row<=3;row++){
            for(int col=0;col<GameConfig.COLS;col++){
                Plant nut=g.getPlant(row,col);
                check(nut==outerNut || nut.getHealth()==nut.getMaxHealth(),"其他格子和另一条水路不受伤");
                check(g.getLilyPad(row,col).getHealth()==g.getLilyPad(row,col).getMaxHealth(),"内层莲叶不受伤");
            }
        }
    }
    private static void tallNut()throws Exception {
        GameModel g=game(false);int sun=g.getSunshine();check(g.plant(PlantType.TALL_NUT,2,4),"能选种高坚果");TallNut nut=(TallNut)g.getPlant(2,4);
        check(sun-g.getSunshine()==125 && g.getPlantCooldown(PlantType.TALL_NUT)==30 && nut.getHealth()==8000,"原价格、冷却与生命");
        nut.takeDamage(2700);check(nut.getDamageStage()==1,"第一档裂纹");nut.takeDamage(2700);check(nut.getDamageStage()==2,"第二档裂纹");
        g.plant(PlantType.PUMPKIN,2,4);PoleVaultingZombie pole=new PoleVaultingZombie(2,nut.getX()+50);g.addZombie(pole);step(g,1.6);
        check(!pole.hasPole() && !pole.isJumping() && pole.getX()>nut.getX() && g.drainEvents().contains(GameEvent.VAULT_BLOCK),"套南瓜的高坚果也挡住撑杆，丢杆后仍在右侧");
        GameModel ladder=game(false);ladder.plant(PlantType.TALL_NUT,2,4);ladder.addZombie(new LadderZombie(2,ladder.getPlant(2,4).getX()+50));step(ladder,5);
        check(ladder.getLadderAt(2,4)!=null,"高坚果仍可被架梯");
        GameModel water=game(true);check(!water.plant(PlantType.TALL_NUT,2,4),"水上不能直接种");check(water.plant(PlantType.LILY_PAD,2,4) && water.plant(PlantType.TALL_NUT,2,4),"水上莲叶支撑高坚果");
        GameModel imitate=game(false);set(imitate,"imitaterTarget",PlantType.TALL_NUT);check(imitate.plant(PlantType.IMITATER,2,3),"复制高坚果");step(imitate,3.3);
        check(imitate.getPlant(2,3) instanceof TallNut && imitate.getPlant(2,3).isImitated() && imitate.getPlant(2,3).getHealth()==8000,"变身为真正8000生命的高坚果");
    }
    private static void dolphin()throws Exception {
        GameModel g=game(true);g.plant(PlantType.LILY_PAD,2,4);g.plant(PlantType.WALL_NUT,2,4);Plant nut=g.getPlant(2,4);
        DolphinRiderZombie rider=new DolphinRiderZombie(2,GameConfig.POOL_ENTRY_X+20);g.spawnZombie(rider);
        check(rider.getHealth()==500 && g.drainEvents().contains(GameEvent.DOLPHIN_APPEAR),"500生命和出场声");
        until(g,rider,DolphinRiderZombie.State.RIDING);check(g.drainEvents().contains(GameEvent.ZOMBIE_SPLASH),"先跳入泳池，出现原入水声");
        until(g,rider,DolphinRiderZombie.State.JUMPING);step(g,.4);check(rider.isAirborne(),"跳跃中属于空中目标");
        g.togglePause();double x=rider.getX(),age=rider.getStateAge();step(g,.6);check(rider.getX()==x && rider.getStateAge()==age,"暂停冻结海豚动作");g.togglePause();
        GameModel saved=copy(g);DolphinRiderZombie loaded=(DolphinRiderZombie)saved.getZombies().get(0);step(g,1.1);step(saved,1.1);
        check(!rider.hasDolphin() && rider.getDolphinState()==DolphinRiderZombie.State.SWIMMING && rider.getX()<nut.getX() && nut.getHealth()==4000,"越过一株后丢海豚，不攻击刚越过的坚果");
        check(loaded.getDolphinState()==rider.getDolphinState() && loaded.getX()==rider.getX(),"起跳中途保存恢复同一轨迹");
        g.plant(PlantType.LILY_PAD,2,2);g.plant(PlantType.TALL_NUT,2,2);double health=g.getPlant(2,2).getHealth();step(g,11);
        check(rider.isEating() && g.getPlant(2,2).getHealth()<health && !rider.hasDolphin(),"第二株不再跳，游到跟前啃食");
        GameModel blocked=game(true);blocked.plant(PlantType.LILY_PAD,3,5);blocked.plant(PlantType.TALL_NUT,3,5);blocked.plant(PlantType.PUMPKIN,3,5);
        DolphinRiderZombie bump=new DolphinRiderZombie(3,GameConfig.POOL_ENTRY_X+20);blocked.addZombie(bump);until(blocked,bump,DolphinRiderZombie.State.SWIMMING);
        check(bump.wasBlocked() && bump.getX()>blocked.getPlant(3,5).getX() && blocked.drainEvents().contains(GameEvent.VAULT_BLOCK),"高坚果挡回海豚，外壳不降低高度");
        double before=bump.getX();bump.applyButter();step(blocked,1);check(before==bump.getX(),"黄油控制海豚");
        GameModel empty=game(true);empty.plant(PlantType.LILY_PAD,2,5);DolphinRiderZombie bait=new DolphinRiderZombie(2,GameConfig.POOL_ENTRY_X+20);empty.addZombie(bait);until(empty,bait,DolphinRiderZombie.State.SWIMMING);
        check(!bait.hasDolphin() && empty.getLilyPad(2,5)!=null,"空莲叶也能消耗海豚的唯一一次跳跃");
    }
    private static void roster(){
        check(SurvivalRoster.newest(20)==SurvivalRoster.Kind.DOLPHIN && !SurvivalRoster.unlocked(19,true).contains(SurvivalRoster.Kind.DOLPHIN),"泳池第20天起");
        Random r=new Random(71);int seen=0;
        for(int i=0;i<1000;i++){
            Zombie water=SurvivalRoster.spawn(30,1,i,i%6,930,r,i%6==2 || i%6==3,true);
            if(water instanceof DolphinRiderZombie){seen++;check(water.getRow()==2 || water.getRow()==3,"海豚只在水路");}
            check(!(SurvivalRoster.spawn(30,1,i,i%5,930,r,false,false) instanceof DolphinRiderZombie),"草坪不出海豚");
        }check(seen>10,"后期随机大波会重复出现海豚");
    }
    private static void deaths()throws Exception {
        GameModel g=game(false);CatapultZombie normal=new CatapultZombie(2,700);g.addZombie(normal);normal.takeDamage(2000);step(g,.02);
        VisualEffect effect=g.getEffects().stream().filter(e->"catapult".equals(e.getMonsterKind())).findFirst().orElseThrow();check(effect.getKind()==VisualEffect.Kind.ZOMBIE_DEATH && effect.getDuration()==1.2 && effect.getActorSize()==ActorGeometry.zombieSize(normal),"普通车辆死亡用爆散而非烧焦");
        GameModel fire=game(false);CatapultZombie burnt=new CatapultZombie(2,700);fire.addZombie(burnt);burnt.burn(1800);step(fire,.02);check(fire.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.CHARRED && e.getDuration()==2.5),"灰烬才使用原烧焦图集");
        GameModel rope=game(false);BungeeZombie b=new BungeeZombie(2,900);rope.addZombie(b);b.takeDamage(1000);step(rope,.04);check(rope.getEffects().stream().noneMatch(e->"bungee".equals(e.getMonsterKind())),"普通蹦极不凭空旋转坠落");
        check(rope.getRewardX()==b.getX(),"没有尸体动画，奖励仍记住最后消失的位置");
        DolphinRiderZombie swimmer=new DolphinRiderZombie(2,500);set(swimmer,"state",DolphinRiderZombie.State.WALKING);
        check(VisualEffect.armDrop(swimmer,0).getDuration()==1.45 && VisualEffect.charred(swimmer).getDuration()>2.8,"海豚普通死亡时长不能覆盖断臂或上岸后的烧焦时长");
        check(ActorGeometry.zombieSize(new NormalZombie(2,500))==1,"不连带放大普通僵尸");
    }
    private static void until(GameModel g,DolphinRiderZombie d,DolphinRiderZombie.State state){for(int i=0;i<2000 && d.isAlive() && d.getDolphinState()!=state;i++){g.update(.02);}check(d.getDolphinState()==state,"进入海豚阶段 "+state);}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static GameModel copy(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

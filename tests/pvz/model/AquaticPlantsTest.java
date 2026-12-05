package pvz.model;

import java.io.*;
import java.util.Map;

/** 验证水生种植、醒睡、短程伤害、抓取时序以及中途保存/恢复。 */
public final class AquaticPlantsTest {
    private AquaticPlantsTest(){ }
    public static void main(String[] args)throws Exception{
        planting();sea();kelp();kelpTargets();imitater();
        System.out.println("PASS: aquatic bare-water placement/layers, Sea-shroom sleep/coffee/range/20 damage/30s cooldown, Kelp grab/sink/single kill/pause/save/shovel/target filters, aquatic imitater");
    }
    private static GameModel board()throws Exception{
        GameModel game=GameModel.poolSurvival(42);game.startIntro();step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.TANGLE_KELP,PlantType.SEA_SHROOM,PlantType.COFFEE_BEAN,PlantType.LILY_PAD,PlantType.PUMPKIN,PlantType.PUFF_SHROOM,PlantType.PEASHOOTER}){check(game.toggleSeed(type),"直接选水生卡");}
        check(game.chooseImitater(PlantType.SEA_SHROOM) && pvz.SeedTestSupport.confirm(game),"八张卡含水生模仿者");step(game,3.4);set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);game.drainEvents();return game;
    }
    private static void planting()throws Exception{
        GameModel game=board();int sun=game.getSunshine();
        check(!game.plant(PlantType.TANGLE_KELP,0,1) && !game.plant(PlantType.SEA_SHROOM,5,1),"水生植物不能种在草地");
        check(game.getSunshine()==sun,"失败不扣阳光");
        check(game.plant(PlantType.TANGLE_KELP,2,1) && game.plant(PlantType.SEA_SHROOM,3,1),"两种植物直接种在空水格");
        check(game.getLilyPad(2,1)==null && game.getLilyPad(3,1)==null,"不能偷偷添加莲叶");
        check(!game.canPlantAt(PlantType.LILY_PAD,2,1) && !game.canPlantAt(PlantType.PUMPKIN,3,1),"水生植物不能叠莲叶或套南瓜");
        check(game.plant(PlantType.LILY_PAD,2,2),"种莲叶对照");
        check(!game.canPlantAt(PlantType.TANGLE_KELP,2,2) && !game.canPlantAt(PlantType.SEA_SHROOM,2,2),"不能把水生植物种在莲叶上");
        check(game.getPlantCooldown(PlantType.TANGLE_KELP)==30 && game.getPlantCooldown(PlantType.SEA_SHROOM)==30,"两卡独立30秒冷却");
        check(game.getPlant(3,1).isAsleep() && game.canPlantAt(PlantType.COFFEE_BEAN,3,1),"睡眠海蘑菇能直接喂咖啡");
    }
    private static void sea()throws Exception{
        GameModel game=board();game.plant(PlantType.SEA_SHROOM,2,2);SeaShroom plant=(SeaShroom)game.getPlant(2,2);
        NormalZombie enemy=new NormalZombie(2,plant.getX()+160);enemy.applyButter();game.addZombie(enemy);step(game,1);
        check(game.getProjectiles().isEmpty() && enemy.getHealth()==100,"白天睡眠不攻击");
        check(game.plant(PlantType.COFFEE_BEAN,2,2),"咖啡直接种在裸水上的海蘑菇");step(game,2.7);
        check(!plant.isAsleep() && enemy.getHealth()==80,"醒来后孢子造成20伤害");
        Projectile shot=Projectile.fromSeaShroom(plant);check(shot.isPuff() && !shot.passTorch(4) && !shot.isFire(),"孢子不能被火炬点燃");
        for(int i=0;i<100;i++){shot.move(.02);}check(shot.isExpired() && shot.getX()==plant.getX()+PuffShroom.RANGE,"射程尽头消失");
        GameModel distant=board();distant.plant(PlantType.SEA_SHROOM,2,1);distant.plant(PlantType.COFFEE_BEAN,2,1);step(distant,2.1);
        distant.addZombie(new NormalZombie(2,600));step(distant,1);check(distant.getProjectiles().isEmpty(),"远处目标不能触发射击");
        SeaShroom nightPlant=new SeaShroom(2,2);nightPlant.update(0,new GameModel(LevelConfig.NINTH,42));check(!nightPlant.isAsleep(),"夜间水生蘑菇醒着");
    }
    private static void kelp()throws Exception{
        GameModel game=board();game.plant(PlantType.TANGLE_KELP,2,2);TangleKelp kelp=(TangleKelp)game.getPlant(2,2);
        BucketheadZombie target=new BucketheadZombie(2,kelp.getX()+35);NormalZombie second=new NormalZombie(2,kelp.getX()+60);game.addZombie(target);game.addZombie(second);
        step(game,.02);check(kelp.getTarget()==target && target.isEntangled(),"锁定最近的一只水中敌人");double x=target.getX();step(game,.4);
        check(target.getX()==x && target.getKelpSink()==0 && kelp.getHealth()==300,"缠绕后停步且不能啃海草，半秒前不下沉");
        double age=kelp.getGrabAge();game.togglePause();step(game,.5);check(kelp.getGrabAge()==age,"暂停不推进抓取");game.togglePause();
        GameModel saved=copy(game);step(saved,.2);Zombie restored=saved.getZombies().stream().filter(Zombie::isEntangled).findFirst().orElseThrow();check(restored.getKelpSink()>0,"读档继续往水下拖");
        step(saved,.5);check(saved.getPlant(2,2)==null && saved.getZombies().size()==1 && saved.getZombies().get(0).getHealth()==100,"无视铁桶拖走一只，海草消耗，旁边目标不受伤");
        check(saved.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.ZOMBIE_DEATH || e.getKind()==VisualEffect.Kind.CHARRED),"拖走不能播放普通倒地或灰烬");
        check(saved.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.KELP_SPLASH),"使用独立原版水花");
        check(saved.drainEvents().contains(GameEvent.KELP_SPLASH),"触发落水音效");
        check(game.shovel(2,2) && !target.isAlive(),"铲掉抓取中的海草也结束目标，不能永久定身");
    }
    private static void kelpTargets()throws Exception{
        GameModel game=board();game.plant(PlantType.TANGLE_KELP,2,2);TangleKelp kelp=(TangleKelp)game.getPlant(2,2);
        BalloonZombie balloon=new BalloonZombie(2,kelp.getX()+20);NormalZombie ally=new NormalZombie(2,kelp.getX()+15);NormalZombie otherRow=new NormalZombie(3,kelp.getX());
        game.addZombie(balloon);game.addZombie(ally);game.addZombie(otherRow);game.hypnotize(ally);step(game,.1);check(!kelp.isGrabbing(),"不抓气球、友军或其他路线");
        SnorkelZombie diver=new SnorkelZombie(2,kelp.getX()+30);game.addZombie(diver);step(game,.02);check(kelp.getTarget()==diver,"可以抓潜水僵尸");
        GameModel two=board();two.plant(PlantType.TANGLE_KELP,2,2);((Map<?,?>)field(two,"plantCooldowns")).clear();two.plant(PlantType.TANGLE_KELP,2,3);NormalZombie shared=new NormalZombie(2,282);two.addZombie(shared);step(two,.02);
        check(((TangleKelp)two.getPlant(2,2)).isGrabbing()!=((TangleKelp)two.getPlant(2,3)).isGrabbing(),"两株不能同时消耗在同一目标上");
    }
    private static void imitater()throws Exception{
        GameModel game=board();check(game.plant(PlantType.IMITATER,2,1),"模仿海蘑菇可直接种水中");check(game.getPlant(2,1).isTransforming(),"先播放模仿者变身");step(game,3.4);
        check(game.getPlant(2,1) instanceof SeaShroom && game.getPlant(2,1).isImitated() && game.getPlant(2,1).isAsleep(),"变身后保持白色属性和白天睡眠规则");
        GameModel copiedKelp=board();set(copiedKelp,"imitaterTarget",PlantType.TANGLE_KELP);check(copiedKelp.plant(PlantType.IMITATER,2,1),"模仿海草也可直接种水中");
        NormalZombie enemy=new NormalZombie(2,175);copiedKelp.addZombie(enemy);step(copiedKelp,3);check(!enemy.isEntangled(),"海草完成变身前不能提前抓取");
        step(copiedKelp,1.5);check(!enemy.isAlive() && copiedKelp.getPlant(2,1)==null,"白色海草变身后完成一次抓取");
    }
    private static Object field(Object object,String key)throws Exception{var f=object.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(object);}
    private static void set(Object object,String key,Object value)throws Exception{var f=object.getClass().getDeclaredField(key);f.setAccessible(true);f.set(object,value);}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    @SuppressWarnings("unchecked") private static <T>T copy(T object)throws Exception{ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(object);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (T)in.readObject();}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

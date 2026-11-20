package pvz.model;

import java.io.*;
import java.lang.reflect.Field;

/** 数值翻倍、整段穿透、护甲/气球和读档后不重复命中的回归检查。 */
public final class SpikerockCactusBalanceTest {
    private SpikerockCactusBalanceTest(){ }
    public static void main(String[] args)throws Exception{
        rock();piercing();balloons();ordinary();legacyRock();
        System.out.println("PASS: Spikerock 900 HP/40 per strike/18 heavy hits, legacy health ratio, cactus 40 piercing/armor/balloons/once per target across saves, ordinary peas unchanged");
    }
    private static GameModel game(){GameModel game=new GameModel(LevelConfig.EIGHTH,42);game.start();return game;}
    private static void rock(){
        Spikerock rock=new Spikerock(2,1);GameModel game=game();NormalZombie target=new NormalZombie(2,rock.getX()+4);game.addZombie(target);
        check(rock.getMaxHealth()==900,"地刺王生命翻倍");rock.update(0,game);rock.update(.8,game);
        check(target.getHealth()==20,"一轮两次40伤害");
        for(int i=1;i<=18;i++){
            rock.absorbHeavyHit();check(rock.isAlive()==(i<18),"第18次重击才损毁");
            check(rock.getDamageStage()==Math.min(2,i/6),"受损外观在第6、第12次重击切换");
        }
        Spikeweed basic=new Spikeweed(2,1);GameModel plain=game();NormalZombie walker=new NormalZombie(2,basic.getX());plain.addZombie(walker);
        basic.update(0,plain);basic.update(.3,plain);check(basic.getMaxHealth()==300 && walker.getHealth()==80,"普通地刺保持300生命、20伤害");
    }
    private static void piercing()throws Exception{
        GameModel game=game();NormalZombie front=new NormalZombie(2,200),back=new NormalZombie(2,210),otherLane=new NormalZombie(1,205);
        BucketheadZombie armored=new BucketheadZombie(2,205);BalloonZombie flying=new BalloonZombie(2,205);
        game.addZombie(back);game.addZombie(armored);game.addZombie(front);game.addZombie(otherLane);game.addZombie(flying);
        Projectile spike=Projectile.fromCactus(new Cactus(2,1),false);game.addProjectile(spike);move(game,.16);
        check(front.getHealth()==60 && back.getHealth()==60,"同一根尖刺在单帧移动区间内击中多个目标，不受列表顺序影响");
        check(armored.getArmor()==1060 && armored.getHealth()==270,"穿透经过铁桶僵尸，但不绕过护甲");
        check(otherLane.getHealth()==100 && flying.hasBalloon() && flying.getHealth()==270,"低空尖刺不伤其他行、不伤空中目标");
        check(game.getProjectiles().size()==1 && spike.getDamage()==40 && !spike.passTorch(3),"尖刺命中后继续飞行，且不被树桩点燃");
        move(game,.01);check(front.getHealth()==60 && back.getHealth()==60 && armored.getArmor()==1060,"停留在碰撞范围内不重复伤害");
        GameModel resumed=copy(game);move(resumed,.01);
        check(resumed.getZombies().get(0).getHealth()==60 && ((BucketheadZombie)resumed.getZombies().get(1)).getArmor()==1060,
                "存档保存已命中目标引用，读档后不重复扣血");
        game.addProjectile(Projectile.fromCactus(new Cactus(2,1),false));move(game,.16);
        check(front.getHealth()==20 && back.getHealth()==20 && armored.getArmor()==1020,"第二根尖刺仍可独立命中");
        move(game,4);check(game.getProjectiles().isEmpty(),"穿透尖刺离开草坪后正常移除");
    }
    private static void balloons()throws Exception{
        GameModel game=game();BalloonZombie a=new BalloonZombie(2,200),b=new BalloonZombie(2,210);NormalZombie ground=new NormalZombie(2,205);
        game.addZombie(b);game.addZombie(ground);game.addZombie(a);game.addProjectile(Projectile.fromCactus(new Cactus(2,1),true));move(game,.1);
        check(!a.hasBalloon() && !b.hasBalloon() && ground.getHealth()==100,"高空尖刺连续扎破多个气球，不误伤地面僵尸");
        check(game.getProjectiles().size()==1 && game.getProjectiles().get(0).hasPierced(a) && game.getProjectiles().get(0).hasPierced(b)
                && game.drainEvents().contains(GameEvent.BALLOON_POP),"穿透破球后继续飞行，并保留原有破裂音效");
    }
    private static void ordinary()throws Exception{
        GameModel game=game();NormalZombie a=new NormalZombie(2,200),b=new NormalZombie(2,210);game.addZombie(b);game.addZombie(a);
        Projectile pea=new Projectile(2,171);game.addProjectile(pea);move(game,.1);
        check(a.getHealth()==80 && b.getHealth()==100 && game.getProjectiles().isEmpty(),"普通豌豆仍只打最前方一只，保持20伤害");
    }
    private static void legacyRock()throws Exception{
        Spikerock old=new Spikerock(2,1);set(Plant.class,old,"maxHealth",450.0);set(Plant.class,old,"health",300.0);set(Spikerock.class,old,"heavyHits",3);
        Spikerock migrated=copy(old);check(migrated.getMaxHealth()==900 && migrated.getHealth()==600 && migrated.getDamageStage()==1,"旧地刺王按剩余生命比例迁移，保留受损外观");
        migrated=copy(migrated);check(migrated.getMaxHealth()==900 && migrated.getHealth()==600,"重复读档不再次翻倍或回满血");
        for(int i=0;i<11;i++){migrated.absorbHeavyHit();check(migrated.isAlive(),"旧受伤地刺王剩余耐久翻倍");}
        migrated.absorbHeavyHit();check(!migrated.isAlive(),"迁移后的剩余12次重击计数正确");
    }
    private static void move(GameModel game,double seconds)throws Exception{var method=GameModel.class.getDeclaredMethod("updateProjectiles",double.class);method.setAccessible(true);method.invoke(game,seconds);}
    private static void set(Class<?> type,Object object,String name,Object value)throws Exception{Field field=type.getDeclaredField(name);field.setAccessible(true);field.set(object,value);}
    @SuppressWarnings("unchecked") private static <T> T copy(T value)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(ObjectOutputStream out=new ObjectOutputStream(bytes)){out.writeObject(value);}
        try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (T)in.readObject();}
    }
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

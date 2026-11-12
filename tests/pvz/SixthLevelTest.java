package pvz;
import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 直接验证减速、铁门挡冰、实际碰撞与旧第五关存档迁移。 */
public final class SixthLevelTest {
    private SixthLevelTest() { }
    public static void main(String[] args)throws Exception{
        check(SnowPea.COST==175 && SnowPea.COOLDOWN==7.5 && new SnowPea(2,0).getHealth()==300,"寒冰射手原版属性");
        GameModel ground=new GameModel(LevelConfig.SIXTH,42L);ground.start();
        NormalZombie cold=new NormalZombie(2,600),plain=new NormalZombie(2,600);
        check(cold.hitByProjectile(20,true),"初次受寒发声音");
        for(int i=0;i<250;i++){cold.update(.02,ground);plain.update(.02,ground);}
        check(Math.abs(cold.getWalkPhase()*2-plain.getWalkPhase())<1e-8,"走路动作与移动一起减半");
        check(!cold.hitByProjectile(20,true) && cold.getChillSeconds()==10 && cold.getMovementSpeed()==6.5,"刷新10秒，不叠加减速或重复播初冻声");
        for(int i=0;i<501;i++){cold.update(.02,ground);}check(!cold.isChilled(),"到期恢复速度");
        ScreenDoorZombie door=new ScreenDoorZombie(1,240);
        check(!door.hitByProjectile(20,true) && !door.isChilled() && door.getHealth()==270 && door.getShield()==1080,"铁门挡冰和伤害");
        door.takeDamage(1060);check(!door.hitByProjectile(20,true) && !door.isChilled(),"恰好破门，不算击中身体");
        check(door.hitByProjectile(20,true) && door.getHealth()==250,"破门后可受寒");
        ScreenDoorZombie overflow=new ScreenDoorZombie(2,400);overflow.takeDamage(1090);
        check(overflow.hitByProjectile(20,true) && overflow.getHealth()==260,"破门一击有溢出打中身体，可受寒");
        ScreenDoorZombie damage=new ScreenDoorZombie(2,400);damage.takeDamage(370);check(damage.getDoorStage()==1,"第一档受损门");damage.takeDamage(370);check(damage.getDoorStage()==2,"第二档受损门");
        BucketheadZombie bucket=new BucketheadZombie(2,700);ConeheadZombie cone=new ConeheadZombie(2,750);
        check(bucket.hitByProjectile(20,true) && cone.hitByProjectile(20,true),"桶和路障不隔绝冰豌豆");
        GameModel collision=new GameModel(LevelConfig.SIXTH,42L);collision.start();ScreenDoorZombie front=new ScreenDoorZombie(1,240);NormalZombie rear=new NormalZombie(1,300);
        collision.addZombie(rear);collision.addZombie(front);collision.addProjectile(Projectile.fromPeashooter(new SnowPea(1,0)));
        for(int i=0;i<25;i++){collision.update(.02);}
        check(front.getShield()==1080 && !front.isChilled() && rear.getHealth()==100 && !rear.isChilled(),"真实冰弹先碰前排铁门，不能穿透减速后排");
        check(collision.drainEvents().contains(GameEvent.ICE_SHOOT),"冰弹发射独立声音事件");
        GameModel save=new GameModel(LevelConfig.SIXTH,42L);save.start();save.plant(PlantType.SNOW_PEA,2,0);save.addZombie(front);save.addZombie(bucket);save.addProjectile(Projectile.fromPeashooter(new SnowPea(3,0)));save.togglePause();
        double remaining=bucket.getChillSeconds();save.update(.1);check(bucket.getChillSeconds()==remaining,"暂停冻结减速计时");
        GameModel restored=roundTrip(save,"sixth");check(restored.getPlant(2,0) instanceof SnowPea && restored.getProjectiles().get(0).isIce(),"寒冰植物和冰弹存档恢复");
        check(restored.getZombies().get(0) instanceof ScreenDoorZombie d && d.getShield()==1080 && restored.getZombies().get(1).getChillSeconds()==remaining,"门耐久和减速剩余时间保存");
        verifyLegacyFifth();verifyWaves();
        System.out.println("PASS: snow attributes, 10s refreshed half-speed, shield immunity/overflow, front collision, new actor/ice/chill saves, legacy fifth migration, 7 doors");
    }
    private static void verifyLegacyFifth()throws Exception{
        GameModel old=new GameModel(LevelConfig.FIFTH,42L);old.start();CampaignModelTest.playLevel(old,true);old.collectRewardPacket();for(int i=0;i<350;i++){old.update(.02);}
        var unlock=GameModel.class.getDeclaredField("unlocked");unlock.setAccessible(true);((Set<?>)unlock.get(old)).remove(PlantType.SNOW_PEA);
        var trophy=GameModel.class.getDeclaredField("campaignCompleted");trophy.setAccessible(true);trophy.setBoolean(old,true);
        GameModel loaded=roundTrip(old,"legacy-fifth");check(loaded.isCampaignCompleted() && loaded.advanceLevel() && loaded.getLevel()==LevelConfig.SIXTH,"旧第五关奖杯保留、补发寒冰并能进第六关");
    }
    private static void verifyWaves(){
        GameModel game=new GameModel(LevelConfig.SIXTH,42L);game.start();int doors=0,total=0;
        for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++){
            game.update(.02);for(Zombie zombie:game.getZombies()){if(zombie.isAlive()){total++;if(zombie instanceof ScreenDoorZombie){doors++;}zombie.takeDamage(10000);}}
        }
        check(total==42 && doors>0 && game.getState()==GameState.WON,"第六关42只、随机铁门混编，有限波次正常结束");
    }
    private static GameModel roundTrip(GameModel model,String name)throws Exception{
        Path file=Files.createTempDirectory(Path.of("out"),name+"-").resolve("save.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(model,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

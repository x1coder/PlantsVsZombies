package pvz;
import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;
public final class FifthLevelTest {
    private FifthLevelTest(){}
    public static void main(String[] args)throws Exception{
        WallNut nut=new WallNut(2,4);check(nut.getHealth()==4000 && nut.getDamageStage()==0,"原版坚果属性");nut.takeDamage(1400);check(nut.getDamageStage()==1,"第一次破损");nut.takeDamage(1300);check(nut.getDamageStage()==2,"第二次破损");
        BucketheadZombie bucket=new BucketheadZombie(2,500);bucket.takeDamage(350);check(bucket.getBucketStage()==1 && bucket.getHealth()==270,"先扣铁桶350，身体不受伤");bucket.takeDamage(350);check(bucket.getBucketStage()==2,"700伤害第二次破损");bucket.takeDamage(420);check(bucket.getArmor()==0 && bucket.getHealth()==250,"1100破桶，溢出20扣本体");
        check(bucket.consumeBucketDrop() && !bucket.consumeBucketDrop(),"桶只脱落一次");
        NormalZombie normal=new NormalZombie(2,500);normal.mowDown();VisualEffect oldEffect=VisualEffect.zombieDeath(normal,0);
        java.lang.reflect.Field stage=VisualEffect.class.getDeclaredField("mowedBucketStage");stage.setAccessible(true);stage.setInt(oldEffect,0);
        check(oldEffect.getMowedBucketStage()==3,"旧存档新增int默认0不会给普通尸体画铁桶");
        GameModel sounds=new GameModel(LevelConfig.FIFTH,42L);sounds.start();for(int i=0;i<705;i++){sounds.update(.02);for(Sun s:sounds.getSuns().toArray(new Sun[0])){sounds.collectSun(s.getX(),s.getY());}}sounds.drainEvents();
        for(PlantType type:LevelConfig.FIFTH.getPlants()){check(sounds.plant(type,1,type.ordinal()),"各类型可连续种植");}
        check(Collections.frequency(sounds.drainEvents(),GameEvent.PLANT)==5,"同一帧5次种植保留5个声音事件");
        GameModel jumps=new GameModel(LevelConfig.FIFTH,42L);jumps.start();jumps.plantSunflower(2,4);jumps.drainEvents();for(int i=0;i<3;i++){jumps.addZombie(new PoleVaultingZombie(2,jumps.getPlant(2,4).getX()+47));}jumps.update(.02);
        check(Collections.frequency(jumps.drainEvents(),GameEvent.POLE_VAULT)==3,"同时3只起跳保留3个声音事件");
        GameModel game=new GameModel(LevelConfig.FIFTH,42L);game.start();game.plant(PlantType.WALL_NUT,2,4);game.addZombie(new BucketheadZombie(2,700));game.update(.02);
        Path file=Files.createTempDirectory(Path.of("out"),"fifth-save-").resolve("game.dat");try(GameSaveStore save=new GameSaveStore(file,true)){save.save(game,false);}try(GameSaveStore save=new GameSaveStore(file,true)){GameModel restored=save.load().orElseThrow().model();check(restored.getPlant(2,4) instanceof WallNut && restored.getZombies().get(0) instanceof BucketheadZombie,"新增实体可存档恢复");}
        check(LevelConfig.FOURTH.getReward()==PlantType.WALL_NUT && LevelConfig.FOURTH.next()==LevelConfig.FIFTH && !game.isCampaignCompleted(),"第四关发坚果，未通关不显示奖杯");
        CampaignModelTest.playLevel(game,true);game.collectRewardPacket();check(!game.isCampaignCompleted() && game.getAwardPlant()==PlantType.SNOW_PEA,"第五关改发寒冰射手，尚未获得新奖杯");
        verifyLegacyFourth();
        System.out.println("PASS: original nut/bucket attributes, damage stages and overflow, simultaneous plant/vault events, saved actors, fifth ice-card reward and legacy fourth migration");
    }
    private static void verifyLegacyFourth()throws Exception{
        GameModel old=new GameModel(LevelConfig.FOURTH,42L);old.start();CampaignModelTest.playLevel(old,true);old.collectRewardPacket();
        for(int i=0;i<350;i++){old.update(.02);}
        // 模拟旧四关版本已经领过奖杯，存档中没有新增的坚果解锁项。
        java.lang.reflect.Field unlocked=GameModel.class.getDeclaredField("unlocked");unlocked.setAccessible(true);
        ((Set<?>)unlocked.get(old)).remove(PlantType.WALL_NUT);
        java.lang.reflect.Field completed=GameModel.class.getDeclaredField("campaignCompleted");completed.setAccessible(true);completed.setBoolean(old,true);
        Path file=Files.createTempDirectory(Path.of("out"),"old-fourth-").resolve("game.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(old,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){
            GameModel loaded=store.load().orElseThrow().model();
            check(loaded.isCampaignCompleted() && loaded.canAdvanceLevel(),"旧奖杯保留、旧结算页补发坚果");
            check(loaded.advanceLevel() && loaded.getLevel()==LevelConfig.FIFTH && loaded.isPlantAvailable(PlantType.WALL_NUT),"旧档也能继续第五关");
        }
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

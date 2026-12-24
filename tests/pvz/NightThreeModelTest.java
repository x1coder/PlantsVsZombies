package pvz;

import java.io.*;
import java.util.*;
import pvz.model.*;

public final class NightThreeModelTest {
    public static void main(String[] args)throws Exception{
        fume();gloom();coffee();legacy();
        System.out.println("PASS: night 2-2 packet unlocks 2-3 Fume-shroom, front/lane/range checks, multi-target shield bypass, 35 damage per pulse, Gloom four pulses totaling 140 and diagonal coverage, Coffee Bean wake/pause/save, purple guard and old day 15 to day 16 migration");
    }
    private static void fume(){
        GameModel game=new GameModel(LevelConfig.ELEVENTH,42L);
        FumeShroom plant=new FumeShroom(2,1);
        ScreenDoorZombie door=new ScreenDoorZombie(2,360);
        NewspaperZombie paper=new NewspaperZombie(2,370);
        BucketheadZombie bucket=new BucketheadZombie(2,435);
        NormalZombie behind=new NormalZombie(2,50), far=new NormalZombie(2,730), adjacent=new NormalZombie(1,350);
        for(Zombie z:List.of(door,paper,bucket,behind,far,adjacent)){game.addZombie(z);}
        game.drainEvents();
        plant.update(0,game);plant.update(.35,game);
        check(game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.FUME_CLOUD),"先喷烟");
        check(door.getHealth()==270,"蓄力时尚未命中");
        plant.update(.16,game);
        check(door.getHealth()==235 && door.getShield()==1100 && paper.getHealth()==235 && paper.getPaper()==150,"绕过手持盾");
        check(bucket.getHealth()==270 && bucket.getArmor()==1065,"铁桶照常挡伤");
        for(Zombie z:List.of(behind,far,adjacent)){check(z.getHealth()==z.getMaxHealth(),"背后、射程外、旁路不命中");}
        check(game.drainEvents().contains(GameEvent.FUME_SHOOT),"大喷菇专用喷气声");
        check(!new GameModel(LevelConfig.TENTH,42L).isPlantAvailable(PlantType.FUME_SHROOM)
                && LevelConfig.TENTH.getReward()==PlantType.FUME_SHROOM && LevelConfig.TENTH.next()==LevelConfig.ELEVENTH,"夜间2-2获胜发卡，2-3携带");
    }
    private static void gloom(){
        GameModel game=new GameModel(LevelConfig.ELEVENTH,42L);GloomShroom gloom=new GloomShroom(2,3);
        ScreenDoorZombie diagonal=new ScreenDoorZombie(1,gloom.getX()-100), right=new ScreenDoorZombie(3,gloom.getX()+100);
        NormalZombie far=new NormalZombie(4,gloom.getX()), farSameRow=new NormalZombie(2,gloom.getX()+250);
        for(Zombie z:List.of(diagonal,right,far,farSameRow)){game.addZombie(z);}
        gloom.update(0,game);gloom.update(.73,game);check(diagonal.getHealth()==270,"四次分段尚未命中");
        gloom.update(.02,game);check(diagonal.getHealth()==235,"第一段");
        for(int hit=2;hit<=4;hit++){
            gloom.update(.28,game);check(diagonal.getHealth()==270-35*hit && right.getHealth()==270-35*hit,"每一段都打到斜角");
        }
        check(diagonal.getShield()==1100 && far.getHealth()==far.getMaxHealth() && farSameRow.getHealth()==farSameRow.getMaxHealth(),"铁门保留，三乘三外不受伤");
        check(game.getEffects().stream().filter(e->e.getKind()==VisualEffect.Kind.GLOOM_CLOUD).count()==4,"四轮紫雾特效");
    }
    private static void coffee()throws Exception{
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);
        List<PlantType> deck=List.of(PlantType.FUME_SHROOM,PlantType.GLOOM_SHROOM,PlantType.COFFEE_BEAN,
                PlantType.SUNFLOWER,PlantType.PUFF_SHROOM,PlantType.WALL_NUT,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB);
        for(PlantType t:deck){check(game.toggleSeed(t),"未解锁也能带："+t);}
        check(pvz.SeedTestSupport.confirm(game),"选满当前卡槽");step(game,3.6);
        set(game,"sunshine",500);
        check(!game.plant(PlantType.GLOOM_SHROOM,2,3) && !game.plant(PlantType.COFFEE_BEAN,2,3),"空地不能升级或喝咖啡");
        check(game.plant(PlantType.FUME_SHROOM,2,3),"种下底座");
        Plant base=game.getPlant(2,3);check(base.isAsleep(),"白天初始睡觉");
        check(game.plant(PlantType.COFFEE_BEAN,2,3) && game.getPlant(2,3)==base && base.getCoffee()!=null,"咖啡不抢格");
        step(game,.8);game.togglePause();step(game,2);check(base.isAsleep() && base.getCoffee().getAnimationTime()<1,"暂停冻结");
        game=copy(game);game.prepareToResume();game.togglePause();step(game,1.24);
        base=game.getPlant(2,3);
        check(!base.isAsleep() && base.getCoffee()==null && game.getSunshine()==350,"保存并恢复咖啡，扣一次钱");
        check(game.drainEvents().containsAll(List.of(GameEvent.COFFEE_USE,GameEvent.COFFEE_WAKE)),"原版咖啡与唤醒两声");
        check(game.plant(PlantType.GLOOM_SHROOM,2,3) && !game.getPlant(2,3).isAsleep() && game.getSunshine()==200,"升级已醒底座，仍然醒着");
        check(!game.canPlantAt(PlantType.COFFEE_BEAN,2,3),"不能重复喂");
        step(game,5.6);
        check(game.plant(PlantType.FUME_SHROOM,1,3),"第二株底座");
        check(!game.canPlantAt(PlantType.COFFEE_BEAN,2,4) && game.canPlantAt(PlantType.COFFEE_BEAN,1,3),"只喂睡着的蘑菇");
    }
    private static void legacy()throws Exception{
        GameModel old=GameModel.survival(42L);old.start();old.plant(PlantType.PEASHOOTER,2,2);
        set(old,"survivalRevision",15);set(old,"survivalRound",15);set(old,"state",GameState.WON);
        GameModel restored=copy(old);restored.prepareToResume();
        check(restored.getSurvivalRound()==16 && restored.getState()==GameState.PAUSED && restored.getPlant(2,2)!=null,"15日老存档保留阵地续到16");
        int scheduled=restored.getWaves().getTotalZombies();
        check(restored.getWaves().getHugeWaveCount()==4 && scheduled>=211 && scheduled<=214,
                "进入新的一天时采用四面旗帜和随机总量");
        restored.prepareToResume();check(restored.getSurvivalRound()==16,"只迁移一次");
        GameModel night=new GameModel(LevelConfig.TENTH,42L);
        set(night,"campaignRevision",10);set(night,"campaignCompleted",true);set(night,"state",GameState.WON);
        set(night,"rewardCollected",true);set(night,"victoryTime",8.0);
        night=copy(night);night.prepareToResume();
        check(night.isLevelSelectionUnlocked() && night.isAwardVisible() && night.isUnlocked(PlantType.FUME_SHROOM),"旧2-2结算补发大喷菇，保留选关");
        check(night.advanceLevel() && night.getLevel()==LevelConfig.ELEVENTH,"继续夜间2-3");
    }
    private static void set(GameModel game,String key,Object value)throws Exception{var f=GameModel.class.getDeclaredField(key);f.setAccessible(true);f.set(game,value);}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static GameModel copy(GameModel game)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(game);}
        try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}
    }
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

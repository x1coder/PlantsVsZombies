package pvz;

import java.util.*;
import pvz.model.*;

/** 新武器、跳跃碰撞和可交互的胜利流程；测试规则，不依赖声卡和贴图。 */
public final class FourthLevelTest {
    private FourthLevelTest() { }
    public static void main(String[] args) {
        buriedAndArmedMine();vaultOnce();vaultMineAndDodgePea();fourthWave();independentPlantClocks();livingVictory();
        System.out.println("PASS: mine preparation/contact/range/pause, one vault/speed/airborne collision, fourth wave, per-plant clocks, living victory and clicked reward");
    }
    private static GameModel running() { GameModel game=new GameModel(LevelConfig.FOURTH,42L);game.start();return game; }
    private static void buriedAndArmedMine() {
        GameModel buried=running();check(buried.plant(PlantType.POTATO_MINE,2,4),"第四关可种地雷");
        PotatoMine baby=(PotatoMine)buried.getPlant(2,4);Zombie eater=new NormalZombie(2,baby.getX()+46);buried.addZombie(eater);buried.update(.02);
        check(!baby.isArmed() && baby.getHealth()==PotatoMine.HEALTH-NormalZombie.BITE_DAMAGE && eater.getHealth()==100,"没准备好会被吃，不会提前引爆");
        check(buried.getSunshine()==275 && buried.getPlantCooldown(PlantType.POTATO_MINE)>29,"25阳光、30秒冷却");
        check(buried.shovel(2,4) && buried.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.EXPLOSION),"铲未准备好的地雷不会爆炸");
        GameModel game=running();game.plant(PlantType.POTATO_MINE,2,4);PotatoMine mine=(PotatoMine)game.getPlant(2,4);
        tick(game,12.9);check(!mine.isArmed(),"12.9秒尚未准备好");
        double age=mine.getAge();game.togglePause();tick(game,2);check(age==mine.getAge(),"暂停冻结准备时间");game.togglePause();
        game.drainEvents();tick(game,1.12);check(mine.isArmed() && Collections.frequency(game.drainEvents(),GameEvent.MINE_ARM)==1,"14秒准备好，冒出音只一次");
        Zombie contact=new ConeheadZombie(2,mine.getX()+49), edge=new NormalZombie(2,mine.getX()-70), outside=new NormalZombie(2,mine.getX()+120), otherRow=new NormalZombie(1,mine.getX());
        game.addZombie(contact);game.addZombie(edge);game.addZombie(outside);game.addZombie(otherRow);game.update(.02);
        check(!contact.isAlive() && !edge.isAlive() && outside.isAlive() && otherRow.isAlive(),"同一行近距离范围，护甲也会被炸掉");
        check(mine.hasExploded() && game.getPlant(2,4)==null && !contact.isBurned(),"一次性、正常死亡而非烧焦");
        check(Collections.frequency(game.drainEvents(),GameEvent.MINE_EXPLOSION)==1,"地雷用独立爆炸音");
        game.update(.02);check(!game.drainEvents().contains(GameEvent.MINE_EXPLOSION),"不能重复爆炸");
        check(game.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.PLANT_DEATH),"爆炸后不额外显示被吃碎叶");
    }
    private static void vaultOnce() {
        GameModel game=running();game.plantSunflower(2,5);tick(game,4.1);game.plantSunflower(2,3);
        Plant first=game.getPlant(2,5), second=game.getPlant(2,3);
        PoleVaultingZombie pole=new PoleVaultingZombie(2,first.getX()+47);
        check(pole.getHealth()==500 && pole.getSpeed()==26,"持杆500生命、两倍普通移动速度");
        pole.update(.02,game);check(pole.isJumping() && !pole.hasPole(),"先跳第一株，不进入啃食");
        double previous=pole.getX();
        for(int i=0;i<70;i++){pole.update(.02,game);check(pole.getX()<=previous,"起跳过程中连续向左，不能后退");previous=pole.getX();}
        check(!pole.isJumping() && pole.getX()<first.getX() && first.getHealth()==first.getMaxHealth(),"落到植物左侧，第一株不被吃");
        check(pole.getSpeed()==13,"落地恢复普通速度");
        for(int i=0;i<700 && second.getHealth()==second.getMaxHealth();i++){pole.update(.02,game);}
        check(pole.isEating() && second.getHealth()<second.getMaxHealth() && !pole.isJumping(),"第二株只能啃食，不能再次跳跃");
        check(Collections.frequency(game.drainEvents(),GameEvent.POLE_VAULT)==1,"起跳音只一次");
    }
    private static void vaultMineAndDodgePea() {
        GameModel game=running();game.plant(PlantType.POTATO_MINE,2,4);tick(game,14.02);PotatoMine mine=(PotatoMine)game.getPlant(2,4);
        PoleVaultingZombie pole=new PoleVaultingZombie(2,mine.getX()+47);game.addZombie(pole);game.update(.02);tick(game,.4);
        check(pole.isAirborne() && mine.isAlive() && !mine.hasExploded(),"持杆先起跳，能越过已经准备好的地雷");
        GameModel air=running();air.plantSunflower(2,4);PoleVaultingZombie airborne=new PoleVaultingZombie(2,air.getPlant(2,4).getX()+47);
        air.addZombie(airborne);air.update(.02);tick(air,.4);
        Zombie rear=new NormalZombie(2,airborne.getX()+30);air.addZombie(rear);air.addProjectile(new Projectile(2,airborne.getX()-10));air.update(.1);
        check(airborne.getHealth()==500 && rear.getHealth()==80,"空中角色不挡地面豌豆，后排正常受伤");
        Zombie contact=new NormalZombie(2,mine.getX()+49);game.addZombie(contact);game.update(.02);
        check(mine.hasExploded() && !contact.isAlive() && pole.isAlive(),"接触引爆不伤到空中的撑杆僵尸");
        GameModel landed=running();landed.plant(PlantType.POTATO_MINE,2,4);tick(landed,14.02);
        PoleVaultingZombie used=new PoleVaultingZombie(2,600);
        landed.plantSunflower(2,6);for(int i=0;i<120;i++){used.update(.02,landed);}
        check(!used.hasPole() && !used.isJumping(),"先越过右侧向日葵，杆已经用掉");
        landed.addZombie(used);for(int i=0;i<1200 && used.isAlive();i++){landed.update(.02);}
        check(!used.isAlive(),"失去杆后会踩响地雷");
    }
    private static void fourthWave() {
        GameModel game=running();int poles=0,flags=0;List<GameEvent> events=new ArrayList<>();
        for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++) {
            game.update(.02);events.addAll(game.drainEvents());
            for(Zombie zombie:game.getZombies()) {if(!zombie.isAlive()){continue;}if(zombie instanceof PoleVaultingZombie){poles++;}if(zombie instanceof FlagZombie){flags++;}zombie.takeDamage(3000);}
        }
        check(game.getState()==GameState.WON && game.getDefeated()==36 && poles>0 && flags==2,"第四关36只，随机撑杆混编、2旗帜");
        check(Collections.frequency(events,GameEvent.HUGE_WAVE)==2 && Collections.frequency(events,GameEvent.FINAL_WAVE)==1,"保留两次预警、一次最后一波");
    }
    private static void independentPlantClocks() {
        GameModel game=running();game.plantPeashooter(2,0);Plant first=game.getPlant(2,0);tick(game,4.1);game.plantPeashooter(2,1);
        Plant second=game.getPlant(2,1);game.update(.02);
        check(Math.abs(first.getAnimationTime()-second.getAnimationTime()-4.1)<1e-8,"各株从自己的种植时刻开始摆动");
        game.togglePause();double age=first.getAnimationTime();tick(game,1);check(first.getAnimationTime()==age,"暂停也冻结各株动作时钟");
    }
    private static void livingVictory() {
        GameModel game=new GameModel(LevelConfig.SECOND,42L);game.start();game.plantPeashooter(1,0);Plant plant=game.getPlant(1,0);
        LawnMower mower=game.getMowers().get(0);boolean activated=false;
        for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++) {
            game.update(.02);for(Zombie zombie:game.getZombies()){if(zombie.isAlive()){zombie.takeDamage(3000);}}
            if(!activated && game.getWaves().isFinished() && game.getZombies().isEmpty()
                    && game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.ZOMBIE_DEATH && e.getAge()>1.8)) {mower.activate();game.addProjectile(new Projectile(1,100));activated=true;}
        }
        check(game.getState()==GameState.WON && activated && mower.isMoving(),"最后尸体消失时，车已经在行驶");
        Projectile pea=game.getProjectiles().get(game.getProjectiles().size()-1);
        double x=mower.getX(), age=plant.getAnimationTime(), time=game.getElapsed(), peaX=pea.getX();int sun=game.getSunshine();
        game.drainEvents();game.update(.1);
        check(mower.getX()>x && plant.getAnimationTime()>age,"胜利后车与植物动作继续");
        check(pea.getX()>peaX,"剩余豌豆继续飞行，不能悬在空中");
        tick(game,9);check(game.isRewardPacketVisible() && !game.isResultRevealed() && game.getVictoryFlash()==0,"等再久也不自动进入白光");
        check(game.getElapsed()==time && game.getSunshine()==sun && !game.drainEvents().contains(GameEvent.WIN),"战斗规则停止、收集不重复、音乐等点击");
        check(game.getProjectiles().isEmpty(),"剩余豌豆飞出画面后移除");
        check(game.collectRewardPacket() && game.drainEvents().equals(List.of(GameEvent.WIN)),"点击卡片启动白光音乐");
        tick(game,5.9);check(game.getVictoryFlash()>.98 && !game.isResultRevealed(),"音乐后逐渐全白，再展示新植物");
        tick(game,1);check(game.isAwardVisible() && game.getAwardPlant()==PlantType.CHERRY_BOMB && game.canAdvanceLevel(),"解释页可以进入下一关");
    }
    private static void tick(GameModel game,double seconds) {for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

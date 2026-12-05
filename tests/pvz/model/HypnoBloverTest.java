package pvz.model;

import java.io.*;

/** 真实模型更新验证魅惑阵营、睡眠/咖啡、穿透友军、吹走气球和15波存档。 */
public final class HypnoBloverTest {
    private HypnoBloverTest(){ }
    public static void main(String[] args)throws Exception{
        sleepAndCoffee();combat();friendlyFire();blover(false);blover(true);imitater();victory();waves();
        System.out.println("PASS: Hypno sleep/coffee/armor/factions/combat/save/victory, Blover all-lane land/pool flight/pause/removal/imitater, 15-flag progression and old-save continuity");
    }
    private static GameModel board(boolean pool,PlantType copy)throws Exception{
        GameModel game=pool?GameModel.poolSurvival(91):GameModel.survival(91);game.startIntro();step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.HYPNO_SHROOM,PlantType.BLOVER,PlantType.COFFEE_BEAN,PlantType.LILY_PAD,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB}){check(game.toggleSeed(type),"生存直接选择新植物");}
        check(game.chooseImitater(copy) && pvz.SeedTestSupport.confirm(game),"八槽牌组包含新植物和模仿者");step(game,3.4);
        set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);game.drainEvents();return game;
    }
    private static void sleepAndCoffee()throws Exception{
        GameModel asleep=board(false,PlantType.HYPNO_SHROOM);check(asleep.plant(PlantType.HYPNO_SHROOM,2,2),"种植魅惑菇");step(asleep,.02);
        HypnoShroom shroom=(HypnoShroom)asleep.getPlant(2,2);NormalZombie eater=new NormalZombie(2,shroom.getX()+30);asleep.addZombie(eater);step(asleep,.02);
        check(shroom.isAsleep() && !eater.isHypnotized() && shroom.getHealth()==270,"白天睡着时被咬，不触发魅惑");
        GameModel awake=board(false,PlantType.HYPNO_SHROOM);awake.plant(PlantType.HYPNO_SHROOM,2,2);step(awake,.02);
        check(awake.plant(PlantType.COFFEE_BEAN,2,2),"咖啡豆可种在魅惑菇上");step(awake,2.0);
        HypnoShroom ready=(HypnoShroom)awake.getPlant(2,2);check(!ready.isAsleep(),"咖啡豆唤醒魅惑菇");
        BucketheadZombie bucket=new BucketheadZombie(2,ready.getX()+30);bucket.hitByProjectile(40,false);awake.addZombie(bucket);awake.drainEvents();step(awake,.02);
        check(bucket.isHypnotized() && bucket.isWalkingRight() && awake.getPlant(2,2)==null,"第一口吃掉醒着的魅惑菇，永久倒戈");
        check(bucket.getArmor()==1060 && bucket.getHealth()==270,"魅惑不回满生命或修复铁桶");
        check(awake.drainEvents().contains(GameEvent.HYPNOTIZE),"触发魅惑音效事件");double x=bucket.getX();step(awake,.5);check(bucket.getX()>x,"倒戈后向右走，不能只是画面翻转");
        GameModel restored=copy(awake);check(restored.getZombies().get(0).isHypnotized(),"读档保留阵营");double before=restored.getZombies().get(0).getX();step(restored,.5);check(restored.getZombies().get(0).getX()>before,"读档后继续向右行走");
    }
    private static void combat()throws Exception{
        GameModel game=board(false,PlantType.HYPNO_SHROOM);ConeheadZombie ally=new ConeheadZombie(2,400);NormalZombie enemy=new NormalZombie(2,440);
        game.addZombie(ally);game.addZombie(enemy);game.hypnotize(ally);step(game,.1);
        check(enemy.getHealth()==70 && ally.getArmor()==110,"双方互相攻击，护甲正常承伤");
        check(ally.isEating() && enemy.isEating(),"相遇后使用原啃咬动作，不能相互穿过");
        GameModel restored=copy(game);step(restored,1.1);check(restored.getZombies().stream().filter(z->!z.isHypnotized()).findFirst().orElseThrow().getHealth()==40,"读取存档后继续攻击敌方");
        GameModel giantGame=board(false,PlantType.HYPNO_SHROOM);NormalZombie friend=new NormalZombie(2,400);GargantuarZombie giant=new GargantuarZombie(2,450);
        giantGame.addZombie(friend);giantGame.addZombie(giant);giantGame.hypnotize(friend);step(giantGame,1.6);
        check(!friend.isAlive() && giant.getGargantuarState()==GargantuarZombie.State.SMASHING,"敌方巨人使用砸击消灭友军");
        GameModel jackGame=board(false,PlantType.HYPNO_SHROOM);BucketheadZombie jackAlly=new BucketheadZombie(2,400);JackInTheBoxZombie jack=new JackInTheBoxZombie(2,440,.3);
        jackGame.addZombie(jackAlly);jackGame.addZombie(jack);jackGame.hypnotize(jackAlly);step(jackGame,1.6);
        check(jack.hasExploded() && !jackAlly.isAlive(),"小丑交战仍然倒计时并炸伤友军");
        GameModel carGame=board(false,PlantType.HYPNO_SHROOM);NormalZombie carAlly=new NormalZombie(2,400);Zomboni car=new Zomboni(2,440);
        carGame.addZombie(carAlly);carGame.addZombie(car);carGame.hypnotize(carAlly);step(carGame,.1);
        check(!carAlly.isAlive(),"车辆碾压倒戈僵尸，不能彼此穿过");
    }
    private static void friendlyFire()throws Exception{
        GameModel game=board(false,PlantType.HYPNO_SHROOM);BucketheadZombie ally=new BucketheadZombie(2,400);NormalZombie enemy=new NormalZombie(2,520);
        game.addZombie(ally);game.addZombie(enemy);game.hypnotize(ally);ally.applyButter();enemy.applyButter();game.addProjectile(new Projectile(2,375));step(game,.6);
        check(ally.getArmor()==1100 && enemy.getHealth()==80,"豌豆穿过友军，只攻击后方敌人");
        check(game.findLobTarget(2,100)==enemy && game.findSpikeTarget(400,205)==enemy,"投手和追踪尾刺不把友军选作目标");
        game.freezeLawn(new IceShroom(2,3));check(!ally.isFrozen() && !ally.isChilled(),"寒冰菇不误伤友军");
        game.explode(new CherryBomb(2,4));check(ally.isAlive() && ally.getArmor()==1100,"范围爆炸不伤害友军");
        game.explode(new PotatoMine(2,4));check(ally.getArmor()==1100,"地雷不伤害友军");
        GameModel dancerGame=board(false,PlantType.HYPNO_SHROOM);DancingZombie dancer=new DancingZombie(2,500);dancerGame.addZombie(dancer);dancerGame.hypnotize(dancer);dancerGame.summonBackupDancers(dancer);step(dancerGame,.02);
        check(dancerGame.getZombies().stream().allMatch(Zombie::isHypnotized) && dancerGame.getZombies().size()==5,"倒戈舞王召唤同阵营伴舞");
    }
    private static void blover(boolean pool)throws Exception{
        GameModel game=board(pool,PlantType.BLOVER);check(game.plant(PlantType.BLOVER,0,1),"三叶草可种在草地");
        BalloonZombie a=new BalloonZombie(0,600),b=new BalloonZombie(pool?2:4,700);NormalZombie ground=new NormalZombie(1,650);
        game.addZombie(a);game.addZombie(b);game.addZombie(ground);step(game,.4);check(!a.isBlownAway() && !b.isBlownAway(),"蓄风前不提前生效");
        step(game,.2);check(a.isBlownAway() && b.isBlownAway() && a.hasBalloon() && b.hasBalloon() && b.isAlive(),"所有路线气球直接吹走，泳池也不落水");
        check(ground.getHealth()==100 && !ground.isBlownAway(),"不吹走地面僵尸");
        double age=b.getBlowAge(),fog=game.getFogClearSeconds();game.togglePause();step(game,.5);check(b.getBlowAge()==age && game.getFogClearSeconds()==fog,"暂停冻结风与离场动作");game.togglePause();
        GameModel restored=copy(game);step(restored,2.2);check(restored.getZombies().stream().noneMatch(z->z instanceof BalloonZombie),"读档后完成飞离而非生成倒地死亡");
        check(restored.getPlant(0,1)==null && restored.getFogClearSeconds()>36,"动作结束消耗三叶草，保留清雾计时");
    }
    private static void imitater()throws Exception{
        GameModel game=board(false,PlantType.BLOVER);check(game.plant(PlantType.IMITATER,1,1),"模仿三叶草");BalloonZombie balloon=new BalloonZombie(1,700);game.addZombie(balloon);
        step(game,3);check(!balloon.isBlownAway(),"变身完成前不吹风");step(game,.9);check(balloon.isBlownAway(),"变身完成后按三叶草行为吹风");
    }
    private static void victory()throws Exception{
        GameModel game=board(false,PlantType.HYPNO_SHROOM);set(game,"survivalRound",70);set(game.getWaves(),"spawned",game.getWaves().getTotalZombies());NormalZombie ally=new NormalZombie(2,400);game.addZombie(ally);game.hypnotize(ally);step(game,.02);
        check(game.isSurvivalTransition(),"最后一只敌人被魅惑后进入清场提示，不等友军走出草坪");double x=ally.getX();step(game,.2);check(ally.getX()>x,"清场提示中友军自然走出场地");step(game,5.1);check(game.getState()==GameState.WON,"提示结束后获胜");
    }
    private static void waves()throws Exception{
        int previous=0;for(int day=1;day<=70;day++){int[] waves=GameModel.survivalWaveCounts(day);int total=java.util.Arrays.stream(waves).sum();check(waves.length-1<=15 && total>previous,"数量逐日增加且最多15大波");previous=total;}
        check(GameModel.survivalHugeWaves(70)==15,"第70天达到15波");GameModel old=board(false,PlantType.HYPNO_SHROOM);WaveManager waves=old.getWaves();set(old,"survivalRevision",25);int spawned=waves.getSpawned(),total=waves.getTotalZombies();old.prepareToResume();check(waves.getSpawned()==spawned && waves.getTotalZombies()==total,"旧中途存档不重置当前波次");
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object object,String key,Object value)throws Exception{var field=object.getClass().getDeclaredField(key);field.setAccessible(true);field.set(object,value);}
    @SuppressWarnings("unchecked") private static <T>T copy(T object)throws Exception{ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(object);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (T)in.readObject();}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

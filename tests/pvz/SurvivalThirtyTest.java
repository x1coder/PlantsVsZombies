package pvz;

import java.nio.file.Path;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 新行为按真实模型推进，单测隔离自然出怪，防止碰撞结果被关卡随机单位污染。 */
public final class SurvivalThirtyTest {
    private SurvivalThirtyTest(){ }
    public static void main(String[] args)throws Exception{
        upgrade();spikes();balloon();miner();waves();save();
        System.out.println("PASS: cattail upgrade/homing/flying priority; balloon pop/fall/drown/mower; digger tunnel/turn/rear bite; 100 pool days/1021 huge waves/161535 baseline enemies; saved tracking and legacy day-21/day-31 continuation");
    }
    private static GameModel game()throws Exception{
        GameModel game=GameModel.poolSurvival(42);game.startIntro();step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.LILY_PAD,PlantType.CATTAIL,PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.PUMPKIN,PlantType.ICE_SHROOM}){check(game.toggleSeed(type),"携带新卡");}
        check(pvz.SeedTestSupport.confirm(game),"十张确认");CampaignModelTest.finishIntro(game);set(game,"sunshine",10000);set(game.getWaves(),"timer",100000.0);return game;
    }
    private static void upgrade()throws Exception{
        GameModel g=game();check(!g.plant(PlantType.CATTAIL,2,2) && !g.canPlantAt(PlantType.CATTAIL,0,2),"猫尾草不能凭空或陆地种植");
        check(g.plant(PlantType.LILY_PAD,2,2),"先放莲叶");int sun=g.getSunshine();
        check(g.plant(PlantType.CATTAIL,2,2) && g.getPlant(2,2) instanceof Cattail && g.getLilyPad(2,2)==null && g.getSunshine()==sun-225,"升级消耗底座且只扣225");
        check(g.getPlantCooldown(PlantType.CATTAIL)==50 && g.plant(PlantType.PUMPKIN,2,2),"升级冷却与外壳");
        check(g.shovel(2,2,false) && g.getLilyPad(2,2)!=null && g.getPumpkin(2,2)!=null,"铲除时保留外壳所需底座");
        GameModel hint=GameModel.poolSurvival(43);hint.startIntro();step(hint,3.6);
        for(PlantType p:new PlantType[]{PlantType.CATTAIL,PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.PUMPKIN,PlantType.ICE_SHROOM,PlantType.WALL_NUT,PlantType.JALAPENO,PlantType.CHOMPER}){hint.toggleSeed(p);}
        check(hint.canConfirmSeeds() && hint.getSeedSelectionProblem().contains("莲叶"),"缺底座仅作提示，不阻止带入");
    }
    private static void spikes()throws Exception{
        GameModel g=game();g.plant(PlantType.LILY_PAD,2,1);g.plant(PlantType.CATTAIL,2,1);
        NormalZombie near=new NormalZombie(1,220);BalloonZombie flying=new BalloonZombie(0,550);g.addZombie(near);g.addZombie(flying);
        check(g.findSpikeTarget(140,200)==flying,"优先气球而不是近目标");
        step(g,.36);check(g.getSpikes().size()==1 && g.getSpikes().get(0).getTarget()==flying,"第一根尾刺经过发射动作后飞出");
        HomingSpike spike=g.getSpikes().get(0);double x=spike.getX(),y=spike.getY();g.togglePause();step(g,.5);check(spike.getX()==x && spike.getY()==y,"暂停追踪弹");g.togglePause();
        step(g,1.15);check(!flying.hasBalloon(),"跨行追踪扎破气球");
        check(flying.getHealth()>=250 && near.getHealth()==100,"第一根仅打破气球，不穿过近处其他行僵尸");
        GameModel rear=game();rear.plant(PlantType.LILY_PAD,2,3);rear.plant(PlantType.CATTAIL,2,3);NormalZombie back=new NormalZombie(4,90);rear.addZombie(back);step(rear,3);
        check(back.getHealth()<100,"尾刺可调头打后方和跨行目标");
        GameModel pair=game();Cattail cat=new Cattail(2,2);pair.addZombie(new BucketheadZombie(1,700));
        for(int i=0;i<142;i++){cat.update(.01,pair);}
        check(pair.getSpikes().size()==2,"一轮实际两根尾刺，每根20伤害");
    }
    private static void balloon()throws Exception{
        GameModel g=game();BalloonZombie b=new BalloonZombie(0,250);g.addZombie(b);g.plant(PlantType.PEASHOOTER,0,0);g.addProjectile(new Projectile(0,245));step(g,.2);
        check(b.getHealth()==270 && !b.isEating() && !b.canBeButtered() && !g.isSwimming(b),"空中越过植物和普通子弹");
        b.pop(g);step(g,BalloonZombie.FALL_SECONDS+.04);check(!b.isAirborne() && b.canBeButtered(),"破气球后落地");b.hitByProjectile(20,true);check(b.getHealth()==250 && b.isChilled(),"落地后正常受伤减速");
        BalloonZombie water=new BalloonZombie(2,400);g.addZombie(water);water.pop(g);check(!water.isAlive(),"水上扎破后沉没");
        BalloonZombie shore=new BalloonZombie(3,GameConfig.POOL_ENTRY_X+20);g.addZombie(shore);shore.pop(g);check(!shore.isAlive(),"泳池水路右岸也不能破球后徒步穿水");
        BalloonZombie blast=new BalloonZombie(1,300);g.addZombie(blast);g.explode(new CherryBomb(1,3));check(!blast.isAlive(),"空中仍受爆炸");
        GameModel mower=game();BalloonZombie last=new BalloonZombie(0,12);mower.addZombie(last);step(mower,.02);check(!last.isAlive() && mower.getMowers().get(0).isMoving(),"原版小推车可清除气球");
    }
    private static void miner()throws Exception{
        GameModel g=game();g.plant(PlantType.PEASHOOTER,0,0);DiggerZombie d=new DiggerZombie(0,220);g.addZombie(d);g.addProjectile(new Projectile(0,215));g.explode(new CherryBomb(0,2));step(g,2);
        check(d.getHealth()==270 && d.getArmor()==100 && d.getX()<220 && !d.isEating(),"地下避弹避爆绕过植物");
        step(g,9.5);check(d.getDiggerState()==DiggerZombie.State.WALKING && d.isWalkingRight(),"出土眩晕后转向");
        step(g,1);check(d.isEating() && g.getPlant(0,0).getHealth()<g.getPlant(0,0).getMaxHealth(),"从左向右啃后排");
        d.takeDamage(40);check(d.getHelmetStage()==1 && d.getHealth()==270,"先损矿工帽");d.takeDamage(140);check(d.getHelmetStage()==3 && d.getHealth()==190,"护甲损伤溢出本体");
        GameModel trap=game();trap.plant(PlantType.POTATO_MINE,1,2);step(trap,14.1);DiggerZombie underground=new DiggerZombie(1,250);trap.addZombie(underground);step(trap,.5);check(!underground.isAlive(),"成熟土豆能炸地下矿工");
        DiggerZombie leaving=new DiggerZombie(1,18);GameModel exit=game();exit.addZombie(leaving);step(exit,4.9);setZombieX(leaving,GameConfig.LAWN_WIDTH+109);step(exit,.3);check(!leaving.isAlive() && exit.getState()==GameState.RUNNING,"反向走出右边不算房屋失守");
    }
    private static void waves()throws Exception{
        int total=0,flags=0,last=0;
        for(int day=1;day<=GameModel.POOL_SURVIVAL_ROUNDS;day++){
            int[] counts=GameModel.survivalWaveCounts(day);int now=Arrays.stream(counts).sum();
            check(counts.length-1==Math.min(15,1+(day-1)/5+(day>=25?1:0)) && now>last,"波数与数量逐日递增");last=now;total+=now;flags+=counts.length-1;
        }
        check(total==161535 && flags==1021 && GameModel.poolSurvival(1).getSurvivalRounds()==100,"泳池一百天完整计划");
        check(!SurvivalRoster.unlocked(14).contains(SurvivalRoster.Kind.BALLOON) && SurvivalRoster.newest(15)==SurvivalRoster.Kind.BALLOON && SurvivalRoster.newest(16)==SurvivalRoster.Kind.DIGGER,"新类型只在生存15/16天加入");
        GameModel g=game();set(g,"survivalRound",100);WaveManager wave=new WaveManager(LevelConfig.EIGHTH,42,GameModel.survivalWaveCounts(100));set(g,"waves",wave);int huge=0,fin=0,cleared=0;
        for(int i=0;i<90000 && g.getState()==GameState.RUNNING;i++){
            for(Zombie z:g.getZombies()){z.takeDamage(Double.MAX_VALUE);}g.update(.02);
            for(GameEvent event:g.drainEvents()){if(event==GameEvent.HUGE_WAVE){if(g.isSurvivalTransition()){cleared++;}else{huge++;}}if(event==GameEvent.FINAL_WAVE){fin++;}}
        }
        check(g.getState()==GameState.WON && wave.getSpawned()==3734 && huge==15 && fin==1 && cleared==1 && g.isRewardPacketVisible(),"第100天十五次旗帜、一次最后波，清场后领奖 "+g.getState()+"/"+huge+"/"+fin+"/"+cleared+"/"+wave.getSpawned());
    }
    private static void save()throws Exception{
        GameModel g=game();g.plant(PlantType.LILY_PAD,2,1);g.plant(PlantType.CATTAIL,2,1);g.addZombie(new BalloonZombie(1,700));g.addZombie(new DiggerZombie(0,600));step(g,.4);
        Path file=Path.of("out/survival30-check.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(g,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){
            GameModel restored=store.load().orElseThrow().model();check(restored.getState()==GameState.PAUSED && restored.getSpikes().size()==1 && restored.getSpikes().get(0).getTarget()==restored.getZombies().get(0),"追踪引用和新类型完整读档");
            restored.togglePause();step(restored,2);check(!((BalloonZombie)restored.getZombies().get(0)).hasBalloon(),"读档后继续扎破同一目标");
        }
        GameModel old=game();set(old,"survivalRevision",21);set(old,"survivalRound",20);set(old,"state",GameState.WON);old.prepareToResume();check(old.getSurvivalRound()==21 && old.getState()==GameState.PAUSED,"旧20天通关存档保留阵地接第21天");
        GameModel formerFinal=game();formerFinal.plant(PlantType.LILY_PAD,2,1);
        Plant pad=formerFinal.getLilyPad(2,1);int sun=formerFinal.getSunshine();
        set(formerFinal,"survivalRevision",22);set(formerFinal,"survivalRound",30);set(formerFinal,"state",GameState.WON);
        formerFinal.prepareToResume();formerFinal.prepareToResume();
        check(formerFinal.getSurvivalRound()==31 && formerFinal.getState()==GameState.PAUSED
                && formerFinal.getLilyPad(2,1)==pad && formerFinal.getSunshine()==sun,"旧30天结算只迁移一次并保留莲叶和阳光");
        GameModel inProgress=game();set(inProgress,"survivalRevision",22);set(inProgress,"survivalRound",30);
        WaveManager current=inProgress.getWaves();inProgress.prepareToResume();
        check(inProgress.getSurvivalRound()==30 && inProgress.getWaves()==current && inProgress.getState()==GameState.PAUSED,
                "旧30天尚未打完时保留原局");
    }
    private static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void setZombieX(Zombie z,double x)throws Exception{var f=Zombie.class.getDeclaredField("x");f.setAccessible(true);f.setDouble(z,x);}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String text){if(!ok){throw new AssertionError(text);}}
}

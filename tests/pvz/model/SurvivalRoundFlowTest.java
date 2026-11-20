package pvz.model;

import java.io.*;

/** 验证清场提示的真实计时、动画和存档，以及前七天与后期的出怪边界。 */
public final class SurvivalRoundFlowTest {
    private SurvivalRoundFlowTest(){ }
    public static void main(String[] args)throws Exception{
        for(int map=0;map<3;map++){transition(map,false);transition(map,true);pacing(map);}
        System.out.println("PASS: all three survival maps show one 5s round-clear notice including final round; ambient mower/plant motion, pause/speed/save, retained fields; days1-7 slower opening/prelude and day8 normal timing");
    }
    private static GameModel game(int map){return switch(map){case 1->GameModel.poolSurvival(42);case 2->GameModel.roofSurvival(42);default->GameModel.survival(42);};}
    private static void transition(int map,boolean last)throws Exception{
        GameModel g=game(map);g.start();check(g.plant(PlantType.SUNFLOWER,0,0),"场上已有植物");Plant kept=g.getPlant(0,0);
        if(last){set(g,"survivalRound",g.getSurvivalRounds());}
        g.getMowers().get(1).activate();g.drainEvents();set(g.getWaves(),"spawned",g.getWaves().getTotalZombies());g.update(.02);
        check(g.isSurvivalTransition() && g.getState()==GameState.RUNNING && g.drainEvents().stream().filter(e->e==GameEvent.HUGE_WAVE).count()==1,"清场只触发一次提示和声音");
        double animation=kept.getAnimationTime(),mower=g.getMowers().get(1).getX();g.update(.1);
        check(kept.getAnimationTime()>animation && g.getMowers().get(1).getX()>mower,"提示期间植物和已发动小车继续动");
        check(!g.shovel(0,0) && !g.plant(PlantType.PEASHOOTER,0,1),"过关提示期间防止误种或误铲");
        GameModel saved=copy(g);saved.prepareToResume();check(saved.getState()==GameState.PAUSED && saved.isSurvivalTransition(),"提示计时可存档恢复");
        double age=saved.getPlant(0,0).getAnimationTime();saved.update(.1);check(saved.getPlant(0,0).getAnimationTime()==age,"暂停不会继续过渡");saved.togglePause();
        saved.cycleSpeed();saved.cycleSpeed();for(int i=0;i<200;i++){saved.updateFrame(.02);}check(saved.isSurvivalTransition(),"三倍速不加速五秒提示");
        for(int i=0;i<55;i++){saved.updateFrame(.02);}
        check(!saved.isSurvivalTransition(),"提示如期结束");
        if(last){check(saved.getState()==GameState.WON && saved.isRewardPacketVisible(),"最后一关提示后再出奖杯");}
        else{check(saved.getState()==GameState.INTRO && saved.getSurvivalRound()==2 && saved.getPlant(0,0)!=null,"进入下一天并保留阵地");}
        check(saved.drainEvents().stream().noneMatch(e->e==GameEvent.HUGE_WAVE),"没有重复播过关提示");
    }
    private static void pacing(int map)throws Exception{
        for(int day:new int[]{1,7,8}){
            GameModel g=game(map);set(g,"survivalRound",day);WaveManager wave=new WaveManager(LevelConfig.EIGHTH,42,new int[]{12,12});
            double first=-1,second=-1;
            for(int i=1;i<1600 && second<0;i++){int before=wave.getSpawned();wave.update(.02,g);if(wave.getSpawned()>before){if(first<0){first=i*.02;}else{second=i*.02;}}}
            check(Math.abs(first-(day<=7?18:8))<.05,"第一只出场时间");
            check(second-first>=(day<=7?5.39:3.59) && second-first<=(day<=7?6.65:4.45),"前奏间隔仅前七天放缓");
        }
    }
    private static GameModel copy(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

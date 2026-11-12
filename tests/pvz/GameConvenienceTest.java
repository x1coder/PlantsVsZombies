package pvz;
import java.util.*;
import pvz.model.*;

/** 倍速用真实时间推进；胜利自动收集验证实际余额和一次性结算。 */
public final class GameConvenienceTest {
    private GameConvenienceTest() { }
    public static void main(String[] args) {
        GameModel normal = new GameModel(LevelConfig.THIRD,42L), fast = new GameModel(LevelConfig.THIRD,42L);
        normal.start();fast.start();fast.cycleSpeed();fast.cycleSpeed();
        normal.addZombie(new NormalZombie(2,700));fast.addZombie(new NormalZombie(2,700));
        for(int i=0;i<100;i++){normal.updateFrame(.02);fast.updateFrame(.02);}
        check(Math.abs(normal.getElapsed()-2)<1e-8&&Math.abs(fast.getElapsed()-6)<1e-8,"同样两秒钟，三倍速推进六秒战斗");
        check(fast.getZombies().get(0).getX()<normal.getZombies().get(0).getX(),"实际移动、出怪与冷却跟随倍速");
        for(int i=0;i<200;i++){normal.updateFrame(.02);}
        check(Math.abs(normal.getZombies().get(0).getX()-fast.getZombies().get(0).getX())<1e-8,"相同模拟时间的一倍与三倍规则完全相同");
        fast.togglePause();double frozen=fast.getElapsed();fast.updateFrame(.1);check(fast.getElapsed()==frozen,"三倍速暂停也冻结");
        fast.reset();fast.startIntro();for(int i=0;i<100;i++){fast.updateFrame(.02);}
        check(Math.abs(fast.getIntroTime()-2)<1e-8&&fast.getElapsed()==0,"开场过场不能被倍速加快");
        fast.cycleSpeed();check(fast.getSpeedMultiplier()==1,"1/2/3循环切换");
        GameModel win=new GameModel(pvz.model.LevelConfig.FIRST,42L);win.start();
        while(win.getState()==GameState.RUNNING){
            win.update(.02);
            for(Zombie zombie:win.getZombies()){if(zombie.isAlive()){zombie.takeDamage(zombie.getHealth());}}
            if(win.getState()!=GameState.WON){win.drainEvents();}
        }
        check(win.getState()==GameState.WON&&win.getVictorySuns().size()==2,"获胜收集场上两份仍有效的阳光");
        check(win.getSunshine()==400&&win.getSuns().isEmpty(),"自动收集100阳光且清空可点击列表");
        check(Collections.frequency(win.drainEvents(),GameEvent.COLLECT)==1,"批量自动收集只触发一次收集音");
        win.collectRewardPacket();win.cycleSpeed();win.cycleSpeed();for(int i=0;i<100;i++){win.updateFrame(.02);}
        check(Math.abs(win.getVictoryTime()-2)<1e-8&&win.getSunshine()==400,"奖励时正常速度，不能重复入账");
        win.reset();check(win.getVictorySuns().isEmpty(),"重开清除自动收集动画");
        GameModel flower=new GameModel(LevelConfig.THIRD,42L);flower.start();flower.plantSunflower(2,0);
        boolean staggered=false;
        while(flower.getState()==GameState.RUNNING){
            // 大波延后后结束时刻改变：两株间隔5秒生产，保证结算时确有一份未过期的植物阳光。
            if(!staggered && flower.getElapsed()>=5){check(flower.plantSunflower(3,0),"错开生产时钟");staggered=true;}
            flower.update(.02);for(Zombie z:flower.getZombies()){
            if(z.isAlive()){z.takeDamage(z.getHealth()+(z instanceof ConeheadZombie cone?cone.getArmor():0));}
        }}
        check(flower.getVictorySuns().stream().anyMatch(Sun::isPlantProduced),"向日葵已掉落的阳光同样自动收集");
        check(flower.getSunshine()==200+flower.getVictorySuns().stream().mapToInt(Sun::getValue).sum(),"两种阳光按各自实际面额结算");
        System.out.println("PASS: x1/x2/x3 fixed-step battle, normal-speed cutscenes, pause, one-shot victory sun collection");
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

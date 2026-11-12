package pvz;

import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 不同局随机、重开不重复、同种子可复查、分行公平与随机中途读档一致。 */
public final class RandomSpawnsTest {
    private RandomSpawnsTest() { }
    private record Entry(int wave,String type,int row,double x,double time) { }
    public static void main(String[] args)throws Exception{
        GameModel first=new GameModel(LevelConfig.EIGHTH,42L);List<Entry> a=plan(first);
        check(a.equals(plan(new GameModel(LevelConfig.EIGHTH,42L))),"同种子可复查随机问题");
        first.reset();check(!a.equals(plan(first)),"同一关重新开始必须取新随机布局");
        check(!plan(new GameModel(LevelConfig.EIGHTH)).equals(plan(new GameModel(LevelConfig.EIGHTH))),"正常新局之间出场位置不同");
        check(!plan(new GameModel(LevelConfig.FIRST)).equals(plan(new GameModel(LevelConfig.FIRST))),"单行第一关也通过右侧落点和出场间隔产生新布局");
        for(int from=0;from+5<=a.size();from+=5){Set<Integer> rows=new HashSet<>();for(int i=0;i<5;i++){rows.add(a.get(from+i).row());}check(rows.size()==5,"每轮洗牌覆盖五行，避免持续偏向同一行");}
        for(LevelConfig level:LevelConfig.values()){for(Entry e:plan(new GameModel(level,19L))){check(level.isRowActive(e.row()),"随机僵尸不得进入封闭行");}}
        GameModel original=new GameModel(LevelConfig.EIGHTH,71L);original.start();
        for(int i=0;i<2100;i++){original.update(.02);kill(original);}original.drainEvents();GameModel loaded=roundTrip(original);loaded.togglePause();
        check(plan(original).equals(plan(loaded)),"读档保存随机数、分行牌袋、生成时机，继续同一局不重新抽签");
        for(long seed=1;seed<=8;seed++){
            GameModel campaign=new GameModel(LevelConfig.FIRST,seed);campaign.startIntro();
            for(LevelConfig level:LevelConfig.values()){
                try{CampaignModelTest.playLevel(campaign,false);}catch(AssertionError error){throw new AssertionError("随机检查seed="+seed+" level="+level,error);}check(campaign.collectRewardPacket(),"合法随机通关能领奖");
                for(int i=0;i<350;i++){campaign.update(.02);}if(level.next()!=null){check(campaign.advanceLevel(),"随机局能顺序切关");}
            }
        }
        System.out.println("PASS: random fresh/restarted/single-row matches, fair active-row bags, seeded reproduction, exact random save continuation, 8 seeds across all normal-resource levels");
    }
    private static List<Entry> plan(GameModel game){
        if(game.getState()==GameState.READY){game.start();}List<Entry> result=new ArrayList<>();
        for(int i=0;i<20000 && game.getState()==GameState.RUNNING;i++){
            game.update(.02);for(Zombie z:game.getZombies()){if(z.isAlive()){result.add(new Entry(game.getWaves().getCurrentWave(),z.getName(),z.getRow(),z.getX(),game.getElapsed()));z.takeDamage(10000);}}
        }check(game.getState()==GameState.WON,"随机计划有限且能结束");return result;
    }
    private static void kill(GameModel game){for(Zombie z:game.getZombies()){if(z.isAlive()){z.takeDamage(10000);}}}
    private static GameModel roundTrip(GameModel game)throws Exception{Path path=Files.createTempDirectory(Path.of("out"),"random-save-").resolve("game.dat");try(GameSaveStore store=new GameSaveStore(path,true)){store.save(game,false);}try(GameSaveStore store=new GameSaveStore(path,true)){return store.load().orElseThrow().model();}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

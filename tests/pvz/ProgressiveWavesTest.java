package pvz;

import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 大波数量递增、每波旗帜先行、预警位置、第四波、暂停及大波中途存档。 */
public final class ProgressiveWavesTest {
    private ProgressiveWavesTest() { }
    public static void main(String[] args)throws Exception{
        int[] expected={0,1,1,2,2,3,3,4,2,2,3,3,4,4};int previousCount=0;
        for(LevelConfig level:LevelConfig.values()){
            GameModel game=new GameModel(level,42L);game.start();int count=expected[level.ordinal()];
            check(level.getHugeWaveCount()==count && (level.isNight() || count>=previousCount) && count<=WaveManager.MAX_HUGE_WAVES,"大波按关卡递增且不超过四波");previousCount=count;
            int warnings=0,flags=0,finals=0,spawned=0;double progress=0,leaderAt=-1;boolean firstFollower=false,saved=false;
            int[] actualCounts=new int[game.getWaves().getWaveCount()];
            Set<Class<?>> roster=new HashSet<>();
            for(int frame=0;frame<20000 && game.getState()==GameState.RUNNING;frame++){
                game.update(.02);WaveManager waves=game.getWaves();
                check(waves.getProgress()>=progress && waves.getProgress()<=1,"各波进度单调到1");progress=waves.getProgress();
                for(GameEvent event:game.drainEvents()){
                    if(event==GameEvent.HUGE_WAVE){
                        warnings++;check(waves.getHugeWaveNumber()==warnings && waves.getWarningWaveNumber()==warnings,"预警立即抬起对应旗帜");
                        check(Math.abs(progress-waves.waveStartProgress(warnings+1))<1e-9,"预警与对应旗杆位置一致");
                        double beforePause=game.getElapsed();game.togglePause();for(int i=0;i<30;i++){game.update(.02);}check(game.getElapsed()==beforePause && waves.getProgress()==progress && waves.isHugeWaveWarning(),"预警暂停时冻结");game.togglePause();
                    }
                    if(event==GameEvent.FINAL_WAVE){finals++;check(warnings==count && waves.getCurrentWave()==count+1 && !waves.isHugeWaveWarning() && waves.isFinalBanner(),"只有最后一面旗帜出场才显示最后一波");}
                }
                for(Zombie zombie:game.getZombies()){
                    if(!zombie.isAlive()){continue;}
                    if(zombie.isRisingFromGrave()){zombie.takeDamage(10000);continue;}
                    roster.add(zombie.getClass());spawned++;int batch=waves.getCurrentWave()-1;
                    if(actualCounts[batch]==0 && batch>0){check(zombie instanceof FlagZombie,"每个大波第一只必须是旗帜");}
                    if(zombie instanceof FlagZombie){flags++;leaderAt=game.getElapsed();firstFollower=true;}
                    else if(firstFollower){check(game.getElapsed()-leaderAt>=1.98,"每波旗帜先行两秒，第四波也相同");firstFollower=false;}
                    actualCounts[batch]++;zombie.takeDamage(10000);
                }
                if(level==LevelConfig.EIGHTH && warnings==3 && waves.isHugeWaveWarning() && !saved){
                    double time=game.getElapsed();game=roundTrip(game);check(game.getState()==GameState.PAUSED && game.getElapsed()==time && game.getWaves().getHugeWaveNumber()==3 && game.getWaves().getHugeWaveCount()==4,"第三波预警存档保留第四波与暂停");
                    game.togglePause();saved=true;
                }
            }
            check(game.getState()==GameState.WON && warnings==count && flags==count && finals==(count==0?0:1),"全部波次结束，只胜利一次");
            check(Arrays.equals(actualCounts,level.getWaveCounts()) && spawned==game.getWaves().getTotalZombies(),"每批数量准确，无重复或漏怪");
            if(level.isNight()){
                Set<Class<?>> night=new HashSet<>(List.of(NormalZombie.class,ConeheadZombie.class,FlagZombie.class));
                if(level.getNumber()>=10){night.add(PoleVaultingZombie.class);}
                if(level.getNumber()>=11){night.addAll(List.of(BucketheadZombie.class,ScreenDoorZombie.class));}
                if(level.getNumber()>=12){night.add(FootballZombie.class);}
                if(level.getNumber()>=13){night.add(NewspaperZombie.class);}
                check(roster.equals(night),"夜间按关引入冒险僵尸，排除生存专属类型");
                Set<Class<?>> preview=new HashSet<>();
                for(Zombie zombie:game.getPreviewZombies()){preview.add(zombie.getClass());}
                check(preview.equals(night),"夜间预览和出场阵容一致");
            }
        }
        GameModel legacy=new GameModel(LevelConfig.EIGHTH,42L);legacy.start();
        var counts=WaveManager.class.getDeclaredField("counts");counts.setAccessible(true);counts.set(legacy.getWaves(),new int[]{8,14,28});
        var total=WaveManager.class.getDeclaredField("totalZombies");total.setAccessible(true);total.setInt(legacy.getWaves(),50);
        GameModel continued=roundTrip(legacy);check(continued.getWaves().getHugeWaveCount()==2 && continued.getWaves().getTotalZombies()==50,"旧中途存档保留原局波次，不重置战场");
        continued.reset();check(continued.getWaves().getHugeWaveCount()==4 && continued.getWaves().getTotalZombies()==60,"重开当前关采用新版四波");
        System.out.println("PASS: huge waves [0,1,1,2,2,3,3,4,2,2,3,3,4], each flag leads by 2s, 4 warning markers, one final banner, pause/save and legacy checkpoint");
    }
    private static GameModel roundTrip(GameModel game)throws Exception{
        Path path=Files.createTempDirectory(Path.of("out"),"waves-save-").resolve("game.dat");try(GameSaveStore store=new GameSaveStore(path,true)){store.save(game,false);}try(GameSaveStore store=new GameSaveStore(path,true)){return store.load().orElseThrow().model();}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

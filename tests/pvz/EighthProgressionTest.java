package pvz;

import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 首轮权限、七/八关隔离、存档迁移与永久选关。与真实阳光通关检查配合使用。 */
public final class EighthProgressionTest {
    private EighthProgressionTest() { }
    public static void main(String[] args)throws Exception{
        GameModel first=new GameModel(pvz.model.LevelConfig.FIRST,42L);
        check(first.getLevel()==LevelConfig.FIRST && !first.isLevelSelectionUnlocked(),"首次只从第一关开始");
        for(LevelConfig level:LevelConfig.values()){check(!first.selectLevel(level) && first.getLevel()==LevelConfig.FIRST,"通关前不能通过选关跳关");}
        check(first.getState()==GameState.READY && !first.advanceLevel(),"拒绝选关不能改变状态");
        verifyStage(LevelConfig.SEVENTH,7,false);verifyStage(LevelConfig.EIGHTH,8,true);
        GameModel seven=new GameModel(LevelConfig.SEVENTH,42L);finish(seven);
        check(seven.getAwardPlants().equals(List.of(PlantType.REPEATER)),"第七关奖励双发");
        seven.collectRewardPacket();tick(seven,7);
        check(!seven.isLevelSelectionUnlocked() && !seven.isCampaignCompleted(),"第七关奖励不能提前开放选关或奖杯");
        check(seven.advanceLevel() && seven.getLevel()==LevelConfig.EIGHTH,"领取双发后进入第八关预览");
        CampaignModelTest.finishIntro(seven);finish(seven);
        check(!seven.isLevelSelectionUnlocked() && seven.getAwardPlant()==PlantType.SUN_SHROOM,"第八关奖励阳光菇，尚不开放选关");
        seven.collectRewardPacket();tick(seven,7);check(seven.advanceLevel() && seven.getLevel()==LevelConfig.NINTH,"夜间入口");
        CampaignModelTest.finishIntro(seven);finish(seven);check(seven.getAwardPlant()==PlantType.PUFF_SHROOM,"夜间第一关获得小喷菇");seven.collectRewardPacket();tick(seven,7);check(seven.advanceLevel() && seven.getLevel()==LevelConfig.TENTH,"进入夜间第二关");
        CampaignModelTest.finishIntro(seven);finish(seven);check(seven.getAwardPlant()==PlantType.FUME_SHROOM,"夜间第三关获得大喷菇");seven.collectRewardPacket();tick(seven,7);check(seven.advanceLevel() && seven.getLevel()==LevelConfig.ELEVENTH,"进入夜间第三关");
        CampaignModelTest.finishIntro(seven);finish(seven);
        check(seven.getAwardPlant()==PlantType.GRAVE_BUSTER,"2-3获胜解锁墓碑吞噬者");
        seven.collectRewardPacket();tick(seven,7);
        check(seven.advanceLevel() && seven.getLevel()==LevelConfig.TWELFTH,"进入2-4");
        CampaignModelTest.finishIntro(seven);finish(seven);
        check(seven.getAwardPlant()==PlantType.ICE_SHROOM,"2-4获胜解锁寒冰菇");
        seven.collectRewardPacket();tick(seven,7);
        check(!seven.isCampaignCompleted() && seven.advanceLevel() && seven.getLevel()==LevelConfig.THIRTEENTH,"领取寒冰菇后进入2-5");
        CampaignModelTest.finishIntro(seven);finish(seven);seven.collectRewardPacket();tick(seven,7);
        check(seven.getAwardPlant()==PlantType.DOOM_SHROOM && !seven.isLevelSelectionUnlocked()
                && seven.advanceLevel() && seven.getLevel()==LevelConfig.FOURTEENTH,"2-5领取毁灭菇后进入2-6");
        CampaignModelTest.finishIntro(seven);finish(seven);seven.collectRewardPacket();check(seven.isCampaignCompleted() && seven.isLevelSelectionUnlocked(),"最后领奖才永久开放选关");
        GameModel loaded=roundTrip(seven);
        check(loaded.isLevelSelectionUnlocked() && loaded.isCampaignCompleted(),"读档保留选关和奖杯");
        for(LevelConfig selected:LevelConfig.values()){
            check(loaded.selectLevel(selected) && loaded.getLevel()==selected && loaded.getState()==GameState.INTRO,"通关后可以任选十四关");
            check(loaded.getElapsed()==0 && loaded.getSunshine()==300 && loaded.getZombies().isEmpty(),"选关重建战场，不继承上一关战斗");
            check(loaded.getMowers().size()==(selected.hasMowers()?selected.getRowCount():0),"选关保留该关草坪/车辆规则");
            check(loaded.getSelectablePlants().contains(PlantType.REPEATER)==(selected.getNumber()>=8),"重玩早期关不能越级使用双发");
        }
        loaded.selectLevel(LevelConfig.SECOND);loaded=roundTrip(loaded);
        check(loaded.isLevelSelectionUnlocked() && loaded.getLevel()==LevelConfig.SECOND && loaded.getState()==GameState.PAUSED,"选关后退出可继续该关预览");
        loaded.startNewCampaign();check(loaded.isLevelSelectionUnlocked() && loaded.getLevel()==LevelConfig.FIRST,"重新冒险保留选关");
        verifyLegacy();System.out.println("PASS: first-run lock, split stage 7/8 types/rewards, permanent thirteen-stage selection, cancel-safe rejection, save/restart and legacy migration");
    }
    private static void verifyStage(LevelConfig level,int plantCount,boolean newspapers){
        GameModel game=new GameModel(level,42L);check(level.getPlants().size()==plantCount,"每关卡数正确");
        check(game.getPreviewZombies().stream().anyMatch(FootballZombie.class::isInstance),"后两关均预览橄榄球");
        check(game.getPreviewZombies().stream().anyMatch(NewspaperZombie.class::isInstance)==newspapers,"读报仅在第八关预览");
        game.start();int papers=0,football=0,total=0;
        for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++){
            game.update(.02);for(Zombie zombie:game.getZombies()){if(zombie.isAlive()){
                total++;if(zombie instanceof NewspaperZombie){papers++;}if(zombie instanceof FootballZombie){football++;}zombie.takeDamage(10000);
            }}
        }
        check(total==(newspapers?60:50) && football>0 && (newspapers?papers>0:papers==0),"第七/八关随机混编且不越级、三/四次大波");
        check(game.getState()==GameState.WON,"有限波次能完成");
    }
    private static void verifyLegacy()throws Exception{
        GameModel old=new GameModel(LevelConfig.SEVENTH,42L);old.start();old.addZombie(new NewspaperZombie(2,600));
        var revision=GameModel.class.getDeclaredField("campaignRevision");revision.setAccessible(true);revision.setInt(old,0);
        var trophy=GameModel.class.getDeclaredField("campaignCompleted");trophy.setAccessible(true);trophy.setBoolean(old,true);
        GameModel migrated=roundTrip(old);
        check(migrated.getLevel()==LevelConfig.SEVENTH && migrated.getState()==GameState.PAUSED && migrated.getZombies().isEmpty(),"旧混合第七关重播新预览");
        check(migrated.isCampaignCompleted() && migrated.isLevelSelectionUnlocked(),"旧版已经通关过，保留奖杯并直接开放选关");
        check(migrated.getPreviewZombies().stream().noneMatch(NewspaperZombie.class::isInstance),"迁移后第七关不出现读报");
        GameModel ending=new GameModel(LevelConfig.SEVENTH,42L);finish(ending);ending.collectRewardPacket();tick(ending,7);
        revision.setInt(ending,0);trophy.setBoolean(ending,true);GameModel oldEnding=roundTrip(ending);
        check(oldEnding.isUnlocked(PlantType.REPEATER) && oldEnding.isAwardVisible() && oldEnding.isLevelSelectionUnlocked(),"旧七关结算保留通关资格，按新流程奖励双发");
        check(oldEnding.advanceLevel() && oldEnding.getLevel()==LevelConfig.EIGHTH,"旧结算可进入新版第八关");
        GameModel nightEnding=new GameModel(LevelConfig.TWELFTH,42L);finish(nightEnding);
        nightEnding.collectRewardPacket();tick(nightEnding,7);
        var unlocked=GameModel.class.getDeclaredField("unlocked");unlocked.setAccessible(true);
        ((Set<?>)unlocked.get(nightEnding)).remove(PlantType.ICE_SHROOM);
        trophy.setBoolean(nightEnding,true);
        GameModel continued=roundTrip(nightEnding);
        check(continued.isLevelSelectionUnlocked() && continued.isAwardVisible() && continued.isUnlocked(PlantType.ICE_SHROOM)
                && continued.advanceLevel() && continued.getLevel()==LevelConfig.THIRTEENTH,"旧2-4通关补发寒冰菇，保留奖杯并继续2-5");
        GameModel mid=new GameModel(LevelConfig.THIRD,42L);mid.start();tick(mid,2);revision.setInt(mid,0);GameModel kept=roundTrip(mid);
        check(kept.getLevel()==LevelConfig.THIRD && kept.getElapsed()==mid.getElapsed(),"前三至六关旧战斗按原进度续玩");
    }
    private static GameModel roundTrip(GameModel game)throws Exception{
        Path file=Files.createTempDirectory(Path.of("out"),"eight-save-").resolve("game.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}
    }
    private static void finish(GameModel game){if(game.getState()==GameState.READY){game.start();}for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++){game.update(.02);for(Zombie z:game.getZombies()){if(z.isAlive()){z.takeDamage(10000);}}}check(game.getState()==GameState.WON,"结束测试关卡");}
    private static void tick(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

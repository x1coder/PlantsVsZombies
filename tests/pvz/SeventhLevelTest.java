package pvz;
import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 吞咬、两发真实子弹、两种新护甲与愤怒、双卡奖励、旧结算兼容。 */
public final class SeventhLevelTest {
    private SeventhLevelTest() { }
    public static void main(String[] args)throws Exception{
        Set<Class<?>> preview=new HashSet<>();for(Zombie zombie:new GameModel(LevelConfig.EIGHTH,42L).getPreviewZombies()){preview.add(zombie.getClass());}
        check(preview.size()==8,"第八关预览包含全部八类僵尸");
        verifyRepeater();verifyChomper();verifyZombies();verifyRewardsAndSave();verifyWaves();
        System.out.println("PASS: actual two-pea burst and rear collision, armored devour/40s digestion/miss/pause, football helmet, paper rage/shield/chill, split rewards and legacy sixth save, 60 enemies");
    }
    private static void verifyRepeater(){
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();check(game.plant(PlantType.REPEATER,2,0),"双发可种植");
        NormalZombie front=new NormalZombie(2,250),rear=new NormalZombie(2,300);front.takeDamage(80);game.addZombie(rear);game.addZombie(front);game.drainEvents();
        List<Double> shots=new ArrayList<>();for(int i=0;i<67;i++){game.update(.02);if(game.drainEvents().contains(GameEvent.SHOOT)){shots.add(game.getElapsed());}}
        check(shots.size()==2 && Math.abs(shots.get(1)-shots.get(0)-.25)<.025,"每轮两颗，约0.25秒间隔");
        check(!front.isAlive() && rear.getHealth()==80,"第一颗杀前排，第二颗独立命中后排");
        check(game.getPlant(2,0).getHealth()==300 && PlantType.REPEATER.getCost()==200,"双发原版价格生命");
        GameModel pause=new GameModel(LevelConfig.EIGHTH,42L);pause.start();pause.plant(PlantType.REPEATER,2,0);pause.addZombie(new FootballZombie(2,700));
        tick(pause,.3);int count=pause.getProjectiles().size();pause.togglePause();tick(pause,.4);check(pause.getProjectiles().size()==count,"暂停不发第二颗");pause.togglePause();tick(pause,.3);check(pause.getProjectiles().size()==2,"恢复继续同一轮第二颗");
    }
    private static void verifyChomper(){
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();game.plant(PlantType.CHOMPER,2,4);Chomper plant=(Chomper)game.getPlant(2,4);
        FootballZombie food=new FootballZombie(2,500);game.addZombie(food);tick(game,.66);check(food.isAlive(),"咬合前不提前吞掉");tick(game,.12);
        check(!food.isAlive() && food.getDeathCause()==Zombie.DeathCause.EATEN && food.getArmor()==1400,"吞咬直接消灭，护甲无法阻挡");
        check(game.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.ZOMBIE_DEATH),"被吞不产生普通倒地");tick(game,.4);
        check(plant.getState()==Chomper.State.DIGESTING && plant.getDigestRemaining()>39,"吞入后进入40秒咀嚼");
        game.togglePause();double remaining=plant.getDigestRemaining();tick(game,.4);check(plant.getDigestRemaining()==remaining,"暂停冻结消化");game.togglePause();
        NormalZombie another=new NormalZombie(2,500);game.addZombie(another);
        for(int i=0;i<1000;i++){plant.update(.02,game);}check(another.isAlive() && plant.getState()==Chomper.State.DIGESTING,"咀嚼期间不能再吞");
        for(int i=0;i<1010;i++){plant.update(.02,game);}check(plant.getState()==Chomper.State.SWALLOWING,"40秒后先做吞咽动作");
        for(int i=0;i<120;i++){plant.updateAmbient(.02,game);}check(plant.getState()==Chomper.State.READY,"吞咽结束恢复待机");
        GameModel miss=new GameModel(LevelConfig.EIGHTH,42L);miss.start();miss.plant(PlantType.CHOMPER,2,4);NormalZombie gone=new NormalZombie(2,500);miss.addZombie(gone);miss.update(.02);gone.devour();tick(miss,1.1);
        check(((Chomper)miss.getPlant(2,4)).getState()==Chomper.State.READY,"目标消失咬空，不错误消化40秒");
    }
    private static void verifyZombies(){
        FootballZombie football=new FootballZombie(2,600);football.takeDamage(500);check(football.getHelmetStage()==1 && football.getHealth()==270,"头盔先损伤");football.takeDamage(500);check(football.getHelmetStage()==2,"重度破盔");football.takeDamage(450);
        check(football.getArmor()==0 && football.getHealth()==220 && football.getSpeed()==32,"溢出扣身体，破盔不减跑速");check(football.hitByProjectile(20,true),"橄榄球可被寒冰减速");
        FootballZombie mowed=new FootballZombie(2,600);mowed.mowDown();VisualEffect crushed=VisualEffect.zombieDeath(mowed,0);
        check(crushed.getMowedFootballStage()==0 && crushed.getAdvancedState()==3 && !crushed.wasArmLost(),"碾压保留原头盔快照，不提前断臂");
        NewspaperZombie paper=new NewspaperZombie(2,650);check(!paper.hitByProjectile(100,true) && !paper.isChilled() && paper.getPaper()==50,"报纸挡住正面寒冷");paper.takeDamage(50);
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();double x=paper.getX();paper.update(.02,game);check(paper.isRaging() && paper.getX()==x && game.drainEvents().contains(GameEvent.PAPER_RIP),"破报先惊讶、撕裂声音");
        for(int i=0;i<82;i++){paper.update(.02,game);}check(paper.isMad() && paper.getSpeed()==42 && game.drainEvents().contains(GameEvent.PAPER_RAGE),"惊讶结束愤怒快跑和吼声");
        check(paper.hitByProjectile(20,true) && paper.getMovementSpeed()==21,"愤怒后也能被冰减速");
    }
    private static void verifyRewardsAndSave()throws Exception{
        GameModel reward=new GameModel(LevelConfig.SIXTH,42L);reward.start();CampaignModelTest.playLevel(reward,true);
        check(reward.getAwardPlants().equals(List.of(PlantType.CHOMPER)),"第六关只奖励大嘴花");reward.collectRewardPacket();tick(reward,7);
        check(reward.isUnlocked(PlantType.CHOMPER) && !reward.isUnlocked(PlantType.REPEATER) && !reward.isCampaignCompleted(),"未到第八关不解锁双发");
        // 模拟旧六关版已领完奖杯的存档，不含新增两卡。
        var unlock=GameModel.class.getDeclaredField("unlocked");unlock.setAccessible(true);Set<?> unlocked=(Set<?>)unlock.get(reward);unlocked.remove(PlantType.CHOMPER);unlocked.remove(PlantType.REPEATER);
        var completed=GameModel.class.getDeclaredField("campaignCompleted");completed.setAccessible(true);completed.setBoolean(reward,true);
        GameModel old=roundTrip(reward);check(old.isCampaignCompleted() && old.advanceLevel() && old.getLevel()==LevelConfig.SEVENTH && old.isUnlocked(PlantType.CHOMPER) && !old.isPlantAvailable(PlantType.REPEATER),"旧奖杯保留，补发大嘴花并继续第七关");
        GameModel saved=new GameModel(LevelConfig.EIGHTH,42L);saved.start();saved.plant(PlantType.REPEATER,2,0);FootballZombie football=new FootballZombie(2,650);football.takeDamage(550);saved.addZombie(football);
        NewspaperZombie paper=new NewspaperZombie(1,650);paper.takeDamage(150);saved.addZombie(paper);tick(saved,.3);
        GameModel loaded=roundTrip(saved);check(loaded.getPlant(2,0) instanceof Repeater && loaded.getZombies().get(0) instanceof FootballZombie f && f.getArmor()==850 && loaded.getZombies().get(1) instanceof NewspaperZombie p && p.isRaging(),"保存新类型、护甲和未完成愤怒");
        loaded.togglePause();tick(loaded,.3);check(loaded.getProjectiles().size()==2,"读档保留双发第二颗的计时");
        GameModel digestion=new GameModel(LevelConfig.EIGHTH,42L);digestion.start();digestion.plant(PlantType.CHOMPER,2,4);digestion.addZombie(new FootballZombie(2,500));tick(digestion,1.2);
        double remaining=((Chomper)digestion.getPlant(2,4)).getDigestRemaining();GameModel resumed=roundTrip(digestion);
        check(resumed.getPlant(2,4) instanceof Chomper c && c.getState()==Chomper.State.DIGESTING && c.getDigestRemaining()==remaining,"保存40秒消化进度");
        resumed.togglePause();tick(resumed,.4);check(Math.abs(((Chomper)resumed.getPlant(2,4)).getDigestRemaining()-(remaining-.4))<1e-8,"续玩继续原消化计时");
    }
    private static void verifyWaves(){
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();int total=0,football=0,paper=0;
        for(int i=0;i<30000 && game.getState()==GameState.RUNNING;i++){game.update(.02);for(Zombie zombie:game.getZombies()){if(zombie.isAlive()){total++;if(zombie instanceof FootballZombie){football++;}if(zombie instanceof NewspaperZombie){paper++;}zombie.takeDamage(10000);}}}
        check(total==60 && football>0 && paper>0 && game.getState()==GameState.WON,"第八关60只、随机橄榄球与读报，四次大波");
    }
    private static GameModel roundTrip(GameModel game)throws Exception{Path file=Files.createTempDirectory(Path.of("out"),"seven-save-").resolve("game.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}}
    private static void tick(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

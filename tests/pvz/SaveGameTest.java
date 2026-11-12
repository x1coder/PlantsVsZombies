package pvz;

import java.nio.file.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 写盘后重新创建模型，验证续玩、随机数与波次，而非只检查文件存在。 */
public final class SaveGameTest {
    private SaveGameTest() { }
    public static void main(String[] args)throws Exception {
        if(args.length>0 && args[0].equals("path")) {
            try(GameSaveStore store=GameSaveStore.defaultStore()){System.out.println("SAVE_PATH="+store.getFile());}return;
        }
        Path directory=Files.createTempDirectory(Path.of("out"),"save-check-");Path file=directory.resolve("adventure.dat");
        GameModel original=new GameModel(LevelConfig.FOURTH,42L);original.start();
        original.plantPeashooter(0,0);original.plantSunflower(1,0);original.plant(PlantType.POTATO_MINE,2,4);
        for(int i=0;i<705;i++){original.update(.02);collect(original);original.drainEvents();}
        check(original.plant(PlantType.CHERRY_BOMB,3,5),"测试快照包含尚未引爆的樱桃");
        ConeheadZombie cone=new ConeheadZombie(0,700);cone.takeDamage(60);original.addZombie(cone);
        FlagZombie flag=new FlagZombie(4,780);flag.takeDamage(70);original.addZombie(flag);
        original.addZombie(new PoleVaultingZombie(2,original.getPlant(2,4).getX()+47));original.getMowers().get(4).activate();
        for(int i=0;i<12;i++){original.update(.02);}original.cycleSpeed();
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(original,true);}
        GameSaveStore.SavedGame saved;
        try(GameSaveStore store=new GameSaveStore(file,true)){saved=store.load().orElseThrow();}
        GameModel restored=saved.model();check(restored.getState()==GameState.PAUSED && saved.muted(),"读档先等待继续，声音设置保留");
        check(restored.getLevel()==LevelConfig.FOURTH && restored.isPotatoUnlocked() && restored.getSpeedMultiplier()==2,"关卡、解锁、倍速保留");
        check(restored.getPlant(3,5) instanceof CherryBomb && restored.getZombies().stream().anyMatch(z->z instanceof PoleVaultingZombie p && p.isJumping()),"恢复炸弹引信和进行中的撑杆跳");
        restored.togglePause();original.drainEvents();check(fingerprint(original).equals(fingerprint(restored)),"恢复后的所有可见模型数据一致");
        for(int i=0;i<600;i++) {
            original.updateFrame(.02);restored.updateFrame(.02);collect(original);collect(restored);
            check(fingerprint(original).equals(fingerprint(restored)),"连续续玩不能发生位置、伤害、阳光或波次分歧："+i);
            check(original.drainEvents().equals(restored.drainEvents()),"音效事件与未来出怪时机一致");
        }
        double backupTime=original.getElapsed();
        try(GameSaveStore store=new GameSaveStore(file,true)) {store.save(original,false);original.update(.02);store.save(original,false);}
        byte[] corrupt=Files.readAllBytes(file);corrupt[corrupt.length-1]^=1;Files.write(file,corrupt);
        try(GameSaveStore store=new GameSaveStore(file,true)) {
            GameModel recovered=store.load().orElseThrow().model();check(recovered.getElapsed()==backupTime && store.getStatus().contains("备份"),"损坏主存档能恢复上一份有效快照");
        }
        verifyCutscenes(directory);Path disabled=directory.resolve("disabled.dat");
        try(GameSaveStore store=new GameSaveStore(disabled,false)){store.save(original,false);check(store.load().isEmpty(),"检查程序可禁用持久化");}
        check(!Files.exists(disabled),"禁用时不创建存档");
        System.out.println("PASS: disk resume, complete entity/timer/armor/vault state, 600 deterministic continuation frames, backup recovery, intro/reward resume, disabled saves");
    }
    private static void verifyCutscenes(Path directory)throws Exception {
        GameModel intro=new GameModel(LevelConfig.FOURTH,42L);intro.startIntro();for(int i=0;i<175;i++){intro.update(.02);}
        GameModel resumed=roundTrip(directory.resolve("intro.dat"),intro);
        check(resumed.getState()==GameState.PAUSED && resumed.isIntroPhase() && resumed.getIntroPan()==intro.getIntroPan(),"恢复预览镜头，不丢失INTRO来源");
        resumed.togglePause();check(resumed.getState()==GameState.INTRO,"继续预览，不跳成战斗");
        GameModel win=new GameModel(pvz.model.LevelConfig.FIRST,42L);win.start();CampaignModelTest.playLevel(win,true);win.collectRewardPacket();for(int i=0;i<80;i++){win.update(.02);}
        GameModel reward=roundTrip(directory.resolve("reward.dat"),win);
        check(reward.getState()==GameState.WON && reward.getVictoryTime()==win.getVictoryTime()
                && reward.getRewardTravelProgress()==win.getRewardTravelProgress(),"领奖移向中央途中也能保存恢复");
        GameModel finalLevel=new GameModel(LevelConfig.THIRTEENTH,42L);finalLevel.start();CampaignModelTest.playLevel(finalLevel,true);finalLevel.collectRewardPacket();
        GameModel trophy=roundTrip(directory.resolve("trophy.dat"),finalLevel);check(trophy.isCampaignCompleted(),"银向日葵奖杯状态写入存档");
    }
    private static GameModel roundTrip(Path file,GameModel game) {
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}
    }
    private static void collect(GameModel game){for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}}
    private static String fingerprint(GameModel game) {
        StringBuilder s=new StringBuilder().append(game.getState()).append(game.getElapsed()).append(game.getSunshine())
                .append(game.getDefeated()).append(game.getWaves().getSpawned()).append(game.getWaves().getProgress());
        for(PlantType type:PlantType.values()){s.append(game.getPlantCooldown(type));}
        for(int r=0;r<5;r++){for(int c=0;c<9;c++){Plant p=game.getPlant(r,c);if(p!=null){s.append(r).append(c).append(p.getType()).append(p.getHealth()).append(p.getAnimationTime());if(p instanceof PotatoMine mine){s.append(mine.isLampLit());}}}}
        for(Zombie z:game.getZombies()){s.append(z.getClass().getName()).append(z.getRow()).append(z.getX()).append(z.getHealth()).append(z.getAnimationPhase());if(z instanceof ConeheadZombie cone){s.append(cone.getArmor());}if(z instanceof PoleVaultingZombie pole){s.append(pole.hasPole()).append(pole.getJumpProgress());}}
        for(Sun sun:game.getSuns()){s.append(sun.getX()).append(sun.getY()).append(sun.getValue());}
        for(Projectile p:game.getProjectiles()){s.append(p.getRow()).append(p.getX());}
        for(LawnMower mower:game.getMowers()){s.append(mower.getX()).append(mower.getState());}
        for(VisualEffect fx:game.getEffects()){s.append(fx.getKind()).append(fx.getX()).append(fx.getRow()).append(fx.getAge());}
        return s.toString();
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

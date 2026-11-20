package pvz.model;

import java.nio.file.*;
import pvz.persistence.GameSaveStore;

/** 通过真实状态机和实际存档检查重复出场、翻页与战斗冻结。 */
public final class CrazyDaveTest {
    private CrazyDaveTest(){ }
    public static void main(String[] args)throws Exception{
        for(DaveDialogue.Scene scene:DaveDialogue.Scene.values()){
            DaveDialogue dialogue=new DaveDialogue(scene);
            check(dialogue.action().equals("enter") && !dialogue.showsBubble(),"进场时尚无气泡");
            dialogue.update(DaveDialogue.ENTER_SECONDS+.01);
            check(dialogue.showsBubble() && dialogue.page()==0,"原进场时长后开始说话");
            dialogue.update(4);check(dialogue.state()==DaveDialogue.State.WAITING && dialogue.action().equals("idle"),"说完回待机，等待玩家");
            for(int i=1;i<DaveDialogue.lines(scene).size();i++){dialogue.next();check(dialogue.page()==i && dialogue.state()==DaveDialogue.State.SPEAKING,"点击立即翻页");}
            dialogue.next();check(dialogue.state()==DaveDialogue.State.LEAVING && !dialogue.showsBubble(),"结束后播放退场");
            dialogue.update(DaveDialogue.LEAVE_SECONDS+.01);check(dialogue.done(),"原退场结束");
        }
        GameModel night=new GameModel(LevelConfig.NINTH,42);check(DaveDialogue.introScene(night)==null,"不会在菜单弹出");
        night.startIntro();check(DaveDialogue.introScene(night)==DaveDialogue.Scene.NIGHT,"首次夜间教学");
        check(night.beginDaveDialogue(DaveDialogue.Scene.NIGHT),"开始教学");
        double intro=night.getIntroTime();night.update(.02);check(night.getIntroTime()==intro,"教学不能消耗关卡时间");
        night.nextDaveLine();night.nextDaveLine();night.updateDaveDialogue(.32);
        Path file=Files.createTempDirectory(Path.of("out"),"dave-save-").resolve("progress.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(night,true);}
        GameModel restored;
        try(GameSaveStore store=new GameSaveStore(file,true)){
            var loaded=store.load().orElseThrow();restored=loaded.model();check(loaded.muted(),"保持静音设置");
        }
        check(restored.getDaveDialogue().page()==1 && restored.getDaveDialogue().age()==.32,"恢复对话当前页和动作位置");
        check(restored.beginDaveDialogue(DaveDialogue.Scene.NIGHT) && restored.getDaveDialogue().page()==1,"再次进入继续当前句");
        restored.skipDaveDialogue();check(restored.hasSeenDave(DaveDialogue.Scene.NIGHT),"跳过记录已读");
        if(restored.getState()==GameState.PAUSED){restored.togglePause();}
        restored.update(.02);check(restored.getIntroTime()>intro,"对话结束继续预览");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(restored,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){check(store.load().orElseThrow().model().hasSeenDave(DaveDialogue.Scene.NIGHT),"已读标记真正写盘");}
        check(restored.beginDaveDialogue(DaveDialogue.Scene.NIGHT) && restored.getDaveDialogue().page()==0,"即使已读，再次进入也从第一句开始");restored.skipDaveDialogue();
        restored.reset();restored.startIntro();check(restored.beginDaveDialogue(DaveDialogue.Scene.NIGHT),"重开同样可以重新出场");restored.skipDaveDialogue();
        restored.start();check(DaveDialogue.levelScene(restored)==DaveDialogue.Scene.NIGHT,"从大厅继续第一关的战斗也识别场景");
        GameModel pool=GameModel.poolSurvival(42);pool.startIntro();check(DaveDialogue.introScene(pool)==DaveDialogue.Scene.POOL,"首日泳池介绍");
        GameModel ordinary=new GameModel(LevelConfig.THIRD,42);ordinary.startIntro();check(DaveDialogue.introScene(ordinary)==null,"常规关不插话");
        ordinary.beginDaveDialogue(DaveDialogue.Scene.BOSS);ordinary.update(.02);check(ordinary.getIntroTime()>0,"小游戏教学不能锁住冒险存档");
        var oldField=GameModel.class.getDeclaredField("seenDaveScenes");oldField.setAccessible(true);oldField.set(ordinary,null);
        ordinary.skipDaveDialogue();check(ordinary.hasSeenDave(DaveDialogue.Scene.BOSS),"旧存档缺少字段时仍可记录");
        GameModel fresh=new GameModel();fresh.beginDaveDialogue(DaveDialogue.Scene.BOWLING);fresh.skipDaveDialogue();
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(fresh,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){
            GameModel loaded=store.load().orElseThrow().model();check(loaded.hasSeenDave(DaveDialogue.Scene.BOWLING),"未开始冒险也能保存小游戏对话");
            check(loaded.beginDaveDialogue(DaveDialogue.Scene.BOWLING),"旧已读存档不会阻止新一局小游戏出场");
        }
        System.out.println("PASS: Dave five scenes, native action timing, immediate advance, frozen battle, skip, real save/resume and old-save compatibility");
    }
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

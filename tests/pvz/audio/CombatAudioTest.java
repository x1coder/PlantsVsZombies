package pvz.audio;
import java.util.concurrent.*;
import javax.sound.sampled.Clip;

/** 带play参数验证真实声卡：密集攻击保留尾音、队列有界、暂停清理旧请求。 */
public final class CombatAudioTest {
    private CombatAudioTest(){ }
    public static void main(String[] args)throws Exception{
        check(CombatSound.group(AudioManager.Cue.SHOOT)==CombatSound.group(AudioManager.Cue.LOB_THROW),"同类吐射/投掷共享预算");check(CombatSound.group(AudioManager.Cue.METAL_HIT)==CombatSound.group(AudioManager.Cue.VEHICLE_HIT1),"金属材质共享预算");
        check(CombatSound.group(AudioManager.Cue.BITE)==CombatSound.group(AudioManager.Cue.BITE_SOFT) && CombatSound.Group.BITE.voices==3,"软咬/普通咬共享三路上限");check(CombatSound.group(AudioManager.Cue.PLANT)==null && CombatSound.group(AudioManager.Cue.POLE_VAULT)==null && CombatSound.group(AudioManager.Cue.COLLECT)==null,"玩家操作不受战斗限频影响");
        if(args.length==0){System.out.println("PASS: material sound families, bite budget and independent player-action channels");return;}
        AudioManager audio=new AudioManager();
        try{
            audio.awaitIdle();check(audio.isAvailable(),"需要真实声卡");audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            audio.playCombat(AudioManager.Cue.HIT);audio.awaitIdle();waitFor(()->audio.activeCombatVoices(AudioManager.Cue.HIT)>0);Clip tail=playingClip(audio,CombatSound.Group.FLESH);int frame=tail.getFramePosition(),before=audio.combatStarts(AudioManager.Cue.HIT);long began=System.nanoTime();
            for(int i=0;i<1000;i++){audio.playCombat(AudioManager.Cue.HIT);}audio.awaitIdle();
            check(audio.combatStarts(AudioManager.Cue.HIT)-before<=1+(System.nanoTime()-began)/75_000_000L,"1000次请求按时间合并而非1000次启动");check(tail.getFramePosition()>=frame,"已有命中尾音不被反复归零");
            Thread.sleep(115);audio.playCombat(AudioManager.Cue.HIT);audio.awaitIdle();check(audio.combatStarts(AudioManager.Cue.HIT)>before,"间隔后仍可播放下一声");check(audio.activeCombatVoices(AudioManager.Cue.HIT)<=4,"身体命中上限四路");
            for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.PLASTIC_HIT,AudioManager.Cue.METAL_HIT,AudioManager.Cue.FIRE_HIT,AudioManager.Cue.KERNEL_HIT,AudioManager.Cue.MELON_HIT,AudioManager.Cue.BUTTER_HIT,AudioManager.Cue.IGNITE}){
                audio.playCombat(cue);audio.awaitIdle();check(audio.combatStarts(cue)>0,"原版材质/弹种线路能启动："+cue);
            }
            audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();check(audio.activeCombatVoices(AudioManager.Cue.HIT)==0,"暂停停止战斗尾音");audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            int bites=audio.biteStarts();audio.playCombat(AudioManager.Cue.BITE_SOFT);audio.awaitIdle();check(audio.biteStarts()==bites+1,"坚果软咬可播放");
            for(int i=0;i<6;i++){Thread.sleep(110);for(int n=0;n<60;n++){audio.playCombat(AudioManager.Cue.BITE);}audio.awaitIdle();check(audio.activeCombatVoices(AudioManager.Cue.BITE)<=3,"多只啃食保持最多三条尾音");}
            var field=AudioManager.class.getDeclaredField("worker");field.setAccessible(true);ExecutorService worker=(ExecutorService)field.get(audio);CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
            worker.execute(()->{entered.countDown();try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException error){Thread.currentThread().interrupt();}});check(entered.await(2,TimeUnit.SECONDS),"阻塞音频测试夹具");
            int starts=audio.combatStarts(AudioManager.Cue.HIT);for(int i=0;i<1000;i++){audio.playCombat(AudioManager.Cue.HIT);audio.playCombat(AudioManager.Cue.KERNEL_HIT);audio.playCombat(AudioManager.Cue.MELON_HIT);}check(audio.pendingCombatGroups()==3,"3000次请求只有三个待播分组");
            audio.setScene(AudioManager.Scene.PAUSED);audio.setScene(AudioManager.Scene.BATTLE);check(audio.pendingCombatGroups()==0,"换场景取消待播声音");release.countDown();audio.awaitIdle();check(audio.combatStarts(AudioManager.Cue.HIT)==starts,"不在恢复后补播暂停前积压的攻击");
            audio.playCombat(AudioManager.Cue.HIT);audio.awaitIdle();check(audio.combatStarts(AudioManager.Cue.HIT)>starts,"恢复后的新攻击正常出声");
            System.out.println("PASS: real material/fire/pult sounds, preserved impact tails, 1000-hit debounce, <=3 bite voices, 3000 requests -> 3 pending groups, pause cancellation and fresh resume");
        }finally{audio.close();audio.awaitIdle();}
    }
    @SuppressWarnings("unchecked")
    private static Clip playingClip(AudioManager audio,CombatSound.Group group)throws Exception{var field=AudioManager.class.getDeclaredField("effects");field.setAccessible(true);var effects=(java.util.Map<AudioManager.Cue,java.util.List<Clip>>)field.get(audio);for(var entry:effects.entrySet()){if(CombatSound.group(entry.getKey())==group){for(Clip clip:entry.getValue()){if(clip.isRunning()){return clip;}}}}throw new AssertionError("未找到正在播放的尾音");}
    private static void waitFor(java.util.function.BooleanSupplier condition)throws Exception{for(int i=0;i<100 && !condition.getAsBoolean();i++){Thread.sleep(10);}check(condition.getAsBoolean(),"声卡线路启动超时");}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

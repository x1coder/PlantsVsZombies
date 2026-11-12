package pvz.audio;
import javax.sound.sampled.AudioSystem;
/** 特殊僵尸使用原声；摇盒旋律全场共用，并随暂停/静音正确停止。 */
public final class SurvivalFifteenAudioTest {
    private SurvivalFifteenAudioTest(){ }
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"garglift","gargthump","gargswing","gargdeath","impthrow","impthrow2","jackpop","jacksurprise","jacksurprise2","jackloop"}){
            var url=SurvivalFifteenAudioTest.class.getResource("/audio/"+name+".wav");check(url!=null,"原声资源 "+name);try(var in=AudioSystem.getAudioInputStream(url)){check(in.getFrameLength()>100 && in.getFormat().getSampleSizeInBits()==16,"JDK直接解码 "+name);}
        }
        if(args.length>0 && args[0].equals("play")){try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();check(audio.isAvailable(),"本机声卡可用");audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.GARG_LIFT,AudioManager.Cue.GARG_THUMP,AudioManager.Cue.GARG_SWING,AudioManager.Cue.GARG_DEATH,AudioManager.Cue.IMP_THROW,AudioManager.Cue.JACK_POP,AudioManager.Cue.JACK_SURPRISE}){
                audio.playCombat(cue);audio.awaitIdle();waitFor(()->familyPlaying(audio,cue));check(familyPlaying(audio,cue),"真实播放线路 "+cue);Thread.sleep(160);
            }
            audio.setJackLoop(true);audio.setJackLoop(true);audio.awaitIdle();waitFor(()->audio.activeVoices(AudioManager.Cue.JACK_LOOP)==1);check(audio.activeVoices(AudioManager.Cue.JACK_LOOP)==1,"多只小丑只共享一条旋律");
            audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();check(audio.activeVoices(AudioManager.Cue.JACK_LOOP)==0,"暂停停止摇盒");audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP));check(audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP),"恢复摇盒");
            audio.setMuted(true);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP),"静音摇盒");audio.setMuted(false);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP));check(audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP),"取消静音");audio.setJackLoop(false);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.JACK_LOOP),"最后一只开盒/死亡后停止旋律");
        }}
        System.out.println("PASS: ten original giant/imp/jack PCM cues"+(args.length>0?", actual effect lines and single shared box melody pause/resume/mute/stop":" decoded by JDK"));
    }
    private static boolean familyPlaying(AudioManager audio,AudioManager.Cue cue){return audio.isEffectPlaying(cue) || cue==AudioManager.Cue.IMP_THROW && audio.isEffectPlaying(AudioManager.Cue.IMP_THROW2) || cue==AudioManager.Cue.JACK_SURPRISE && audio.isEffectPlaying(AudioManager.Cue.JACK_SURPRISE2);}
    private static void waitFor(java.util.function.BooleanSupplier condition)throws Exception{for(int i=0;i<80 && !condition.getAsBoolean();i++){Thread.sleep(10);}}
    private static void check(boolean b,String text){if(!b){throw new AssertionError(text);}}
}

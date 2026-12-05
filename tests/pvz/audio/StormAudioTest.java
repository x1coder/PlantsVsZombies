package pvz.audio;

/** 本机声卡检查：无战斗BGM、原版雨声循环、并发雷声，以及静音/退出不串音。 */
public final class StormAudioTest {
    private StormAudioTest(){ }
    public static void main(String[] args)throws Exception{
        try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();if(!audio.isAvailable()){System.out.println("SKIP: no audio device; PCM decode is covered by AudioManagerTest");return;}
            audio.setScene(AudioManager.Scene.COLUMN);audio.awaitIdle();Thread.sleep(100);check(audio.isMusicPlaying(),"先启动其他关卡BGM");
            audio.setScene(AudioManager.Scene.STORM);audio.awaitIdle();Thread.sleep(100);
            check(!audio.isMusicPlaying() && audio.isEffectPlaying(AudioManager.Cue.RAIN),"4-10不混BGM，只循环雨声");
            audio.playDaveSpeech(AudioManager.Cue.DAVE_SHORT1);audio.awaitIdle();Thread.sleep(50);
            check(audio.isEffectPlaying(AudioManager.Cue.DAVE_SHORT1) && !audio.isMusicPlaying(),"4-10戴夫语音不引入大厅音乐");audio.stopDaveSpeech();
            for(int i=0;i<2;i++){audio.play(AudioManager.Cue.THUNDER);}audio.awaitIdle();Thread.sleep(50);
            check(audio.activeVoices(AudioManager.Cue.THUNDER)==2,"双闪雷声保留各自尾音");
            audio.setMuted(true);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.RAIN),"静音停止雨声");
            audio.setMuted(false);audio.awaitIdle();Thread.sleep(50);check(audio.isEffectPlaying(AudioManager.Cue.RAIN),"解除静音恢复雨声");
            audio.setScene(AudioManager.Scene.MENU);audio.awaitIdle();Thread.sleep(50);
            check(!audio.isEffectPlaying(AudioManager.Cue.RAIN) && !audio.isEffectPlaying(AudioManager.Cue.THUNDER),"返回菜单不带雨声和雷声");
            audio.play(AudioManager.Cue.THUNDER);audio.awaitIdle();Thread.sleep(50);
            check(!audio.isEffectPlaying(AudioManager.Cue.THUNDER),"离开暴风雨后，过期雷声事件不能补播");
        }
        System.out.println("PASS: real device storm rain loop/no BGM/double thunder/mute/menu transition");
    }
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

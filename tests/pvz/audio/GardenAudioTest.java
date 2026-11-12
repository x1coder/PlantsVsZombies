package pvz.audio;
import javax.sound.sampled.AudioSystem;
/** 舞王原dancer声与伴舞原gravestone_rumble，避免误用土豆出土声。 */
public final class GardenAudioTest {
    private GardenAudioTest(){ }
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"dancer","dancerrise","shroomgrow"}){try(var in=AudioSystem.getAudioInputStream(GardenAudioTest.class.getResource("/audio/"+name+".wav"))){check(in.getFormat().getSampleSizeInBits()==16 && in.getFrameLength()>10000,"原声PCM解码");}}
        if(args.length>0){try(AudioManager audio=new AudioManager()){audio.awaitIdle();check(audio.isAvailable(),"声卡可用");audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();for(var cue:new AudioManager.Cue[]{AudioManager.Cue.DANCER,AudioManager.Cue.DANCER_RISE,AudioManager.Cue.SHROOM_GROW}){audio.playCombat(cue);audio.awaitIdle();for(int i=0;i<80 && !audio.isEffectPlaying(cue);i++){Thread.sleep(10);}check(audio.isEffectPlaying(cue),"实际原声线路 "+cue);}audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.DANCER) && !audio.isEffectPlaying(AudioManager.Cue.DANCER_RISE),"暂停停止新战斗原声");}}
        System.out.println("PASS: native dancer/gravestone-rumble/sun-shroom-growth PCM"+(args.length>0?", actual combat lines and pause":""));
    }
    private static void check(boolean v,String text){if(!v){throw new AssertionError(text);}}
}

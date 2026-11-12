package pvz.audio;
import javax.sound.sampled.AudioSystem;
/** 独立检查三段新增原声与真正的游戏战斗音效线路。 */
public final class PurpleAudioTest {
    private PurpleAudioTest(){ }
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"cobload","coblaunch","cobboom"}){
            var url=PurpleAudioTest.class.getResource("/audio/"+name+".wav");check(url!=null,"Missing "+name);
            try(var audio=AudioSystem.getAudioInputStream(url)){check(audio.getFormat().getSampleSizeInBits()==16 && audio.getFrameLength()>10000,"PCM original cue "+name);}
        }
        if(args.length>0 && args[0].equals("play")){
            try(AudioManager audio=new AudioManager()){
                for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.COB_LOAD,AudioManager.Cue.COB_LAUNCH,AudioManager.Cue.COB_BOOM}){
                    audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();audio.playCombat(cue);audio.awaitIdle();
                    for(int i=0;i<60 && !audio.isEffectPlaying(cue);i++){Thread.sleep(10);}
                    check(audio.isEffectPlaying(cue),"Real combat audio line "+cue);audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();
                }
            }System.out.println("PASS: original shoop/coblaunch/doomshroom PCM and actual load/launch/impact combat audio lines");
        }else{System.out.println("PASS: three original purple-upgrade PCM cues decoded with JDK");}
    }
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

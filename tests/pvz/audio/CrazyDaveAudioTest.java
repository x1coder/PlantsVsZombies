package pvz.audio;

import java.util.Properties;
import java.util.List;
import javax.sound.sampled.*;

/** 对比实际PCM时长；play参数另外检查系统播放线路和快速翻页。 */
public final class CrazyDaveAudioTest {
    private CrazyDaveAudioTest(){ }
    public static void main(String[] args)throws Exception{
        Properties times=new Properties();try(var input=CrazyDaveAudioTest.class.getResourceAsStream("/audio/dave.properties")){times.load(input);}
        int count=0;
        for(AudioManager.Cue cue:AudioManager.Cue.values()){
            if(!cue.name().startsWith("DAVE_")){continue;}count++;
            var field=AudioManager.Cue.class.getDeclaredField("file");field.setAccessible(true);String file=(String)field.get(cue);
            var url=CrazyDaveAudioTest.class.getResource("/audio/"+file+".wav");check(url!=null,"原声缺失");
            try(var stream=AudioSystem.getAudioInputStream(url)){
                double duration=stream.getFrameLength()/stream.getFormat().getFrameRate();
                check(stream.getFormat().getEncoding()==AudioFormat.Encoding.PCM_SIGNED && Math.abs(duration-Double.parseDouble(times.getProperty(file+".seconds")))<.001,"原声时长与说话配置一致");
            }
        }
        check(count==10,"长短语音与摇头喊声均完整");
        System.out.println("PASS: 10 native Dave PCM voices and exact duration metadata");
        if(args.length==0 || !args[0].equals("play")){return;}
        try(AudioManager audio=new AudioManager(AudioManager.Scene.MENU,false)){
            audio.awaitIdle();check(audio.isAvailable(),"本机音频线路可用");
            audio.playDaveSpeech(AudioManager.Cue.DAVE_LONG1);audio.awaitIdle();check(audio.isEffectPlaying(AudioManager.Cue.DAVE_LONG1),"真实声卡播放原声");
            audio.playDaveSpeech(AudioManager.Cue.DAVE_LONG2);audio.playDaveSpeech(AudioManager.Cue.DAVE_EXTRA1);audio.playDaveSpeech(AudioManager.Cue.DAVE_CRAZY);audio.awaitIdle();
            check(audio.isEffectPlaying(AudioManager.Cue.DAVE_CRAZY),"连点后最新一条仍会响");
            for(var cue:List.of(AudioManager.Cue.DAVE_LONG1,AudioManager.Cue.DAVE_LONG2,AudioManager.Cue.DAVE_EXTRA1)){check(!audio.isEffectPlaying(cue),"不会和旧句叠音");}
            audio.stopDaveSpeech();audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.DAVE_CRAZY),"跳过立即停声");
            audio.setMuted(true);audio.playDaveSpeech(AudioManager.Cue.DAVE_SHORT1);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.DAVE_SHORT1),"静音有效");
            audio.setMuted(false);audio.playDaveSpeech(AudioManager.Cue.DAVE_LONG3);audio.awaitIdle();audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();check(!audio.isEffectPlaying(AudioManager.Cue.DAVE_LONG3),"不会带到战斗");
        }
        System.out.println("PASS: native audio playback, rapid next-page replacement, skip/mute and scene cleanup");
    }
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

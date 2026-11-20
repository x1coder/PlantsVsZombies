package pvz.audio;

import javax.sound.sampled.*;
import java.security.MessageDigest;
import java.util.Arrays;

/** 确保新地图实际播放独立屋顶曲，且不用外部音频解码库。 */
public final class RoofSurvivalAudioTest {
    private RoofSurvivalAudioTest(){ }
    public static void main(String[] args)throws Exception{
        var url=RoofSurvivalAudioTest.class.getResource("/audio/roof_music.wav");
        check(url!=null,"屋顶原曲存在");
        try(var stream=AudioSystem.getAudioInputStream(url)){
            check(stream.getFormat().getEncoding()==AudioFormat.Encoding.PCM_SIGNED,"JDK直接解码");
            double length=stream.getFrameLength()/stream.getFormat().getFrameRate();
            check(length>107 && length<109,"Graze the Roof完整原生循环");
        }
        for(String other:new String[]{"battle","pool","column_music"}){
            check(!Arrays.equals(digest("roof_music"),digest(other)),"与其他地图曲区分");
        }
        System.out.println("PASS: original roof music, 108s native loop, JDK PCM decoding, distinct lawn/pool/column tracks");
        if(args.length==0 || !args[0].equals("play")){return;}
        try(AudioManager audio=new AudioManager(AudioManager.Scene.ROOF,false)){
            playing(audio);check(audio.isAvailable() && audio.isMusicPlaying(),"本机播放屋顶曲");
            audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();check(!audio.isMusicPlaying(),"暂停停止音乐");
            audio.setScene(AudioManager.Scene.ROOF);playing(audio);check(audio.isMusicPlaying(),"继续屋顶曲");
            audio.setMuted(true);audio.awaitIdle();check(!audio.isMusicPlaying(),"静音");
            audio.setMuted(false);playing(audio);check(audio.isMusicPlaying(),"解除静音");
            audio.setScene(AudioManager.Scene.MENU);playing(audio);check(audio.isMusicPlaying(),"返回大厅音乐");
        }
        System.out.println("PASS: native roof music playback, pause/resume, mute and lobby return");
    }
    private static void playing(AudioManager audio)throws Exception{audio.awaitIdle();for(int i=0;i<200 && !audio.isMusicPlaying();i++){Thread.sleep(10);}}
    private static byte[] digest(String name)throws Exception{try(var in=RoofSurvivalAudioTest.class.getResourceAsStream("/audio/"+name+".wav")){check(in!=null,"对照音轨存在");return MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

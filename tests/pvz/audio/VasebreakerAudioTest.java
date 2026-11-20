package pvz.audio;

import javax.sound.sampled.*;
import java.security.MessageDigest;

public final class VasebreakerAudioTest {
    private VasebreakerAudioTest(){ }
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"vase_music","vase_breaking","swing"}){
            var url=VasebreakerAudioTest.class.getResource("/audio/"+name+".wav");check(url!=null,"原声音频存在");
            try(var stream=AudioSystem.getAudioInputStream(url)){check(stream.getFormat().getEncoding()==AudioFormat.Encoding.PCM_SIGNED && stream.getFrameLength()>100,"纯JDK解码");
                if(name.equals("vase_music")){check(stream.getFrameLength()/stream.getFormat().getFrameRate()>90,"完整Cerebrawl段落");}}
        }
        check(!java.util.Arrays.equals(digest("vase_music"),digest("night")) && !java.util.Arrays.equals(digest("vase_breaking"),digest("bonk")),"砸罐子曲不是普通夜间音乐，碎裂声不同于敲击声");
        System.out.println("PASS: original Cerebrawl, vase_breaking and swing PCM, separate music/effects and JDK decoding");
        if(args.length==0 || !args[0].equals("play")){return;}
        try(AudioManager audio=new AudioManager(AudioManager.Scene.VASE,false)){
            audio.awaitIdle();for(int i=0;i<200 && !audio.isMusicPlaying();i++){Thread.sleep(10);}check(audio.isAvailable() && audio.isMusicPlaying(),"本机播放Cerebrawl");
            audio.play(AudioManager.Cue.VASE_SWING);audio.play(AudioManager.Cue.BONK);audio.play(AudioManager.Cue.VASE_BREAK);audio.play(AudioManager.Cue.VASE_BREAK);audio.awaitIdle();
            check(audio.isEffectPlaying(AudioManager.Cue.VASE_SWING) && audio.isEffectPlaying(AudioManager.Cue.VASE_BREAK),"真实播放挥锤和碎裂声");
            var field=AudioManager.class.getDeclaredField("effects");field.setAccessible(true);
            @SuppressWarnings("unchecked") var effects=(java.util.Map<AudioManager.Cue,java.util.List<Clip>>)field.get(audio);
            check(effects.get(AudioManager.Cue.VASE_BREAK).stream().filter(Clip::isRunning).count()>=2,"连续开罐保留多路声尾");
            audio.setMuted(true);audio.awaitIdle();check(!audio.isMusicPlaying() && !audio.isEffectPlaying(AudioManager.Cue.VASE_BREAK),"静音停止音乐和声效");
            audio.setMuted(false);audio.setScene(AudioManager.Scene.MENU);audio.awaitIdle();check(audio.isMusicPlaying(),"离开小游戏恢复大厅音乐");
        }
        System.out.println("PASS: native music/effect playback, rapid shatter polyphony, mute and clean menu return");
    }
    private static byte[] digest(String name)throws Exception{try(var in=VasebreakerAudioTest.class.getResourceAsStream("/audio/"+name+".wav")){return MessageDigest.getInstance("SHA-256").digest(in.readAllBytes());}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

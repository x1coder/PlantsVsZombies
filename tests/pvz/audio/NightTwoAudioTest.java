package pvz.audio;
import java.util.*;
import javax.sound.sampled.*;

/** 验证真正的夜间音乐线路、暂停续播及孢子声；不把文件名相同当作曲目正确。 */
public final class NightTwoAudioTest {
    private NightTwoAudioTest(){ }
    public static void main(String[] args)throws Exception{
        byte[] day;try(var in=NightTwoAudioTest.class.getResourceAsStream("/audio/battle.wav")){day=in.readAllBytes();}
        byte[] night;try(var in=NightTwoAudioTest.class.getResourceAsStream("/audio/night.wav")){night=in.readAllBytes();}
        check(!Arrays.equals(day,night),"昼夜音乐不能共用一份音频");
        try(var in=AudioSystem.getAudioInputStream(NightTwoAudioTest.class.getResource("/audio/night.wav"))){double duration=in.getFrameLength()/in.getFormat().getFrameRate();check(in.getFormat().getSampleSizeInBits()==16 && in.getFormat().getChannels()==2 && duration>111 && duration<113,"Moongrains原模块0x30至0x4B段、16位立体声PCM");}
        try(var in=AudioSystem.getAudioInputStream(NightTwoAudioTest.class.getResource("/audio/puff.wav"))){check(in.getFrameLength()>1000,"孢子原声可解码");}
        for(String sound:new String[]{"fume","gloom_pulse","coffee","wakeup","gravebusterchomp","gravestone_rumble"}){
            try(var in=AudioSystem.getAudioInputStream(NightTwoAudioTest.class.getResource("/audio/"+sound+".wav"))){
                check(in.getFrameLength()>1000 && in.getFormat().getSampleSizeInBits()==16,sound+"原声可解码");
            }
        }
        if(args.length>0){try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();check(audio.isAvailable(),"本机声音线路");audio.setScene(AudioManager.Scene.NIGHT);audio.awaitIdle();waitFor(audio::isMusicPlaying);check(audio.isMusicPlaying(),"夜间音乐实际播放");
            var field=AudioManager.class.getDeclaredField("music");field.setAccessible(true);@SuppressWarnings("unchecked") Map<AudioManager.Scene,Clip> clips=(Map<AudioManager.Scene,Clip>)field.get(audio);Clip track=clips.get(AudioManager.Scene.NIGHT);check(track.getFrameLength()>44100*110 && !clips.get(AudioManager.Scene.BATTLE).isRunning(),"实际线路为夜间曲，白天曲已停止");
            Thread.sleep(80);audio.setScene(AudioManager.Scene.PAUSED);audio.awaitIdle();long at=track.getLongFramePosition();check(!track.isRunning(),"暂停停住音乐");audio.setScene(AudioManager.Scene.NIGHT);audio.awaitIdle();waitFor(track::isRunning);check(track.isRunning() && track.getLongFramePosition()>=at,"继续不重头播放");
            audio.playCombat(AudioManager.Cue.PUFF);audio.awaitIdle();for(int i=0;i<50 && !audio.isEffectPlaying(AudioManager.Cue.PUFF);i++){Thread.sleep(5);}check(audio.isEffectPlaying(AudioManager.Cue.PUFF),"puff独立战斗线路");
            for(AudioManager.Cue cue:List.of(AudioManager.Cue.FUME,AudioManager.Cue.GLOOM_HIT,AudioManager.Cue.COFFEE,AudioManager.Cue.WAKEUP,AudioManager.Cue.GRAVE_CHOMP,AudioManager.Cue.GRAVE_RUMBLE)){
                audio.playCombat(cue);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(cue));check(audio.isEffectPlaying(cue),"原声实际播放："+cue);
            }
            Thread.sleep(270);
            int pulsesBefore=audio.combatStarts(AudioManager.Cue.GLOOM_HIT);
            for(int i=0;i<4;i++){
                audio.playCombat(AudioManager.Cue.GLOOM_HIT);
                audio.awaitIdle();
                Thread.sleep(100);
            }
            check(audio.combatStarts(AudioManager.Cue.GLOOM_HIT)==pulsesBefore+4,"短喷声可连续播放四次");
        }}
        System.out.println("PASS: original module Moongrains PCM distinct from daytime, original puff/fume/coffee/wakeup/grave cues"+(args.length>0?", actual night route/pause/resume/no overlapping day music":""));
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
    private static void waitFor(java.util.function.BooleanSupplier condition)throws InterruptedException{for(int i=0;i<150 && !condition.getAsBoolean();i++){Thread.sleep(10);}}
}

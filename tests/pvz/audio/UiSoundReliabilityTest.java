package pvz.audio;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.Clip;

/** 声卡替身记录真实 start/stop 顺序：换菜单、暂停与快速点击不能吞界面声音。 */
public final class UiSoundReliabilityTest {
    private UiSoundReliabilityTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.audio.disabled","true");
        try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();var clips=new EnumMap<AudioManager.Cue,List<Voice>>(AudioManager.Cue.class);
            @SuppressWarnings("unchecked") var effects=(Map<AudioManager.Cue,List<Clip>>)field(audio,"effects");
            for(var cue:new AudioManager.Cue[]{AudioManager.Cue.CLICK,AudioManager.Cue.GRAVE,AudioManager.Cue.PAUSE,AudioManager.Cue.SELECT,AudioManager.Cue.WIN}){
                List<Voice> voices=new ArrayList<>();List<Clip> pool=new ArrayList<>();for(int i=0;i<8;i++){Voice voice=new Voice();voices.add(voice);pool.add(voice.proxy());}clips.put(cue,voices);effects.put(cue,pool);
            }
            ExecutorService worker=(ExecutorService)field(audio,"worker");CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
            worker.execute(()->{entered.countDown();try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
            check(entered.await(2,TimeUnit.SECONDS),"音频队列夹具启动");
            for(int i=0;i<6;i++){audio.play(AudioManager.Cue.GRAVE);audio.play(AudioManager.Cue.CLICK);}
            audio.setScene(AudioManager.Scene.PAUSED);release.countDown();audio.awaitIdle();
            for(var cue:new AudioManager.Cue[]{AudioManager.Cue.GRAVE,AudioManager.Cue.CLICK}){
                check(clips.get(cue).stream().mapToInt(v->v.starts).sum()==6,"连续点击全部出声："+cue);
                check(clips.get(cue).stream().filter(v->v.running).count()==6,"暂停切换保留界面尾音："+cue);
            }
            audio.play(AudioManager.Cue.SELECT);audio.setScene(AudioManager.Scene.STOPPED);audio.awaitIdle();check(clips.get(AudioManager.Cue.SELECT).get(0).running,"停止战斗不吞掉菜单点击");
            audio.play(AudioManager.Cue.WIN);audio.awaitIdle();check(clips.get(AudioManager.Cue.WIN).get(0).running,"停背景后可完整播放胜利音效");
            audio.setScene(AudioManager.Scene.MENU);audio.awaitIdle();check(!clips.get(AudioManager.Cue.WIN).get(0).running,"离开结果页停止胜利尾音");
        }
        System.out.println("PASS: every rapid grave/menu click starts, pause/stop preserves UI tails, result victory and leaving-result cancellation");
    }
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static final class Voice implements InvocationHandler {
        int starts;boolean running;
        Clip proxy(){return (Clip)Proxy.newProxyInstance(Clip.class.getClassLoader(),new Class<?>[]{Clip.class},this);}
        @Override public Object invoke(Object proxy,Method method,Object[] args){return switch(method.getName()){
            case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];case "start"->{starts++;running=true;yield null;}case "stop","close"->{running=false;yield null;}
            case "isRunning","isActive","isOpen"->running;
            default->{Class<?> type=method.getReturnType();if(type==boolean.class){yield false;}if(type==int.class){yield 0;}if(type==long.class){yield 0L;}if(type==float.class){yield 0f;}if(type==double.class){yield 0d;}yield null;}
        };}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

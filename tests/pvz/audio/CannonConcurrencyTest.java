package pvz.audio;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.Clip;

/** 不依赖声卡也验证每次实际start和独立尾音；play参数另测本机声音线路。 */
public final class CannonConcurrencyTest {
    private CannonConcurrencyTest() { }
    public static void main(String[] args)throws Exception {
        boolean real=args.length>0 && args[0].equals("play");
        if(!real){System.setProperty("pvz.audio.disabled","true");}
        try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();List<Voice> recorded=new ArrayList<>();
            if(!real){
                @SuppressWarnings("unchecked") Map<AudioManager.Cue,List<Clip>> effects=(Map<AudioManager.Cue,List<Clip>>)field(audio,"effects");
                for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.COB_LOAD,AudioManager.Cue.COB_LAUNCH,AudioManager.Cue.COB_BOOM}){
                    List<Clip> clips=new ArrayList<>();for(int i=0;i<24;i++){Voice voice=new Voice();recorded.add(voice);clips.add(voice.proxy());}effects.put(cue,clips);
                }
            }else{check(audio.isAvailable(),"需要可用声卡");}
            audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            for(int i=0;i<20;i++){audio.playCombat(AudioManager.Cue.COB_BOOM);}
            for(int i=0;i<4;i++){audio.playCombat(AudioManager.Cue.COB_LOAD);audio.playCombat(AudioManager.Cue.COB_LAUNCH);}
            audio.awaitIdle();
            check(audio.cannonStarts(AudioManager.Cue.COB_BOOM)==20 && audio.cannonStarts(AudioManager.Cue.COB_LOAD)==4 && audio.cannonStarts(AudioManager.Cue.COB_LAUNCH)==4,"20次爆炸和独立装填/发射均启动："+audio.cannonStarts(AudioManager.Cue.COB_BOOM)+"/"+audio.cannonStarts(AudioManager.Cue.COB_LOAD)+"/"+audio.cannonStarts(AudioManager.Cue.COB_LAUNCH));
            if(!real){check(recorded.stream().filter(v->v.starts>0).count()==28 && recorded.stream().noneMatch(v->v.interrupted>0),"每次使用独立声道，不截掉上一发尾音");}
            else{check(audio.activeVoices(AudioManager.Cue.COB_BOOM)>=2,"真实声卡同时有多条爆炸尾音");}
            ExecutorService worker=(ExecutorService)field(audio,"worker");CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
            worker.execute(()->{entered.countDown();try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});check(entered.await(2,TimeUnit.SECONDS),"阻塞工作线程夹具");
            int before=audio.cannonStarts(AudioManager.Cue.COB_BOOM);for(int i=0;i<6;i++){audio.playCombat(AudioManager.Cue.COB_BOOM);}audio.setScene(AudioManager.Scene.PAUSED);audio.setScene(AudioManager.Scene.BATTLE);release.countDown();audio.awaitIdle();
            check(audio.cannonStarts(AudioManager.Cue.COB_BOOM)==before,"暂停/恢复后不补播之前排队的炮声");
            audio.playCombat(AudioManager.Cue.COB_BOOM);audio.awaitIdle();check(audio.cannonStarts(AudioManager.Cue.COB_BOOM)==before+1,"恢复后的新爆炸可以播放");
        }
        System.out.println("PASS: 20 cannon impacts start independently, load/launch do not overwrite booms, independent tails, pause generation cancels old requests"+(real?", actual sound device":" with recording Clip fixture"));
    }
    private static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static final class Voice implements InvocationHandler {
        boolean running;int starts,interrupted;
        Clip proxy(){return (Clip)Proxy.newProxyInstance(Clip.class.getClassLoader(),new Class<?>[]{Clip.class},this);}
        @Override public Object invoke(Object proxy,Method method,Object[] args){return switch(method.getName()){
            case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];case "toString"->"RecordingClip";
            case "start"->{starts++;running=true;yield null;}
            case "stop"->{if(running){interrupted++;}running=false;yield null;}
            case "close"->{running=false;yield null;}
            case "isRunning","isActive","isOpen"->running;
            case "getMicrosecondLength"->2_000_000L;
            default->{Class<?> type=method.getReturnType();if(type==boolean.class){yield Boolean.FALSE;}if(type==int.class){yield Integer.valueOf(0);}if(type==long.class){yield Long.valueOf(0);}if(type==float.class){yield Float.valueOf(0);}if(type==double.class){yield Double.valueOf(0);}yield null;}
        };}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

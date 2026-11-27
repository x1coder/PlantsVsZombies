package pvz.audio;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.Clip;
import pvz.model.*;

/** 从真实收集事件走到声道 start；模拟声卡延迟上报、连续点击、暂停和静音。 */
public final class SunCollectionConcurrencyTest {
    private SunCollectionConcurrencyTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.audio.disabled","true");
        try(AudioManager audio=new AudioManager()){
            audio.awaitIdle();var voices=new ArrayList<Voice>();var clips=new ArrayList<Clip>();
            for(int i=0;i<32;i++){Voice voice=new Voice();voices.add(voice);clips.add(voice.proxy());}
            @SuppressWarnings("unchecked") Map<AudioManager.Cue,List<Clip>> effects=(Map<AudioManager.Cue,List<Clip>>)field(audio,"effects");effects.put(AudioManager.Cue.COLLECT,clips);
            audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            GameModel game=GameModel.survival(42);game.start();game.drainEvents();int before=game.getSunshine();
            for(int i=0;i<32;i++){game.addPlantSun(new Sunflower(2,4));}
            while(!game.getSuns().isEmpty()){Sun sun=game.getSuns().get(game.getSuns().size()-1);check(game.collectSun(sun.getX(),sun.getY()),"每次收集成功");}
            List<GameEvent> events=game.drainEvents();check(events.size()==32 && events.stream().allMatch(e->e==GameEvent.COLLECT),"同一帧收集事件完整保留");
            check(game.getSunshine()==before+800,"只结算真实收集的32份阳光");
            for(GameEvent event:events){audio.playCombat(AudioManager.Cue.COLLECT);}audio.awaitIdle();
            check(starts(voices)==32 && voices.stream().allMatch(v->v.starts==1 && v.interrupted==0),"声卡状态尚未上报时仍使用32条独立声道");
            check(!game.collectSun(-999,-999) && game.drainEvents().isEmpty(),"空点不产生收集音效");
            // 轮到第一条声道时它仍在播，而第三号已播放完；应找到真正空闲的声道。
            for(Voice voice:voices){voice.visible=true;}Thread.sleep(250);voices.get(3).running=false;
            audio.playCombat(AudioManager.Cue.COLLECT);audio.awaitIdle();check(voices.get(3).starts==2 && voices.stream().allMatch(v->v.interrupted==0),"优先空闲声道，不按轮转截断仍在播放的声音");
            Thread.sleep(250);for(Voice voice:voices){voice.running=false;}
            ExecutorService worker=(ExecutorService)field(audio,"worker");CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
            worker.execute(()->{entered.countDown();try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});check(entered.await(2,TimeUnit.SECONDS),"音频队列夹具启动");
            int accepted=starts(voices);for(int i=0;i<6;i++){audio.playCombat(AudioManager.Cue.COLLECT);}audio.setScene(AudioManager.Scene.PAUSED);release.countDown();audio.awaitIdle();
            check(starts(voices)==accepted+6 && voices.stream().filter(v->v.running).count()==6,"暂停切换不丢已接受的收集声，也不截断尾音");
            audio.setMuted(true);audio.awaitIdle();check(voices.stream().noneMatch(v->v.running),"静音立即停止包括收集在内的界面声音");
            int muted=starts(voices);audio.playCombat(AudioManager.Cue.COLLECT);audio.awaitIdle();check(starts(voices)==muted,"静音期间不启动新声音");
            audio.setMuted(false);audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();
            int burst=starts(voices);for(int i=0;i<80;i++){audio.playCombat(AudioManager.Cue.COLLECT);}audio.awaitIdle();
            check(starts(voices)==burst+80 && effects.get(AudioManager.Cue.COLLECT).size()==32,"极端请求仍逐次启动，声道数量保持有界");
        }
        System.out.println("PASS: 32 real sun collections -> 32 independent starts despite delayed mixer flags, idle-first reuse, six pending clicks survive pause, mute stops UI tails, 80 requests keep a bounded pool");
    }
    private static int starts(List<Voice> voices){return voices.stream().mapToInt(v->v.starts).sum();}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static final class Voice implements InvocationHandler {
        int starts,interrupted;boolean running,visible;
        Clip proxy(){return (Clip)Proxy.newProxyInstance(Clip.class.getClassLoader(),new Class<?>[]{Clip.class},this);}
        @Override public Object invoke(Object proxy,Method method,Object[] args){return switch(method.getName()){
            case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];case "start"->{starts++;running=true;yield null;}
            case "stop"->{if(running){interrupted++;}running=false;yield null;}case "close"->{running=false;yield null;}
            case "isRunning","isActive"->running && visible;case "isOpen"->true;case "getMicrosecondLength"->200_000L;
            default->{Class<?> type=method.getReturnType();if(type==boolean.class){yield false;}if(type==int.class){yield 0;}if(type==long.class){yield 0L;}if(type==float.class){yield 0f;}if(type==double.class){yield 0d;}yield null;}
        };}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

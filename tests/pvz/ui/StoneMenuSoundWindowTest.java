package pvz.ui;

import java.lang.reflect.*;
import java.util.*;
import javax.sound.sampled.Clip;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 真实大厅入口连同导航回调一起执行，防止石碑声后面再叠普通按钮声。 */
public final class StoneMenuSoundWindowTest {
    private StoneMenuSoundWindowTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.audio.disabled","true");System.setProperty("pvz.save.disabled","true");GameFrame[] ref={null};var starts=Collections.synchronizedList(new ArrayList<AudioManager.Cue>());
        try{
            SwingUtilities.invokeAndWait(()->{ref[0]=new GameFrame();ref[0].setVisible(true);});GameFrame frame=ref[0];AudioManager audio=(AudioManager)field(frame,"audio");call(audio,"awaitIdle");
            @SuppressWarnings("unchecked") Map<AudioManager.Cue,List<Clip>> effects=(Map<AudioManager.Cue,List<Clip>>)field(audio,"effects");
            for(var cue:new AudioManager.Cue[]{AudioManager.Cue.GRAVE,AudioManager.Cue.CLICK,AudioManager.Cue.DEFEAT,AudioManager.Cue.MINE_ARM}){
                var voices=new ArrayList<Clip>();for(int i=0;i<8;i++){voices.add(voice(cue,starts));}effects.put(cue,voices);
            }
            for(String entry:new String[]{"通关后选关","解谜模式","生存模式","冒险模式"}){
                SwingUtilities.invokeAndWait(()->{try{call(frame,"closePuzzle");if(entry.equals("冒险模式")){((GameModel)field(frame,"adventureModel")).start();}}catch(Exception e){throw new IllegalStateException(e);}});call(audio,"awaitIdle");starts.clear();
                SwingUtilities.invokeAndWait(()->button(frame,entry).doClick(0));call(audio,"awaitIdle");
                check(starts.equals(List.of(AudioManager.Cue.GRAVE)),"石碑只启动一次原石碑音效："+entry+"/"+starts);
                if(entry.equals("冒险模式")){SwingUtilities.invokeAndWait(()->{try{call(frame,"returnToMenu");}catch(Exception e){throw new IllegalStateException(e);}});}
            }
            SwingUtilities.invokeAndWait(()->{try{call(frame,"closePuzzle");}catch(Exception e){throw new IllegalStateException(e);}});call(audio,"awaitIdle");starts.clear();
            SwingUtilities.invokeAndWait(()->button(frame,"片尾动画").doClick(0));call(audio,"awaitIdle");check(starts.equals(List.of(AudioManager.Cue.CLICK)),"钥匙物件沿用普通按钮声，不播放石碑声");
        }finally{if(ref[0]!=null){SwingUtilities.invokeAndWait(()->ref[0].dispose());}}
        System.out.println("PASS: real lobby adventure/locked-level/puzzle/survival actions play only original grave sound; credits key plays normal click");
    }
    private static Clip voice(AudioManager.Cue cue,List<AudioManager.Cue> starts){return (Clip)Proxy.newProxyInstance(Clip.class.getClassLoader(),new Class<?>[]{Clip.class},(proxy,method,args)->{
        if(method.getName().equals("start")){starts.add(cue);return null;}if(method.getName().equals("hashCode")){return System.identityHashCode(proxy);}if(method.getName().equals("equals")){return proxy==args[0];}
        Class<?> type=method.getReturnType();if(type==boolean.class){return false;}if(type==int.class){return 0;}if(type==long.class){return 0L;}if(type==float.class){return 0f;}if(type==double.class){return 0d;}return null;
    });}
    private static JButton button(java.awt.Container parent,String text){for(var child:parent.getComponents()){if(child instanceof JButton b && b.getText().equals(text)){return b;}if(child instanceof java.awt.Container c){JButton b=button(c,text);if(b!=null){return b;}}}return null;}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void call(Object owner,String name)throws Exception{var m=owner.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(owner);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

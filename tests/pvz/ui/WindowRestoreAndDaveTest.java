package pvz.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import javax.swing.*;
import pvz.model.*;

/** 给窗口真实移动后等待原生事件，再测试各入口的全屏还原及已通关戴夫重放。 */
public final class WindowRestoreAndDaveTest {
    private WindowRestoreAndDaveTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");GameFrame[] ref={null};
        try{
            edt(()->{ref[0]=new GameFrame();ref[0].setVisible(true);ref[0].setBounds(137,83,1080,720);});settle();
            GameFrame frame=ref[0];Rectangle[] original={null};edt(()->original[0]=frame.getBounds());
            for(String entry:new String[]{"lobby","enterIZombie","enterVase","enterBowling"}){
                edt(()->{try{if(!entry.equals("lobby")){call(frame,"choosePuzzle");call(frame,entry);CrazyDaveOverlay overlay=(CrazyDaveOverlay)frame.getGlassPane();if(overlay.active()){overlay.skip();}}key(frame,"F1");}catch(Exception e){throw new IllegalStateException(e);}});settle();
                edt(()->check(frame.isFullscreen(),"F1进入全屏："+entry));edt(()->key(frame,"F11"));settle();
                edt(()->check(!frame.isFullscreen() && frame.getBounds().equals(original[0]),"恢复移动前的位置和大小："+entry));
            }
            edt(()->{frame.toggleFullscreen();frame.toggleFullscreen();frame.toggleFullscreen();frame.toggleFullscreen();});settle();
            edt(()->check(frame.getBounds().equals(original[0]) && !frame.isFullscreen(),"快速切换不会被旧的延迟任务移到左上角"));
            edt(()->frame.setExtendedState(JFrame.MAXIMIZED_BOTH));settle();
            edt(()->{check(frame.isFullscreen(),"系统方框进入全屏");frame.toggleFullscreen();});settle();
            edt(()->check(frame.getBounds().equals(original[0]),"系统最大化后还原原位置"));
            edt(()->{
                try{
                    call(frame,"choosePuzzle");GameModel owner=(GameModel)field(frame,"adventureModel");owner.completeVasebreaker();
                    for(int i=0;i<2;i++){
                        call(frame,"enterVase");CrazyDaveOverlay overlay=(CrazyDaveOverlay)frame.getGlassPane();check(overlay.active() && owner.getDaveDialogue().scene()==DaveDialogue.Scene.VASE,"已通关砸罐子再次进入仍有戴夫");overlay.skip();
                        VasePanel panel=(VasePanel)field(frame,"vasePanel");panel.pause();((JButton)field(panel,"retry")).doClick(0);check(overlay.active(),"重新开始仍有戴夫");overlay.skip();call(frame,"choosePuzzle");
                    }
                }catch(Exception e){throw new IllegalStateException(e);}
            });
        }finally{if(ref[0]!=null){edt(()->ref[0].dispose());}}
        System.out.println("PASS: moved-window F1/F11 restoration in four screens, rapid toggles/native maximize, completed vase entry/retry Dave replay");
    }
    private static void settle()throws Exception{Thread.sleep(250);edt(()->{});Thread.sleep(100);edt(()->{});}
    private static void edt(Runnable task)throws Exception{SwingUtilities.invokeAndWait(task);}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void call(Object owner,String name)throws Exception{var m=owner.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(owner);}
    private static void key(GameFrame frame,String key){var root=frame.getRootPane();Object name=root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key));root.getActionMap().get(name).actionPerformed(new ActionEvent(frame,0,key));}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

package pvz.ui;

import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;

/** 实际窗口验证四个入口、游戏键隔离、小游戏计时器和全屏切换。 */
public final class CrazyDaveWindowTest {
    private CrazyDaveWindowTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        GameFrame[] ref={null};
        try{
            SwingUtilities.invokeAndWait(()->{
                GameFrame frame=new GameFrame();ref[0]=frame;
                try{frame.setVisible(true);verify(frame);prepareKeyboard(frame);}catch(Exception error){throw new IllegalStateException(error);}
            });
            // 测试环境的系统键盘注入不可用；向真实焦点组件提交Swing按键事件。
            Thread.sleep(160);SwingUtilities.invokeAndWait(()->{});
            SwingUtilities.invokeAndWait(()->check(ref[0].getGlassPane().isFocusOwner(),"对话实际取得键盘焦点"));
            press(ref[0],java.awt.event.KeyEvent.VK_ENTER);
            SwingUtilities.invokeAndWait(()->check(((CrazyDaveOverlay)ref[0].getGlassPane()).owner().getDaveDialogue().showsBubble(),"Enter继续，而非点击背后的按钮"));
            SwingUtilities.invokeAndWait(()->{ref[0].toggleFullscreen();ref[0].toggleFullscreen();});Thread.sleep(160);SwingUtilities.invokeAndWait(()->{});
            SwingUtilities.invokeAndWait(()->check(ref[0].getGlassPane().isFocusOwner(),"全屏往返仍持有焦点"));
            press(ref[0],java.awt.event.KeyEvent.VK_TAB);press(ref[0],java.awt.event.KeyEvent.VK_SPACE);
            SwingUtilities.invokeAndWait(()->check(((CrazyDaveOverlay)ref[0].getGlassPane()).owner().getDaveDialogue().page()==1,"Tab不会移到背景，空格继续下一页"));
            press(ref[0],java.awt.event.KeyEvent.VK_ESCAPE);
            SwingUtilities.invokeAndWait(()->check(!ref[0].getGlassPane().isVisible(),"Esc跳过"));
        }finally{if(ref[0]!=null){SwingUtilities.invokeAndWait(ref[0]::dispose);}}
        System.out.println("PASS: Dave repeats at night/pool first-stage entry, bowling/boss entry and retry buttons/R; no refresh/pause retrigger, fullscreen focus and keyboard routing");
    }
    private static void press(GameFrame frame,int key)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var focus=java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            check(focus==frame.getGlassPane(),"按键发送给当前对话焦点");
            for(int id:new int[]{java.awt.event.KeyEvent.KEY_PRESSED,java.awt.event.KeyEvent.KEY_RELEASED}){
                java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().postEvent(new java.awt.event.KeyEvent(focus,id,System.currentTimeMillis(),0,key,java.awt.event.KeyEvent.CHAR_UNDEFINED));
            }
        });
        SwingUtilities.invokeAndWait(()->{});
    }
    private static void prepareKeyboard(GameFrame frame)throws Exception{
        call(frame,"returnToMenu");GameModel adventure=(GameModel)get(frame,"adventureModel");
        adventure.reset();call(frame,"enterGame");
    }
    private static void verify(GameFrame frame)throws Exception{
        GameModel adventure=(GameModel)get(frame,"adventureModel");set(adventure,"level",LevelConfig.NINTH);adventure.reset();
        call(frame,"enterGame");CrazyDaveOverlay overlay=(CrazyDaveOverlay)frame.getGlassPane();
        check(overlay.active() && overlay.owner().getDaveDialogue().scene()==DaveDialogue.Scene.NIGHT,"夜间入口触发");
        key(frame,"SPACE");check(adventure.getDaveDialogue().showsBubble(),"空格直接继续");
        key(frame,"R");check(adventure.getDaveDialogue().showsBubble(),"R不能误重开");
        frame.toggleFullscreen();check(overlay.active(),"全屏不会丢对话");frame.toggleFullscreen();
        BufferedImage shot=new BufferedImage(frame.getRootPane().getWidth(),frame.getRootPane().getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=shot.createGraphics();frame.getRootPane().paint(g);g.dispose();ImageIO.write(shot,"png",Path.of("out/dave-real-window.png").toFile());
        key(frame,"ESCAPE");check(!overlay.active() && adventure.hasSeenDave(DaveDialogue.Scene.NIGHT),"Esc结束并记住已读");
        for(int i=0;i<3;i++){call(frame,"refresh");}check(!overlay.active(),"同一次进入不会因刷新反复弹出");
        call(frame,"restart");check(overlay.active(),"夜间第一关重开会再次出场");overlay.skip();call(frame,"returnToMenu");
        call(frame,"enterGame");check(overlay.active(),"大厅重新进入夜间第一关会再次出场");overlay.skip();
        pvz.CampaignModelTest.finishIntro(adventure);call(frame,"returnToMenu");call(frame,"enterGame");
        check(overlay.active() && adventure.getState()==GameState.RUNNING,"继续第一关的中途战斗也会出场");overlay.skip();
        call(frame,"togglePause");call(frame,"togglePause");check(!overlay.active(),"局内暂停和继续不会反复出场");call(frame,"returnToMenu");
        call(frame,"choosePuzzle");call(frame,"enterBowling");check(overlay.active(),"保龄球入口触发");
        BowlingPanel bowling=(BowlingPanel)get(frame,"bowlingPanel");check((Boolean)get(bowling,"storySuspended"),"保龄球计时停下");
        key(frame,"ESCAPE");check(!(Boolean)get(bowling,"storySuspended"),"教学结束恢复保龄球");
        bowling.togglePause();((JButton)get(bowling,"retry")).doClick(0);check(overlay.active() && (Boolean)get(bowling,"storySuspended"),"保龄球再玩一次也出场并停住关卡");overlay.skip();
        key(frame,"R");check(overlay.active(),"保龄球按R重开也出场");overlay.skip();
        call(frame,"choosePuzzle");call(frame,"enterBowling");check(overlay.active(),"再次从解谜菜单进入保龄球仍出场");overlay.skip();
        call(frame,"choosePuzzle");var roof=GameFrame.class.getDeclaredMethod("enterRoof",boolean.class);roof.setAccessible(true);roof.invoke(frame,true);
        check(overlay.active() && overlay.owner().getDaveDialogue().scene()==DaveDialogue.Scene.BOSS,"僵王战前触发");
        ColumnPanel column=(ColumnPanel)get(frame,"columnPanel");check((Boolean)get(column,"storySuspended"),"僵王预览停下");
        overlay.skip();check(!(Boolean)get(column,"storySuspended"),"僵王预览恢复");
        column.pause();((JButton)get(column,"retry")).doClick(0);check(overlay.active() && (Boolean)get(column,"storySuspended"),"僵王再玩一次也出场");overlay.skip();
        key(frame,"R");check(overlay.active(),"僵王按R重开也出场");overlay.skip();
        call(frame,"choosePuzzle");roof.invoke(frame,true);check(overlay.active(),"再次从菜单进入僵王战仍出场");overlay.skip();
        call(frame,"choosePuzzle");roof.invoke(frame,false);check(!overlay.active(),"普通排山倒海不插入戴夫");
        call(frame,"choosePuzzle");call(frame,"closePuzzle");
        var pool=GameFrame.class.getDeclaredMethod("enterSurvival",boolean.class);pool.setAccessible(true);pool.invoke(frame,true);
        check(overlay.active() && overlay.owner().isPool(),"首日泳池介绍");overlay.skip();call(frame,"returnToMenu");
        pool.invoke(frame,true);check(overlay.active(),"再次进入泳池第一关会出场");overlay.skip();
        GameModel poolGame=(GameModel)get(frame,"model");poolGame.reset();set(poolGame,"survivalRound",2);poolGame.startIntro();call(frame,"returnToMenu");
        pool.invoke(frame,true);check(!overlay.active(),"泳池第二关不出场");
    }
    private static void key(GameFrame frame,String key){
        var root=frame.getRootPane();Object name=root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key));
        root.getActionMap().get(name).actionPerformed(new ActionEvent(frame,0,key));
    }
    private static Object get(Object object,String name)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}
    private static void set(Object object,String name,Object value)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);}
    private static void call(Object object,String name)throws Exception{var method=object.getClass().getDeclaredMethod(name);method.setAccessible(true);method.invoke(object);}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

package pvz.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;

/** 实际系统窗口：原生最大化方框、五个小游戏的公共F11、状态和布局保持。 */
public final class NewPuzzleWindowTest {
    private NewPuzzleWindowTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");AtomicReference<GameFrame> ref=new AtomicReference<>();
        try{
            SwingUtilities.invokeAndWait(()->{GameFrame f=new GameFrame();ref.set(f);f.setVisible(true);});
            Thread.sleep(300);AtomicReference<Rectangle> bounds=new AtomicReference<>();
            SwingUtilities.invokeAndWait(()->{GameFrame f=ref.get();bounds.set(f.getBounds());check(f.isResizable(),"系统最大化方框已启用");f.setExtendedState(JFrame.MAXIMIZED_BOTH);});
            for(int i=0;i<30;i++){Thread.sleep(100);AtomicReference<Boolean> full=new AtomicReference<>();SwingUtilities.invokeAndWait(()->full.set(ref.get().isFullscreen()));if(full.get()){break;}}
            SwingUtilities.invokeAndWait(()->{
                GameFrame f=ref.get();check(f.isFullscreen() && f.isUndecorated(),"点击系统最大化同样进入无边框全屏");f.toggleFullscreen();check(f.getBounds().equals(bounds.get()),"最大化退出后恢复原位置大小");
                try{verifyPuzzles(f);}catch(Exception e){throw new IllegalStateException(e);}
            });
            System.out.println("PASS: native Windows maximize square enters shared fullscreen; all six puzzles retain model/state/layout, F11 restores window, correct basic/advanced vases, I-Zombie paused controls and six visible menu entries");
        }finally{SwingUtilities.invokeAndWait(()->{if(ref.get()!=null){ref.get().dispose();}});}
    }
    private static void verifyPuzzles(GameFrame f)throws Exception{
        for(String name:new String[]{"坚果保龄球","排山倒海","僵王博士","砸罐子","进阶砸罐子","我是僵尸"}){
            var choose=GameFrame.class.getDeclaredMethod("choosePuzzle");choose.setAccessible(true);choose.invoke(f);button(f,name).doClick(0);
            var daveField=GameFrame.class.getDeclaredField("daveOverlay");daveField.setAccessible(true);CrazyDaveOverlay dave=(CrazyDaveOverlay)daveField.get(f);if(dave.active()){dave.skip();}
            String panelName=name.equals("我是僵尸")?"iZombiePanel":name.contains("砸罐子")?"vasePanel":name.equals("坚果保龄球")?"bowlingPanel":"columnPanel";
            var p=GameFrame.class.getDeclaredField(panelName);p.setAccessible(true);Object panel=p.get(f);var stop=panel.getClass().getDeclaredMethod("stop");stop.setAccessible(true);stop.invoke(panel);
            var m=panel.getClass().getDeclaredField(name.equals("坚果保龄球")?"model":"game");m.setAccessible(true);Object original=m.get(panel);Rectangle old=f.getBounds();
            if(name.contains("砸罐子")){check(((pvz.model.GameModel)original).getVaseChallenge().isAdvanced()==name.equals("进阶砸罐子"),"菜单进入正确砸罐子版本");}
            if(name.equals("进阶砸罐子")){((VasePanel)panel).start();stop.invoke(panel);check(((pvz.model.GameModel)m.get(panel)).getVaseChallenge().isAdvanced(),"进阶重玩仍为进阶");original=m.get(panel);}
            f.getRootPane().getActionMap().get("fullscreen").actionPerformed(new ActionEvent(f,0,"F11"));
            check(f.isFullscreen() && f.getBounds().equals(f.getGraphicsConfiguration().getBounds()),name+"占满显示器");check(m.get(panel)==original,name+"切换不丢战场");
            f.toggleFullscreen();check(f.getBounds().equals(old) && !f.isUndecorated(),name+"还原窗口");
            if(panel instanceof IZombiePanel z){
                check(find(f,c->c instanceof JButton b && b.isShowing() && b.getText().equals("全屏 F11"))==null,"战斗上方不再额外放全屏按钮");
                z.pause();check(button(f,"全屏 F11").isShowing(),"暂停菜单保留全屏入口");z.pause();
                BufferedImage image=new BufferedImage(f.getWidth(),f.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();f.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/current-review/i-zombie-window.png").toFile());
            }
        }
    }
    private static JButton button(Container root,String text){var b=(JButton)find(root,c->c instanceof JButton k && k.isShowing() && k.getText().equals(text));check(b!=null,"缺少按钮："+text);return b;}
    private static Component find(Container root,java.util.function.Predicate<Component> match){for(Component c:root.getComponents()){if(match.test(c)){return c;}if(c instanceof Container nested){Component hit=find(nested,match);if(hit!=null){return hit;}}}return null;}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

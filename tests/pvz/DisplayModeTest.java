package pvz;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.atomic.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;
import pvz.ui.*;

/** 实测异步加载期间EDT响应，以及同一局窗口/全屏往返和缩放鼠标输入。 */
public final class DisplayModeTest {
    private DisplayModeTest() { }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        AtomicReference<GameFrame> frame=new AtomicReference<>();AtomicInteger beats=new AtomicInteger();AtomicReference<Timer> heartbeat=new AtomicReference<>();
        long started=System.nanoTime();
        try{
            SwingUtilities.invokeAndWait(()->{Timer t=new Timer(20,e->beats.incrementAndGet());heartbeat.set(t);t.start();GameFrame.launch();});
            for(int i=0;i<400 && frame.get()==null;i++){
                SwingUtilities.invokeAndWait(()->{for(Frame candidate:Frame.getFrames()){if(candidate instanceof GameFrame game && game.isShowing()){frame.set(game);}}});
                if(frame.get()==null){Thread.sleep(100);}
            }
            check(frame.get()!=null && beats.get()>20,"加载期间EDT必须持续响应，最终显示真实游戏窗口");
            SwingUtilities.invokeAndWait(()->{heartbeat.get().stop();try{verify(frame.get());}catch(Exception e){throw new IllegalStateException(e);}});
            GameModel model=model(frame.get());double before=model.getElapsed();Thread.sleep(140);
            SwingUtilities.invokeAndWait(()->check(model.getElapsed()>before,"切换窗口不能关闭游戏计时器"));
            System.out.printf(java.util.Locale.ROOT,"PASS: async loading EDT heartbeat %d, launch %.2fs, fullscreen/window round trips preserve battle, aspect fit, scaled planting, timer alive%n",beats.get(),(System.nanoTime()-started)/1e9);
        } finally{
            SwingUtilities.invokeAndWait(()->{if(heartbeat.get()!=null){heartbeat.get().stop();}for(Frame window:Frame.getFrames()){if(window.isDisplayable()){window.dispose();}}});
        }
    }
    private static void verify(GameFrame frame)throws Exception{
        long enter=System.nanoTime();button(frame,"冒险模式").doClick(0);
        System.out.printf(java.util.Locale.ROOT,"PERF adventure press callback %.2f ms%n",(System.nanoTime()-enter)/1e6);
        GameModel game=model(frame);CampaignModelTest.finishIntro(game);game.plantPeashooter(2,1);
        for(int i=0;i<220;i++){game.update(.02);for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}}
        GamePanel panel=(GamePanel)find(frame,c->c instanceof GamePanel);Plant original=game.getPlant(2,1);Rectangle bounds=frame.getBounds();double elapsed=game.getElapsed();
        for(int i=0;i<2;i++){
            frame.getRootPane().getActionMap().get("fullscreen").actionPerformed(new ActionEvent(frame,0,"F11"));
            check(frame.isFullscreen() && frame.isUndecorated() && frame.getBounds().equals(frame.getGraphicsConfiguration().getBounds()),"只有无边框全屏状态");
            check(model(frame)==game && game.getElapsed()==elapsed && game.getPlant(2,1)==original,"切换不重建战场、重放预览或改时间");
            check(Math.abs(panel.getWidth()/(double)panel.getHeight()-1160.0/680)<.01,"全屏按原比例显示，角色不拉伸");
            if(i==0){
                click(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+30);click(panel,GamePanel.lawnViewX(235),GamePanel.lawnViewY(205));
                check(game.getPlant(2,2) instanceof Peashooter,"全屏种植坐标正确");capture(frame,"sixth-fullscreen.png");
            }
            frame.toggleFullscreen();check(!frame.isFullscreen() && !frame.isUndecorated() && frame.getBounds().equals(bounds),"恢复原窗口大小和位置");
        }
        capture(frame,"sixth-window-restored.png");
    }
    private static void capture(GameFrame frame,String file)throws Exception{BufferedImage im=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=im.createGraphics();frame.paintAll(g);g.dispose();ImageIO.write(im,"png",new File("out",file));}
    private static void click(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)(x*p.getWidth()/1160.0),(int)(y*p.getHeight()/680.0),1,false,MouseEvent.BUTTON1));}
    private static GameModel model(GameFrame f){try{var field=GameFrame.class.getDeclaredField("model");field.setAccessible(true);return (GameModel)field.get(f);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private static JButton button(Container c,String text){Component b=find(c,x->x instanceof JButton j && j.getText().equals(text) && j.isShowing());if(b==null){throw new AssertionError(text);}return (JButton)b;}
    private static Component find(Container root,java.util.function.Predicate<Component> p){for(Component c:root.getComponents()){if(p.test(c)){return c;}if(c instanceof Container child){Component found=find(child,p);if(found!=null){return found;}}}return null;}
    private static void check(boolean v,String m){if(!v){throw new AssertionError(m);}}
}

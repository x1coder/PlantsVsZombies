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
        AtomicLong latest=new AtomicLong(started),largestGap=new AtomicLong();
        try{
            SwingUtilities.invokeAndWait(()->{Timer t=new Timer(20,e->{
                long now=System.nanoTime();
                largestGap.accumulateAndGet(now-latest.getAndSet(now),Math::max);
                beats.incrementAndGet();
            });heartbeat.set(t);t.start();GameFrame.launch();});
            Frame title=findTitleWindow();
            String suffix=Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"";
            SwingUtilities.invokeAndWait(()->{
                JButton start=startButton(title);
                check(start!=null && !start.isEnabled() && !start.isShowing(),"准备期间显示标题界面并锁定开始");
                start.dispatchEvent(new MouseEvent(start,MouseEvent.MOUSE_PRESSED,0,0,1,1,1,false,MouseEvent.BUTTON1));
                check(title.isShowing(),"加载期间点击不能跳过开场");
            });
            AtomicBoolean ready=new AtomicBoolean();
            for(int i=0;i<600 && !ready.get();i++){
                SwingUtilities.invokeAndWait(()->ready.set(startButton(title).isShowing()));
                if(!ready.get()){Thread.sleep(100);}
            }
            check(ready.get() && beats.get()>20,"开场加载期间EDT持续响应，准备好后显示开始");
            double launchGap=largestGap.get()/1e6;
            Thread.sleep(710);
            SwingUtilities.invokeAndWait(()->{
                check(title.isShowing() && java.util.Arrays.stream(Frame.getFrames()).noneMatch(w->w instanceof GameFrame && w.isShowing()),
                        "完成加载后等待玩家点击");
                JButton start=startButton(title);
                try{capture(title,"title-ready"+suffix+".png");}catch(Exception e){throw new IllegalStateException(e);}
                if(Boolean.getBoolean("pvz.assets.disabled")){
                    JComponent panel=(JComponent)((JFrame)title).getContentPane();
                    Object binding=panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke("released ENTER"));
                    panel.getActionMap().get(binding).actionPerformed(new ActionEvent(panel,0,"enter"));
                }else{
                    start.dispatchEvent(new MouseEvent(start,MouseEvent.MOUSE_PRESSED,0,0,start.getWidth()/2,start.getHeight()/2,1,false,MouseEvent.BUTTON1));
                }
            });
            for(int i=0;i<400 && frame.get()==null;i++){
                SwingUtilities.invokeAndWait(()->{for(Frame candidate:Frame.getFrames()){if(candidate instanceof GameFrame game && game.isShowing()){frame.set(game);}}});
                if(frame.get()==null){Thread.sleep(100);}
            }
            check(frame.get()!=null,"点击开始后显示主菜单");
            GameFrame window=frame.get();
            SwingUtilities.invokeAndWait(()->check(!button(window,"冒险模式").isEnabled() && model(window).getState()==GameState.READY,
                    "石碑在入场期间只展示，尚未启动冒险"));
            Thread.sleep(220);
            SwingUtilities.invokeAndWait(()->captureUnchecked(window,"menu-opening"+suffix+".png"));
            await(()->button(window,"冒险模式").isEnabled(),"石碑入场后启用冒险按钮");
            SwingUtilities.invokeAndWait(()->{
                long press=System.nanoTime();
                button(window,"冒险模式").doClick(0);
                check(model(window).getState()==GameState.READY && !button(window,"生存模式").isEnabled(),"僵尸手动画期间战场保持待机");
                window.getRootPane().getActionMap().get("toggle").actionPerformed(new ActionEvent(window,0,"SPACE"));
                check(model(window).getState()==GameState.READY,"连按不能提前跳入战场");
                System.out.printf(java.util.Locale.ROOT,"PERF adventure press %.2f ms%n",(System.nanoTime()-press)/1e6);
            });
            Thread.sleep(850);
            SwingUtilities.invokeAndWait(()->captureUnchecked(window,"adventure-opening"+suffix+".png"));
            await(()->model(window).getState()==GameState.INTRO,"冒险开场结束后再启动关卡预览");
            SwingUtilities.invokeAndWait(()->{heartbeat.get().stop();try{verify(frame.get());}catch(Exception e){throw new IllegalStateException(e);}});
            GameModel model=model(frame.get());double before=model.getElapsed();Thread.sleep(140);
            SwingUtilities.invokeAndWait(()->check(model.getElapsed()>before,"切换窗口不能关闭游戏计时器"));
            System.out.printf(java.util.Locale.ROOT,"PASS: title (%s), layered menu opening, guarded hand transition, async EDT heartbeat %d, worst startup gap %.2f ms, window/fullscreen and scaled planting%n",suffix.isEmpty()?"assets":"fallback",beats.get(),launchGap);
        } finally{
            SwingUtilities.invokeAndWait(()->{if(heartbeat.get()!=null){heartbeat.get().stop();}for(Frame window:Frame.getFrames()){if(window.isDisplayable()){window.dispose();}}});
        }
    }
    private static void verify(GameFrame frame)throws Exception{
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
    private static Frame findTitleWindow()throws Exception{
        AtomicReference<Frame> shown=new AtomicReference<>();
        SwingUtilities.invokeAndWait(()->{
            for(Frame frame:Frame.getFrames()){if("pvz.title".equals(frame.getName()) && frame.isShowing()){shown.set(frame);}}
        });
        check(shown.get()!=null,"启动先显示标题窗口");
        return shown.get();
    }
    private static JButton startButton(Frame title){
        return (JButton)find(title,c->c instanceof JButton b && b.getText().equals("点击开始！"));
    }
    private static void await(java.util.function.BooleanSupplier condition,String error)throws Exception{
        AtomicBoolean ready=new AtomicBoolean();
        for(int i=0;i<120 && !ready.get();i++){
            SwingUtilities.invokeAndWait(()->ready.set(condition.getAsBoolean()));
            if(!ready.get()){Thread.sleep(50);}
        }
        check(ready.get(),error);
    }
    private static void captureUnchecked(Frame frame,String filename){
        try{capture(frame,filename);}catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    private static void capture(Frame frame,String file)throws java.io.IOException{BufferedImage im=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=im.createGraphics();frame.paintAll(g);g.dispose();ImageIO.write(im,"png",new File("out",file));}
    private static void click(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)(x*p.getWidth()/1160.0),(int)(y*p.getHeight()/680.0),1,false,MouseEvent.BUTTON1));}
    private static GameModel model(GameFrame f){try{var field=GameFrame.class.getDeclaredField("model");field.setAccessible(true);return (GameModel)field.get(f);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private static JButton button(Container c,String text){Component b=find(c,x->x instanceof JButton j && j.getText().equals(text) && j.isShowing());if(b==null){throw new AssertionError(text);}return (JButton)b;}
    private static Component find(Container root,java.util.function.Predicate<Component> p){for(Component c:root.getComponents()){if(p.test(c)){return c;}if(c instanceof Container child){Component found=find(child,p);if(found!=null){return found;}}}return null;}
    private static void check(boolean v,String m){if(!v){throw new AssertionError(m);}}
}

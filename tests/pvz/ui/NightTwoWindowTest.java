package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 实际窗口进入夜间2-2、读取真实音乐路由、暂停/续播、零阳光卡片的鼠标种植。 */
public final class NightTwoWindowTest {
    private NightTwoWindowTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");GameAssets assets=new GameAssets();assets.prepareGameplay();AtomicReference<GameFrame> ref=new AtomicReference<>();
        try{
            SwingUtilities.invokeAndWait(()->{try{
                GameFrame frame=new GameFrame(assets);ref.set(frame);frame.setVisible(true);GameModel game=(GameModel)field(frame,"model");
                var level=GameModel.class.getDeclaredField("level");level.setAccessible(true);level.set(game,LevelConfig.TENTH);game.reset();button(frame,"冒险模式").doClick(0);pvz.CampaignModelTest.finishIntro(game);refresh(frame);
            }catch(Exception e){throw new IllegalStateException(e);}});
            GameFrame frame=ref.get();
            AudioManager audio=(AudioManager)field(frame,"audio");
            verifyMusic(audio, AudioManager.Scene.NIGHT);
            SwingUtilities.invokeAndWait(()->button(frame,"菜单").doClick(0));
            verifyMusic(audio, AudioManager.Scene.PAUSED);
            SwingUtilities.invokeAndWait(()->button(frame,"继续游戏").doClick(0));
            verifyMusic(audio, AudioManager.Scene.NIGHT);
            SwingUtilities.invokeAndWait(()->{try{
                GamePanel panel=(GamePanel)field(frame,"gamePanel");GameModel game=(GameModel)field(frame,"model");int sun=game.getSunshine();tap(panel,GamePanel.CARD_X+2*GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+20);tap(panel,GamePanel.lawnViewX(423),GamePanel.lawnViewY(205));check(game.getPlant(2,4) instanceof PuffShroom && game.getSunshine()==sun,"实际点击种下零阳光小喷菇");
                BufferedImage shot=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=shot.createGraphics();frame.paintAll(g);g.dispose();ImageIO.write(shot,"png",Path.of("out/night2-live-window.png").toFile());
            }catch(Exception e){throw new IllegalStateException(e);}});
            System.out.println("PASS: real 2-2 Swing window, routed Moongrains with pause/continue, actual free puff packet placement, no player save changes");
        }finally{if(ref.get()!=null){SwingUtilities.invokeAndWait(()->ref.get().dispose());}}
    }
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void refresh(GameFrame f)throws Exception{var m=GameFrame.class.getDeclaredMethod("refresh");m.setAccessible(true);m.invoke(f);}
    private static void await(AudioManager audio)throws Exception{var m=AudioManager.class.getDeclaredMethod("awaitIdle");m.setAccessible(true);m.invoke(audio);}
    private static void verifyMusic(AudioManager audio, AudioManager.Scene expected) throws Exception {
        await(audio);
        check(field(audio,"requestedScene")==expected, "音乐场景应为 " + expected);
        if (Boolean.getBoolean("pvz.audio.disabled")) {
            check(!audio.isMusicPlaying() && !audio.isAvailable(), "禁用音频时不打开声卡");
        } else {
            boolean wanted = expected == AudioManager.Scene.NIGHT;
            playing(audio, wanted);
            check(audio.isAvailable() && audio.isMusicPlaying() == wanted, "实际夜间音乐播放状态");
        }
    }
    private static void playing(AudioManager audio,boolean wanted)throws InterruptedException{for(int i=0;i<150 && audio.isMusicPlaying()!=wanted;i++){Thread.sleep(10);}}
    private static JButton button(Container parent,String text){for(Component c:parent.getComponents()){if(c instanceof JButton b && b.isShowing() && text.equals(b.getText())){return b;}if(c instanceof Container child){JButton found=find(child,text);if(found!=null){return found;}}}throw new AssertionError("button "+text);}
    private static JButton find(Container parent,String text){for(Component c:parent.getComponents()){if(c instanceof JButton b && b.isShowing() && text.equals(b.getText())){return b;}if(c instanceof Container child){JButton b=find(child,text);if(b!=null){return b;}}}return null;}
    private static void tap(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*p.getWidth()/1160.0),(int)Math.round(y*p.getHeight()/680.0),1,false,1));}
    private static void check(boolean v,String text){if(!v){throw new AssertionError(text);}}
}

package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.*;

/** 计时器延迟不能丢游戏时间；屏幕尺寸缓存不能让暂停、DPI或换关画面失效。 */
public final class CombatRenderTest {
    private CombatRenderTest(){ }
    public static void main(String[] args)throws Exception{
        FrameClock renderClock=new FrameClock();
        renderClock.advance(0,true);
        check(renderClock.advance(16_000_000,true)==0 && renderClock.renderFraction()==.8,"16ms 画面之间可插值");
        check(renderClock.advance(32_000_000,true)==1 && renderClock.renderFraction()==.6,"绘制加快仍保留20ms规则步长");
        FrameClock clock=new FrameClock();check(clock.advance(0,true)==0,"首次建立时钟");check(clock.advance(20_000_000,true)==1,"20ms一步");check(clock.advance(80_000_000,true)==3,"Timer合并的60ms仍更新三小步");check(clock.advance(100_000_000,false)==0 && clock.advance(2_000_000_000L,false)==0,"暂停不累计欠账");check(clock.advance(2_020_000_000L,true)==1,"继续不突然补跑");check(clock.advance(5_000_000_000L,true)==6 && clock.advance(5_020_000_000L,true)==1,"长时间拖窗限6步，后面不持续追赶");
        GameAssets assets=new GameAssets();assets.prepareGameplay();GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();game.addZombie(new NormalZombie(2,600));game.plantPeashooter(2,0);game.togglePause();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        BufferedImage first=paint(panel,1);Object cached=cache(panel);check(cached!=null,"生成逻辑尺寸背景");BufferedImage again=paint(panel,1);check(cache(panel)==cached && same(first,again),"暂停重复画面一致并复用背景");
        panel.setSize(1740,1020);BufferedImage scaled=paint(panel,1);
        var surfaceField=GamePanel.class.getDeclaredField("battleSurface");surfaceField.setAccessible(true);
        BattleSurface buffer=(BattleSurface)surfaceField.get(panel);
        var imageField=BattleSurface.class.getDeclaredField("image");imageField.setAccessible(true);
        BufferedImage surface=(BufferedImage)imageField.get(buffer);
        var headerField=GamePanel.class.getDeclaredField("deviceScenery");headerField.setAccessible(true);
        BufferedImage header=(BufferedImage)headerField.get(panel);
        check(header.getWidth()==1740 && header.getHeight()<=Math.ceil((GamePanel.BANK_HEIGHT+4)*1.5),"高清层仅缓存顶栏");
        check(cache(panel)==cached && surface.getWidth()==1160 && surface.getHeight()==680,"150%沿用基准战场缓存");
        check(same(scaled,paint(panel,1)),"放大后暂停帧像素一致");
        panel.setSize(1160,680);check(same(first,paint(panel,1)),"尺寸往返后角色位置、画面不改变");
        check(paint(panel,2).getWidth()==2320 && imageField.get(buffer)==surface,"系统DPI沿用同一逻辑战场缓冲");
        GameModel one=new GameModel(LevelConfig.FIRST,42L);one.start();panel.setModel(one);
        check(!same(first,paint(panel,1)) && cache(panel)==cached,"换关刷新画面并复用同尺寸缓存");
        System.out.println("PASS: merged timer and lag bound, logical-size battle buffer at 150%/2x DPI, native-size HUD, stable paused image and level switch");
    }
    private static Object cache(GamePanel panel)throws Exception{var field=GamePanel.class.getDeclaredField("scenery");field.setAccessible(true);return field.get(panel);}
    private static BufferedImage paint(GamePanel panel,int dpi){BufferedImage image=new BufferedImage(panel.getWidth()*dpi,panel.getHeight()*dpi,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.scale(dpi,dpi);panel.paint(g);g.dispose();return image;}
    private static boolean same(BufferedImage a,BufferedImage b){int w=a.getWidth(),h=a.getHeight();return java.util.Arrays.equals(a.getRGB(0,0,w,h,null,0,w),b.getRGB(0,0,w,h,null,0,w));}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import pvz.model.*;

/** 验证真正的跨帧缓存复用、动态画面、地图失效，以及原图直接采样的清晰度。 */
public final class RenderingCacheTest {
    private RenderingCacheTest(){ }
    public static void main(String[] args)throws Exception {
        GameAssets assets=new GameAssets();assets.prepareGameplay();GameModel game=GameModel.poolSurvival(42);game.start();game.addZombie(new NormalZombie(0,430));
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);BufferedImage image=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);
        paint(panel,image);Object background=field(field(panel,"poolBackdrop"),"displayRaster");check(background!=null,"高清背景缓存已生成");
        int[] first=pixels(image).clone();for(int i=0;i<12;i++){paint(panel,image);check(field(field(panel,"poolBackdrop"),"displayRaster")==background,"原尺寸战场与高清顶部交替时不能重新分配大图");}
        check(Arrays.equals(first,pixels(image)),"静态画面在缓存命中前后完全一致");
        for(int i=0;i<16;i++){game.update(.02);paint(panel,image);check(field(field(panel,"poolBackdrop"),"displayRaster")==background,"角色移动不使静态背景缓存失效");}
        check(!Arrays.equals(first,pixels(image)),"优化后角色仍逐帧运动");
        panel.setSize(1160,680);paint(panel,new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB));check(field(field(panel,"poolBackdrop"),"displayRaster")==background,"回到原尺寸直接使用底图，不覆盖高清缓存");
        panel.setSize(1740,1020);paint(panel,image);check(field(field(panel,"poolBackdrop"),"displayRaster")==background,"再次全屏复用原高清缓存");
        int[] pool=pixels(image).clone();GameModel night=new GameModel(LevelConfig.NINTH,42);night.start();panel.setModel(night);paint(panel,image);check(!Arrays.equals(pool,pixels(image)),"换地图会更新底图，不能留下泳池背景");
        bank(assets);
        System.out.println("PASS: alternating native/HiDPI frames reuse one scaled scenery, motion stays live, window restore reuses cache, map invalidation, bounded two-size bank reuse and original-quality sampling");
    }
    private static void bank(GameAssets assets)throws Exception {
        SeedBankArt bank=new SeedBankArt(assets);GameModel game=GameModel.roofSurvival(42);game.start();BufferedImage canvas=new BufferedImage(1600,300,BufferedImage.TYPE_INT_RGB);
        for(int i=0;i<20;i++){for(double scale:new double[]{800.0/1160,1600.0/1160}){Graphics2D g=canvas.createGraphics();g.scale(scale,scale);bank.draw(g,game,null);g.dispose();}}
        check(bank.bankRasterBuilds()==2,"屋顶战场与高清顶部各只采样一次木槽");
        Object cache=field(bank,"bankRasters");check(((java.util.Map<?,?>)cache).size()==2,"显示比例缓存保持有界");
        BufferedImage source=assets.image(GameAssets.Key.SEED_BANK);
        for(double scale:new double[]{.75,1.5,2}){
            int w=(int)Math.ceil((SeedBankArt.BANK_RIGHT+20)*scale),h=(int)Math.ceil(90*scale);var expected=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);var actual=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            Graphics2D direct=expected.createGraphics();ColumnArt.quality(direct);direct.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);direct.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);direct.scale(scale,scale);int left=(int)Math.round(73*90.0/source.getHeight());
            direct.drawImage(source,7,0,7+left,90,0,0,73,source.getHeight(),null);direct.drawImage(source,7+left,0,SeedBankArt.SLOT_LEFT,90,73,0,75,source.getHeight(),null);for(int i=0;i<10;i++){int x=SeedBankArt.SLOT_LEFT+i*GamePanel.CARD_SPACING;direct.drawImage(source,x,0,x+GamePanel.CARD_SPACING,90,244,0,299,source.getHeight(),null);}direct.drawImage(source,SeedBankArt.BANK_RIGHT-8,0,SeedBankArt.BANK_RIGHT,90,516,0,source.getWidth(),source.getHeight(),null);direct.dispose();
            Graphics2D cached=actual.createGraphics();ColumnArt.quality(cached);cached.scale(scale,scale);var method=SeedBankArt.class.getDeclaredMethod("drawBank",Graphics2D.class);method.setAccessible(true);method.invoke(bank,cached);cached.dispose();
            long error=0;int max=0;int[] a=pixels(expected),b=pixels(actual);for(int i=0;i<a.length;i++){for(int shift:new int[]{0,8,16}){int delta=Math.abs((a[i]>>shift&255)-(b[i]>>shift&255));error+=delta;max=Math.max(max,delta);}}
            check(error/(double)(a.length*3)<.6 && max<=4,"木槽直接从原素材采样，保持清晰与颜色："+scale+" / "+max);
        }
    }
    private static int[] pixels(BufferedImage image){return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();}
    private static void paint(GamePanel panel,BufferedImage image){Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

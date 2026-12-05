package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 检查真正的角色轮廓、整段巡视、背景清晰度和有界缓存，而非仅检查缩放常量。 */
public final class ConveyorEntryTest {
    private ConveyorEntryTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel.Art art=new GamePanel.Art(assets);
        BowlingArt belt=new BowlingArt(assets);Files.createDirectories(Path.of("out/conveyor-entry"));
        if(!Boolean.getBoolean("pvz.assets.disabled")){sizes(assets);backgrounds(assets,art);}
        for(boolean night:new boolean[]{false,true}){
            for(double scale:new double[]{.75,1,1.5}){intro(assets,art,belt,night,scale);}
        }
        System.out.println("PASS: dancer/backup match normal visible stature; shared death/head scale; day/night full intro and no Dave; original panorama registration, pan-independent bounded caches and live preview at 75/100/150%");
    }
    private static void sizes(GameAssets assets)throws Exception{
        Zombie[] actors={new NormalZombie(2,120),new DancingZombie(2,120),new BackupDancerZombie(2,120,null)};
        BufferedImage comparison=new BufferedImage(660,220,BufferedImage.TYPE_INT_RGB);Graphics2D page=comparison.createGraphics();page.setColor(new Color(232,239,222));page.fillRect(0,0,660,220);
        for(int index=0;index<actors.length;index++){
            Zombie zombie=actors[index];check(ActorGeometry.zombieSize(zombie)==1,"舞王、伴舞不再二次放大或缩小");
            check(VisualEffect.zombieDeath(zombie,1).getActorSize()==1,"死亡继承同一体型");
            double unscaled=ActorGeometry.unscaledHead(zombie).y();check(Math.abs(ActorGeometry.head(zombie).y()-unscaled)<1e-8,"头部附着物跟随身体比例");
            int[] heights=new int[12];
            for(int frame=0;frame<heights.length;frame++){
                BufferedImage image=new BufferedImage(240,200,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();
                g.translate(120,175);g.scale(GamePanel.ZOMBIE_SIZE,GamePanel.ZOMBIE_SIZE);g.translate(-120,-175);
                check(assets.drawIdleZombie(g,zombie,175,frame*.18,0),"原图待机帧可用");g.dispose();
                heights[frame]=height(image);if(frame==0){page.drawImage(image,index*220,0,null);}
            }
            Arrays.sort(heights);check(heights[6]>=99 && heights[6]<=109,"真实轮廓与普通僵尸约102像素一致："+zombie.getName()+"="+heights[6]);
            page.setColor(Color.DARK_GRAY);page.setFont(new Font("Microsoft YaHei",Font.PLAIN,15));page.drawString(zombie.getName(),index*220+75,205);
        }
        page.dispose();ImageIO.write(comparison,"png",Path.of("out/conveyor-entry/dancer-size.png").toFile());
    }
    private static int height(BufferedImage image){
        int top=image.getHeight(),bottom=-1;
        for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){
            if((image.getRGB(x,y)>>>24)>32){top=Math.min(top,y);bottom=Math.max(bottom,y);}
        }}return bottom-top+1;
    }
    private static void backgrounds(GameAssets assets,GamePanel.Art art)throws Exception{
        for(boolean night:new boolean[]{false,true}){
            LawnBackdrop backdrop=night?art.nightBackdrop:art.dayBackdrop;
            BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=image.createGraphics();check(backdrop.draw(g,0),"原图全景可用");g.dispose();
            BufferedImage reference=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);g=reference.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);assets.drawBattleBackground(g,1160,680,false,0,night);g.dispose();
            int[] a=pixels(image),b=pixels(reference);long error=0;
            for(int i=0;i<a.length;i++){for(int shift:new int[]{0,8,16}){error+=Math.abs((a[i]>>shift&255)-(b[i]>>shift&255));}}
            check(error/(double)(a.length*3)<1,"不更换草坪纹理、不改变原先的种植对齐："+error/(double)(a.length*3));
            art.prepareLawnView(1740,1020);Object nativeRaster=field(backdrop,"nativeRaster"),display=field(backdrop,"displayRaster");
            BufferedImage large=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);
            for(int pan=-220;pan<=220;pan+=11){
                g=large.createGraphics();g.scale(1.5,1.5);g.setClip(0,0,1160,680);check(backdrop.draw(g,pan),"巡视和入屋平移都在全景内");g.dispose();
                check(field(backdrop,"nativeRaster")==nativeRaster && field(backdrop,"displayRaster")==display,"镜头移动不分配或重建大底图");
            }
            int original=large.getRGB(100,500);g=large.createGraphics();g.scale(1.5,1.5);g.setClip(0,0,1160,90);backdrop.draw(g,-220);g.dispose();
            check(large.getRGB(100,500)==original,"高清顶部只补绘裁剪区域");
            g=image.createGraphics();backdrop.draw(g,0);g.dispose();check(field(backdrop,"displayRaster")==display,"原尺寸绘制不会冲掉高清缓存");
            g=image.createGraphics();check(!new LawnBackdrop(null).draw(g,0),"无素材走既有备用背景");g.dispose();
        }
    }
    private static void intro(GameAssets assets,GamePanel.Art art,BowlingArt belt,boolean night,double scale)throws Exception{
        GameModel game=GameModel.lawnChallenge(42,night);game.startIntro();
        check(DaveDialogue.introScene(game)==null && game.getDaveDialogue()==null,"这两个原版终战没有固定戴夫教学");
        GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setLawnConveyor(belt);panel.setSize((int)(1160*scale),(int)(680*scale));art.prepareLawnView(panel.getWidth(),panel.getHeight());
        BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);long[] times=new long[400];int[] first=null,holding=null;
        for(int i=0;i<times.length;i++){
            long now=System.nanoTime();Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();times[i]=System.nanoTime()-now;
            if(i==0){first=pixels(image).clone();}
            if(i==175){holding=pixels(image).clone();String prefix=Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"";ImageIO.write(image,"png",Path.of("out/conveyor-entry/"+prefix+(night?"night":"day")+"-preview-"+scale+".png").toFile());}
            game.update(.02);
        }
        check(!Arrays.equals(first,holding),"镜头实际巡视，候场动画仍在变化");
        check(game.getState()==GameState.RUNNING && game.getElapsed()<.25,"巡视结束按时进入游戏且不偷跑战斗");
        Arrays.sort(times);System.out.printf(Locale.ROOT,"INTRO %s %.2fx median %.2f p95 %.2f ms%n",night?"night":"day",scale,times[200]/1e6,times[380]/1e6);
    }
    private static int[] pixels(BufferedImage image){return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

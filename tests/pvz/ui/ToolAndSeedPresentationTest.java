package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 实际点击并比较光标区域，覆盖底排、卡槽上方及放大窗口；不只检查选中布尔值。 */
public final class ToolAndSeedPresentationTest {
    private ToolAndSeedPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");GameAssets assets=new GameAssets();
        SwingUtilities.invokeAndWait(()->{try{verify(assets);}catch(Exception e){throw new IllegalStateException(e);}});
        System.out.println("PASS: visible shovel at bank/bottom in day/night/lawn/pool/roof/column/boss/vase at100/150%, right-cancel, original packet resolution/fit, crisp header preserves zombie/hand occlusion and all-map clear banners");
    }
    private static void verify(GameAssets assets)throws Exception{
        for(double scale:new double[]{1,1.5}){
            for(int mode=0;mode<5;mode++){
                GameModel game=switch(mode){case 1->new GameModel(LevelConfig.NINTH);case 2->GameModel.survival(42);case 3->GameModel.poolSurvival(42);case 4->GameModel.vasebreaker(42);default->new GameModel();};
                game.start();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
                flatCursor(panel,scale,1148,672);flatCursor(panel,scale,780,18);
                if(scale==1 && (mode==2 || mode==3)){clearNotice(game);check(panel.getWaveNotice().equals("更多的僵尸要来了！"),"三图共用过关文案");capture(panel,"survival-more-"+(mode==3?"pool":"lawn"));}
            }
            GameModel roof=GameModel.roofSurvival(42);roof.start();GamePanel actors=new GamePanel(roof,assets,()->{});actors.setSize(1160,680);
            try(AudioManager audio=new AudioManager(AudioManager.Scene.STOPPED,true)){
                ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->g.drainEvents(),()->{},()->{},()->{});panel.setSize((int)(800*scale),(int)(600*scale));
                panel.startSurvival(roof);panel.stop();nativeCursor(panel,actors,true,795,595);nativeCursor(panel,actors,true,535,20);
                occlusion(panel,roof,true);if(scale==1){clearNotice(roof);capture(panel,"survival-more-roof");}
                capture(panel,"tool-roof-"+(int)(scale*100));
                for(boolean boss:new boolean[]{false,true}){panel.start(boss);panel.stop();GameModel game=(GameModel)get(panel,"game");for(int i=0;i<410;i++){game.update(.02);}nativeCursor(panel,actors,false,795,595);nativeCursor(panel,actors,false,535,20);occlusion(panel,game,false);capture(panel,"tool-"+(boss?"boss":"column")+"-"+(int)(scale*100));}
                panel.stop();
            }
        }
        GameModel roof=GameModel.roofSurvival(42);roof.start();SeedBankArt bank=new SeedBankArt(assets);
        @SuppressWarnings("unchecked") var packets=(java.util.Map<PlantType,BufferedImage[]>)get(bank,"packets");
        BufferedImage original=assets.localCharacters.card(PlantType.PEASHOOTER);check(original!=null && packets.get(PlantType.PEASHOOTER)[0]==original,"保留完整原卡，不先缩小头像");
        check(GamePanel.CARD_X+7*GamePanel.CARD_SPACING+GamePanel.CARD_WIDTH<681 && GamePanel.CARD_Y+GamePanel.CARD_HEIGHT<GamePanel.BANK_HEIGHT,"八张卡和价格全部在木槽内");
        BufferedImage samples=new BufferedImage(1400,400,BufferedImage.TYPE_INT_RGB);Graphics2D g=samples.createGraphics();g.setColor(new Color(30,60,30));g.fillRect(0,0,1400,400);bank.draw(g,roof,null);g.translate(0,120);g.scale(2,2);bank.draw(g,roof,null);g.dispose();ImageIO.write(samples,"png",Path.of("out","seed-bank-resolution.png").toFile());
    }
    private static void clearNotice(GameModel g)throws Exception{var f=g.getWaves().getClass().getDeclaredField("spawned");f.setAccessible(true);f.set(g.getWaves(),g.getWaves().getTotalZombies());for(Zombie z:g.getZombies()){z.takeDamage(Double.MAX_VALUE);}for(int i=0;i<160 && !g.isSurvivalTransition();i++){g.update(.02);}check(g.isSurvivalTransition(),"真实清场后出现五秒提示");}
    private static void occlusion(ColumnPanel p,GameModel g,boolean survival)throws Exception{
        double x=survival?350:535;BufferedImage before=paint(p);g.addZombie(new BucketheadZombie(0,PlantPlacement.roofWorldX(x)));BufferedImage after=paint(p);var v=p.view();
        check(difference(before,after,v.x+(int)((x-45)*v.width/800),v.y+v.height*8/600,v.width*90/800,v.height*72/600)>80,"清晰卡槽仍在第一排僵尸后面");
        if(g.getBossBattle()!=null){var phase=BossBattle.class.getDeclaredField("phase");phase.setAccessible(true);phase.set(g.getBossBattle(),BossBattle.Phase.BUNGEE_IN);var age=BossBattle.class.getDeclaredField("phaseAge");age.setAccessible(true);age.set(g.getBossBattle(),1.15);var col=BossBattle.class.getDeclaredField("rvCol");col.setAccessible(true);col.set(g.getBossBattle(),2);BufferedImage hand=paint(p);check(difference(after,hand,v.x+v.width*260/800,v.y+v.height*8/600,v.width*190/800,v.height*72/600)>80,"清晰传送带不遮住博士手指");}
    }
    private static void flatCursor(GamePanel panel,double scale,int x,int y){
        panel.clearSelection();move(panel,x*scale,y*scale);BufferedImage before=paint(panel);click(panel,(GamePanel.SHOVEL_X+20)*scale,25*scale,MouseEvent.BUTTON1);move(panel,x*scale,y*scale);BufferedImage after=paint(panel);
        check(panel.isShovelSelected() && difference(before,after,(int)((x>1000?1090:760)*scale),(int)((y>600?605:0)*scale),(int)(80*scale),(int)(75*scale))>60,"铲子在光标处真实可见");click(panel,x*scale,y*scale,MouseEvent.BUTTON3);check(!panel.isShovelSelected(),"右键放回工具");
    }
    private static void nativeCursor(ColumnPanel panel,GamePanel actors,boolean survival,int x,int y){
        clickNative(panel,x,y,MouseEvent.BUTTON3);moveNative(panel,x,y);BufferedImage before=paint(panel);
        clickNative(panel,survival?(GamePanel.SHOVEL_X+20)*RoofSurvivalHud.UI_SCALE:640,25,MouseEvent.BUTTON1);moveNative(panel,x,y);BufferedImage after=paint(panel);Rectangle view=panel.view();
        int left=view.x+(int)((x>700?740:515)*view.width/800.0),top=view.y+(int)((y>500?525:0)*view.height/600.0);
        check(difference(before,after,left,top,Math.max(1,view.width*65/800),Math.max(1,view.height*75/600))>60,"屋顶和传送带工具在底排及顶部可见");
        clickNative(panel,x,y,MouseEvent.BUTTON3);if(survival){check(!actors.isShovelSelected(),"屋顶右键取消");}
    }
    private static int difference(BufferedImage a,BufferedImage b,int x,int y,int w,int h){int count=0;for(int py=Math.max(0,y);py<Math.min(a.getHeight(),y+h);py++){for(int px=Math.max(0,x);px<Math.min(a.getWidth(),x+w);px++){if(a.getRGB(px,py)!=b.getRGB(px,py)){count++;}}}return count;}
    private static void clickNative(ColumnPanel p,double x,double y,int button){var v=p.view();click(p,v.x+x*v.width/800,v.y+y*v.height/600,button);}
    private static void moveNative(ColumnPanel p,double x,double y){var v=p.view();move(p,v.x+x*v.width/800,v.y+y*v.height/600);}
    private static void click(JComponent p,double x,double y,int button){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)x,(int)y,1,false,button));}
    private static void move(JComponent p,double x,double y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_MOVED,0,0,(int)x,(int)y,0,false,0));}
    private static BufferedImage paint(JComponent p){BufferedImage b=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();p.printAll(g);g.dispose();return b;}
    private static void capture(JComponent p,String name)throws Exception{ImageIO.write(paint(p),"png",Path.of("out",name+".png").toFile());}
    private static Object get(Object o,String n)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

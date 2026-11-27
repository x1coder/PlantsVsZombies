package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 检查真正的卡槽补种输入，以及不同尺寸下清场提示的画面中心。 */
public final class SurvivalBalancePresentationTest {
    private SurvivalBalancePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");centeredNotice();GameAssets assets=new GameAssets();
        for(double scale:new double[]{1,1.5}){lawn(assets,scale);}roof(assets);
        System.out.println("PASS: centered more-zombies notice at three sizes/animation phases, real lawn card replant at100/150%, roof right-half cannon replant and preserved pots");
    }
    private static void centeredNotice()throws Exception{
        for(int[] size:new int[][]{{800,600},{1160,680},{1600,1200}}){for(double age:new double[]{0,.2,.5}){
            int w=size[0],h=size[1];BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();WaveNotice.MORE.draw(g,w,h,age);g.dispose();
            int top=h,bottom=-1,yellowTop=h,yellowBottom=-1;
            for(int y=0;y<h;y++){for(int x=0;x<w;x++){int pixel=image.getRGB(x,y);if((pixel>>>24)>0){top=Math.min(top,y);bottom=Math.max(bottom,y);}if((pixel>>>24)>100 && (pixel>>16&255)>180 && (pixel>>8&255)>170){yellowTop=Math.min(yellowTop,y);yellowBottom=Math.max(yellowBottom,y);}}}
            check(Math.abs((top+bottom+1)/2.0-h/2.0)<=1,"黑底带在屏幕中央");check(yellowBottom>yellowTop && Math.abs((yellowTop+yellowBottom)/2.0-h/2.0)<5,"文字在屏幕中央");
            if(w==1160 && age==0){ImageIO.write(image,"png",Path.of("out","survival-notice-centered.png").toFile());}
        }}
    }
    private static void lawn(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.survival(42);game.start();set(game.getWaves(),"timer",100000.0);check(game.plant(PlantType.PEASHOOTER,2,3),"初次种下射手");Plant old=game.getPlant(2,3);old.takeDamage(old.getMaxHealth()*.7);
        for(int i=0;i<210;i++){game.update(.02);}GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        int slot=game.getBankPlants().indexOf(PlantType.PEASHOOTER);click(panel,(GamePanel.CARD_X+slot*GamePanel.CARD_SPACING+20)*scale,25*scale);
        click(panel,GamePanel.lawnViewX(3.5*GameConfig.CELL_WIDTH)*scale,GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT)*scale);
        check(game.getPlant(2,3)!=old && game.getPlant(2,3).getHealth()==game.getPlant(2,3).getMaxHealth(),"点击同种卡和受伤射手实际补种");
        check(!panel.isPlantSelected(),"补种后正常放回卡牌");
    }
    private static void roof(GameAssets assets)throws Exception{
        GameModel game=GameModel.roofSurvival(42);game.start();set(game,"seedDeck",new ArrayList<>(java.util.List.of(PlantType.COB_CANNON,PlantType.FLOWER_POT,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,PlantType.SUNFLOWER,PlantType.WALL_NUT,PlantType.PUMPKIN,PlantType.COFFEE_BEAN)));set(game,"sunshine",10000);set(game.getWaves(),"timer",100000.0);
        CobCannon old=new CobCannon(2,3);old.takeDamage(100);((Plant[][])get(game,"plants"))[2][3]=old;FlowerPot left=game.getFlowerPot(2,3),right=game.getFlowerPot(2,4);
        GamePanel actors=new GamePanel(game,assets,()->{});actors.setSize(1160,680);
        try(AudioManager audio=new AudioManager(AudioManager.Scene.STOPPED,true)){
            ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->g.drainEvents(),()->{},()->{},()->{});panel.setSize(1200,900);panel.startSurvival(game);panel.stop();
            nativeClick(panel,(GamePanel.CARD_X+20)*RoofSurvivalHud.UI_SCALE,25*RoofSurvivalHud.UI_SCALE);
            nativeClick(panel,40+4*80+40,PlantPlacement.roofTileTop(2,4)+42);
            Plant fresh=game.getPlant(2,3);check(fresh!=old && fresh instanceof CobCannon && game.getPlant(2,4)==fresh && fresh.getHealth()==fresh.getMaxHealth(),"屋顶实际点击炮身右格补种");
            check(game.getFlowerPot(2,3)==left && game.getFlowerPot(2,4)==right,"两格花盆没有被替换");
            set(game.getWaves(),"spawned",game.getWaves().getTotalZombies());game.update(.02);check(game.isSurvivalTransition(),"进入真实清场提示");
            BufferedImage image=new BufferedImage(1200,900,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.printAll(g);g.dispose();ImageIO.write(image,"png",Path.of("out","survival-centered-roof.png").toFile());
        }
    }
    private static void nativeClick(ColumnPanel panel,double x,double y){var v=panel.view();click(panel,v.x+x*v.width/800,v.y+y*v.height/600);}
    private static void click(javax.swing.JComponent panel,double x,double y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)x,(int)y,1,false,MouseEvent.BUTTON1));}
    private static Object get(Object object,String name)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    private static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

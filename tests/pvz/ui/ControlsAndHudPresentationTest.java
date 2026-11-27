package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 实际点击炮身和落点；检查战斗时角色盖过卡槽、选卡时卡槽保持前景。 */
public final class ControlsAndHudPresentationTest {
    private ControlsAndHudPresentationTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.audio.disabled","true");GameAssets assets=new GameAssets();assets.prepareGameplay();Path dir=Path.of("out/controls-review");Files.createDirectories(dir);
        GamePanel painter=new GamePanel(new GameModel(),assets,()->{});
        for(int map=0;map<3;map++){for(double scale:new double[]{.75,1,1.5}){cannon(assets,painter,map,scale,dir);}}
        for(int map=0;map<2;map++){for(double scale:new double[]{1,1.5}){toolbar(assets,map,scale,dir);}}
        GameModel game=GameModel.iZombie(42);GamePanel cards=new GamePanel(game,assets,()->{});cards.setSize(1740,1020);ImageIO.write(paint(cards),"png",dir.resolve("i-zombie-costs.png").toFile());
        BufferedImage sun=new BufferedImage(200,200,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=sun.createGraphics();check(new SunArt().draw(g,71,71,58,58,0),"使用原阳光素材");g.dispose();Rectangle rays=SpriteBlitter.bounds(sun);check(rays.width>65 && rays.width<110,"按星芒本体而非透明画布适配直径："+rays);ImageIO.write(sun,"png",dir.resolve("sun.png").toFile());
        System.out.println("PASS: single-click cannon head selection/edge targeting at 75/100/150% on lawn/pool/roof, instant firing state, clear costs, larger original sun, actors above toolbar and chooser above actors");
    }
    private static void cannon(GameAssets assets,GamePanel painter,int map,double scale,Path dir)throws Exception {
        GameModel game=map==2?GameModel.roofSurvival(42):map==1?GameModel.poolSurvival(42):GameModel.survival(42);game.start();
        CobCannon cannon=new CobCannon(2,2);set(cannon,"state",CobCannon.State.READY);Plant[][] plants=(Plant[][])field(game,"plants");plants[2][2]=cannon;
        if(map==1){LilyPad[][] pads=(LilyPad[][])field(game,"lilyPads");pads[2][2]=new LilyPad(2,2);pads[2][3]=new LilyPad(2,3);}
        painter.setModel(game);painter.setSize((int)(1160*scale),(int)(680*scale));
        int px=map==2?PlantPlacement.roofPottedPlantX(PlantType.COB_CANNON,2):game.plantVisualX(PlantType.COB_CANNON,2,2);
        int py=map==2?PlantPlacement.roofPottedPlantY(PlantType.COB_CANNON,2,2):205+game.plantVisualOffset(PlantType.COB_CANNON,2,2);
        var body=new BufferedImage(map==2?800:1000,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D art=body.createGraphics();GamePanel.renderScene(art,game);painter.drawPlantPose(art,cannon,px,py);art.dispose();
        Point head=null;for(int y=0;y<body.getHeight() && head==null;y++){for(int x=0;x<body.getWidth();x++){if((body.getRGB(x,y)>>>24)>240){head=new Point(x,y+3);break;}}}check(head!=null,"原炮身可见");
        if(map==2){
            try(AudioManager audio=new AudioManager()){
                ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),painter,audio,model->model.drainEvents(),()->{},()->{},()->{});panel.setSize((int)(1160*scale),(int)(680*scale));panel.startSurvival(game);panel.stop();
                clickRoof(panel,head.x,head.y);check(field(field(panel,"survivalHud"),"aiming")==cannon,"屋顶炮头一次点击进入瞄准："+scale);
                clickRoof(panel,795,65);check(cannon.getCannonState()==CobCannon.State.FIRING,"屋顶草坪上方落点一次开火："+scale);
                if(scale==1){ImageIO.write(paint(panel),"png",dir.resolve("roof-cannon.png").toFile());}
            }
        }else{
            check(head.y<164,"选到位于上一格高度的炮头，覆盖旧格子命中缺陷");
            click(painter,painter.fieldViewX(head.x),painter.fieldViewY(head.y),MouseEvent.BUTTON1);check(field(painter,"aimedCannon")==cannon,"炮头一次点击进入瞄准："+map+"/"+scale);
            click(painter,1140,100,MouseEvent.BUTTON1);check(cannon.getCannonState()==CobCannon.State.FIRING,"边缘目标一次确认开火："+map+"/"+scale);
            check((double)field(cannon,"targetX")<GameConfig.LAWN_WIDTH && (double)field(cannon,"targetY")==0,"目标夹在有效战场内");
            click(painter,painter.fieldViewX(head.x),painter.fieldViewY(head.y),MouseEvent.BUTTON1);check(field(painter,"aimedCannon")==null,"发射中的炮不能重复选中");
            if(scale==1){ImageIO.write(paint(painter),"png",dir.resolve("map"+map+"-cannon.png").toFile());}
        }
    }
    private static void toolbar(GameAssets assets,int map,double scale,Path dir)throws Exception {
        GameModel game=map==1?GameModel.poolSurvival(42):GameModel.survival(42);game.start();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        BufferedImage empty=paint(panel);game.addZombie(new GargantuarZombie(0,300));BufferedImage actor=paint(panel);
        int changed=0;for(int y=(int)(5*scale);y<(int)(85*scale);y++){for(int x=(int)(98*scale);x<(int)(660*scale);x++){if(empty.getRGB(x,y)!=actor.getRGB(x,y)){changed++;}}}
        check(changed>200,"角色头顶不能再被卡槽覆盖："+map+"/"+scale+"/"+changed);ImageIO.write(actor,"png",dir.resolve("map"+map+"-header-"+scale+".png").toFile());
        GameModel chooser=map==1?GameModel.poolSurvival(44):GameModel.survival(44);chooser.startIntro();for(int i=0;i<400 && !chooser.isChoosingSeeds();i++){chooser.update(.02);}check(chooser.isChoosingSeeds(),"进入真实选卡阶段");panel.setModel(chooser);BufferedImage before=paint(panel);chooser.addZombie(new GargantuarZombie(0,300));BufferedImage after=paint(panel);
        for(int y=0;y<(int)(90*scale);y++){for(int x=(int)(7*scale);x<(int)(674*scale);x++){check(before.getRGB(x,y)==after.getRGB(x,y),"选卡时角色不能盖住卡槽");}}
    }
    private static BufferedImage paint(javax.swing.JComponent panel){var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),1,false,button));}
    private static void clickRoof(ColumnPanel panel,double x,double y){double scale=Math.min(panel.getWidth()/800.0,panel.getHeight()/600.0);int left=(int)((panel.getWidth()-800*scale)/2),top=(int)((panel.getHeight()-600*scale)/2);panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,left+(int)Math.round(x*scale),top+(int)Math.round(y*scale),1,false,MouseEvent.BUTTON1));}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void set(Object owner,String name,Object value)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);f.set(owner,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

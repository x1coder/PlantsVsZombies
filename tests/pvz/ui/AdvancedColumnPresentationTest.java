package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 真实鼠标取卡/整列种植、原素材画面及三种缩放下的屋顶生存倍速/铲子边界。 */
public final class AdvancedColumnPresentationTest {
    private AdvancedColumnPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");Files.createDirectories(Path.of("out/advanced-column"));
        GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel actors=new GamePanel(new GameModel(),assets,()->{});
        try(AudioManager audio=new AudioManager()){
            ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->g.drainEvents(),()->{},()->{},()->{});
            for(double scale:new double[]{.75,1,1.5}){
                panel.setSize((int)(1160*scale),(int)(680*scale));
                GameModel g=GameModel.columnChallenge(42,true);set(panel,"game",g);g.startIntro();var controls=ColumnPanel.class.getDeclaredMethod("controls");controls.setAccessible(true);controls.invoke(panel);step(g,2.8);save(panel,"preview-"+scale);step(g,5.2);
                step(g,24);var card=g.getColumnChallenge().packets().stream().filter(p->p.type()==PlantType.MELON_PULT).findFirst().orElseThrow();
                click(panel,card.x()+3,22);check(g.getColumnChallenge().selected()==card,"真实鼠标选择原西瓜卡");
                move(panel,240,PlantPlacement.roofTileTop(2,2)+40);save(panel,"ghost-"+scale);
                click(panel,240,PlantPlacement.roofTileTop(2,2)+40);
                for(int r=0;r<5;r++){check(g.getPlant(r,2) instanceof MelonPult,"各比例整列种原西瓜");}save(panel,"plant-"+scale);
                GameModel survival=GameModel.roofSurvival(71);pvz.SeedTestSupport.confirm(survival);survival.start();actors.setModel(survival);actors.setSize(1160,680);panel.startSurvival(survival);panel.stop();panel.doLayout();
                var speed=(javax.swing.JButton)field(panel,"speed");Rectangle view=panel.view();
                Rectangle shovel=new Rectangle(view.x+(int)(GamePanel.SHOVEL_X*RoofSurvivalHud.UI_SCALE*view.width/800),view.y,
                        (int)Math.ceil(GamePanel.SHOVEL_WIDTH*RoofSurvivalHud.UI_SCALE*view.width/800),(int)(90*RoofSurvivalHud.UI_SCALE*view.height/600));
                check(!speed.getBounds().intersects(shovel),"屋顶缩放倍速按钮不盖铲子");
                for(int expected:new int[]{2,3,1}){speed.doClick(0);check(survival.getSpeedMultiplier()==expected,"缩小后仍可切换1/2/3倍");}
                double x=(GamePanel.SHOVEL_X+32)*RoofSurvivalHud.UI_SCALE,y=35*RoofSurvivalHud.UI_SCALE;
                click(panel,x,y);check(actors.isShovelSelected(),"屋顶鼠标可拿起铲子");move(panel,240,PlantPlacement.roofTileTop(4,2)+40);save(panel,"speed-shovel-"+scale);
            }
            panel.stop();
        }
        System.out.println("PASS: advanced column native previews/whole-column mouse planting, roof survival compact speed/shovel non-overlap and actual 1/2/3 speed clicks at 75/100/150 percent");
    }
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void click(ColumnPanel p,double x,double y){event(p,x,y,MouseEvent.MOUSE_PRESSED,MouseEvent.BUTTON1);}
    private static void move(ColumnPanel p,double x,double y){event(p,x,y,MouseEvent.MOUSE_MOVED,0);}
    private static void event(ColumnPanel p,double x,double y,int type,int button){Rectangle v=p.view();p.dispatchEvent(new MouseEvent(p,type,0,0,v.x+(int)Math.round(x*v.width/800.0),v.y+(int)Math.round(y*v.height/600.0),1,false,button));}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void save(ColumnPanel p,String name)throws Exception{BufferedImage b=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();p.paint(g);g.dispose();ImageIO.write(b,"png",Path.of("out/advanced-column/"+name+".png").toFile());}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
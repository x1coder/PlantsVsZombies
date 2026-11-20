package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

public final class VasebreakerPresentationTest {
    private VasebreakerPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();check(assets.vaseArt.available(),"原版罐子、碎片和锤子动作齐全");
        SwingUtilities.invokeAndWait(()->{try{for(double scale:new double[]{1,.75,1.5}){verify(assets,scale);}}catch(Exception e){throw new IllegalStateException(e);}});
        System.out.println("PASS: native night/vases/shards/hammer, shared plant packets/poses, actual break/pick/plant/right-cancel clicks at 75/100/150 percent");
    }
    private static void verify(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.vasebreaker(42);var c=game.getVaseChallenge();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        capture(panel,"vase-start-"+scale);
        var v=c.vases().get(0);click(panel,GamePanel.lawnViewX((v.col()+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY((v.row()+.5)*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);
        check(c.vases().size()==25 && c.hammerAge()==0,"点击开始原挥锤动作");
        game.update(.1);capture(panel,"vase-hammer-"+scale);game.update(.1);game.update(.02);
        check(c.vases().size()==24 && c.packets().size()==1,"挥锤结束在对应格子开罐");capture(panel,"vase-break-"+scale);
        var p=c.packets().get(0);click(panel,GamePanel.lawnViewX(p.x()),GamePanel.lawnViewY(p.y()),MouseEvent.BUTTON1);check(c.selected()==p,"点击原掉落卡片");
        click(panel,GamePanel.lawnViewX(.5*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);
        check(game.getPlant(2,0) instanceof Peashooter && c.selected()==null,"使用共用豌豆射手、放置后取消选择");
        v=c.vases().stream().filter(a->a.plant()!=null).findFirst().orElseThrow();c.open(game,v.row(),v.col());for(int i=0;i<11;i++){game.update(.02);}p=c.packets().get(0);
        click(panel,GamePanel.lawnViewX(p.x()),GamePanel.lawnViewY(p.y()),MouseEvent.BUTTON1);click(panel,500,400,MouseEvent.BUTTON3);check(c.selected()==null && !c.packets().isEmpty(),"右键放回，不吃掉落卡");
        for(int i=0;i<65;i++){game.update(.02);}capture(panel,"vase-planted-"+scale);
        click(panel,GamePanel.SHOVEL_X+25,GamePanel.SHOVEL_Y+25,MouseEvent.BUTTON1);
        click(panel,GamePanel.lawnViewX(.5*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);
        check(game.getPlant(2,0)==null && !panel.isShovelSelected(),"共用铲子实际铲除植物并自动放下");
    }
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,button));}
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

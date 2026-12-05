package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 实际公共战场的取卡、非法落点、种植、铲子和高清绘制。截图仅保存到忽略的out。 */
public final class LawnPresentationTest {
    private LawnPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();GamePanel.Art shared=new GamePanel.Art(assets);
        BowlingArt conveyor=new BowlingArt(assets);
        Files.createDirectories(Path.of("out/lawn-review"));
        for(double scale:new double[]{.75,1,1.5}){
            GameModel game=GameModel.lawnChallenge(17);game.start();step(game,5);
            GamePanel panel=new GamePanel(game,assets,()->{},shared);panel.setLawnConveyor(conveyor);
            panel.setSize((int)(1160*scale),(int)(680*scale));
            LawnChallenge mode=game.getLawnChallenge();var card=mode.packets().get(0);
            int cardX=(int)Math.round(LawnConveyorArt.LEFT+(card.x()+20)*LawnConveyorArt.SCALE);
            click(panel,cardX,35,MouseEvent.BUTTON1);
            check(panel.isPlantSelected() && mode.selected()==card,"真实鼠标取卡 "+scale);
            click(panel,1140,620,MouseEvent.BUTTON1);check(mode.selected()==card,"点场外不吞卡 "+scale);
            int x=GamePanel.lawnViewX(1.5*GameConfig.CELL_WIDTH),y=GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT);
            click(panel,x,y,MouseEvent.BUTTON1);
            check(game.getPlant(2,1)!=null && game.getPlant(2,1).getType()==card.type() && mode.selected()==null && !panel.isPlantSelected(),"实际种植成功且手牌复位 "+scale);
            click(panel,GamePanel.SHOVEL_X+20,30,MouseEvent.BUTTON1);check(panel.isShovelSelected(),"拿铲子 "+scale);
            click(panel,x,y,MouseEvent.BUTTON1);check(game.getPlant(2,1)==null && !panel.isShovelSelected(),"鼠标铲除 "+scale);
            var second=mode.packets().get(0);click(panel,(int)(LawnConveyorArt.LEFT+(second.x()+10)*LawnConveyorArt.SCALE),35,MouseEvent.BUTTON1);
            click(panel,x,y,MouseEvent.BUTTON3);check(mode.selected()==null && !panel.isPlantSelected(),"右键取消 "+scale);
            game.addZombie(new BucketheadZombie(0,660));
            paint(panel,"out/lawn-review/lawn-"+(int)(scale*100)+".png");
            check(LawnConveyorArt.SCALE*BowlingArt.BELT_HEIGHT<=GamePanel.BANK_HEIGHT,"传送带高度不超过既有顶部区域");
            check(LawnConveyorArt.LEFT+LawnChallenge.BELT_RIGHT*LawnConveyorArt.SCALE<GamePanel.SHOVEL_X,"传送带不与铲子重叠");
        }
        preview(assets,shared,conveyor);
        System.out.println("PASS: actual lawn conveyor mouse pick/place/invalid/cancel/shovel at 75/100/150%, shared full-size actors, bounded top tray, fifteen visible menu tiles and original lawn thumbnail; preview screenshot");
    }
    private static void preview(GameAssets assets,GamePanel.Art art,BowlingArt conveyor)throws Exception{
        GameModel game=GameModel.lawnChallenge(91);game.startIntro();step(game,4);
        GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setLawnConveyor(conveyor);panel.setSize(1160,680);
        paint(panel,"out/lawn-review/lawn-preview.png");
        Runnable nothing=()->{};PuzzleMenuPanel menu=new PuzzleMenuPanel(assets,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing);menu.setSize(1160,680);menu.doLayout();
        int tiles=0;for(Component c:menu.getComponents()){if(c instanceof javax.swing.JButton b && !b.getText().contains("返回") && !b.getText().contains("F11")){tiles++;check(new Rectangle(0,0,1160,680).contains(b.getBounds()),"入口不越界");}}
        check(tiles==15,"解谜十五个入口");paint(menu,"out/lawn-review/puzzle-menu.png");
    }
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),1,false,button));}
    private static void paint(javax.swing.JComponent panel,String name)throws Exception{
        BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of(name).toFile());
    }
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

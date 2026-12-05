package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 用真实鼠标事件检查泳池全部六排，特别覆盖满阵与最下面一排的下边沿。 */
public final class PoolHoverFeedbackTest {
    private PoolHoverFeedbackTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();GamePanel.Art art=new GamePanel.Art(assets);Files.createDirectories(Path.of("out/pool-hover"));
        for(double scale:new double[]{.75,1,1.5}){
            GameModel game=GameModel.poolSurvival(17);game.start();GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setSize((int)(1160*scale),(int)(680*scale));
            for(int row=0;row<6;row++){
                panel.clearSelection();panel.selectPlant(game.isWaterRow(row)?PlantType.LILY_PAD:PlantType.PEASHOOTER);
                move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=paint(panel);
                int x=panel.fieldViewX(4.5*94),y=panel.fieldViewY((row+.5)*82);move(panel,x,y,MouseEvent.MOUSE_MOVED);
                check(hover(panel)==row,"六排真实悬停行号 "+row+"/"+scale);check(diff(before,paint(panel))>150,"植物虚影可见 "+row+"/"+scale);
            }
            var plants=GameModel.class.getDeclaredField("plants");plants.setAccessible(true);Plant[][] board=(Plant[][])plants.get(game);
            for(int row=0;row<6;row++){for(int col=0;col<9;col++){board[row][col]=new WallNut(row,col);}}
            panel.clearSelection();panel.selectShovel();
            for(int row=0;row<6;row++){
                move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=paint(panel);
                int x=panel.fieldViewX(4.5*94),y=panel.fieldViewY((row+.5)*82);move(panel,x,y,MouseEvent.MOUSE_MOVED);
                check(hover(panel)==row && diff(before,paint(panel))>150,"满阵铲子操作反馈不被植物盖住 "+row+"/"+scale);
            }
            move(panel,panel.fieldViewX(4.5*94),panel.fieldViewY(game.getBoardHeight())-2,MouseEvent.MOUSE_MOVED);
            check(hover(panel)==5,"最下沿仍属于第六排 "+scale);
            ImageIO.write(paint(panel),"png",Path.of("out/pool-hover/filled-shovel-"+(int)(scale*100)+".png").toFile());
        }
        System.out.println("PASS: all six pool rows show actual planting ghosts and full-board shovel feedback at 75/100/150%, including the last two pixels of the bottom row");
    }
    private static void move(GamePanel panel,int x,int y,int event){panel.dispatchEvent(new MouseEvent(panel,event,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),0,false));}
    private static int hover(GamePanel panel)throws Exception{var f=GamePanel.class.getDeclaredField("hoverRow");f.setAccessible(true);return f.getInt(panel);}
    private static BufferedImage paint(GamePanel panel){var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static int diff(BufferedImage a,BufferedImage b){int n=0;for(int y=0;y<a.getHeight();y++){for(int x=0;x<a.getWidth();x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){n++;}}}return n;}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

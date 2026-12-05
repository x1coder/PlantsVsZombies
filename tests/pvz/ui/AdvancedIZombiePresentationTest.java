package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 三种窗口比例下的高清原角色卡、费用、动态边界、鼠标部署和十五个入口。 */
public final class AdvancedIZombiePresentationTest {
    private AdvancedIZombiePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();Files.createDirectories(Path.of("out/i-zombie2-review"));
        for(double scale:new double[]{.75,1,1.5}){verify(assets,scale);}
        System.out.println("PASS: I-Zombie 2.0 eight cached 4x native zombie packets, actual card/invalid/deploy/cancel clicks, five-column boundary, basic hidden-card isolation and fifteen non-overlapping menu tiles at 75/100/150 percent");
    }
    private static void verify(GameAssets assets,double scale)throws Exception{
        GameModel g=GameModel.iZombie(42,2);GamePanel board=new GamePanel(g,assets,()->{});board.setSize((int)(1160*scale),(int)(680*scale));
        var funds=GameModel.class.getDeclaredField("sunshine");funds.setAccessible(true);funds.setInt(g,3000);capture(board,"start-"+scale);
        for(var type:g.getIZombieChallenge().cards()){
            Rectangle card=IZombieArt.card(type.ordinal());check(card.x+card.width<=688 && card.y+card.height<=90,"八卡在原卡槽内");
            click(board,(int)card.getCenterX(),(int)card.getCenterY(),MouseEvent.BUTTON1);check(g.getIZombieChallenge().getSelected()==type,"真实鼠标选新卡："+type);
            int money=g.getSunshine(),before=g.getZombies().size();
            click(board,GamePanel.lawnViewX(4.5*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);
            check(g.getZombies().size()==before && g.getSunshine()==money && g.getIZombieChallenge().getSelected()==type,"第五列仍在红线左侧");
            int row=type.ordinal()%5,col=5+type.ordinal()%4;click(board,GamePanel.lawnViewX((col+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY((row+.5)*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);
            check(g.getZombies().size()==before+1 && g.getSunshine()==money-type.getCost() && g.getIZombieChallenge().getSelected()==null,"实际部署扣费并放下卡："+type);
        }
        var c=g.getIZombieChallenge();Rectangle first=IZombieArt.card(0);click(board,(int)first.getCenterX(),(int)first.getCenterY(),MouseEvent.BUTTON1);click(board,500,400,MouseEvent.BUTTON3);check(c.getSelected()==null,"右键取消不额外部署");
        capture(board,"eight-cards-"+scale);
        var artField=GamePanel.class.getDeclaredField("iZombieArt");artField.setAccessible(true);var cardsField=IZombieArt.class.getDeclaredField("cards");cardsField.setAccessible(true);
        var cache=(Map<?,?>)cardsField.get(artField.get(board));check(cache.size()==8,"八张卡只缓存一份");if(scale==1){for(var item:cache.entrySet()){ImageIO.write((BufferedImage)item.getValue(),"png",Path.of("out/i-zombie2-review/card-"+item.getKey()+".png").toFile());}}for(Object image:cache.values()){check(((BufferedImage)image).getWidth()==256,"四倍原角色卡");}
        BufferedImage line=new BufferedImage(GameConfig.LAWN_WIDTH,GameConfig.LAWN_HEIGHT,BufferedImage.TYPE_INT_ARGB);Graphics2D draw=line.createGraphics();new IZombieArt(assets).line(draw,g);draw.dispose();
        check((line.getRGB(5*GameConfig.CELL_WIDTH,100)>>>24)>0 && line.getRGB(4*GameConfig.CELL_WIDTH,100)==0,"红线跟随五列而非旧四列");
        GameModel base=GameModel.iZombie(42);GamePanel basic=new GamePanel(base,assets,()->{});basic.setSize(board.getSize());Rectangle hidden=IZombieArt.card(5);click(basic,(int)hidden.getCenterX(),(int)hidden.getCenterY(),MouseEvent.BUTTON1);check(base.getIZombieChallenge().getSelected()==null,"基础模式没有隐藏新卡点击区");
        Runnable nothing=()->{};PuzzleMenuPanel menu=new PuzzleMenuPanel(assets,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing);menu.setSize(board.getSize());menu.doLayout();
        ArrayList<Rectangle> bounds=new ArrayList<>();int games=0;boolean newTile=false;
        for(Component child:menu.getComponents()){check(new Rectangle(0,0,menu.getWidth(),menu.getHeight()).contains(child.getBounds()),"菜单项目不越界");for(Rectangle old:bounds){check(!child.getBounds().intersects(old),"菜单项目和底部按钮不重叠");}bounds.add(child.getBounds());if(child instanceof javax.swing.JButton b && !b.getText().contains("返回") && !b.getText().contains("F11")){games++;if(b.getText().equals("我是僵尸2.0")){newTile=true;}}}
        check(games==15 && newTile,"新入口和原十二项均保留");capture(menu,"menu-"+scale);
    }
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,button));}
    private static void capture(javax.swing.JComponent panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/i-zombie2-review/"+name+".png").toFile());}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
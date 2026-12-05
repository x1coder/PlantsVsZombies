package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 公共渲染路径实测：新小游戏点击、原巨人告示牌各状态、车辆扎胎全过程。 */
public final class IZombieAndVehiclePresentationTest {
    private IZombieAndVehiclePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();Path dir=Path.of("out/current-review");Files.createDirectories(dir);
        GameModel game=GameModel.iZombie(42);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        Rectangle card=IZombieArt.card(0);click(panel,card.x+card.width/2,card.y+card.height/2);
        check(game.getIZombieChallenge().getSelected()==IZombieChallenge.Card.NORMAL,"实际鼠标点击僵尸卡片");
        click(panel,GamePanel.lawnViewX(420),GamePanel.lawnViewY(205));check(game.getZombies().size()==1 && game.getSunshine()==100,"实际草坪部署并扣阳光");
        BufferedImage board=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=board.createGraphics();panel.paint(g);g.dispose();ImageIO.write(board,"png",dir.resolve("i-zombie.png").toFile());
        for(double scale:new double[]{.75,1.5}){
            GameModel scaled=GameModel.iZombie(42);GamePanel other=new GamePanel(scaled,assets,()->{});other.setSize((int)(1160*scale),(int)(680*scale));
            click(other,card.x+card.width/2,card.y+card.height/2);click(other,GamePanel.lawnViewX(420),GamePanel.lawnViewY(205));check(scaled.getZombies().size()==1,"缩放后卡片与部署坐标准确");
        }
        var plantsField=GameModel.class.getDeclaredField("plants");plantsField.setAccessible(true);for(Plant[] row:(Plant[][])plantsField.get(game)){java.util.Arrays.fill(row,null);}
        for(int row=0;row<5;row++){game.addZombie(new NormalZombie(row,IZombieChallenge.BRAIN_X+30));}for(int i=0;i<60;i++){game.update(.02);}
        check(game.getState()==GameState.WON,"吃完五个脑子显示胜利");g=board.createGraphics();panel.paint(g);g.dispose();ImageIO.write(board,"png",dir.resolve("i-zombie-win.png").toFile());
        Rectangle prize=panel.puzzleRewardArt().bounds(game.getPuzzleReward(),PuzzleRewardArt.origin(game),1160,680);
        click(panel,(int)prize.getCenterX(),(int)prize.getCenterY());check(game.getIZombieChallenge().isClaimed(),"实际点击共用原奖杯领取");
        BufferedImage sheet=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);g=sheet.createGraphics();g.setColor(new Color(103,139,77));g.fillRect(0,0,1920,1080);
        double[] times={0,.4,1.5,2.79,2.96,3.22};
        for(int row=0;row<3;row++){
            Zombie car=row==2?new CatapultZombie(0,0):new Zomboni(0,0);var pop=Zombie.class.getDeclaredMethod("popTires",boolean.class);pop.setAccessible(true);pop.invoke(car,row==1);
            for(int i=0;i<times.length;i++){
                VisualEffect effect=VisualEffect.vehicleTireDeath(car);effect.update(times[i]);Graphics2D cell=(Graphics2D)g.create();cell.translate(i*320+140,row*260+235);assets.drawCarDeath(cell,effect,0);cell.setColor(Color.WHITE);cell.drawString((row==2?"Catapult":row==1?"Wheelie2":"Wheelie1")+" "+times[i]+"s",-110,-210);cell.dispose();
            }
        }
        var field=GameAssets.class.getDeclaredField("heavyArt");field.setAccessible(true);HeavyZombieArt heavy=(HeavyZombieArt)field.get(assets);SignGargantuarZombie giant=new SignGargantuarZombie(0,0);
        for(int i=0;i<6;i++){
            Graphics2D cell=(Graphics2D)g.create();cell.translate(i*320+130,1030);
            if(i<2){check(heavy.zombie(cell,giant,0,i*.6,true),"原版告示牌待机");}
            else{VisualEffect death=VisualEffect.zombieDeath(giant,0);death.update((i-2)*.32);check(heavy.effect(cell,death,0,0,true),"原版告示牌死亡保持正确武器");}
            cell.dispose();
        }
        g.dispose();ImageIO.write(sheet,"png",dir.resolve("vehicles-and-sign.png").toFile());
        System.out.println("PASS: I-Zombie real click/deploy/common board and original sign/vehicle states rendered; captures out/current-review");
    }
    private static void click(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,x*p.getWidth()/1160,y*p.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

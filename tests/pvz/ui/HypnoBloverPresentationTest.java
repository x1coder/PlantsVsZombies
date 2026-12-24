package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 直接使用打包素材和实际鼠标输入检查新卡、醒睡、魅惑朝向、吹飞及模仿者。 */
public final class HypnoBloverPresentationTest {
    private HypnoBloverPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.graphics.dir","out/no-external-graphics");
        GameAssets assets=new GameAssets();GameModel game=GameModel.survival(9);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);
        game.startIntro();step(game,3.6);check(game.getSelectablePlants().containsAll(java.util.List.of(PlantType.HYPNO_SHROOM,PlantType.BLOVER)),"生存无需冒险解锁即可选两种新植物");
        for(int i=0;i<game.getSelectablePlants().size();i++){check(SeedChooserArt.gridBounds(i).getMaxY()<519,"全部卡均在说明和开始按钮上方");}
        capture(panel,"hypno-blover-chooser");
        for(PlantType type:new PlantType[]{PlantType.HYPNO_SHROOM,PlantType.BLOVER,PlantType.COFFEE_BEAN,PlantType.LILY_PAD,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.JALAPENO,PlantType.CHOMPER}){
            Rectangle bounds=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,bounds.x+10,bounds.y+10);
        }
        game.chooseImitater(PlantType.HYPNO_SHROOM);tap(panel,SeedChooserArt.START.x+50,SeedChooserArt.START.y+20);step(game,3.4);
        set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);
        plant(panel,0,2,1);step(game,.02);check(game.getPlant(2,1) instanceof HypnoShroom && game.getPlant(2,1).isAsleep(),"实际点击种下魅惑菇，白天显示睡眠");capture(panel,"hypno-asleep");
        plant(panel,2,2,1);step(game,2);check(!game.getPlant(2,1).isAsleep(),"点击咖啡唤醒");capture(panel,"hypno-awake");
        NormalZombie eater=new NormalZombie(2,game.getPlant(2,1).getX()+30);game.addZombie(eater);step(game,.1);check(eater.isHypnotized(),"触发倒戈");capture(panel,"hypno-friendly");
        var draw=GamePanel.class.getDeclaredMethod("drawZombie",Graphics2D.class,Zombie.class);draw.setAccessible(true);
        BufferedImage friend=new BufferedImage(450,300,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D fg=friend.createGraphics();draw.invoke(panel,fg,eater);fg.dispose();int purple=0;
        for(int pixel:friend.getRGB(0,0,450,300,null,0,450)){if((pixel>>>24)>180 && (pixel>>16&255)>(pixel>>8&255)*1.4 && (pixel&255)>(pixel>>8&255)*1.4){purple++;}}
        check(purple>150,"友军使用原僵尸图像的紫色染色，不能只是朝向改变");
        NormalZombie opponent=new NormalZombie(2,eater.getX()+50);game.addZombie(opponent);step(game,.1);
        check(eater.isEating() && opponent.isEating(),"双方停步使用原啃咬姿势互相攻击");capture(panel,"hypno-duel");
        BalloonZombie a=new BalloonZombie(0,650),b=new BalloonZombie(4,700);game.addZombie(a);game.addZombie(b);plant(panel,1,0,3);step(game,.65);
        check(a.isBlownAway() && b.isBlownAway(),"点击三叶草后全场气球被吹走");capture(panel,"blover-flight");
        for(PlantType type:new PlantType[]{PlantType.HYPNO_SHROOM,PlantType.BLOVER}){
            Plant copy=type.create(0,0);var flag=Plant.class.getDeclaredField("imitated");flag.setAccessible(true);flag.set(copy,true);
            BufferedImage image=new BufferedImage(180,200,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();panel.drawPlantPose(g,copy,90,140);g.dispose();int opaque=0;
            for(int p:image.getRGB(0,0,180,200,null,0,180)){if((p>>>24)>180){opaque++;check(Math.max(p>>16&255,Math.max(p>>8&255,p&255))-Math.min(p>>16&255,Math.min(p>>8&255,p&255))<=4,"模仿新植物仍为白灰色");}}
            check(opaque>250,"打包动画非空");
        }
        set(game,"survivalRound",70);set(game,"waves",new WaveManager(LevelConfig.EIGHTH,42,GameModel.survivalWaveCounts(70)));capture(panel,"survival-fifteen-flags");
        set(game.getWaves(),"timer",10000.0);eater.takeDamage(10000);step(game,.02);
        check(game.getEffects().stream().anyMatch(e->e.wasHypnotized() && e.isZombieDeath()),"死亡记录保留友军的染色和朝向");capture(panel,"hypno-friendly-death");
        check(assets.localCharacters.portrait(GameAssets.Key.HYPNO)!=null && assets.localCharacters.portrait(GameAssets.Key.BLOVER)!=null,"图鉴头像读取提供的0.gif");
        System.out.println("PASS: bundled native portraits/animations, 43-card chooser, actual 150% clicks, sleeping/awake Hypno, purple mirrored ally, Blover flight, white imitater and 15-flag screenshots");
    }
    private static void plant(GamePanel panel,int card,int row,int col){tap(panel,GamePanel.CARD_X+card*GamePanel.CARD_SPACING+15,GamePanel.CARD_Y+20);tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object object,String name,Object value)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

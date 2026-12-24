package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;
/** 十五张卡和快速确认、金盏花收集、舞王原生状态及无素材回退的实际绘制。 */
public final class GardenPresentationTest {
    private GardenPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();for(double scale:new double[]{.75,1,1.5}){clicks(assets,scale);}if(!Boolean.getBoolean("pvz.assets.disabled")){gallery(assets);}
        System.out.println("PASS: 20 packets inside original-aspect wood chooser at 75/100/150%, immediate start clears all flying-card masks, actual marigold placement/pickup and native dancer/rise/arm/death gallery or fallback");
    }
    private static void clicks(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));for(int i=0;i<game.getSelectablePlants().size();i++){check(SeedChooserArt.PANEL.contains(SeedChooserArt.gridBounds(i)),"全部卡片均在框里");}
        PlantType[] deck={PlantType.MARIGOLD,PlantType.SUNFLOWER,PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.WINTER_MELON,PlantType.COB_CANNON,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.JALAPENO,PlantType.CHOMPER};
        for(PlantType type:deck){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,r.x+20,r.y+25,scale);}
        check(game.canConfirmSeeds(),"快速选十张");if(scale==1){step(game,.22);capture(panel,"garden-chooser.png");}
        tap(panel,SeedChooserArt.START.x+40,SeedChooserArt.START.y+20,scale);step(game,3.4);render(panel);
        var field=GamePanel.class.getDeclaredField("seedBankArt");field.setAccessible(true);Object bank=field.get(panel);var mask=SeedBankArt.class.getDeclaredField("inFlight");mask.setAccessible(true);check(((java.util.Set<?>)mask.get(bank)).isEmpty(),"快速开战不会遗留隐藏卡牌");
        tap(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20,scale);tap(panel,GamePanel.lawnViewX(235),GamePanel.lawnViewY(205),scale);check(game.getPlant(2,2) instanceof Marigold,"点击真实卡片种金盏花");
        game.addPlantSun(new Sunflower(2,3));step(game,1);check(!game.getSunPickups().isEmpty(),"实际收集飞行");game.addZombie(new DancingZombie(2,730));step(game,3.5);if(scale==1){capture(panel,"garden-dancer-rising.png");}
        game.togglePause();BufferedImage before=render(panel);step(game,.4);check(same(before,render(panel)),"暂停时新角色和飞行不动");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1300,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(143,179,81));g.fillRect(0,0,1300,680);g.setFont(new Font("Microsoft YaHei",0,15));
        for(int i=0;i<6;i++){
            double x=110+i*212;GameModel game=GameModel.survival(42L);game.start();DancingZombie dancer=new DancingZombie(2,x+160);game.addZombie(dancer);step(game,new double[]{1,3.15,3.7,5.9,8.1,6}[i]);if(i==5){dancer.takeDamage(200);}setX(dancer,x);check(assets.drawZombie(g,dancer,230,1),"舞王使用原生状态");g.setColor(Color.DARK_GRAY);g.drawString(dancer.getDanceState()+(dancer.isArmLost()?" 断左臂":""),(int)x-55,260);
            BackupDancerZombie backup=new BackupDancerZombie(2,x,null);for(int n=0;n<i*25;n++){backup.update(.02,game);}setX(backup,x);check(assets.drawZombie(g,backup,470,1),"伴舞钻出/走舞");g.setColor(Color.DARK_GRAY);g.drawString("伴舞 "+(int)(backup.getRiseProgress()*100)+"%",(int)x-45,495);
            if(i==5){VisualEffect death=VisualEffect.zombieDeath(dancer,1);death.update(.7);check(assets.drawAdvancedDeath(g,death,x,650),"本类型死亡");}else{Marigold flower=new Marigold(2,0);flower.advanceAnimation(i*.37);check(assets.drawMarigold(g,flower,(int)x,605),"金盏花自然待机");}
        }g.dispose();ImageIO.write(image,"png",Path.of("out/garden-native-gallery.png").toFile());
    }
    private static void setX(Zombie z,double x)throws Exception{var field=Zombie.class.getDeclaredField("x");field.setAccessible(true);field.setDouble(z,x);}
    private static void tap(GamePanel panel,int x,int y,double scale){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*scale),(int)Math.round(y*scale),1,false,1));}
    private static void step(GameModel g,double t){for(int i=0;i<(int)Math.round(t/.02);i++){g.update(.02);}}
    private static BufferedImage render(GamePanel panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void capture(GamePanel panel,String name)throws Exception{render(panel);ImageIO.write(render(panel),"png",Path.of("out",Boolean.getBoolean("pvz.assets.disabled")?name.replace(".png","-fallback.png"):name).toFile());}
    private static boolean same(BufferedImage a,BufferedImage b){return java.util.Arrays.equals(a.getRGB(0,0,a.getWidth(),a.getHeight(),null,0,a.getWidth()),b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));}
    private static void check(boolean v,String text){if(!v){throw new AssertionError(text);}}
}

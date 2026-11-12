package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

public final class NightGardenPresentationTest {
    private NightGardenPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();GameModel night=new GameModel(LevelConfig.NINTH,42L);night.start();
        var f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);Plant[][] plants=(Plant[][])f.get(night);
        for(int row=0;row<5;row++){
            SunShroom shroom=new SunShroom(row,0);if(row>1){shroom.update(123,night);}plants[row][0]=shroom;plants[row][1]=new Peashooter(row,1);
            night.addZombie(new NormalZombie(row,690));night.addZombie(new ConeheadZombie(row,780));
        }
        capture(night,assets,"night-2-1.png");
        BufferedImage gallery=new BufferedImage(1040,440,BufferedImage.TYPE_INT_RGB);Graphics2D g=gallery.createGraphics();g.setColor(new Color(48,79,79));g.fillRect(0,0,1040,440);g.setFont(new Font("Microsoft YaHei",0,16));
        for(int i=0;i<4;i++){
            WallNutZombie nut=new WallNutZombie(2,125+i*250);nut.takeDamage(i==0?0:i==1?1500:i==2?3000:4000);
            boolean shown=assets.drawZombie(g,nut,210,1);if(!Boolean.getBoolean("pvz.assets.disabled") && !shown){throw new AssertionError("native nut stage "+i);}g.setColor(Color.WHITE);g.drawString(new String[]{"完整护甲4000","第一档裂纹","第二档裂纹","破壳露出普通头"}[i],(int)nut.getX()-60,240);
            SunShroom m=new SunShroom(2,0);if(i==1){m.update(120.5,night);}if(i>=2){m.update(123,night);}if(i==3){m.update(1,new GameModel());}
            boolean plantShown=assets.drawSunShroom(g,m,(int)nut.getX(),355);if(!Boolean.getBoolean("pvz.assets.disabled") && !plantShown){throw new AssertionError("native mushroom "+i);}
        }g.dispose();if(!Boolean.getBoolean("pvz.assets.disabled")){ImageIO.write(gallery,"png",Path.of("out/night-characters.png").toFile());}
        GameModel survival=GameModel.survival(42L);survival.start();Marigold flower=new Marigold(3,1);((Plant[][])f.get(survival))[3][1]=flower;
        survival.addPlantSun(new Sunflower(1,5));for(int n=0;n<52;n++){survival.update(.02);}capture(survival,assets,"marigold-inward.png");
        System.out.println("PASS: rendered night battlefield, small/growing/adult/sleeping shrooms, all nut-head damage states and inward marigold pickup; native or material-free fallback");
    }
    private static void capture(GameModel game,GameAssets assets,String name)throws Exception{
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",Boolean.getBoolean("pvz.assets.disabled")?name.replace(".png","-fallback.png"):name).toFile());
    }
}

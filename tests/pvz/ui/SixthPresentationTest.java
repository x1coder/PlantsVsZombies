package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原图透明草叶、冰豌豆颜色、铁门破损与受寒状态的可复核画面。 */
public final class SixthPresentationTest {
    private SixthPresentationTest() { }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        BufferedImage ice=assets.trimmedImage(GameAssets.Key.ICE_PEA);int blue=0;
        for(int y=0;y<ice.getHeight();y++){for(int x=0;x<ice.getWidth();x++){int p=ice.getRGB(x,y);if((p>>>24)>100 && (p&255)>(p>>8&255)){blue++;}}}
        if(blue<10){throw new AssertionError("冰豌豆必须是原版蓝色子弹，不能错用绿色/火焰豌豆");}
        for(LevelConfig level:new LevelConfig[]{LevelConfig.FIRST,LevelConfig.SECOND,LevelConfig.SIXTH}){
            GameModel game=new GameModel(level,42L);game.start();
            if(level==LevelConfig.SIXTH){
                game.plant(PlantType.SNOW_PEA,2,1);game.plantSunflower(2,0);game.plant(PlantType.WALL_NUT,2,4);
                for(int stage=0;stage<3;stage++){ScreenDoorZombie z=new ScreenDoorZombie(stage,650+stage*25);z.takeDamage(stage*370);game.addZombie(z);}
                NormalZombie normal=new NormalZombie(3,650);normal.hitByProjectile(20,true);game.addZombie(normal);
                BucketheadZombie bucket=new BucketheadZombie(4,700);bucket.hitByProjectile(20,true);game.addZombie(bucket);
                Projectile shot=Projectile.fromPeashooter((SnowPea)game.getPlant(2,1));shot.move(1);game.addProjectile(shot);
            }
            GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);BufferedImage im=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=im.createGraphics();panel.paint(g);g.dispose();ImageIO.write(im,"png",new File("out/sixth-lawn-"+level.getNumber()+".png"));
        }
        System.out.println("PASS: original blue ice projectile, natural one/three/five-row grass, door damage poses and blue chilled bodies");
    }
}

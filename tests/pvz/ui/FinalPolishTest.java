package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import pvz.model.*;
/** 检查不同死因、出膛轨迹和草坪下方HUD，并输出画面供复核。 */
public final class FinalPolishTest {
    private FinalPolishTest() { }
    public static void main(String[] args)throws Exception {
        GameModel mineGame=new GameModel(LevelConfig.FOURTH,42L);mineGame.start();mineGame.plant(PlantType.POTATO_MINE,2,4);
        for(int i=0;i<705;i++){mineGame.update(.02);}PotatoMine mine=(PotatoMine)mineGame.getPlant(2,4);
        Zombie contact=new ConeheadZombie(2,mine.getX()+48);mineGame.addZombie(contact);mineGame.update(.02);
        check(contact.getDeathCause()==Zombie.DeathCause.MINE,"地雷必须记录独立死因");
        check(mineGame.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.MINE_DEATH)
                && mineGame.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.ZOMBIE_DEATH),"地雷不能生成普通掉头倒地尸体");
        GameModel mowerGame=new GameModel(LevelConfig.THIRD,42L);mowerGame.start();Zombie front=new NormalZombie(2,10);mowerGame.addZombie(front);mowerGame.update(.02);
        check(mowerGame.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.MOWED),"小推车使用专属碾压动作");
        double age=mowerGame.getEffects().get(0).getAge();mowerGame.togglePause();mowerGame.update(.1);check(mowerGame.getEffects().get(0).getAge()==age,"暂停冻结碾压");
        check(WaveProgressView.TOP>GamePanel.lawnViewY(GameConfig.LAWN_HEIGHT),"HUD最高点在草坪底边以下");
        GameAssets assets=new GameAssets();DeathArt death=new DeathArt(assets);check(death.hasOriginalCurve(),"交付原版碾压曲线");
        GameModel shooter=new GameModel(LevelConfig.THIRD,42L);shooter.start();shooter.plantPeashooter(2,1);shooter.plantSunflower(1,1);shooter.addZombie(new NormalZombie(2,750));
        for(int i=0;i<14;i++){shooter.update(.02);}Projectile shot=shooter.getProjectiles().get(0);
        double initialY=assets.peaShotY(shot,205);for(int i=0;i<8;i++){shooter.update(.02);}
        check(assets.peaShotY(shot,205)==initialY,"离开嘴后的豌豆沿固定水平线前进，不追随植物摆动");
        // 缩小后的射手口部可以位于格子中心下方，检查真实图像中的嘴，而非固定行高区间。
        BufferedImage mouthCanvas=new BufferedImage(400,300,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D mouthGraphics=mouthCanvas.createGraphics();
        var drawPlant=GamePanel.class.getDeclaredMethod("drawLivingPlant",Graphics2D.class,Plant.class,int.class,int.class);drawPlant.setAccessible(true);
        drawPlant.invoke(new GamePanel(shooter,assets,()->{}),mouthGraphics,shooter.getPlant(2,1),(int)shot.getSourceX(),205);mouthGraphics.dispose();
        int mouthX=(int)Math.round(shot.getSourceX()+ActorGeometry.plantX(PlantType.PEASHOOTER,26)),mouthY=(int)Math.round(initialY);boolean atMouth=false;
        for(int yy=mouthY-5;yy<=mouthY+5;yy++){for(int xx=mouthX-5;xx<=mouthX+5;xx++){int pixel=mouthCanvas.getRGB(xx,yy);if((pixel>>>24)>160 && (pixel>>16&255)<95 && (pixel>>8&255)<135 && (pixel&255)<125){atMouth=true;}}}
        check(atMouth,"弹道从缩放后的实际嘴部发出，y="+initialY);
        GamePanel battle=new GamePanel(shooter,assets,()->{});battle.setSize(1160,680);capture(battle,"polish-mouth-and-hud.png");
        for(LevelConfig level:new LevelConfig[]{LevelConfig.FIRST,LevelConfig.SECOND}) {
            GameModel g=new GameModel(level,42L);g.start();GamePanel p=new GamePanel(g,assets,()->{});p.setSize(1160,680);capture(p,"polish-lawn-"+level.getNumber()+".png");
        }
        BufferedImage gallery=new BufferedImage(1440,500,BufferedImage.TYPE_INT_RGB);Graphics2D graphics=gallery.createGraphics();graphics.setColor(new Color(133,171,70));graphics.fillRect(0,0,1440,500);
        VisualEffect effect=VisualEffect.zombieDeath(front,0);double[] ages={0,.125,.25,.5,.8,1.1,1.5,2.2};
        for(int i=0;i<ages.length;i++) {
            effect.update(ages[i]-effect.getAge());Graphics2D cell=(Graphics2D)graphics.create();cell.translate(i%4*360,i/4*250);cell.clipRect(0,0,360,250);
            cell.setColor(new Color(67,99,35));cell.drawLine(0,210,360,210);death.draw(cell,effect,100,210);
            cell.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));cell.setColor(Color.BLACK);cell.drawString(ages[i]+"秒",10,240);cell.dispose();
        }
        graphics.dispose();ImageIO.write(gallery,"png",new File("out/original-mowed-review.png"));
        System.out.println("PASS: distinct mine/mower deaths, native crush curve and pause, muzzle-height fixed flight, HUD below lawn, rendered edge/mower reviews");
    }
    private static void capture(GamePanel panel,String name)throws Exception {BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",new File("out",name));}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

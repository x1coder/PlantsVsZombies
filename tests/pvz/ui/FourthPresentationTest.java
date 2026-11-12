package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;
import pvz.CampaignModelTest;

/** 逐帧检查新角色、地雷阶段和樱桃爆炸，并输出可供人工复核的画面。 */
public final class FourthPresentationTest {
    private FourthPresentationTest() { }
    public static void main(String[] args)throws Exception {
        SwingUtilities.invokeAndWait(()->{try {review();}catch(java.io.IOException error){throw new IllegalStateException(error);}});
        System.out.println("PASS: fourth-level preview/cards, original vault GIF frames, mine stages, cherry particle timeline, third award");
    }
    private static void review()throws java.io.IOException {
        GameAssets assets=new GameAssets();GameModel game=new GameModel(LevelConfig.FOURTH,42L);game.startIntro();
        verifyJumpAnchor(assets);
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        tick(game,3.5);capture(panel,"fourth-preview.png");CampaignModelTest.finishIntro(game);
        game.plant(PlantType.POTATO_MINE,2,4);game.plantSunflower(1,0);game.plantPeashooter(0,0);capture(panel,"potato-buried.png");
        tick(game,14.1);capture(panel,"potato-armed.png");
        PotatoMine mine=(PotatoMine)game.getPlant(2,4);PoleVaultingZombie pole=new PoleVaultingZombie(2,mine.getX()+47);game.addZombie(pole);
        BufferedImage jumps=new BufferedImage(1200,440,BufferedImage.TYPE_INT_RGB);Graphics2D gallery=jumps.createGraphics();
        gallery.setColor(new Color(132,170,68));gallery.fillRect(0,0,1200,440);
        for(int i=0;i<10;i++) {
            Graphics2D cell=(Graphics2D)gallery.create();cell.translate(i%5*240,i/5*220);cell.clipRect(0,0,240,220);
            cell.setColor(new Color(69,101,35));cell.drawLine(0,190,239,190);
            double progress=pole.isJumping()?pole.getJumpProgress():-1;
            if(!assets.drawPole(cell,145,190,pole.hasPole(),false,progress,pole.getAnimationPhase())){throw new AssertionError("新角色素材缺失");}
            cell.setFont(new Font("Microsoft YaHei",Font.PLAIN,13));cell.setColor(Color.BLACK);
            cell.drawString(String.format(java.util.Locale.ROOT,"%.2fs  %s",i*.16,pole.isJumping()?"跳跃":"步行"),8,211);cell.dispose();
            if(i==4){capture(panel,"pole-vault-mine.png");}tick(game,.16);
        }
        gallery.dispose();ImageIO.write(jumps,"png",new File("out/pole-vault-frames.png"));
        if(!mine.isAlive() || pole.hasPole() || pole.isJumping()){throw new AssertionError("完整跳跃后地雷应保留，撑杆用掉");}
        game.addZombie(new NormalZombie(2,mine.getX()+49));game.update(.02);capture(panel,"potato-explosion.png");
        ExplosionArt explosion=new ExplosionArt(assets);BufferedImage sheet=new BufferedImage(1080,560,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();
        g.setColor(new Color(113,166,52));g.fillRect(0,0,1080,560);double[] ages={0,.06,.13,.24,.4,.58};
        for(int i=0;i<ages.length;i++) {
            Graphics2D cell=(Graphics2D)g.create();cell.translate(i%3*360,i/3*280);cell.clipRect(0,0,360,280);
            explosion.draw(cell,180,133,ages[i]);cell.setColor(Color.BLACK);cell.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));cell.drawString(ages[i]+"秒",12,265);cell.dispose();
        }
        g.dispose();ImageIO.write(sheet,"png",new File("out/cherry-powie-frames.png"));
        GameModel third=new GameModel(LevelConfig.THIRD,42L);third.start();CampaignModelTest.playLevel(third,true);
        GamePanel reward=new GamePanel(third,assets,()->{});reward.setSize(1160,680);capture(reward,"potato-field-award.png");
        third.collectRewardPacket();tick(third,6.9);capture(reward,"potato-unlock.png");
        if(!third.isPotatoUnlocked() || !third.advanceLevel() || third.getLevel()!=LevelConfig.FOURTH){throw new AssertionError("第三关卡片解锁地雷、进入第四关");}
    }
    private static void verifyJumpAnchor(GameAssets assets) {
        for(double phase:new double[]{.12,.32,.44,.56,.72,.94}) {
            BufferedImage image=new BufferedImage(360,260,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();
            assets.drawPole(g,180,240,false,false,phase,0);g.dispose();long sum=0,count=0;
            for(int y=0;y<260;y++){for(int x=0;x<360;x++) {
                int pixel=image.getRGB(x,y),r=pixel>>16&255,green=pixel>>8&255,b=pixel&255;
                if((pixel>>>24)>150 && r>95 && r>green*1.5 && r>b*1.4){sum+=x;count++;}
            }}
            if(count==0 || Math.abs(sum/(double)count-180)>2){throw new AssertionError("GIF横移不能和模型横移叠加: "+phase);}
        }
    }
    private static void tick(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void capture(GamePanel panel,String name)throws java.io.IOException {
        BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",new File("out",name));
    }
}

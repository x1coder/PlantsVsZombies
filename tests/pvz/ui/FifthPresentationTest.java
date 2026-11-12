package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;
/** 使用真实新角色状态生成可复核的对照图。 */
public final class FifthPresentationTest {
    private FifthPresentationTest(){}
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();BufferedImage gallery=new BufferedImage(1000,460,BufferedImage.TYPE_INT_RGB);Graphics2D g=gallery.createGraphics();
        g.setColor(new Color(151,182,90));g.fillRect(0,0,1000,460);
        for(int i=0;i<4;i++){
            BucketheadZombie z=new BucketheadZombie(2,110+i*245);z.takeDamage(new double[]{0,350,700,1100}[i]);
            if(!assets.drawZombie(g,z,215,0)){throw new AssertionError("铁桶完整状态必须可以绘制");}
            g.setColor(Color.BLACK);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,15));g.drawString(new String[]{"完整","受损","重度破损","失去铁桶"}[i],60+i*245,240);
        }
        for(int i=0;i<3;i++){GameAssets.Key key=new GameAssets.Key[]{GameAssets.Key.WALL_NUT,GameAssets.Key.WALL_CRACK1,GameAssets.Key.WALL_CRACK2}[i];assets.draw(key,g,100+i*300,300,80,90,.4);}
        g.dispose();ImageIO.write(gallery,"png",new File("out/fifth-new-actors.png"));
        for(LevelConfig level:new LevelConfig[]{LevelConfig.FIRST,LevelConfig.FOURTH,LevelConfig.FIFTH}){
            GameModel game=new GameModel(level,42L);game.start();
            if(level==LevelConfig.FIFTH){game.plant(PlantType.WALL_NUT,2,5);game.addZombie(new BucketheadZombie(2,700));game.plantPeashooter(2,2);}
            GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D screen=image.createGraphics();panel.paint(screen);screen.dispose();ImageIO.write(image,"png",new File("out/fifth-lawn-"+level.getNumber()+".png"));
            // 统计一片区域，避免把原图的一朵黄色小花误判成泥土。
            int green=0,total=0;
            for(int y=380;y<430;y+=2){for(int x=400;x<500;x+=2){
                Color grass=new Color(image.getRGB(x,y));total++;
                if(grass.getGreen()>grass.getRed()*1.4){green++;}
            }}
            if(green<total*.8){throw new AssertionError("开放草坪不能被泥地背景覆盖："+level);}
        }
        MenuPanel menu=new MenuPanel(assets,()->{},()->{},()->{},()->{},()->{},()->{});menu.setSize(1160,680);menu.doLayout();
        BufferedImage before=menu(menu);menu.setCampaignCompleted(true);BufferedImage after=menu(menu);
        int changes=0;for(int y=390;y<570;y++){for(int x=240;x<430;x++){if(before.getRGB(x,y)!=after.getRGB(x,y)){changes++;}}}
        if(changes<200){throw new AssertionError("领取奖杯后才在主菜单显示");}
        ImageIO.write(before,"png",new File("out/fifth-menu-before-win.png"));ImageIO.write(after,"png",new File("out/fifth-menu-after-win.png"));
        System.out.println("PASS: bucket/nut native damage states and revised one/five-row lawn renders");
    }
    private static BufferedImage menu(MenuPanel panel){BufferedImage im=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=im.createGraphics();panel.paint(g);g.dispose();return im;}
}

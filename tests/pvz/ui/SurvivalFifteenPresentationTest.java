package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;
/** 新角色保留完整原骨骼，检查投掷、开盒、死亡和炮口实际出弹画面。 */
public final class SurvivalFifteenPresentationTest {
    private SurvivalFifteenPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();boolean nativeArt=!Boolean.getBoolean("pvz.assets.disabled");
        if(nativeArt){check(assets.heavyStateCount()==39,"完整特殊角色状态");gallery(assets);cannon(assets);}
        selections(assets,nativeArt);
        GameModel game=GameModel.survival(42L);game.start();game.addZombie(new GargantuarZombie(0,700));game.addZombie(new JackInTheBoxZombie(2,650,40));game.addZombie(new ImpZombie(4,600));
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/fifteen-battle"+(nativeArt?"":"-fallback")+".png").toFile());
        System.out.println("PASS: native giant/jack/imp full-state gallery, cannon release contact sequence and battle/fallback rendering");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1380,850,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(146,182,85));g.fillRect(0,0,1380,850);g.setFont(new Font("Microsoft YaHei",0,16));GameModel game=GameModel.survival(42L);game.start();
        for(int i=0;i<6;i++){
            double x=115+i*225;GargantuarZombie giant=new GargantuarZombie(2,x);if(i>0){giant.takeDamage(i<3?1100:1700);}if(i>=3){giant.update(.02,game);for(int k=0;k<(i==3?22:58);k++){giant.update(.02,game);}}
            check(assets.drawZombie(g,giant,245,1),"巨人原生状态");if(i==5){VisualEffect death=VisualEffect.zombieDeath(giant,.5);death.update(1.3);check(assets.drawAdvancedDeath(g,death,x,480),"巨人死亡");}g.setColor(Color.DARK_GRAY);g.drawString("巨人阶段 "+i,(int)x-50,275);
            JackInTheBoxZombie jack=new JackInTheBoxZombie(2,x,i>=2?.01:100);if(i==1){jack.takeDamage(200);}if(i>=2){jack.update(.02,game);for(int k=0;k<(i-2)*9;k++){jack.update(.02,game);}}check(assets.drawZombie(g,jack,515,1),"小丑开盒/断臂");g.setColor(Color.DARK_GRAY);g.drawString("开盒阶段 "+i,(int)x-50,550);
            ImpZombie imp=ImpZombie.thrown(new GargantuarZombie(2,x+65),x-220);for(int k=0;k<i*12;k++){imp.update(.02,game);} // 图集各栏固定中心，仅保留空中高度。
            var fx=Zombie.class.getDeclaredField("x");fx.setAccessible(true);fx.setDouble(imp,x);check(assets.drawZombie(g,imp,800,1),"小鬼飞行/落地");g.setColor(Color.DARK_GRAY);g.drawString("小鬼阶段 "+i,(int)x-50,830);
        }g.dispose();ImageIO.write(image,"png",Path.of("out/fifteen-native-gallery.png").toFile());
    }
    private static void cannon(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1200,400,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(146,182,85));g.fillRect(0,0,1200,400);CobCannon cannon=new CobCannon(2,1);GameModel game=new GameModel();for(int n=0;n<315;n++){cannon.update(.02,game);}check(cannon.isReady(),"炮准备");cannon.aim(650,205);for(int n=0;n<100;n++){cannon.update(.02,game);}
        for(int i=0;i<5;i++){
            double x=110+i*240;Graphics2D cell=(Graphics2D)g.create();cell.translate(x-(cannon.getX()+47),330-((2+.5)*82+35));Graphics2D plant=(Graphics2D)cell.create();plant.translate(cannon.getX()+47,240);plant.scale(.9,.9);plant.translate(-cannon.getX()-47,-240);assets.drawCannon(plant,cannon,(int)cannon.getX(),205);plant.dispose();
            for(CobProjectile shot:game.getCobProjectiles()){Graphics2D shell=(Graphics2D)cell.create();shell.translate(shot.getX(),shot.getY());shell.rotate(shot.getAngle());assets.draw(GameAssets.Key.COB_BALL,shell,(int)(-shot.getWidth()/2),(int)(-shot.getHeight()/2),(int)shot.getWidth(),(int)shot.getHeight(),0);shell.dispose();}
            cell.dispose();for(int n=0;n<2;n++){cannon.update(.02,game);for(CobProjectile shot:game.getCobProjectiles()){shot.update(.02);}}
        }g.dispose();ImageIO.write(image,"png",Path.of("out/cannon-muzzle-sequence.png").toFile());
    }
    private static void selections(GameAssets assets,boolean nativeArt)throws Exception{
        for(double scale:new double[]{.75,1,1.5}){
            GameModel game=GameModel.survival(42L);game.startIntro();for(int n=0;n<180;n++){game.update(.02);}GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
            for(PlantType type:new PlantType[]{PlantType.GATLING_PEA,PlantType.WINTER_MELON,PlantType.COB_CANNON,PlantType.SUNFLOWER,PlantType.SNOW_PEA,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.POTATO_MINE,PlantType.JALAPENO,PlantType.CHOMPER}){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,r.x+20,r.y+25,scale);for(int n=0;n<12;n++){game.update(.02);}}
            check(game.canConfirmSeeds() && game.getSeedSelectionProblem().contains("仍可"),"实际点击十张牌，升级仅提示");
            if(scale==1){BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/fifteen-purple-warning"+(nativeArt?"":"-fallback")+".png").toFile());}
            tap(panel,SeedChooserArt.START.x+40,SeedChooserArt.START.y+20,scale);for(int n=0;n<170;n++){game.update(.02);}check(game.getState()==GameState.RUNNING && game.getSeedDeck().contains(PlantType.COB_CANNON),"实际按钮可忽略底座警告开战");
        }
        GameModel preview=GameModel.survival(42L);var round=GameModel.class.getDeclaredField("survivalRound");round.setAccessible(true);round.setInt(preview,11);var prepare=GameModel.class.getDeclaredMethod("preparePreview");prepare.setAccessible(true);prepare.invoke(preview);preview.startIntro();for(int n=0;n<180;n++){preview.update(.02);}GamePanel p=new GamePanel(preview,assets,()->{});p.setSize(1160,680);BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();p.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/fifteen-preview"+(nativeArt?"":"-fallback")+".png").toFile());
    }
    private static void tap(GamePanel panel,int x,int y,double scale){panel.dispatchEvent(new java.awt.event.MouseEvent(panel,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*scale),(int)Math.round(y*scale),1,false,1));}
    private static void check(boolean b,String text){if(!b){throw new AssertionError(text);}}
}

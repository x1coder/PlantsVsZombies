package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 全部卡片实际点击、原生四人车队各状态、夜间2-2与新奖励页面。 */
public final class NightTwoPresentationTest {
    private NightTwoPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        for(double scale:new double[]{.75,1,1.5}){choices(assets,scale);}
        gallery(assets);battle(assets);
        System.out.println("PASS: all current packets contained/non-overlapping and actually selectable at 75/100/150%, ten-slot day sleeping mushrooms, native sled push/board/ride/crash/walk/arm/death/ash, nut shoulder seam and night 2-2 puff/reward presentation or fallback");
    }
    private static void choices(GameAssets assets,double scale)throws Exception{
        GameModel g=GameModel.survival(42L);g.startIntro();step(g,3.6);GamePanel panel=new GamePanel(g,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        check(g.getSelectablePlants().size()==PlantType.values().length && java.util.EnumSet.copyOf(g.getSelectablePlants()).equals(java.util.EnumSet.allOf(PlantType.class)),"生存植物全部可选");
        for(int i=0;i<g.getSelectablePlants().size();i++){
            Rectangle r=SeedChooserArt.gridBounds(i);check(SeedChooserArt.PANEL.contains(r) && !r.intersects(SeedChooserArt.START),"卡片都在木框内，不盖按钮");for(int j=0;j<i;j++){check(!r.intersects(SeedChooserArt.gridBounds(j)),"种子袋不重叠");}
            tap(panel,r.x+20,r.y+25,scale);
            if(g.getSelectablePlants().get(i)==PlantType.IMITATER){tap(panel,348,260,scale);}
            check(g.getBankPlants().contains(g.getSelectablePlants().get(i)),"每张卡真的可选 "+i);tap(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20,scale);check(g.getBankPlants().isEmpty(),"点击槽位放回");
        }
        for(PlantType t:new PlantType[]{PlantType.PUFF_SHROOM,PlantType.SUN_SHROOM,PlantType.GATLING_PEA,PlantType.COB_CANNON,PlantType.WINTER_MELON,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.POTATO_MINE,PlantType.JALAPENO,PlantType.CHOMPER}){Rectangle r=SeedChooserArt.gridBounds(g.getSelectablePlants().indexOf(t));tap(panel,r.x+20,r.y+25,scale);}
        check(g.canConfirmSeeds(),"未解锁和缺底座的牌也能携带");if(scale==1){step(g,.25);capture(panel,"night2-all-seeds.png");}tap(panel,SeedChooserArt.START.x+40,SeedChooserArt.START.y+20,scale);step(g,3.4);
        tap(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20,scale);tap(panel,GamePanel.lawnViewX(235),GamePanel.lawnViewY(205),scale);check(g.getPlant(2,2) instanceof PuffShroom,"真实槽位种小喷菇");step(g,.02);check(((PuffShroom)g.getPlant(2,2)).isAsleep(),"白天睡觉");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1260,650,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(137,169,99));g.fillRect(0,0,1260,650);g.setFont(new Font("Microsoft YaHei",0,16));
        for(int i=0;i<6;i++){
            GameModel model=GameModel.survival(42L);model.start();model.layIce(2,0);BobsledZombie sled=new BobsledZombie(2,900);model.addZombie(sled);double t=new double[]{0,5.2,6.4,6.4,6.4,6.4}[i];step(model,t);
            if(i==3){sled.takeDamage(300);}if(i>=4){sled.takeDamage(300);step(model,1.7);}if(i==5){sled.takeDamage(110);}
            double dx=65-sled.getX();setX(sled,sled.getX()+dx);for(BobsledZombie r:sled.getRiders()){setX(r,r.getX()+dx);}
            Graphics2D cell=(Graphics2D)g.create();cell.translate(i*210+8,0);cell.scale(.74,.74);assets.drawZombie(cell,sled,230,1);for(BobsledZombie r:sled.getRiders()){assets.drawZombie(cell,r,230,1);}cell.dispose();
            g.setColor(new Color(30,43,29));g.drawString(new String[]{"四人推车","跳入雪橇","乘车滑行","车体破裂","下车独立步行","断左臂"}[i],i*210+20,207);
            WallNutZombie nut=new WallNutZombie(2,100+i*210);nut.takeDamage(i%3==0?0:i%3==1?1500:3000);assets.drawZombie(g,nut,390,1);
            PuffShroom puff=new PuffShroom(2,0);puff.advanceAnimation(i*.27);if(i>=1){GameModel night=new GameModel(LevelConfig.TENTH,42L);night.addZombie(new NormalZombie(2,250));puff.update(.02,night);puff.update(i*.1,night);}assets.drawPuff(g,puff,100+i*210,460);
            VisualEffect fx=VisualEffect.zombieDeath(sled,0);fx.update(.7);assets.drawAdvancedDeath(g,fx,100+i*210,630);
        }g.dispose();save(image,"night2-characters.png");
        BobsledZombie group=new BobsledZombie(2,100);group.burn(1800);VisualEffect ash=VisualEffect.charred(group);BufferedImage burn=new BufferedImage(420,260,BufferedImage.TYPE_INT_RGB);Graphics2D b=burn.createGraphics();b.setColor(new Color(132,171,92));b.fillRect(0,0,420,260);assets.drawHeavyEffect(b,ash,85,225,true);b.dispose();save(burn,"night2-sled-ash.png");
    }
    private static void battle(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.TENTH,42L);game.start();game.plant(PlantType.PUFF_SHROOM,2,4);game.addZombie(new ConeheadZombie(2,650));step(game,.38);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);capture(panel,"night2-puff-shot.png");
        GameModel award=new GameModel(LevelConfig.NINTH,42L);award.start();pvz.CampaignModelTest.playLevel(award,false);award.collectRewardPacket();step(award,7);GamePanel reward=new GamePanel(award,assets,()->{});reward.setSize(1160,680);check(award.isAwardVisible() && award.getAwardPlant()==PlantType.PUFF_SHROOM,"实际奖励小喷菇");capture(reward,"night2-puff-award.png");
    }
    private static void setX(Zombie z,double x)throws Exception{var f=Zombie.class.getDeclaredField("x");f.setAccessible(true);f.setDouble(z,x);}
    private static void tap(GamePanel p,int x,int y,double scale){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*scale),(int)Math.round(y*scale),1,false,1));}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void capture(GamePanel p,String name)throws Exception{BufferedImage image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();p.paint(g);g.dispose();save(image,name);}
    private static void save(BufferedImage image,String name)throws Exception{ImageIO.write(image,"png",Path.of("out",Boolean.getBoolean("pvz.assets.disabled")?name.replace(".png","-fallback.png"):name).toFile());}
    private static void check(boolean v,String text){if(!v){throw new AssertionError(text);}}
}

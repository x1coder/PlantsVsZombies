package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 通过真实选卡/种植点击检查原版水生图像、咖啡、嘴部与孢子、抓取分层和下沉。 */
public final class AquaticPlantsPresentationTest {
    private AquaticPlantsPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.graphics.dir","out/no-external-graphics");
        GameAssets assets=new GameAssets();GameModel game=GameModel.poolSurvival(42);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);
        game.startIntro();step(game,3.6);check(game.getSelectablePlants().size()==PlantType.values().length,"所有现有植物都可在生存模式选择");
        for(int i=0;i<game.getSelectablePlants().size();i++){check(SeedChooserArt.gridBounds(i).getMaxY()<519,"卡牌不能挡住说明或开始按钮");}capture(panel,"aquatic-seed-chooser");
        for(PlantType type:new PlantType[]{PlantType.TANGLE_KELP,PlantType.SEA_SHROOM,PlantType.COFFEE_BEAN,PlantType.LILY_PAD,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.PUMPKIN,PlantType.JALAPENO,PlantType.CHOMPER}){
            Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,r.x+10,r.y+10);
        }
        game.chooseImitater(PlantType.SEA_SHROOM);tap(panel,SeedChooserArt.START.x+50,SeedChooserArt.START.y+20);step(game,3.4);
        set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);
        plant(panel,0,2,3);plant(panel,1,3,2);step(game,.02);
        check(game.getPlant(2,3) instanceof TangleKelp && game.getPlant(3,2) instanceof SeaShroom && game.getLilyPad(3,2)==null,"真实点击直接种入裸水格");
        check(game.getPlant(3,2).isAsleep(),"白天使用原睡眠动作");capture(panel,"aquatic-planted-asleep");
        plant(panel,2,3,2);step(game,2.1);check(!game.getPlant(3,2).isAsleep(),"水上咖啡唤醒");
        NormalZombie seaTarget=new NormalZombie(3,game.getPlant(3,2).getX()+160);seaTarget.applyButter();game.addZombie(seaTarget);step(game,.4);
        check(game.getProjectiles().stream().anyMatch(p->p.getSourceType()==PlantType.SEA_SHROOM),"实际发出海蘑菇孢子");capture(panel,"aquatic-sea-shooting");
        TangleKelp kelp=(TangleKelp)game.getPlant(2,3);BucketheadZombie target=new BucketheadZombie(2,kelp.getX()+35);game.addZombie(target);step(game,.02);check(target.isEntangled(),"真实抓取目标");capture(panel,"aquatic-grab-start");
        step(game,.12);capture(panel,"aquatic-grab-wrapped");step(game,.5);check(target.getKelpSink()>0,"目标向水下移动");capture(panel,"aquatic-grab-sinking");
        step(game,.22);check(game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.KELP_SPLASH),"原水花动画在拖入后播放");capture(panel,"aquatic-grab-splash");
        step(game,.22);check(!target.isAlive() && game.getPlant(2,3)==null,"水下结算，不留下普通尸体");
        mouth(panel);imitations(panel);
        check(assets.localCharacters.portrait(GameAssets.Key.TANGLE_KELP)!=null && assets.localCharacters.portrait(GameAssets.Key.SEA_SHROOM)!=null,"图鉴读取原素材头像");
        System.out.println("PASS: 45-card native chooser, actual bare-water clicks/coffee/spores, original mouth alignment, Kelp front/back wrapping/sink/splash/removal, white aquatic imitater and screenshots");
    }
    private static void mouth(GamePanel panel)throws Exception{
        SeaShroom plant=new SeaShroom(2,2);var age=PuffShroom.class.getDeclaredField("actionAge");age.setAccessible(true);age.setDouble(plant,PuffShroom.FIRE_AT);
        BufferedImage image=new BufferedImage(250,240,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();panel.drawPlantPose(g,plant,120,160);g.dispose();
        var tip=ActorGeometry.sporeLaunch(PlantType.SEA_SHROOM);int x=(int)Math.round(120+tip.x()*GameModel.poolSurvival(42).actorWidthScale()),y=(int)Math.round(160+tip.y()),opaque=0;
        for(int py=y-4;py<=y+4;py++){for(int px=x-4;px<=x+4;px++){if((image.getRGB(px,py)>>>24)>160){opaque++;}}}
        check(opaque>15,"孢子发射点必须在原嘴口附近，不能复用小喷菇的高度");
        ImageIO.write(image,"png",Path.of("out/aquatic-sea-mouth.png").toFile());
    }
    private static void imitations(GamePanel panel)throws Exception{
        for(PlantType type:new PlantType[]{PlantType.TANGLE_KELP,PlantType.SEA_SHROOM}){
            Plant plant=type.create(2,2);set(plant,Plant.class,"imitated",true);BufferedImage image=new BufferedImage(250,240,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();panel.drawPlantPose(g,plant,120,160);g.dispose();int count=0;
            for(int p:image.getRGB(0,0,250,240,null,0,250)){if((p>>>24)>180){count++;check(Math.max(p>>16&255,Math.max(p>>8&255,p&255))-Math.min(p>>16&255,Math.min(p>>8&255,p&255))<=4,"模仿出的水生植物保持白灰色");}}
            check(count>200,"模仿者必须有完整原版形象");
        }
    }
    private static void plant(GamePanel panel,int card,int row,int col){tap(panel,GamePanel.CARD_X+card*GamePanel.CARD_SPACING+15,GamePanel.CARD_Y+20);tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object object,String key,Object value)throws Exception{set(object,object.getClass(),key,value);}
    private static void set(Object object,Class<?> owner,String key,Object value)throws Exception{var f=owner.getDeclaredField(key);f.setAccessible(true);f.set(object,value);}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

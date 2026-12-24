package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 检查原版绘制与无素材回退；截图来自游戏面板的真实绘制。 */
public final class NightThreePresentationTest {
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        GameModel night=new GameModel(LevelConfig.ELEVENTH,42);night.start();
        GamePanel panel=new GamePanel(night,assets,()->{});panel.setSize(1160,680);
        tap(panel,GamePanel.CARD_X+3*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
        tap(panel,GamePanel.lawnViewX(329),GamePanel.lawnViewY(205));
        if(!(night.getPlant(2,3) instanceof FumeShroom)){throw new AssertionError("默认第四张牌可实际种大喷菇");}
        night.addZombie(new ScreenDoorZombie(2,615));night.addZombie(new NormalZombie(2,722));step(night,.61);
        if(night.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.FUME_CLOUD)){throw new AssertionError("紫烟必须来自实际攻击");}
        BufferedImage battle=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=battle.createGraphics();panel.paint(g);g.dispose();
        boolean disabled=Boolean.getBoolean("pvz.assets.disabled");
        ImageIO.write(battle,"png",Path.of(disabled?"out/night3-fume-fallback.png":"out/night3-fume.png").toFile());

        BufferedImage gallery=new BufferedImage(1080,345,BufferedImage.TYPE_INT_RGB);g=gallery.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(new Color(106,155,82));g.fillRect(0,0,1080,345);g.setFont(new Font("Microsoft YaHei",Font.BOLD,16));
        for(int i=0;i<3;i++){
            int x=130+325*i;
            boolean nativeFume=assets.fumes.plant(g,PlantType.FUME_SHROOM,x,100,.5,i==1?.49:-1,.83,i==2);
            boolean nativeGloom=assets.fumes.plant(g,PlantType.GLOOM_SHROOM,x,245,.55,i==1?.88:-1,2,i==2);
            if(nativeFume==disabled || nativeGloom==disabled){throw new AssertionError("两种蘑菇都要有原动画或回退");}
            if(i==2){assets.fumes.plant(g,PlantType.COFFEE_BEAN,x+12,245,.7,-1,1,false);}
            if(i==1){VisualEffect fx=new VisualEffect(VisualEffect.Kind.GLOOM_CLOUD,0,0,PlantType.GLOOM_SHROOM);fx.update(.16);assets.fumes.cloud(g,fx,x,245);}
            g.setFont(new Font("Microsoft YaHei",Font.BOLD,16));g.setColor(Color.WHITE);g.drawString(new String[]{"待机","喷射","睡眠 / 咖啡豆"}[i],x-30,325);
        }
        g.dispose();
        ImageIO.write(gallery,"png",Path.of(disabled?"out/night3-mushrooms-fallback.png":"out/night3-mushrooms.png").toFile());
        checkCoffeePlacement(assets,disabled);
        System.out.println("PASS: 2-3 real card placement, shield encounter and visible fume, native or fallback gallery and Coffee Bean placement");
    }
    private static void checkCoffeePlacement(GameAssets assets,boolean disabled)throws Exception{
        GameModel game=GameModel.survival(42L);
        game.startIntro();
        step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.FUME_SHROOM,PlantType.COFFEE_BEAN,PlantType.PEASHOOTER,
                PlantType.SUNFLOWER,PlantType.WALL_NUT,PlantType.GLOOM_SHROOM,PlantType.PUFF_SHROOM,PlantType.SUN_SHROOM,PlantType.JALAPENO,PlantType.CHOMPER}){
            game.toggleSeed(type);
        }
        if(!game.confirmSeeds()){throw new AssertionError("携带咖啡豆进入生存模式");}
        step(game,3.6);
        GamePanel panel=new GamePanel(game,assets,()->{});
        panel.setSize(1160,680);
        int x=GamePanel.lawnViewX(329),y=GamePanel.lawnViewY(205);
        tap(panel,GamePanel.CARD_X+25,GamePanel.CARD_Y+30);
        tap(panel,x,y);
        Plant mushroom=game.getPlant(2,3);
        if(!(mushroom instanceof FumeShroom) || !mushroom.isAsleep()){throw new AssertionError("白天种下休眠大喷菇");}
        tap(panel,GamePanel.CARD_X+GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,System.currentTimeMillis(),0,x,y,0,false));
        BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        panel.paint(g);
        tap(panel,x,y);
        step(game,.64);
        if(mushroom.getCoffee()==null){throw new AssertionError("点击后咖啡豆挂在蘑菇上");}
        panel.paint(g);
        g.dispose();
        ImageIO.write(image,"png",Path.of(disabled?"out/coffee-placement-fallback.png":"out/coffee-placement.png").toFile());
        step(game,1.4);
        if(mushroom.isAsleep() || mushroom.getCoffee()!=null){throw new AssertionError("咖啡豆消耗并唤醒蘑菇");}
    }
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),0,x,y,1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel model,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){model.update(.02);}}
}

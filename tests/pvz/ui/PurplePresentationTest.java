package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;

/** 真实坐标点击选卡、升级、两格铲除与手动瞄准；含缩放与无素材回退。 */
public final class PurplePresentationTest {
    private PurplePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        SwingUtilities.invokeAndWait(()->{try{for(double scale:new double[]{1,.75,1.5}){clicks(assets,scale);}if(!Boolean.getBoolean("pvz.assets.disabled")){gallery(assets);}}catch(Exception e){throw new IllegalStateException(e);}});
        if(args.length>0 && args[0].equals("ui")){window(assets);}
        System.out.println("PASS: wooden seed chooser, ten slots, actual ice-melon/cannon upgrades and two-cell aiming/cancel/shovel at 75/100/150%, paused render, native red-paper damage/lost-arm/death and purple animation gallery");
    }
    private static GameModel choose(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        check(game.isChoosingSeeds(),"进入选卡界面");for(int i=0;i<14;i++){check(SeedChooserArt.PANEL.contains(SeedChooserArt.gridBounds(i)),"十四张卡均在木框内");}
        if(scale==1){capture(panel,"purple-seed-chooser.png");}
        return game;
    }
    private static void clicks(GameAssets assets,double scale)throws Exception{
        GameModel game=choose(assets,scale);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        PlantType[] deck={PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.WINTER_MELON,PlantType.COB_CANNON,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.JALAPENO,PlantType.CHOMPER};
        for(PlantType type:deck){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,r.x+20,r.y+25,1);step(game,.22);render(panel);}
        check(game.getBankPlants().size()==10 && game.canConfirmSeeds(),"实际选择十张并校验升级底座");if(scale==1){capture(panel,"purple-seeds-selected.png");}
        tap(panel,SeedChooserArt.START.x+40,SeedChooserArt.START.y+20,1);step(game,3.4);check(game.getState()==GameState.RUNNING,"确认后回到草坪");set(game,"sunshine",20000);
        card(panel,1);cell(panel,2,0);card(panel,2);cell(panel,2,0);check(game.getPlant(2,0) instanceof WinterMelon,"点击紫卡升级西瓜");
        card(panel,0);cell(panel,3,1);step(game,7.52);card(panel,0);cell(panel,3,2);card(panel,3);cell(panel,3,2);check(game.getPlant(3,1) instanceof CobCannon && game.getPlant(3,2)==game.getPlant(3,1),"点击右底座生成两格炮");
        CobCannon cannon=(CobCannon)game.getPlant(3,1);step(game,6.3);check(cannon.isReady(),"装填完毕");
        cell(panel,3,2);tap(panel,GamePanel.lawnViewX(650),GamePanel.lawnViewY(205),3);check(cannon.isReady(),"右键取消而不发射");cell(panel,3,1);tap(panel,GamePanel.lawnViewX(650),GamePanel.lawnViewY(205),1);check(cannon.getCannonState()==CobCannon.State.FIRING,"点击炮再点击落点");
        game.addZombie(new RedEyeNewspaperZombie(1,660));step(game,2.2);check(game.getCobProjectiles().size()==1,"抬炮后真实炮弹升空");if(scale==1){capture(panel,"purple-upgrades-battle.png");}
        game.togglePause();BufferedImage paused=render(panel);step(game,.6);check(same(paused,render(panel)),"暂停全部新动画与弹道");game.togglePause();
        int flying=game.getCobProjectiles().size();panel.selectShovel();cell(panel,3,2);check(game.getPlant(3,1)==null && game.getPlant(3,2)==null,"铲右格移除整门炮");check(game.getCobProjectiles().size()==flying,"已飞出的炮弹不随铲炮消失");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage sheet=new BufferedImage(1180,670,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();g.setColor(new Color(134,178,76));g.fillRect(0,0,1180,670);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));g.setColor(Color.DARK_GRAY);
        CobCannon cannon=new CobCannon(2,0);GameModel fixture=new GameModel();for(int i=0;i<6;i++){
            int x=50+i*195;assets.drawPult(g,PlantType.WINTER_MELON,x+55,90,.5,i==0?-1:(i-1)*.2,false);assets.drawCannon(g,cannon,x,285);g.setColor(Color.DARK_GRAY);g.drawString(cannon.getCannonState().toString(),x,340);
            if(i==0){for(int n=0;n<255;n++){cannon.update(.02,fixture);}}else if(i==1){for(int n=0;n<60;n++){cannon.update(.02,fixture);}}else if(i==2){cannon.aim(650,205);for(int n=0;n<40;n++){cannon.update(.02,fixture);}}else{for(int n=0;n<40;n++){cannon.update(.02,fixture);}}
        }
        for(int i=0;i<6;i++){
            RedEyeNewspaperZombie red=new RedEyeNewspaperZombie(2,95+i*195);if(i==1){red.takeDamage(160);}if(i==2){red.takeDamage(310);}if(i>=3){red.takeDamage(i==3?450:i==4?1500:2500);red.update(.02,fixture);for(int n=0;n<85;n++){red.update(.02,fixture);}}
            check(assets.drawZombie(g,red,610,.5),"红眼各状态有完整原骨骼");if(i==5){VisualEffect death=VisualEffect.zombieDeath(red,.5);death.update(.7);check(assets.drawAdvancedDeath(g,death,red.getX(),640),"红眼死亡仍是本类型");}
        }g.dispose();ImageIO.write(sheet,"png",Path.of("out/purple-native-gallery.png").toFile());
    }
    private static void window(GameAssets assets)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);JFrame frame=new JFrame("选卡与紫卡验证");try{GamePanel panel=new GamePanel(game,assets,()->{});frame.setContentPane(panel);frame.pack();frame.setLocationRelativeTo(null);frame.setVisible(true);check(panel.isShowing(),"真实窗口可见");capture(panel,"purple-chooser-window.png");}catch(Exception e){throw new IllegalStateException(e);}finally{frame.dispose();}
        });
    }
    private static void card(GamePanel p,int index){tap(p,GamePanel.CARD_X+index*GamePanel.CARD_SPACING+15,GamePanel.CARD_Y+20,1);}
    private static void cell(GamePanel p,int row,int col){tap(p,GamePanel.lawnViewX((col+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY((row+.5)*GameConfig.CELL_HEIGHT),1);}
    private static void tap(GamePanel p,int x,int y,int button){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*p.getWidth()/1160.0),(int)Math.round(y*p.getHeight()/680.0),1,false,button));}
    private static BufferedImage render(GamePanel p){BufferedImage image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();p.paint(g);g.dispose();return image;}
    private static void capture(GamePanel p,String name)throws Exception{if(Boolean.getBoolean("pvz.assets.disabled")){name=name.replace(".png","-fallback.png");}ImageIO.write(render(p),"png",Path.of("out",name).toFile());}
    private static boolean same(BufferedImage a,BufferedImage b){return java.util.Arrays.equals(a.getRGB(0,0,a.getWidth(),a.getHeight(),null,0,a.getWidth()),b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));}
    private static void set(Object object,String name,Object value)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);field.set(object,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

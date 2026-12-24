package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioSystem;
import pvz.model.*;
import pvz.CampaignModelTest;

/** 检查第25张种子袋真实可点、池中升级、跨行尾刺和原生角色动作。 */
public final class SurvivalThirtyPresentationTest {
    private SurvivalThirtyPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            check(assets.thirtyArt.stateCount()==114 && assets.has(GameAssets.Key.CATTAIL_CARD) && assets.has(GameAssets.Key.BALLOON) && assets.has(GameAssets.Key.DIGGER),"新角色图集和紫卡完整预载");
            check(assets.image(GameAssets.Key.SPIKE).getWidth()>assets.image(GameAssets.Key.SPIKE).getHeight(),"飞行物使用原版水平红色针弹，不能拿尾巴上的弯刺拉伸代替");
        }
        for(double scale:new double[]{.75,1,1.5}){clicks(assets,scale);}
        BufferedImage chart=new BufferedImage(1100,510,BufferedImage.TYPE_INT_RGB);Graphics2D g=chart.createGraphics();g.setColor(new Color(126,170,81));g.fillRect(0,0,1100,510);
        for(int i=0;i<5;i++){
            BalloonZombie z=new BalloonZombie(0,110+i*215);if(i>0){GameModel game=GameModel.poolSurvival(42);z.pop(game);if(i>1){z.update(1.2,game);}}if(i==3){z.takeDamage(110);}
            assets.drawZombie(g,z,225,i*.4);
            DiggerZombie d=new DiggerZombie(0,110+i*215);set(d,"state",i==0?DiggerZombie.State.TUNNELING:i==1?DiggerZombie.State.RISING:i==2?DiggerZombie.State.DIZZY:DiggerZombie.State.WALKING);set(d,"age",.45);
            if(i==4){d.takeDamage(220);}
            assets.drawZombie(g,d,482,i*.3);
        }
        g.dispose();ImageIO.write(chart,"png",proofPath("out/survival30-native-poses.png").toFile());
        for(String cue:new String[]{"balloonpop","diggerloop"}){
            try(var input=AudioSystem.getAudioInputStream(SurvivalThirtyPresentationTest.class.getResource("/audio/"+cue+".wav"))){check(input.getFrameLength()>1000 && input.getFormat().getSampleSizeInBits()==16,"原声音频可用JDK解码");}
        }
        System.out.println("PASS: current seed cards inside chooser, actual cattail/lily clicks at 75/100/150%, native/fallback living/death poses, shared pool coordinates and original PCM pop/dig audio");
    }
    private static void clicks(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.poolSurvival(42);game.startIntro();step(game,3.6);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int i=0;i<game.getSelectablePlants().size();i++){
            Rectangle r=SeedChooserArt.gridBounds(i);check(SeedChooserArt.PANEL.contains(r) && r.y+r.height<519,"所有卡片都在木框与说明区之间");
        }
        for(PlantType type:new PlantType[]{PlantType.CATTAIL,PlantType.LILY_PAD,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.KERNEL_PULT,PlantType.COB_CANNON,PlantType.WALL_NUT,PlantType.JALAPENO,PlantType.CHOMPER}){
            Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));tap(panel,r.x+r.width/2,r.y+r.height/2);
        }
        check(game.getBankPlants().size()==10 && game.getBankPlants().get(0)==PlantType.CATTAIL,"最后一行猫尾草确实响应鼠标");
        if(scale==1){capture(panel,"out/survival30-seed-chooser.png");}
        tap(panel,SeedChooserArt.START.x+90,SeedChooserArt.START.y+25);CampaignModelTest.finishIntro(game);set(game,"sunshine",2000);
        tap(panel,GamePanel.CARD_X+GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+25);
        cell(panel,2,1);check(game.getLilyPad(2,1)!=null,"先种莲叶");
        tap(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+25);cell(panel,2,1);
        check(game.getPlant(2,1) instanceof Cattail && game.getLilyPad(2,1)==null,"实际点击紫卡升级莲叶");
        game.addZombie(new BalloonZombie(0,590));game.addZombie(new BalloonZombie(3,650));game.addZombie(new DiggerZombie(1,90));step(game,.5);
        check(game.getSpikes().size()>0,"真实发射追踪弹");
        if(scale==1){capture(panel,"out/survival30-pool-battle.png");}
        for(Zombie z:game.getZombies()){
            BufferedImage image=new BufferedImage(240,280,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();VisualEffect effect=VisualEffect.zombieDeath(z,game.getElapsed());effect.update(.6);
            check(assets.drawAdvancedDeath(g,effect,120,250)==!Boolean.getBoolean("pvz.assets.disabled"),"新角色专属倒地已接入");g.dispose();
        }
    }
    private static void cell(GamePanel panel,int row,int col){tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void capture(GamePanel panel,String file)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",proofPath(file).toFile());}
    private static Path proofPath(String file){return Path.of(Boolean.getBoolean("pvz.assets.disabled")?file.replace(".png","-fallback.png"):file);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

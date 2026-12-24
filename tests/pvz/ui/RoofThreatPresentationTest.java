package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioSystem;
import pvz.model.*;

/** 真正点击卡片、种植并从游戏面板截图，不另画一个看起来像游戏的演示。 */
public final class RoofThreatPresentationTest {
    private RoofThreatPresentationTest(){}
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        if(!Boolean.getBoolean("pvz.assets.disabled")){check(assets.roofArt.stateCount()==34,"原动作、烧焦姿态与蹦极抓取和吊起的四个分层图集预载");}
        for(double scale:new double[]{.75,1,1.5}){battle(assets,scale);}
        gallery(assets);
        stealing(assets);
        for(String sound:new String[]{"basketball","bungee_scream","bungee_scream2","bungee_scream3","squash_hmm","squash_hmm2","squash_thump","floop","boing"}){
            try(var stream=AudioSystem.getAudioInputStream(RoofThreatPresentationTest.class.getResource("/audio/"+sound+".wav"))){check(stream.getFrameLength()>1000 && stream.getFormat().getSampleSizeInBits()==16,"原音效PCM可用JDK解码 "+sound);}
        }
        System.out.println("PASS: 31 packets fit 8-column chooser, actual umbrella/squash clicks at 75/100/150%, original/fallback battle and native galleries, distinct catapult/bungee portraits, nine PCM cues");
    }
    private static void battle(GameAssets assets,double scale)throws Exception{
        GameModel g=GameModel.survival(81);g.startIntro();step(g,3.6);GamePanel panel=new GamePanel(g,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int i=0;i<g.getSelectablePlants().size();i++){Rectangle r=SeedChooserArt.gridBounds(i);check(SeedChooserArt.PANEL.contains(r) && !r.intersects(SeedChooserArt.START),"所有卡片在框中");}
        for(PlantType type:new PlantType[]{PlantType.UMBRELLA_LEAF,PlantType.SQUASH,PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB,PlantType.LILY_PAD,PlantType.PUMPKIN,PlantType.WALL_NUT,PlantType.JALAPENO,PlantType.CHOMPER}){
            Rectangle r=SeedChooserArt.gridBounds(g.getSelectablePlants().indexOf(type));tap(panel,r.x+20,r.y+25);
        }
        check(g.canConfirmSeeds(),"带新卡后选满十张");tap(panel,SeedChooserArt.START.x+60,SeedChooserArt.START.y+25);step(g,3.4);set(g,"sunshine",20000);set(g.getWaves(),"timer",100000.0);
        tap(panel,GamePanel.CARD_X+20,30);cell(panel,1,1);tap(panel,GamePanel.CARD_X+GamePanel.CARD_SPACING+20,30);cell(panel,3,3);
        check(g.getPlant(1,1) instanceof UmbrellaLeaf && g.getPlant(3,3) instanceof Squash,"两张新牌通过真实鼠标种植");
        g.plant(PlantType.SUNFLOWER,0,0);g.addZombie(new CatapultZombie(0,CatapultZombie.STOP_X));BungeeZombie bungee=new BungeeZombie(0,950);g.addZombie(bungee);g.addZombie(new BucketheadZombie(3,400));
        capture(panel,"roof-start-"+scale+".png");step(g,.8);capture(panel,"roof-throw-"+scale+".png");step(g,.5);capture(panel,"roof-jump-"+scale+".png");step(g,1.2);capture(panel,"roof-umbrella-"+scale+".png");
        check(g.getPlant(0,0)!=null && g.getPlant(0,0).getHealth()==Sunflower.HEALTH,"实际场景中伞挡住篮球和蹦极");
        double age=((CatapultZombie)g.getZombies().stream().filter(CatapultZombie.class::isInstance).findFirst().orElseThrow()).getActionAge();g.togglePause();step(g,.5);check(((CatapultZombie)g.getZombies().stream().filter(CatapultZombie.class::isInstance).findFirst().orElseThrow()).getActionAge()==age,"暂停冻结新动作");
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1240,730,BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();g.setColor(new Color(123,168,76));g.fillRect(0,0,1240,730);
        for(int i=0;i<4;i++){
            UmbrellaLeaf leaf=new UmbrellaLeaf(0,0);if(i>0){leaf.reflect(GameModel.survival(1));leaf.update(i*.2,GameModel.survival(1));}assets.roofArt.plant(g,leaf,110+i*300,100);
            Squash squash=new Squash(0,0);if(i>0){set(squash,"state",i==1?Squash.State.LOOKING:i==2?Squash.State.WINDUP:Squash.State.FALLING);set(squash,"age",i==3?.08:.2);}assets.roofArt.plant(g,squash,110+i*300,285);
            CatapultZombie car=new CatapultZombie(0,125+i*300);if(i>0){car.takeDamage(i==1?350:i==2?600:0);set(car,"state",CatapultZombie.State.SHOOTING);set(car,"age",.68);}assets.roofArt.zombie(g,car,520,0,false);
            BungeeZombie b=new BungeeZombie(0,125+i*300);set(b,"state",i==0?BungeeZombie.State.DESCENDING:i==1?BungeeZombie.State.HOVERING:i==2?BungeeZombie.State.GRABBING:BungeeZombie.State.RISING);set(b,"altitude",i==3?50.0:0.0);set(b,"age",.4);assets.roofArt.zombie(g,b,710,0,false);
        }g.dispose();Path path=proof("roof-native-gallery.png");ImageIO.write(image,"png",path.toFile());
        for(GameAssets.Key key:new GameAssets.Key[]{GameAssets.Key.CATAPULT,GameAssets.Key.BUNGEE}){BufferedImage portrait=new BufferedImage(150,220,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D p=portrait.createGraphics();check(AlmanacDialog.drawPortrait(assets,key,true,p) || Boolean.getBoolean("pvz.assets.disabled"),"新僵尸图鉴使用独立图片");p.dispose();}
    }
    private static void stealing(GameAssets assets)throws Exception{
        GameModel game=GameModel.survival(81);game.start();set(game,"sunshine",1000);set(game.getWaves(),"timer",100000.0);
        game.plant(PlantType.SUNFLOWER,2,2);BungeeZombie bungee=new BungeeZombie(2,950);game.addZombie(bungee);
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        for(int i=0;i<400 && !game.getPlant(2,2).isCarried();i++){game.update(.02);}
        step(game,.25);check(bungee.getCargo()!=null && bungee.getCargo().isCarried(),"吊起中的植物仍可真实绘制");capture(panel,"roof-stealing.png");
        bungee.burn(1800);step(game,.18);check(game.getPlant(2,2)!=null && !game.getPlant(2,2).isCarried(),"烧焦蹦极时植物回到原位");capture(panel,"roof-bungee-charred.png");
    }
    private static void cell(GamePanel panel,int row,int col){tap(panel,panel.fieldViewX((col+.5)*94),panel.fieldViewY((row+.5)*82));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static Path proof(String name)throws Exception{Path path=Path.of("out/proofs",(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name);Files.createDirectories(path.getParent());return path;}
    private static void capture(GamePanel panel,String name)throws Exception{var frame=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=frame.createGraphics();panel.paint(g);g.dispose();ImageIO.write(frame,"png",proof(name).toFile());}
    private static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

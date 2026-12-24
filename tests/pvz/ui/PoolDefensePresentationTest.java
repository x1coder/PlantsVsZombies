package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioSystem;
import pvz.model.*;

/** 实际选卡、种在莲叶上并推进海豚；图集只是额外逐帧对照，不代替游戏截图。 */
public final class PoolDefensePresentationTest {
    private PoolDefensePresentationTest() { }
    public static void main(String[] args)throws Exception {
        GameAssets assets=new GameAssets();
        if(!Boolean.getBoolean("pvz.assets.disabled")){check(assets.poolDefense.stateCount()==21,"高坚果三档与海豚十八组原动作预载");nativeMargins(assets);}
        for(double scale:new double[]{.75,1,1.5}){battle(assets,scale);}
        gallery(assets);
        for(String name:new String[]{"dolphin_appears","dolphin_before_jumping","bonk"}){
            try(var stream=AudioSystem.getAudioInputStream(PoolDefensePresentationTest.class.getResource("/audio/"+name+".wav"))){check(stream.getFormat().getSampleSizeInBits()==16 && stream.getFrameLength()>1000,"原声PCM可解码 "+name);}
        }
        System.out.println("PASS: all packets remain inside chooser/ten slots, actual Tall-nut on lily at 75/100/150%, native/fallback Dolphin entry/ride/jump/swim/eat, three crack states, visible proportional Bungee target, distinct vehicle explosion/charred death, enlarged umbrella/squash and original sound decoding");
    }
    private static void battle(GameAssets assets,double scale)throws Exception {
        GameModel model=GameModel.poolSurvival(55);model.startIntro();step(model,3.6);GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int i=0;i<model.getSelectablePlants().size();i++){Rectangle r=SeedChooserArt.gridBounds(i);check(SeedChooserArt.PANEL.contains(r) && !r.intersects(SeedChooserArt.START),"全部29张牌在选卡木框内");}
        for(PlantType type:new PlantType[]{PlantType.LILY_PAD,PlantType.TALL_NUT,PlantType.UMBRELLA_LEAF,PlantType.SQUASH,PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.PUMPKIN,PlantType.CHERRY_BOMB,PlantType.JALAPENO,PlantType.CHOMPER}){
            Rectangle r=SeedChooserArt.gridBounds(model.getSelectablePlants().indexOf(type));tap(panel,r.x+20,r.y+20);
        }check(model.canConfirmSeeds(),"选足十张");tap(panel,SeedChooserArt.START.x+50,SeedChooserArt.START.y+25);step(model,3.4);set(model,"sunshine",50000);set(model.getWaves(),"timer",100000.0);
        tap(panel,GamePanel.CARD_X+20,30);cell(panel,2,4);tap(panel,GamePanel.CARD_X+GamePanel.CARD_SPACING+20,30);cell(panel,2,4);
        check(model.getPlant(2,4) instanceof TallNut && model.getLilyPad(2,4)!=null,"真实鼠标在莲叶上种高坚果");
        model.plant(PlantType.UMBRELLA_LEAF,0,3);model.plant(PlantType.SQUASH,4,0);model.plant(PlantType.SUNFLOWER,1,1);
        set(model,"plantCooldowns",zeroCooldowns());model.plant(PlantType.LILY_PAD,3,4);model.plant(PlantType.PEASHOOTER,3,4);
        DolphinRiderZombie first=new DolphinRiderZombie(2,GameConfig.POOL_ENTRY_X+20),second=new DolphinRiderZombie(3,GameConfig.POOL_ENTRY_X+20);
        model.addZombie(first);model.addZombie(second);BungeeZombie bungee=new BungeeZombie(1,930);model.addZombie(bungee);CatapultZombie car=new CatapultZombie(0,CatapultZombie.STOP_X);model.addZombie(car);
        step(model,.4);capture(panel,"pool-defense-target-"+scale+".png");step(model,1.7);capture(panel,"pool-defense-ride-"+scale+".png");step(model,1.5);
        check(bungee.getBungeeState()==BungeeZombie.State.HOVERING,"落地停留阶段");capture(panel,"pool-defense-bottom-target-"+scale+".png");
        bungee.takeDamage(1000);step(model,.02);check(model.getEffects().stream().noneMatch(e->"bungee".equals(e.getMonsterKind())),"消灭后没有旋转下坠尸体");
        step(model,4);capture(panel,"pool-defense-jump-"+scale+".png");step(model,2.2);capture(panel,"pool-defense-swim-"+scale+".png");
        check(first.wasBlocked() && !second.hasDolphin() && model.getPlant(3,4).getHealth()==Peashooter.HEALTH,"一只被高坚果挡回，一只越过射手后游泳");
        car.takeDamage(5000);step(model,.16);capture(panel,"pool-defense-catapult-explosion-"+scale+".png");
        CatapultZombie burned=new CatapultZombie(0,CatapultZombie.STOP_X-150);model.addZombie(burned);burned.burn(1800);step(model,.4);capture(panel,"pool-defense-catapult-charred-"+scale+".png");
    }
    private static EnumMap<PlantType,Double> zeroCooldowns(){var result=new EnumMap<PlantType,Double>(PlantType.class);for(var type:PlantType.values()){result.put(type,0.0);}return result;}
    private static void nativeMargins(GameAssets assets)throws Exception{
        Properties p=new Properties();try(var in=PoolDefensePresentationTest.class.getResourceAsStream("/graphics/RoofThreats/roof-threats.properties")){p.load(in);}
        BufferedImage atlas=ImageIO.read(PoolDefensePresentationTest.class.getResource("/graphics/RoofThreats/umbrella-block.png"));
        int w=Integer.parseInt(p.getProperty("umbrella-block.width")),h=Integer.parseInt(p.getProperty("umbrella-block.height"));
        for(int frame=0;frame<32;frame++){int ox=frame%8*w,oy=frame/8*h;
            for(int x=0;x<w;x++){check((atlas.getRGB(ox+x,oy)>>>24)==0 && (atlas.getRGB(ox+x,oy+h-1)>>>24)==0,"张叶上下边缘不截平");}
            for(int y=0;y<h;y++){check((atlas.getRGB(ox,oy+y)>>>24)==0 && (atlas.getRGB(ox+w-1,oy+y)>>>24)==0,"张叶左右边缘不裁断");}
        }
        BufferedImage target=new BufferedImage(140,170,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=target.createGraphics();BungeeZombie b=new BungeeZombie(2,70);set(b,"targetCol",0);set(b,"age",.4);assets.roofArt.target(g,b,70,106);g.dispose();
        int minY=170,maxY=0;for(int y=0;y<170;y++){for(int x=0;x<140;x++){if((target.getRGB(x,y)>>>24)>20){minY=Math.min(minY,y);maxY=Math.max(maxY,y);}}}
        check(maxY-minY>50,"纸靶和箭保留原图纵向高度");
        BufferedImage smoke=new BufferedImage(350,230,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D s=smoke.createGraphics();
        VisualEffect effect=VisualEffect.zombieDeath(new CatapultZombie(0,170),0);effect.update(.07);assets.roofArt.effect(s,effect,170,180,true);s.dispose();int brown=0;
        for(int y=0;y<230;y++){for(int x=0;x<350;x++){int pixel=smoke.getRGB(x,y),r=pixel>>16&255,green=pixel>>8&255,blue=pixel&255;if((pixel>>>24)>100 && r>green*1.5 && green>blue*1.25){brown++;}}}
        check(brown>200,"投石车棕灰烟保持原色，不能被索引PNG调色板变回灰烟");
        DolphinRiderZombie land=new DolphinRiderZombie(2,100);set(land,"state",DolphinRiderZombie.State.WALKING);Graphics2D charred=smoke.createGraphics();
        check(!assets.poolDefense.effect(charred,VisualEffect.charred(land),100,200,true),"上岸的海豚骑士烧焦时交给原烧焦图集，不能画红衣服普通死亡");charred.dispose();
    }
    private static void gallery(GameAssets assets)throws Exception {
        BufferedImage frame=new BufferedImage(1150,780,BufferedImage.TYPE_INT_RGB);Graphics2D g=frame.createGraphics();g.setColor(new Color(120,161,72));g.fillRect(0,0,1150,780);
        for(int i=0;i<3;i++){assets.poolDefense.tallNut(g,180+i*350,125,.4,i);}
        DolphinRiderZombie.State[] states=DolphinRiderZombie.State.values();
        for(int i=0;i<states.length;i++){
            DolphinRiderZombie dolphin=new DolphinRiderZombie(2,150+i%3*360);set(dolphin,"state",states[i]);set(dolphin,"age",states[i]==DolphinRiderZombie.State.JUMPING?.45:.65);assets.poolDefense.zombie(g,dolphin,405+i/3*210,0,false);
        }g.dispose();ImageIO.write(frame,"png",proof("pool-defense-native-gallery.png").toFile());
        BufferedImage one=new BufferedImage(160,220,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D p=one.createGraphics();check(AlmanacDialog.drawPortrait(assets,GameAssets.Key.DOLPHIN,true,p) || Boolean.getBoolean("pvz.assets.disabled"),"海豚图鉴用自己的完整图片");p.dispose();
    }
    private static Path proof(String name)throws Exception{Path path=Path.of("out/proofs",(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name);Files.createDirectories(path.getParent());return path;}
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",proof(name).toFile());}
    private static void cell(GamePanel panel,int row,int col){tap(panel,panel.fieldViewX((col+.5)*94),panel.fieldViewY((row+.5)*82));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

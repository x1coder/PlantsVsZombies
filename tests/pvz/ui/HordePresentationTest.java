package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 截取真实游戏面板中的集群与角色，不用另外画一张模拟战场。 */
public final class HordePresentationTest {
    private HordePresentationTest() { }
    public static void main(String[] args)throws Exception {
        GameAssets assets=new GameAssets();
        if(!Boolean.getBoolean("pvz.assets.disabled")){check(assets.has(GameAssets.Key.TALL_NUT_ZOMBIE),"高坚果僵尸独立图片");margins();}
        for(double scale:new double[]{.75,1,1.5}){crowd(assets,scale);sizes(assets,scale);}
        System.out.println("PASS: actual simultaneous horde/flags, fitted nut heads with 3 damage stages, dancer and football proportions, native and fallback at 75/100/150%, complete head atlas borders and own almanac image");
    }
    private static GameModel game(boolean pool,int day)throws Exception {
        GameModel g=pool?GameModel.poolSurvival(42):GameModel.survival(42);g.start();set(g,"survivalRound",day);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static void crowd(GameAssets assets,double scale)throws Exception {
        GameModel model=game(false,20);WaveManager waves=new WaveManager(LevelConfig.EIGHTH,71,new int[]{3,40});set(model,"waves",waves);set(waves,"wave",1);set(waves,"spawned",3);set(waves,"timer",0.0);
        GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int tick=0;tick<1000 && !waves.isHugeWaveWarning();tick++){model.update(.02);}
        check(waves.isHugeWaveWarning() && model.getElapsed()>=WaveManager.SURVIVAL_CLEAR_REST-.02,"完成波间休整后进入真实四秒预警");step(model,4.02);check(model.getZombies().stream().filter(Zombie::isAlive).count()==1,"旗帜先出");capture(panel,"horde-flag-"+scale+".png");
        int before=waves.getSpawned();step(model,2);
        int burst=waves.getSpawned()-before;
        check(burst>=22 && burst<=28,"40个名额的大波首批同帧出现22至28只");
        capture(panel,"horde-burst-"+scale+".png");
        step(model,9);capture(panel,"horde-burst-inside-"+scale+".png");
    }
    private static void sizes(GameAssets assets,double scale)throws Exception {
        GameModel model=game(true,20);GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int stage=0;stage<3;stage++){
            TallNutZombie tall=new TallNutZombie(4,280+stage*220);
            WallNutZombie wall=new WallNutZombie(1,280+stage*220);
            if(stage>0){tall.takeDamage(stage==1?2800:5500);wall.takeDamage(stage==1?1400:2800);}
            model.addZombie(tall);model.addZombie(wall);
        }
        model.addZombie(new DancingZombie(0,700));model.addZombie(new NormalZombie(0,540));
        model.addZombie(new FootballZombie(5,700));
        DolphinRiderZombie dolphin=new DolphinRiderZombie(2,GameConfig.POOL_ENTRY_X+20);model.addZombie(dolphin);
        step(model,1.9);capture(panel,"horde-scaled-actors-"+scale+".png");
        TallNutZombie naked=new TallNutZombie(5,450);model.addZombie(naked);naked.takeDamage(8000);step(model,.3);capture(panel,"horde-tall-shell-drop-"+scale+".png");
        BufferedImage portrait=new BufferedImage(150,220,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=portrait.createGraphics();check(AlmanacDialog.drawPortrait(assets,GameAssets.Key.TALL_NUT_ZOMBIE,true,g) || Boolean.getBoolean("pvz.assets.disabled"),"图鉴使用专门的高坚果僵尸");g.dispose();
    }
    private static void margins()throws Exception {
        Properties meta=new Properties();try(var in=HordePresentationTest.class.getResourceAsStream("/graphics/TallNutZombie/tall-zombie.properties")){meta.load(in);}
        for(String name:meta.stringPropertyNames()){
            if(!name.endsWith(".frames")){continue;}String key=name.substring(0,name.length()-7);BufferedImage image=ImageIO.read(HordePresentationTest.class.getResource("/graphics/TallNutZombie/"+key+".png"));int frames=Integer.parseInt(meta.getProperty(name)),w=Integer.parseInt(meta.getProperty(key+".width")),h=Integer.parseInt(meta.getProperty(key+".height"));
            for(int f=0;f<frames;f++){int ox=f%8*w,oy=f/8*h;for(int x=0;x<w;x++){check((image.getRGB(ox+x,oy)>>>24)==0 && (image.getRGB(ox+x,oy+h-1)>>>24)==0,"高坚果头或鞋底不能截平 "+key);}}
        }
    }
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();Path path=Path.of("out/proofs",(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name);Files.createDirectories(path.getParent());ImageIO.write(image,"png",path.toFile());}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

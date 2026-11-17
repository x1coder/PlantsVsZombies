package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.JPanel;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 固定战场与相位推进，比较拥挤场面的绘制开销；不把压力夹具当作通关验证。 */
public final class CrowdPerformanceTest {
    private CrowdPerformanceTest() { }
    public static void main(String[] args)throws Exception{
        long load=System.nanoTime();GameAssets assets=new GameAssets();assets.prepareGameplay();
        System.out.printf(Locale.ROOT,"PERF prepare %.2f ms%n",(System.nanoTime()-load)/1e6);
        double scale=Double.parseDouble(System.getProperty("pvz.perf.scale","1"));
        boolean attacking=Boolean.getBoolean("pvz.perf.attacking");
        boolean purple=Boolean.getBoolean("pvz.perf.purple");
        boolean fifteen=Boolean.getBoolean("pvz.perf.fifteen");
        boolean garden=Boolean.getBoolean("pvz.perf.garden");
        boolean pool=Boolean.getBoolean("pvz.perf.pool");
        boolean roof=Boolean.getBoolean("pvz.perf.roof");
        boolean night=Boolean.getBoolean("pvz.perf.night");
        int columns=Integer.getInteger("pvz.perf.columns",5);
        if(columns<1 || columns>GameConfig.COLS){throw new IllegalArgumentException("植物列数必须为1到9");}
        var zombieHealth=Zombie.class.getDeclaredField("health");zombieHealth.setAccessible(true);
        var plantHealth=Plant.class.getDeclaredField("health");plantHealth.setAccessible(true);
        for(int count:new int[]{60,120}){
            GameModel game=roof?GameModel.columnChallenge(42L):pool?GameModel.poolSurvival(42L)
                    :new GameModel(night?LevelConfig.FOURTEENTH:LevelConfig.EIGHTH,42L);game.start();
            var field=GameModel.class.getDeclaredField("plants");field.setAccessible(true);Plant[][] plants=(Plant[][])field.get(game);
            for(int row=0;row<plants.length;row++){
                for(int col=0;col<columns;col++){
                    if(roof && game.getFlowerPot(row,col)==null
                            && !game.plant(PlantType.FLOWER_POT,row,col)){
                        throw new IllegalStateException("压力场景无法放置屋顶花盆");
                    }
                    plants[row][col]=roof?new MelonPult(row,col):col==0?new Sunflower(row,col)
                            :col==2?new SnowPea(row,col):new Repeater(row,col);
                }
            }
            if(purple){for(int row=0;row<plants.length;row++){plants[row][1]=new WinterMelon(row,1);plants[row][2]=new MelonPult(row,2);CobCannon cannon=new CobCannon(row,3);plants[row][3]=cannon;plants[row][4]=null;for(int i=0;i<315;i++){cannon.update(.02,game);}}}
            if(pool){
                var pads=GameModel.class.getDeclaredField("lilyPads");pads.setAccessible(true);
                LilyPad[][] lilies=(LilyPad[][])pads.get(game);
                for(int row=2;row<=3;row++){for(int col=0;col<columns;col++){lilies[row][col]=new LilyPad(row,col);}}
            }
            for(int i=0;i<count;i++){
                double x=300+(i*37)%500;int row=i%plants.length;
                Zombie zombie=switch(i%(garden?14:fifteen?12:purple?9:8)){case 0->new NormalZombie(row,x);case 1->new ConeheadZombie(row,x);case 2->new FlagZombie(row,x);case 3->new BucketheadZombie(row,x);case 4->new PoleVaultingZombie(row,x);case 5->new FootballZombie(row,x);case 6->new NewspaperZombie(row,x);case 8->new RedEyeNewspaperZombie(row,x);case 9->new GargantuarZombie(row,x);case 10->new JackInTheBoxZombie(row,x,60);case 11->new ImpZombie(row,x);case 12->new DancingZombie(row,x);case 13->new BackupDancerZombie(row,x,null);default->new ScreenDoorZombie(row,x);};
                if(game.isWaterRow(row)){zombie=(i/6)%2==0?new ConeheadZombie(row,x):new BucketheadZombie(row,x);}
                if(i%3!=0){zombie.hitByProjectile(20,true);}game.addZombie(zombie);
            }
            int width=(int)Math.round((roof?800:1160)*scale),height=(int)Math.round((roof?600:680)*scale);
            JPanel panel;
            AudioManager audio=roof?new AudioManager():null;
            if(roof){
                var scene=new ColumnPanel(assets,new BowlingArt(assets),new GamePanel(game,assets,()->{}),
                        audio,ignored->{},()->{},()->{},()->{});
                var model=ColumnPanel.class.getDeclaredField("game");model.setAccessible(true);model.set(scene,game);
                panel=scene;
            }else{panel=new GamePanel(game,assets,()->{});}
            panel.setSize(width,height);BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
            var phase=Zombie.class.getDeclaredField("walkPhase");phase.setAccessible(true);double[] first=new double[64],steady=new double[96];
            for(int frame=0;frame<256;frame++){
                if(attacking){
                    if(purple){for(Plant[] line:plants){for(Plant plant:line){if(plant instanceof CobCannon cannon && cannon.isReady()){game.fireCobCannon(cannon,500,(cannon.getRow()+.5)*GameConfig.CELL_HEIGHT);}}}}
                    // 仅压力夹具固定生命，持续真实射击/碰撞/啃食；不能当正常通关记录。
                    for(Zombie zombie:game.getZombies()){zombieHealth.setDouble(zombie,100000);}
                    for(Plant[] line:plants){for(Plant plant:line){if(plant!=null){plantHealth.setDouble(plant,100000);}}}
                    game.update(.02);game.drainEvents();
                }else{
                    for(int i=0;i<count;i++){phase.setDouble(game.getZombies().get(i),frame*.013+i*.017);}
                    for(Plant[] line:plants){for(Plant plant:line){if(plant!=null){plant.advanceAnimation(.02);}}}
                }
                Graphics2D g=image.createGraphics();long before=System.nanoTime();panel.paint(g);double elapsed=(System.nanoTime()-before)/1e6;g.dispose();
                if(frame<64){first[frame]=elapsed;}if(frame>=160){steady[frame-160]=elapsed;}
            }
            Arrays.sort(first);Arrays.sort(steady);
            if(garden){System.out.println("PERF garden actors: "+game.getZombies().size()+" (including actual summoned backups)");}
            double[] rules=new double[100];for(int i=0;i<rules.length;i++){long at=System.nanoTime();game.update(.02);rules[i]=(System.nanoTime()-at)/1e6;}Arrays.sort(rules);
            int planted=0;
            for(Plant[] line:plants){for(Plant plant:line){if(plant!=null){planted++;}}}
            System.out.printf(Locale.ROOT,"PERF %s %d mixed zombies/%d plants%s%s at %.2fx: first-cycle p95 %.2f ms, steady median %.2f ms p95 %.2f ms; rules p95 %.3f ms%n",roof?"roof":pool?"pool":night?"night":"lawn",count,planted,attacking?" (active combat)":"",purple?" with ice-melons/cannons/red newspapers":"",scale,first[60],steady[48],steady[91],rules[95]);
            if(audio!=null){audio.close();}
        }
    }
}

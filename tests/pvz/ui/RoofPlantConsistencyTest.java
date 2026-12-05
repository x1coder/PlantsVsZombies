package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 对实际屋顶行绘制进行检查，确保复制态与同一套公共角色一致。 */
public final class RoofPlantConsistencyTest {
    private RoofPlantConsistencyTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");GameAssets assets=new GameAssets();GameModel first=GameModel.roofSurvival(42);first.start();GamePanel actors=new GamePanel(first,assets,()->{});actors.setSize(1160,680);
        try(AudioManager audio=new AudioManager(AudioManager.Scene.STOPPED,true)){
            ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->g.drainEvents(),()->{},()->{},()->{});panel.setSize(1200,900);
            for(PlantType type:PlantType.values()){
                if(type==PlantType.IMITATER || type.isAquatic()){continue;}GameModel g=GameModel.roofSurvival(42);g.start();Plant p=type.create(2,1);imitate(p);place(g,p);actors.setModel(g);panel.startSurvival(g);panel.stop();
                int x=type==PlantType.FLOWER_POT?(int)PlantPlacement.roofX(p.getX()):PlantPlacement.roofPottedPlantX(PlantType.IMITATER,1),base=PlantPlacement.roofPlantY(2,1);
                int py=type==PlantType.FLOWER_POT?base+21:PlantPlacement.roofPottedPlantY(PlantType.IMITATER,2,1);
                BufferedImage actual=row(panel),expected=new BufferedImage(800,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D e=expected.createGraphics();actors.drawPlantPose(e,p,x,py);e.dispose();
                checkVisiblePixels(expected,actual,x-40,py-80,80,65,"变身前必须绘制同一模仿者："+type);
                actors.setModel(GameModel.poolSurvival(19));BufferedImage fromPool=row(panel);checkVisiblePixels(actual,fromPool,x-40,py-80,80,65,"上次所玩地图不应改变屋顶角色："+type);actors.setModel(g);
                finish(p,g);check(!p.isTransforming() && p.isImitated(),"复制完成");
                BufferedImage ready=row(panel);actors.setModel(GameModel.poolSurvival(19));BufferedImage foreign=row(panel);check(java.util.Arrays.equals(ready.getRGB(0,0,800,600,null,0,800),foreign.getRGB(0,0,800,600,null,0,800)),"复制完成后仍使用当前屋顶坐标："+type);actors.setModel(g);
                if(type==PlantType.PUMPKIN || type==PlantType.FLOWER_POT){capture(panel,"roof-copy-"+type.name().toLowerCase());}
            }
            GameModel scene=GameModel.roofSurvival(42);scene.start();actors.setModel(scene);panel.startSurvival(scene);panel.stop();
            for(int row=0;row<3;row++){
                int col=new int[]{0,3,5}[row];CobCannon cannon=new CobCannon(row,col);set(cannon,"state",CobCannon.State.READY);place(scene,cannon);
                FlowerPot[][] pots=(FlowerPot[][])get(scene,"flowerPots");pots[row][col]=(FlowerPot)PlantType.FLOWER_POT.create(row,col);pots[row][col+1]=(FlowerPot)PlantType.FLOWER_POT.create(row,col+1);
                BufferedImage with=row(panel,row);FlowerPot left=pots[row][col],right=pots[row][col+1];pots[row][col]=null;pots[row][col+1]=null;BufferedImage without=row(panel,row);pots[row][col]=left;pots[row][col+1]=right;
                int x=PlantPlacement.roofPottedPlantX(PlantType.COB_CANNON,col);int y=PlantPlacement.roofPottedPlantY(PlantType.COB_CANNON,row,col);
                BufferedImage body=new BufferedImage(800,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D b=body.createGraphics();actors.drawPlantPose(b,cannon,x,y);b.dispose();
                int checked=0;for(int py=0;py<600;py++){for(int px=0;px<800;px++){if((body.getRGB(px,py)>>>24)==255){check(with.getRGB(px,py)==without.getRGB(px,py),"两个花盆必须都在炮身后方："+row+","+px+","+py);checked++;}}}check(checked>500,"完整炮身参与遮挡检查");
            }
            capture(panel,"roof-cannons-potted");
            cactusMouths(actors);chomperRoots(assets);
        }
        System.out.println("PASS: actual roof renderer shows all legal ground imitater targets as the shared original imitater, copied pots/pumpkins, full cannon body above both pots on left/middle/flat roof");
    }
    private static void chomperRoots(GameAssets assets)throws Exception{
        BufferedImage gallery=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);Graphics2D gg=gallery.createGraphics();gg.setColor(new Color(49,65,47));gg.fillRect(0,0,960,600);
        for(int map=0;map<6;map++){
            GameModel game=switch(map){case 1->GameModel.poolSurvival(42);case 2->GameModel.roofSurvival(42);case 3->GameModel.columnChallenge(42);case 4->GameModel.bossChallenge(42);case 5->GameModel.roofConveyor(42);default->GameModel.survival(42);};
            game.start();set(game,"seedDeck",new java.util.ArrayList<>(java.util.Arrays.asList(PlantType.values())));set(game,"sunshine",10000);
            if(game.getFlowerPot(1,2)==null){check(game.plant(PlantType.FLOWER_POT,1,2),"公共地面花盆");}check(game.plant(PlantType.CHOMPER,1,2),"公共大嘴花");
            double dx=game.isRoof()?PlantPlacement.roofPottedPlantX(PlantType.CHOMPER,2)-PlantPlacement.roofX(2.5*GameConfig.CELL_WIDTH):game.plantVisualX(PlantType.CHOMPER,1,2)-game.plantVisualX(PlantType.FLOWER_POT,1,2);
            check(Math.abs(dx-4*(game.isRoof()?1:game.actorWidthScale()))<1.1,"盆栽连接点在六个玩法共用");
            GamePanel painter=new GamePanel(game,assets,()->{});Chomper plant=(Chomper)game.getPlant(1,2);
            int stateIndex=0;for(Chomper.State state:Chomper.State.values()){
                set(plant,"state",state);set(plant,"age",.35);
                BufferedImage body=new BufferedImage(260,220,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D bg=body.createGraphics();painter.drawPlantPose(bg,plant,134,93);bg.dispose();
                long sum=0;int count=0;
                for(int y=116;y<128;y++){for(int x=80;x<180;x++){int pixel=body.getRGB(x,y),r=pixel>>16&255,g=pixel>>8&255,b=pixel&255;if((pixel>>>24)>180 && g>65 && g>r*1.2 && g>b*1.1){sum+=x;count++;}}}
                check(count>20 && Math.abs(sum/(double)count-130)<7,"待机、吞咬、消化、吞咽的根部保持在盆口："+map+" "+state);
                Graphics2D cell=(Graphics2D)gg.create();cell.translate(stateIndex*240,map*100);cell.setClip(0,0,240,100);painter.drawSupportPot(cell,game.getFlowerPot(1,2),120,40,false);painter.drawPlantPose(cell,plant,124,33);cell.setColor(Color.WHITE);cell.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,11));cell.drawString(map+" "+state,4,14);cell.dispose();stateIndex++;
            }
        }gg.dispose();ImageIO.write(gallery,"png",Path.of("out/chomper-pot-states.png").toFile());
    }
    private static void cactusMouths(GamePanel actors)throws Exception{
        BufferedImage image=new BufferedImage(600,280,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(100,151,59));g.fillRect(0,0,600,280);
        for(boolean high:new boolean[]{false,true}){
            Cactus cactus=new Cactus(2,1);set(cactus,"extension",high?1.0:0.0);set(cactus,"actionAge",.16);int x=high?420:150,y=180;
            actors.drawPlantPose(g,cactus,x,y);var mouth=ActorGeometry.cactusLaunch(high);actors.drawStraightShot(g,Projectile.fromCactus(cactus,high),(int)Math.round(x+mouth.x()),(int)Math.round(y+mouth.y()));
        }
        g.dispose();ImageIO.write(image,"png",Path.of("out","cactus-native-mouths.png").toFile());
    }
    private static BufferedImage row(ColumnPanel p)throws Exception{return row(p,2);}
    private static BufferedImage row(ColumnPanel p,int row)throws Exception{BufferedImage b=new BufferedImage(800,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=b.createGraphics();var method=ColumnPanel.class.getDeclaredMethod("drawRowPlants",Graphics2D.class,int.class);method.setAccessible(true);method.invoke(p,g,row);g.dispose();return b;}
    private static void checkVisiblePixels(BufferedImage reference,BufferedImage actual,int x,int y,int w,int h,String message){int count=0;for(int py=Math.max(0,y);py<Math.min(600,y+h);py++){for(int px=Math.max(0,x);px<Math.min(800,x+w);px++){if((reference.getRGB(px,py)>>>24)>250){check(reference.getRGB(px,py)==actual.getRGB(px,py),message);count++;}}}check(count>100,"至少检查100个角色实像素");}
    private static void place(GameModel g,Plant p)throws Exception{if(p instanceof Pumpkin shell){Pumpkin[][] a=new Pumpkin[5][9];a[p.getRow()][p.getCol()]=shell;set(g,"pumpkins",a);}else if(p instanceof FlowerPot pot){((FlowerPot[][])get(g,"flowerPots"))[p.getRow()][p.getCol()]=pot;}else{((Plant[][])get(g,"plants"))[p.getRow()][p.getCol()]=p;}}
    private static void imitate(Plant p)throws Exception{var m=Plant.class.getDeclaredMethod("imitate");m.setAccessible(true);m.invoke(p);}
    private static void finish(Plant p,GameModel g)throws Exception{var m=Plant.class.getDeclaredMethod("updateImitation",double.class,GameModel.class);m.setAccessible(true);m.invoke(p,Imitater.TRANSFORM_SECONDS+.01,g);}
    private static Object get(Object o,String n)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String n,Object v)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    private static void capture(ColumnPanel p,String name)throws Exception{BufferedImage b=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();p.printAll(g);g.dispose();ImageIO.write(b,"png",Path.of("out",name+".png").toFile());}
    private static void check(boolean v,String message){if(!v){throw new AssertionError(message);}}
}

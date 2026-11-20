package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 在真实选卡页面检查首排炮身遮挡、连续点击和缩放缓存。 */
public final class SeedSelectionAndPotTest {
    private SeedSelectionAndPotTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");GameAssets assets=new GameAssets();
        GameModel game=GameModel.roofSurvival(42);game.startIntro();for(int i=0;i<180;i++){game.update(.02);}
        check(game.isChoosingSeeds(),"屋顶进入选卡阶段");GamePanel actors=new GamePanel(game,assets,()->{});actors.setSize(1160,680);
        try(AudioManager audio=new AudioManager(AudioManager.Scene.STOPPED,true)){
            ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->g.drainEvents(),()->{},()->{},()->{});
            panel.startSurvival(game);panel.stop();
            Plant[][] plants=(Plant[][])get(game,"plants");
            for(int col=0;col<9;col++){CobCannon cannon=new CobCannon(0,col);set(cannon,"state",CobCannon.State.FIRING);set(cannon,"age",2.06);plants[0][col]=cannon;}
            for(int width:new int[]{800,1200,1600}){
                panel.setSize(width,width*3/4);BufferedImage actual=paint(panel);
                BufferedImage bank=new BufferedImage(width,width*3/4,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=bank.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.scale(width/800.0,width/800.0);new RoofSurvivalHud(assets,actors).bank(g);g.dispose();
                int count=0;for(int y=0;y<(int)(GamePanel.BANK_HEIGHT*RoofSurvivalHud.UI_SCALE*width/800);y++){
                    for(int x=0;x<(int)(681*RoofSurvivalHud.UI_SCALE*width/800);x++){
                        if((bank.getRGB(x,y)>>>24)==255){check(bank.getRGB(x,y)==actual.getRGB(x,y),"选卡时首排植物不能挡卡槽："+width+","+x+","+y);count++;}
                    }
                }check(count>10000,"核对完整木槽的实像素");
                if(width==1200){ImageIO.write(actual,"png",Path.of("out","roof-chooser-foreground.png").toFile());}
            }
            panel.setSize(1200,900);PlantType first=game.getSelectablePlants().get(0),second=game.getSelectablePlants().get(1);
            pick(panel,game,first);pick(panel,game,second);check(game.getBankPlants().size()==2,"连续选择立即生效");
            check(actors.isSeedSelectionAnimating(),"飞牌期间延后定时存档");
            for(int i=0;i<16;i++){game.update(.02);}paint(panel);check(!actors.isSeedSelectionAnimating(),"动画结束恢复定时存档");
            paint(panel);long warm=SeedBankArt.packetRasterBuilds();for(int i=0;i<8;i++){paint(panel);}
            check(SeedBankArt.packetRasterBuilds()==warm,"固定尺寸重复绘制不重采样卡牌");
            check(SeedBankArt.packetRasterPixels()<=3_000_000,"多尺寸卡牌缓存有内存上限");
            click(panel,(GamePanel.CARD_X+20)*RoofSurvivalHud.UI_SCALE,(GamePanel.CARD_Y+20)*RoofSurvivalHud.UI_SCALE);
            check(!game.getBankPlants().contains(first) && game.getBankPlants().contains(second),"点击顶部选牌可以放回");
        }
        pottedContacts(assets);
        System.out.println("PASS: populated roof chooser foreground at100/150/200%, rapid card pick/return, bounded stable raster cache, save deferral and original potted root contacts across lawn/pool/roof");
    }
    private static void pottedContacts(GameAssets assets)throws Exception{
        var soil=new java.util.Properties();try(var in=SeedSelectionAndPotTest.class.getResourceAsStream("/graphics/Column/pot-attachment.properties")){soil.load(in);}
        double nativeY=Double.parseDouble(soil.getProperty("pot.soil.native.y")),scale=Double.parseDouble(soil.getProperty("pot.scale")),soilY=Double.parseDouble(soil.getProperty("pot.soil.y"));
        for(int map=0;map<3;map++){
            GameModel game=switch(map){case 1->GameModel.poolSurvival(42);case 2->GameModel.roofSurvival(42);default->GameModel.survival(42);};game.start();
            GamePanel painter=new GamePanel(game,assets,()->{});int row=1,col=4;
            if(get(game,"flowerPots")==null){set(game,"flowerPots",new FlowerPot[game.getBoardRows()][GameConfig.COLS]);}
            ((FlowerPot[][])get(game,"flowerPots"))[row][col]=(FlowerPot)PlantType.FLOWER_POT.create(row,col);
            for(PlantType type:PlantType.values()){
                if(type.isAquatic() || type==PlantType.FLOWER_POT || type==PlantType.COFFEE_BEAN || type==PlantType.GRAVE_BUSTER || type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK){continue;}
                Plant plant=type.create(row,col);BufferedImage image=new BufferedImage(600,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();
                int potY=map==2?PlantPlacement.roofPlantY(row,col):PlantPlacement.y(PlantType.FLOWER_POT,game.isPool(),row,col,0);
                int actualY=map==2?PlantPlacement.roofPottedPlantY(type,row,col):(int)((row+.5)*GameConfig.CELL_HEIGHT)+game.plantVisualOffset(type,row,col);
                int y=280+actualY-potY;
                if(plant instanceof Pumpkin shell){painter.drawPumpkinLayer(g,shell,240,y,true);painter.drawPumpkinLayer(g,shell,240,y,false);}else{painter.drawPlantPose(g,plant,240,y);}g.dispose();
                int bottom=-1;for(int py=0;py<600;py++){for(int px=0;px<600;px++){if((image.getRGB(px,py)>>>24)>200){bottom=Math.max(bottom,py);}}}
                double target=280+soilY+(PlantPlacement.originalContact(type).y()+(type==PlantType.CHOMPER?-10:-5)-nativeY)*scale;
                check(Math.abs(bottom-target)<1.6,"植物根部贴合原盆口接点："+map+","+type+","+bottom+"/"+target);
                if(map<2){double offset=PlantPlacement.pottedOffset(type).x()+(type==PlantType.COB_CANNON?(PlantPlacement.ROOF_CELL_WIDTH-GameConfig.CELL_WIDTH)/2.0:0);double expected=game.plantVisualX(PlantType.FLOWER_POT,col)+offset*game.actorWidthScale();check(Math.abs(game.plantVisualX(type,row,col)-expected)<=.51,"平地花盆与屋顶共用根部横偏移："+type);}
            }
        }
    }
    private static void pick(ColumnPanel panel,GameModel game,PlantType type){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));click(panel,r.getCenterX()*RoofSurvivalHud.UI_SCALE,r.getCenterY()*RoofSurvivalHud.UI_SCALE);}
    private static void click(ColumnPanel panel,double x,double y){var v=panel.view();panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,v.x+(int)(x*v.width/800),v.y+(int)(y*v.height/600),1,false,MouseEvent.BUTTON1));}
    private static BufferedImage paint(ColumnPanel panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.printAll(g);g.dispose();return image;}
    private static Object get(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

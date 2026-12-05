package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 检查实际原版图集的分段、根部稳定性及草坪/莲叶位置，输出动作和泳池对照图。 */
public final class HypnoBloverNativePoseTest {
    private HypnoBloverNativePoseTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.graphics.dir","out/no-external-graphics");
        HypnoBloverArt art=new HypnoBloverArt();GameAssets assets=new GameAssets();
        BufferedImage strip=new BufferedImage(1200,600,BufferedImage.TYPE_INT_RGB);Graphics2D sheet=strip.createGraphics();
        sheet.setColor(new Color(108,161,66));sheet.fillRect(0,0,1200,600);
        for(int row=0;row<4;row++){
            PlantType type=row<2?PlantType.HYPNO_SHROOM:PlantType.BLOVER;
            for(int i=0;i<8;i++){
                double age=row==2?i*.14:i*.2;BufferedImage pose=pose(art,type,age,row==1,row!=3);
                Rectangle box=SpriteBlitter.bounds(pose);check(box.width>30 && box.height>40,"原版动作必须完整可见");
                // 原图不再逐帧居中，头部和叶片摆动时土面/菌柄仍留在同一格。
                int count=0;double sumX=0;
                for(int y=129;y<141;y++){for(int x=59;x<=85;x++){
                    if((pose.getRGB(x,y)>>>24)>180){count++;sumX+=x;}
                }}
                check(count>6 && Math.abs(sumX/count-72)<7,"摆动、睡眠和吹风时根部不能滑动");
                sheet.drawImage(pose,i*150,row*150,null);
                sheet.setColor(Color.WHITE);sheet.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));
                sheet.drawString((row==0?"醒着":row==1?"睡眠":row==2?"起吹":"预览待机")+" "+String.format(java.util.Locale.ROOT,"%.2fs",age),i*150+12,row*150+148);
            }
        }
        // 起吹不能循环回鼓腮的第一帧；持续吹风与选卡待机也不是同一段。
        check(difference(pose(art,PlantType.BLOVER,0,false,true),pose(art,PlantType.BLOVER,1.5,false,true))>150,"种下后不能循环播放整段GIF");
        check(difference(pose(art,PlantType.BLOVER,1.5,false,true),pose(art,PlantType.BLOVER,1.5,false,false))>150,"场内持续吹风和卡片待机动作不同");
        sheet.dispose();ImageIO.write(strip,"png",Path.of("out/hypno-blover-original-motion.png").toFile());
        for(boolean pool:new boolean[]{false,true}){
            GameModel game=pool?GameModel.poolSurvival(42):GameModel.survival(42);
            for(int row=0;row<game.getBoardRows();row++){
                double originalY=80+row*(pool?85:100)+76;
                double expected=!pool?(originalY-85)*410/490:row<2?(originalY-85)*164/178:
                        row<4?164+(originalY-263)*164/185:328+(originalY-448)*164/152;
                if(game.isWaterRow(row)){expected+=Math.round(2*Math.sin(Math.PI*(row+3*.25))*164/185);}
                for(PlantType type:new PlantType[]{PlantType.HYPNO_SHROOM,PlantType.BLOVER}){
                    double root=(row+.5)*82+game.plantVisualOffset(type,row,3)+35;
                    check(Math.abs(root-expected)<1.1,"每行种植根部与原版背景格子一致");
                }
            }
        }
        poolScene(assets);
        System.out.println("PASS: original Hypno awake/sleep and Blover idle/blow/loop, fixed roots, lawn/pool row anchors and native pool screenshot");
    }
    private static BufferedImage pose(HypnoBloverArt art,PlantType type,double time,boolean asleep,boolean live){
        BufferedImage image=new BufferedImage(144,160,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();
        check(art.draw(g,type,72,105,time,asleep,live),"必须读取原骨骼图集，不能悄悄退回GIF");g.dispose();return image;
    }
    private static int difference(BufferedImage a,BufferedImage b){int changed=0;for(int y=0;y<a.getHeight();y++){for(int x=0;x<a.getWidth();x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){changed++;}}}return changed;}
    private static void poolScene(GameAssets assets)throws Exception{
        GameModel game=GameModel.poolSurvival(42);game.startIntro();step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.HYPNO_SHROOM,PlantType.BLOVER,PlantType.LILY_PAD,PlantType.COFFEE_BEAN,PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT}){game.toggleSeed(type);}
        check(pvz.SeedTestSupport.confirm(game),"确认原版新植物牌组");step(game,3.4);set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);
        var cooldown=GameModel.class.getDeclaredField("plantCooldowns");cooldown.setAccessible(true);
        for(int row=0;row<6;row++){for(int col:new int[]{1,3}){
            if(game.isWaterRow(row)){((java.util.Map<?,?>)cooldown.get(game)).clear();check(game.plant(PlantType.LILY_PAD,row,col),"先种莲叶");}
            ((java.util.Map<?,?>)cooldown.get(game)).clear();check(game.plant(col==1?PlantType.HYPNO_SHROOM:PlantType.BLOVER,row,col),"根部与莲叶共用同一格");
        }}
        step(game,.65);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);
        BufferedImage image=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/hypno-blover-pool-placement.png").toFile());
    }
    private static void set(Object object,String key,Object value)throws Exception{var field=object.getClass().getDeclaredField(key);field.setAccessible(true);field.set(object,value);}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

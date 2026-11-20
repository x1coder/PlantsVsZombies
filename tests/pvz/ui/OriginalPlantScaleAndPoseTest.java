package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 检查实际渲染路径：全部植物、嘴部弹道、原动作和地图视口，输出可人工对照的画面。 */
public final class OriginalPlantScaleAndPoseTest {
    private OriginalPlantScaleAndPoseTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();GameModel game=new GameModel(LevelConfig.EIGHTH,42);
        GamePanel panel=new GamePanel(game,assets,()->{});
        audit(panel);preview(panel);threepeater(panel,game);cherry(panel);viewport();poolAspect(assets,panel);
        System.out.println("PASS: all "+PlantType.values().length+" plant size audit, shared preview/live poses, three native mouths and stationary body, original cherry swelling and original pool crop/grid alignment");
    }
    private static void audit(GamePanel panel)throws Exception{
        BufferedImage sheet=new BufferedImage(1260,1140,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();quality(g);
        g.setColor(new Color(95,148,63));g.fillRect(0,0,1260,1140);
        StringBuilder report=new StringBuilder("plant,width,height\n");int n=0;
        for(PlantType type:PlantType.values()){
            Plant plant=type.create(2,2);BufferedImage image=new BufferedImage(420,280,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D actor=image.createGraphics();quality(actor);panel.drawPlantPose(actor,plant,170,170);actor.dispose();
            Rectangle box=SpriteBlitter.bounds(image);check(box.width>5 && box.height>5,"角色必须有完整素材："+type);
            report.append(type.name()).append(',').append(box.width).append(',').append(box.height).append('\n');
            int x=n%7*180,y=n/7*190;
            g.drawImage(image,x+90-(box.x+box.width/2),y-64,null);g.setColor(new Color(39,72,31));g.drawLine(x+20,y+141,x+155,y+141);
            g.setColor(Color.WHITE);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));g.drawString(type.getName(),x+18,y+165);
            n++;
        }
        g.dispose();ImageIO.write(sheet,"png",Path.of("out/plant-scale-audit.png").toFile());Files.writeString(Path.of("out/plant-scale-audit.csv"),report);
    }
    private static void preview(GamePanel panel){
        for(PlantType type:new PlantType[]{PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.SNOW_PEA,
                PlantType.REPEATER,PlantType.GATLING_PEA,PlantType.THREEPEATER}){
            BufferedImage actual=pose(panel,type.create(2,2),130,170),preview=new BufferedImage(300,280,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=preview.createGraphics();quality(g);panel.drawPlantAtTime(g,type,130,170,0);g.dispose();
            int changed=0;for(int y=0;y<280;y++){for(int x=0;x<300;x++){if(actual.getRGB(x,y)!=preview.getRGB(x,y)){changed++;}}}
            check(changed==0,"种植预览和实际植株应共用比例与根部："+type);
        }
    }
    private static void threepeater(GamePanel panel,GameModel game)throws Exception{
        Threepeater plant=new Threepeater(2,2);plant.advanceAnimation(.37);
        var age=Threepeater.class.getDeclaredField("actionAge");age.setAccessible(true);age.setDouble(plant,.24);
        BufferedImage picture=pose(panel,plant,130,170);double previous=-1e9;
        for(int delta=-1;delta<=1;delta++){
            ActorGeometry.Offset mouth=ThreepeaterGeometry.muzzle(delta,plant.getAnimationTime(),plant.getActionAge());
            check(mouth.y()>previous+7,"上、中、下三个嘴不能重叠");previous=mouth.y();
            int cx=(int)Math.round(130+mouth.x()),cy=(int)Math.round(170+mouth.y());int pixels=0;
            for(int y=cy-5;y<=cy+5;y++){for(int x=cx-5;x<=cx+5;x++){if((picture.getRGB(x,y)>>>24)>160){pixels++;}}}
            check(pixels>12,"子弹连接点必须位于当前头部嘴口附近");
            Projectile shot=Projectile.fromThreepeater(plant,plant.getRow()+delta,game);
            near(shot.getX(),game.plantVisualX(PlantType.THREEPEATER,2)+mouth.x(),.001,"真实弹丸横坐标");
            near(shot.threepeaterY(),(2.5)*82+game.plantVisualOffset(PlantType.THREEPEATER,2,2)+mouth.y(),.001,"真实弹丸高度");
        }
        BufferedImage strip=new BufferedImage(1200,260,BufferedImage.TYPE_INT_RGB);Graphics2D g=strip.createGraphics();quality(g);
        g.setColor(new Color(112,161,76));g.fillRect(0,0,1200,260);
        for(int i=0;i<8;i++){
            age.setDouble(plant,i*.08);panel.drawPlantPose(g,plant,75+i*150,135);
            // 攻击不能使底部叶片跳位。对照同一待机时间的下部像素。
            BufferedImage attack=pose(panel,plant,130,170);age.setDouble(plant,-1);BufferedImage idle=pose(panel,plant,130,170);
            for(int y=198;y<215;y++){for(int x=90;x<165;x++){check(attack.getRGB(x,y)==idle.getRGB(x,y),"发射时根部仍沿用待机身体");}}
        }
        g.dispose();ImageIO.write(strip,"png",Path.of("out/threepeater-original-shooting.png").toFile());
    }
    private static void cherry(GamePanel panel)throws Exception{
        CherryBomb cherry=new CherryBomb(2,2);var age=CherryBomb.class.getDeclaredField("age");age.setAccessible(true);
        BufferedImage strip=new BufferedImage(1200,260,BufferedImage.TYPE_INT_RGB);Graphics2D g=strip.createGraphics();quality(g);
        g.setColor(new Color(112,161,76));g.fillRect(0,0,1200,260);int initial=0,last=0;
        for(int i=0;i<8;i++){
            age.setDouble(cherry,i*.14);panel.drawPlantPose(g,cherry,75+i*150,145);
            Rectangle box=SpriteBlitter.bounds(pose(panel,cherry,130,170));if(i==0){initial=box.width*box.height;}last=box.width*box.height;
        }
        check(last>initial*1.35,"原樱桃在爆炸前逐渐鼓起");g.dispose();ImageIO.write(strip,"png",Path.of("out/cherry-original-fuse.png").toFile());
    }
    private static void viewport(){
        check(PlantPlacement.POOL_SOURCE_LEFT==220 && PlantPlacement.POOL_SOURCE_LEFT+PlantPlacement.POOL_SOURCE_WIDTH==1020,
                "正常镜头不能展示右侧巡视区域的木围栏");
        for(boolean pool:new boolean[]{false,true}){for(int col=0;col<9;col++){
            double left=pool?PlantPlacement.POOL_VIEW_LEFT:PlantPlacement.LAWN_VIEW_LEFT;
            double scale=pool?PlantPlacement.POOL_VIEW_SCALE_X:PlantPlacement.LAWN_VIEW_SCALE_X;
            near(left+(col+.5)*94*scale,left+PlantPlacement.projectX(pool,col,40)*scale,1,"点击格子中心与原背景列中心一致");
        }}
    }
    private static void poolAspect(GameAssets assets,GamePanel lawn)throws Exception{
        GamePanel pool=new GamePanel(GameModel.poolSurvival(42),assets,()->{});
        for(PlantType type:new PlantType[]{PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.GATLING_PEA,PlantType.THREEPEATER}){
            BufferedImage reference=new BufferedImage(300,280,BufferedImage.TYPE_INT_ARGB_PRE),actual=new BufferedImage(300,280,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D a=reference.createGraphics(),b=actual.createGraphics();quality(a);quality(b);
            a.translate(120,170);b.translate(120,170);a.scale(PlantPlacement.POOL_VIEW_SCALE,PlantPlacement.POOL_VIEW_SCALE);
            b.scale(PlantPlacement.POOL_VIEW_SCALE_X,PlantPlacement.POOL_VIEW_SCALE);
            lawn.drawPlantPose(a,type.create(2,2),0,0);pool.drawPlantPose(b,type.create(2,2),0,0);a.dispose();b.dispose();
            Rectangle ra=SpriteBlitter.bounds(reference),rb=SpriteBlitter.bounds(actual);
            near(ra.width,rb.width,1,"泳池镜头不能横向拉宽植株："+type);near(ra.height,rb.height,1,"泳池镜头不能压扁植株："+type);
        }
        var draw=GamePanel.class.getDeclaredMethod("drawZombie",Graphics2D.class,Zombie.class);draw.setAccessible(true);
        Zombie zombie=new NormalZombie(0,140);
        BufferedImage reference=new BufferedImage(400,320,BufferedImage.TYPE_INT_ARGB_PRE),actual=new BufferedImage(400,320,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D a=reference.createGraphics(),b=actual.createGraphics();quality(a);quality(b);a.translate(80,150);b.translate(80,150);
        a.scale(PlantPlacement.POOL_VIEW_SCALE,PlantPlacement.POOL_VIEW_SCALE);b.scale(PlantPlacement.POOL_VIEW_SCALE_X,PlantPlacement.POOL_VIEW_SCALE);
        draw.invoke(lawn,a,zombie);draw.invoke(pool,b,zombie);a.dispose();b.dispose();
        Rectangle ra=SpriteBlitter.bounds(reference),rb=SpriteBlitter.bounds(actual);
        near(ra.width,rb.width,1,"泳池镜头不能横向拉宽僵尸");near(ra.height,rb.height,1,"泳池镜头不能压扁僵尸");
    }
    private static BufferedImage pose(GamePanel panel,Plant plant,int x,int y){BufferedImage image=new BufferedImage(300,280,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();quality(g);panel.drawPlantPose(g,plant,x,y);g.dispose();return image;}
    private static void quality(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);}
    private static void near(double a,double b,double tolerance,String message){check(Math.abs(a-b)<=tolerance,message+": "+a+" / "+b);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

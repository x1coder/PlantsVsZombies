package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadata;
import org.w3c.dom.Node;
import pvz.model.*;

/** 不只检查帧数：检查逐帧突跳、循环接缝、根部、连发连续性与发光定位。 */
public final class NaturalPlantMotionTest {
    private NaturalPlantMotionTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();check(assets.smoothPlantCount()==9,"九组既有GIF植物/损伤外观补帧");
        GameAssets.Key[] keys={GameAssets.Key.PEASHOOTER,GameAssets.Key.SNOW_PEA,GameAssets.Key.REPEATER,GameAssets.Key.GATLING,GameAssets.Key.SUNFLOWER,GameAssets.Key.WALL_NUT,GameAssets.Key.WALL_CRACK1,GameAssets.Key.WALL_CRACK2,GameAssets.Key.TORCHWOOD};
        String[] files={"Peashooter/1.gif","SnowPea/1.gif","Repeater/1.gif","GatlingPea/1.gif","SunFlower/1.gif","WallNut/1.gif","WallNut/Wallnut_cracked1.gif","WallNut/Wallnut_cracked2.gif","Torchwood/1.gif"};double[] seconds={1.9,1.95,1.9,1.8,2.4,2.3,2.3,2.3,.9};
        StringBuilder metrics=new StringBuilder("plant,original_peak_delta,new_peak_delta,loop_delta\n");
        for(int k=0;k<keys.length;k++){
            Sprite original=Sprite.load(Path.of("resources/graphics/Plants/"+files[k]).toUri().toURL());BufferedImage start=assets.plantFrame(keys[k],0);
            check(delta(original.frameAt(0),start)<.01,"保留原植物首帧外形："+keys[k]);double rawMax=0,newMax=0;int steps=180;
            for(int i=1;i<=steps;i++){double a=(i-1)*seconds[k]/steps,b=i*seconds[k]/steps;rawMax=Math.max(rawMax,delta(original.frameAt(a/seconds[k]*original.cycleSeconds()),original.frameAt(b/seconds[k]*original.cycleSeconds())));newMax=Math.max(newMax,delta(assets.plantFrame(keys[k],a),assets.plantFrame(keys[k],b)));}
            double seam=delta(assets.plantFrame(keys[k],seconds[k]-seconds[k]/steps),start);
            check(newMax<rawMax*.72,"相邻帧的最大突跳应明显减小："+keys[k]+" "+rawMax+" -> "+newMax);check(seam<=newMax*1.01+.01,"循环结尾不能突然跳回："+keys[k]);
            metrics.append(keys[k]).append(',').append(rawMax).append(',').append(newMax).append(',').append(seam).append('\n');
        }
        Files.writeString(Path.of("out/plant-motion-metrics.csv"),metrics);roots(assets);continuousBursts();sunflower(assets);cacheOrigin();gallery(assets);animation(assets);
        System.out.println("PASS: original silhouettes, 9 smooth cycles with smaller peak frame jumps and closed seams, stationary roots, continuous two/four-shot recoil, unchanged glow anchor, shared cache pixel origin and motion demo");
    }
    private static double delta(BufferedImage a,BufferedImage b){check(a.getWidth()==b.getWidth() && a.getHeight()==b.getHeight(),"固定画布");long difference=0;int w=a.getWidth(),h=a.getHeight();int[] aa=a.getRGB(0,0,w,h,null,0,w),bb=b.getRGB(0,0,w,h,null,0,w);for(int i=0;i<aa.length;i++){int pa=aa[i],pb=bb[i],alphaA=pa>>>24,alphaB=pb>>>24;difference+=Math.abs(alphaA-alphaB);for(int s=0;s<24;s+=8){difference+=Math.abs((pa>>>s&255)*alphaA/255-(pb>>>s&255)*alphaB/255);}}return difference/(double)(w*h*4);}
    private static BufferedImage pea(GameAssets assets,PlantType type,double time,double age){BufferedImage image=new BufferedImage(180,160,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);assets.drawPeashooter(g,90,80,time,age,type);g.dispose();return image;}
    private static void roots(GameAssets assets){for(PlantType type:new PlantType[]{PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.REPEATER,PlantType.GATLING_PEA}){BufferedImage idle=pea(assets,type,.37,-1);for(double age:new double[]{0,.18,.24,.30,.45,.49,.62,.75,.86,1.15}){BufferedImage moving=pea(assets,type,.37,age);for(int y=117;y<160;y++){for(int x=0;x<180;x++){check(idle.getRGB(x,y)==moving.getRGB(x,y),"攻击不能拖动脚底："+type);}}}}}
    private static void continuousBursts(){
        for(PlantType type:new PlantType[]{PlantType.PEASHOOTER,PlantType.REPEATER,PlantType.GATLING_PEA}){double previous=PlantArt.recoil(type,0);for(int i=1;i<13000;i++){double current=PlantArt.recoil(type,i*.0001);check(Math.abs(current-previous)<.02,"连发动作用时不取模跳变");previous=current;}check(Math.abs(previous)<1e-9,"动作尾部自然回零");}
        GameModel g=new GameModel(LevelConfig.EIGHTH,42L);g.start();g.addZombie(new BucketheadZombie(2,800));for(Peashooter plant:new Peashooter[]{new Repeater(2,0),new GatlingPea(2,0)}){double previous=-1;for(int i=0;i<65;i++){plant.advanceAnimation(.02);plant.update(.02,g);double age=plant.getActionAge();if(previous>=0 && age>=0){check(age>=previous,"模型连发计时必须连续");}previous=age;}}
    }
    private static void sunflower(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.THIRD,42L);game.start();game.plantSunflower(2,2);Sunflower flower=(Sunflower)game.getPlant(2,2);flower.advanceAnimation(.63);GamePanel panel=new GamePanel(game,assets,()->{});var draw=GamePanel.class.getDeclaredMethod("drawLivingPlant",Graphics2D.class,Plant.class,int.class,int.class);draw.setAccessible(true);
        BufferedImage[] pictures=new BufferedImage[2];for(int i=0;i<2;i++){if(i==1){var clock=Sunflower.class.getDeclaredField("produceTimer");clock.setAccessible(true);clock.setDouble(flower,Sunflower.GLOW_LEAD-.000001);}pictures[i]=new BufferedImage(180,180,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pictures[i].createGraphics();draw.invoke(panel,g,flower,90,90);g.dispose();}check(delta(pictures[0],pictures[1])==0,"亮光刚开始时不能换定位并横跳一像素");
    }
    private static void cacheOrigin(){
        BufferedImage[] pictures=new BufferedImage[2];for(int i=0;i<2;i++){BufferedImage frame=new BufferedImage(100,100,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D f=frame.createGraphics();f.setColor(new Color(60,150,40));f.fillOval(i==0?8:29,10,35,35);f.fillOval(44,80,15,12);f.dispose();pictures[i]=new BufferedImage(150,150,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pictures[i].createGraphics();g.translate(.37,.62);g.scale(1.137,1.131);SpriteBlitter.draw(g,frame);g.dispose();}for(int y=89;y<108;y++){for(int x=45;x<76;x++){check(pictures[0].getRGB(x,y)==pictures[1].getRGB(x,y),"头部包围框变化不能改变根部采样原点");}}
    }
    private static void gallery(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1200,650,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(134,178,76));g.fillRect(0,0,1200,650);PlantType[] types={PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.REPEATER,PlantType.GATLING_PEA};for(int row=0;row<4;row++){for(int col=0;col<12;col++){int x=50+col*100,y=55+row*145;double age=col*.09;assets.drawPeashooter(g,x,y,.37+age,age,types[row]);g.setColor(new Color(39,73,32));g.drawLine(x-30,y+41,x+30,y+41);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));g.drawString(types[row].getName(),x-35,y+65);g.drawString(String.format(Locale.ROOT,"%.2fs",age),x-18,y+81);}}g.dispose();ImageIO.write(image,"png",Path.of("out/natural-plant-shooting.png").toFile());
    }
    private static void animation(GameAssets assets)throws Exception{
        ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();try(var output=ImageIO.createImageOutputStream(Path.of("out/natural-plant-motion.gif").toFile())){writer.setOutput(output);writer.prepareWriteSequence(null);PlantType[] types={PlantType.PEASHOOTER,PlantType.SNOW_PEA,PlantType.REPEATER,PlantType.GATLING_PEA};for(int i=0;i<75;i++){double time=i*.04;BufferedImage image=new BufferedImage(760,185,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(134,178,76));g.fillRect(0,0,760,185);for(int j=0;j<4;j++){double duration=j==3?1.15:j==2?.89:.64;assets.drawPeashooter(g,95+j*190,92,time,time<duration?time:-1,types[j]);g.setColor(new Color(39,73,32));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));g.drawString(types[j].getName(),55+j*190,158);}g.dispose();IIOMetadata metadata=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(image),writer.getDefaultWriteParam());Node root=metadata.getAsTree("javax_imageio_gif_image_1.0");for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling()){if(n.getNodeName().equals("GraphicControlExtension")){n.getAttributes().getNamedItem("delayTime").setNodeValue("4");}}metadata.setFromTree("javax_imageio_gif_image_1.0",root);writer.writeToSequence(new IIOImage(image,null,metadata),writer.getDefaultWriteParam());}writer.endWriteSequence();}finally{writer.dispose();}
    }
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

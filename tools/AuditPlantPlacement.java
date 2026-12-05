package pvz.ui;
import pvz.model.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
/** 开发时核对现有植物接点，不修改图片或运行时数据。 */
public final class AuditPlantPlacement {
 public static void main(String[] args)throws Exception{
  String tag=args.length==0?"before":args[0];Path dir=Path.of("out/placement-audit");Files.createDirectories(dir);
  GameAssets assets=new GameAssets();Properties metadata=new Properties();try(var in=Files.newInputStream(Path.of("resources/graphics/Column/potted-plants.properties"))){metadata.load(in);}
  Properties soil=new Properties();try(var in=Files.newInputStream(Path.of("resources/graphics/Column/pot-attachment.properties"))){soil.load(in);}
  double soilY=Double.parseDouble(soil.getProperty("pot.soil.y")),nativeY=Double.parseDouble(soil.getProperty("pot.soil.native.y")),scale=Double.parseDouble(soil.getProperty("pot.scale"));
  for(int map=0;map<3;map++){
   GameModel game=map==0?GameModel.survival(42):map==1?GameModel.poolSurvival(42):GameModel.roofSurvival(42);game.start();GamePanel painter=new GamePanel(game,assets,()->{});
   BufferedImage sheet=new BufferedImage(1200,1200,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();g.setColor(new Color(47,71,53));g.fillRect(0,0,1200,1200);
   int i=0;for(PlantType type:PlantType.values()){
    int left=i%8*150,top=i/8*190,cx=left+75,cy=top+108;i++;
    if(type==PlantType.COFFEE_BEAN || type==PlantType.FLOWER_POT || type==PlantType.GRAVE_BUSTER || type.isAquatic() && map!=1){continue;}
    g.setColor(map==2?new Color(150,76,47):map==1?new Color(48,101,129):new Color(61,119,52));g.fillRect(left+1,top+20,148,158);
    Plant plant=type.create(2,2);int x,y;
    if(map==2){FlowerPot pot=(FlowerPot)PlantType.FLOWER_POT.create(2,2);painter.drawSupportPot(g,pot,cx,cy,false);x=cx+(int)Math.round(PlantPlacement.pottedOffset(type).x());y=cy+(int)Math.round(PlantPlacement.pottedOffset(type).y());}
    else{
     double refX=PlantPlacement.projectX(map==1,2,40),refY=PlantPlacement.projectRowY(map==1,2,76);
     x=cx+(int)Math.round(PlantPlacement.x(type,map==1,2)-refX);y=cy+(int)Math.round(PlantPlacement.y(type,map==1,2,2,0)-refY);
     if(map==1 && type!=PlantType.LILY_PAD && !type.isAquatic()){assets.pool.lily(g,cx,cy+(int)Math.round(PlantPlacement.y(PlantType.LILY_PAD,true,2,2,0)-refY),0);}
    }
    if(plant instanceof Pumpkin p){painter.drawPumpkinLayer(g,p,x,y,true);painter.drawPumpkinLayer(g,p,x,y,false);}else{painter.drawPlantPose(g,plant,x,y);}
    g.setColor(new Color(255,236,143,100));g.drawLine(cx,top+38,cx,top+173);
    g.setColor(Color.WHITE);g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,11));g.drawString(type.name(),left+4,top+17);
    if(map==2 && metadata.containsKey(type+".rootY")){
     BufferedImage single=new BufferedImage(400,400,BufferedImage.TYPE_INT_ARGB);Graphics2D pg=single.createGraphics();if(plant instanceof Pumpkin p){painter.drawPumpkinLayer(pg,p,200,200,true);painter.drawPumpkinLayer(pg,p,200,200,false);}else{painter.drawPlantPose(pg,plant,200,200);}pg.dispose();
     int bottom=-1;for(int py=0;py<400;py++){for(int px=0;px<400;px++){if((single.getRGB(px,py)>>>24)>200){bottom=Math.max(bottom,py);}}}
     double expected=soilY+(PlantPlacement.originalContact(type).y()+(type==PlantType.CHOMPER?-15:-5)-nativeY)*scale;
     double actual=PlantPlacement.pottedOffset(type).y()+bottom-200;
     if(Math.abs(actual-expected)>1.5){System.out.printf(Locale.ROOT,"DRIFT %s y=%+.2f bakedRoot=%s actualRoot=%d%n",type,actual-expected,metadata.getProperty(type+".rootY"),bottom-200);}
    }
   }g.dispose();ImageIO.write(sheet,"png",dir.resolve(tag+"-"+map+".png").toFile());
  }
 }
}
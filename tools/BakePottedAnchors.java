package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import pvz.model.*;

/** 只导出连接点，不重画任何素材；游戏运行不扫描图片像素。 */
public final class BakePottedAnchors {
    private BakePottedAnchors(){ }
    public static void main(String[] args)throws Exception{
        var pot=new Properties();try(var in=Files.newInputStream(Path.of("resources/graphics/Column/pot-attachment.properties"))){pot.load(in);}
        double soilY=Double.parseDouble(pot.getProperty("pot.soil.y")),nativeY=Double.parseDouble(pot.getProperty("pot.soil.native.y"));
        double soilX=Double.parseDouble(pot.getProperty("pot.soil.x")),nativeX=Double.parseDouble(pot.getProperty("pot.soil.native.x")),scale=Double.parseDouble(pot.getProperty("pot.scale"));
        GameModel model=GameModel.roofSurvival(42);model.start();GamePanel painter=new GamePanel(model,new GameAssets(),()->{});var data=new Properties();
        if(args.length>0){try(var in=Files.newInputStream(Path.of("resources/graphics/Column/potted-plants.properties"))){data.load(in);}}
        for(PlantType type:PlantType.values()){
            if(args.length>0 && !Arrays.asList(args).contains(type.name())){continue;}
            if(type.isAquatic() || type==PlantType.FLOWER_POT || type==PlantType.COFFEE_BEAN || type==PlantType.GRAVE_BUSTER || type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK){continue;}
            BufferedImage image=new BufferedImage(600,600,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();Plant plant=type.create(2,2);
            if(plant instanceof Pumpkin shell){painter.drawPumpkinLayer(g,shell,240,300,true);painter.drawPumpkinLayer(g,shell,240,300,false);}else{painter.drawPlantPose(g,plant,240,300);}g.dispose();
            int bottom=-1;for(int y=0;y<600;y++){for(int x=0;x<600;x++){if((image.getRGB(x,y)>>>24)>200){bottom=Math.max(bottom,y);}}}
            if(bottom<0){throw new IllegalStateException("Missing original plant "+type);}
            var nativeRoot=PlantPlacement.originalContact(type);double artX=type==PlantType.COB_CANNON?PlantPlacement.ROOF_CELL_WIDTH/2.0:PlantPlacement.artworkContact(type).x();
            double flowerLift=type==PlantType.CHOMPER?-15:-5;
            // 大嘴花的动作图集已经包含侧向偏移；按根部对齐盆中心，不能再叠加旧GIF的左移。
            double x=type==PlantType.CHOMPER?soilX-artX:soilX+(nativeRoot.x()-nativeX)*scale-artX;
            double y=soilY+(nativeRoot.y()+flowerLift-nativeY)*scale-(bottom-300);
            data.setProperty(type+".x",String.format(Locale.ROOT,"%.5f",x));data.setProperty(type+".y",String.format(Locale.ROOT,"%.5f",y));data.setProperty(type+".rootY",""+(bottom-300));
            System.out.printf(Locale.ROOT,"%s: root=%d, potOffset=(%.1f,%.1f)%n",type,bottom-300,x,y);
        }
        try(var out=Files.newOutputStream(Path.of("resources/graphics/Column/potted-plants.properties"))){data.store(out,"Original Pot.reanim soil + original PlantFlowerPotHeightOffset + shared rendered roots; metadata only");}
    }
}

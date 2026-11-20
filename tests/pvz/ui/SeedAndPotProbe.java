package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 实际选牌与下一帧计时；输出同尺寸盆栽联系表供检查。 */
public final class SeedAndPotProbe {
    private SeedAndPotProbe(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();GameModel model=GameModel.survival(42);model.startIntro();for(int i=0;i<180;i++){model.update(.02);}GamePanel p=new GamePanel(model,assets,()->{});p.setSize(1740,1020);
        BufferedImage image=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);paint(p,image);
        long[] clicks=new long[16],frames=new long[16];
        for(int i=0;i<16;i++){
            PlantType type=PlantType.values()[i%8];Rectangle r=SeedChooserArt.gridBounds(model.getSelectablePlants().indexOf(type));long before=System.nanoTime();
            p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(r.x+20)*3/2,(r.y+20)*3/2,1,false,MouseEvent.BUTTON1));clicks[i]=System.nanoTime()-before;
            before=System.nanoTime();paint(p,image);frames[i]=System.nanoTime()-before;model.update(.02);
        }
        Arrays.sort(clicks);Arrays.sort(frames);System.out.printf(Locale.ROOT,"chooser at150%%: click median %.2fms max %.2fms; next frame median %.2fms max %.2fms%n",clicks[8]/1e6,clicks[15]/1e6,frames[8]/1e6,frames[15]/1e6);
        GameModel roof=GameModel.roofSurvival(42);roof.start();p.setModel(roof);pots(assets,p,args.length==0?"potted-before":args[0]);
    }
    private static void paint(GamePanel p,BufferedImage b){Graphics2D g=b.createGraphics();p.printAll(g);g.dispose();}
    private static void pots(GameAssets assets,GamePanel painter,String name)throws Exception{
        var types=Arrays.stream(PlantType.values()).filter(t->!t.isAquatic() && t!=PlantType.FLOWER_POT && t!=PlantType.COFFEE_BEAN && t!=PlantType.SPIKEWEED && t!=PlantType.SPIKEROCK && t!=PlantType.GRAVE_BUSTER).toList();
        BufferedImage image=new BufferedImage(1280,((types.size()+7)/8)*210,BufferedImage.TYPE_INT_RGB);Graphics2D all=image.createGraphics();all.setColor(new Color(151,170,127));all.fillRect(0,0,image.getWidth(),image.getHeight());
        for(int i=0;i<types.size();i++){
            PlantType type=types.get(i);int col=i%8,row=i/8;Graphics2D g=(Graphics2D)all.create();g.translate(col*160,row*210);g.clipRect(0,0,160,210);g.setColor(Color.BLACK);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));g.drawString(type.getName(),8,18);
            int x=80,potY=137;FlowerPot pot=(FlowerPot)PlantType.FLOWER_POT.create(2,5);painter.drawSupportPot(g,pot,x,potY,false);
            Plant plant=type.create(2,5);int y=potY+PlantPlacement.roofPottedPlantY(type,2,5)-PlantPlacement.roofPlantY(2,5);x+=PlantPlacement.roofPottedPlantX(type,5)-480;if(type==PlantType.COB_CANNON){x-=40;}if(plant instanceof Pumpkin shell){painter.drawPumpkinLayer(g,shell,x,y,true);painter.drawPumpkinLayer(g,shell,x,y,false);}else{painter.drawPlantPose(g,plant,x,y);}g.dispose();
        }
        all.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());
    }
}

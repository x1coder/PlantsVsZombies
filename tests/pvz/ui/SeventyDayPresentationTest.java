package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 使用实际绘制路径检查新卡片、原版仙人掌动作和白色模仿者。 */
public final class SeventyDayPresentationTest {
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();GameModel model=GameModel.survival(6);
        model.startIntro();step(model,3.6);GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize(1160,680);
        shot(panel,"seventy-chooser");
        for(PlantType type:new PlantType[]{PlantType.CACTUS,PlantType.SPIKEWEED,PlantType.SPIKEROCK,
                PlantType.SUNFLOWER,PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.LILY_PAD}){model.toggleSeed(type);}
        model.chooseImitater(PlantType.CACTUS);check(pvz.SeedTestSupport.confirm(model),"选择新卡和模仿仙人掌");step(model,3.4);
        set(model,"sunshine",10000);set(model.getWaves(),"timer",999.0);
        check(model.plant(PlantType.SPIKEWEED,1,3) && model.plant(PlantType.SPIKEROCK,1,3),"绘制升级陷阱");
        check(model.plant(PlantType.CACTUS,2,2) && model.plant(PlantType.IMITATER,3,2),"绘制原株和复制株");
        step(model,3.4);model.addZombie(new BalloonZombie(2,650));step(model,.8);shot(panel,"seventy-cactus-and-copy");
        check(model.plant(PlantType.THREEPEATER,1,1) && model.plant(PlantType.STARFRUIT,4,4),"新植物实际部署");
        model.addZombie(new NormalZombie(1,700));model.addZombie(new NormalZombie(4,200));step(model,.6);
        shot(panel,"threepeater-starfruit-shooting");
        BufferedImage white=new BufferedImage(220,260,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=white.createGraphics();
        panel.drawPlantPose(g,model.getPlant(3,2),110,170);g.dispose();int opaque=0;
        for(int pixel:white.getRGB(0,0,220,260,null,0,220)){
            if((pixel>>>24)<200){continue;}opaque++;
            check(Math.abs((pixel>>16&255)-(pixel>>8&255))<=1 && Math.abs((pixel&255)-(pixel>>8&255))<=1,"复制后的角色不能残留彩色像素");
        }
        check(opaque>300,"模仿植物的实际画面可见");
        var imitationFlag=Plant.class.getDeclaredField("imitated");imitationFlag.setAccessible(true);
        for(PlantType type:PlantType.values()){
            if(!type.canBeImitated()){continue;}
            Plant copy=type.create(0,0);imitationFlag.set(copy,true);
            BufferedImage checkImage=new BufferedImage(240,280,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg=checkImage.createGraphics();panel.drawPlantPose(cg,copy,120,180);cg.dispose();int colored=0;
            for(int pixel:checkImage.getRGB(0,0,240,280,null,0,240)){
                if((pixel>>>24)>200 && Math.max(pixel>>16&255,Math.max(pixel>>8&255,pixel&255))-
                        Math.min(pixel>>16&255,Math.min(pixel>>8&255,pixel&255))>4){colored++;}
            }
            check(colored<5,"全部可模仿植物应为白灰色："+type+" 彩色像素="+colored);
        }
        set(model,"survivalRound",70);set(model,"state",GameState.WON);set(model,"rewardCollected",true);set(model,"victoryTime",9.0);
        shot(panel,"seventy-certification");
        System.out.println("PASS: chooser, cactus native rise/shoot, white copied plant and endless certification screenshots");
    }
    private static void shot(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void step(GameModel model,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){model.update(.02);}}
    private static void set(Object value,String name,Object data)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.set(value,data);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

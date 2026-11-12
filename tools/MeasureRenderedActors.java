package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.model.*;
/** 开发期比例对照表，绘制入口与游戏完全相同。 */
public final class MeasureRenderedActors {
    public static void main(String[] args)throws Exception{
        GameModel model=GameModel.survival(42);GamePanel panel=new GamePanel(model,new GameAssets(),()->{});
        var plant=GamePanel.class.getDeclaredMethod("drawLivingPlant",Graphics2D.class,Plant.class,int.class,int.class);plant.setAccessible(true);
        var zombie=GamePanel.class.getDeclaredMethod("drawZombie",Graphics2D.class,Zombie.class);zombie.setAccessible(true);
        var full=new BufferedImage(1120,1720,BufferedImage.TYPE_INT_RGB);var page=full.createGraphics();page.setColor(new Color(88,144,62));page.fillRect(0,0,full.getWidth(),full.getHeight());
        int n=0;
        for(PlantType type:PlantType.values()){
            var image=new BufferedImage(300,260,BufferedImage.TYPE_INT_ARGB_PRE);var g=image.createGraphics();plant.invoke(panel,g,type.create(1,1),150,150);g.dispose();
            report(type.name(),image);int x=n%7*160,y=n/7*190;page.drawImage(image,x-65,y-48,null);title(page,type.getName(),x+5,y+177);n++;
        }
        java.util.List<Zombie> actors=new ArrayList<>();for(var kind:SurvivalRoster.Kind.values()){actors.add(SurvivalRoster.create(kind,1,150,new Random(42)));}
        actors.add(new FlagZombie(1,150));actors.add(new BackupDancerZombie(1,150,new DancingZombie(1,150)));actors.add(new ImpZombie(1,150));n=0;
        for(Zombie actor:actors){
            if(actor instanceof DiggerZombie){var state=DiggerZombie.class.getDeclaredField("state");state.setAccessible(true);state.set(actor,DiggerZombie.State.WALKING);}
            var image=new BufferedImage(360,280,BufferedImage.TYPE_INT_ARGB_PRE);var g=image.createGraphics();zombie.invoke(panel,g,actor);g.dispose();report(actor.getClass().getSimpleName(),image);
            int x=n%7*160,y=780+n/7*230;page.drawImage(image,x-65,y+5,null);title(page,actor.getName(),x+5,y+217);n++;
        }
        page.dispose();Path dir=Path.of("out/proofs");Files.createDirectories(dir);ImageIO.write(full,"png",dir.resolve(args.length>0?args[0]:"actor-sizes.png").toFile());
    }
    private static void title(Graphics2D g,String text,int x,int y){g.setColor(Color.WHITE);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,13));g.drawString(text,x,y);}
    private static void report(String type,BufferedImage image){int x1=image.getWidth(),y1=image.getHeight(),x2=-1,y2=-1;for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){if((image.getRGB(x,y)>>>24)>180){x1=Math.min(x1,x);y1=Math.min(y1,y);x2=Math.max(x2,x);y2=Math.max(y2,y);}}}System.out.printf(Locale.ROOT,"%s\t%d\t%d%n",type,x2-x1+1,y2-y1+1);}
}

package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 对实际选卡界面点击和截图，检查紫卡末排、卡片不重叠及新顺序的命中映射。 */
public final class SurvivalSeedOrderPresentationTest {
    private SurvivalSeedOrderPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        for(boolean pool:new boolean[]{false,true}){
            GameModel game=pool?GameModel.poolSurvival(42):GameModel.survival(42);GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1740,1020);
            game.startIntro();step(game,3.6);List<PlantType> types=game.getSelectablePlants();int bottom=SeedChooserArt.gridBounds(types.size()-1).y;
            for(int i=0;i<types.size();i++){
                Rectangle bounds=SeedChooserArt.gridBounds(i);check(bounds.getMaxY()<519,"卡片不遮挡说明和按钮");
                if(types.get(i).upgradeBase()!=null){check(bounds.y==bottom,"所有紫卡都必须在最底排");}
                for(int j=0;j<i;j++){check(!bounds.intersects(SeedChooserArt.gridBounds(j)),"卡片不能重叠");}
            }
            capture(panel,pool?"survival-original-card-order-pool":"survival-original-card-order-lawn");
            List<PlantType> wanted=List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.COFFEE_BEAN,PlantType.SEA_SHROOM,PlantType.LILY_PAD,PlantType.GATLING_PEA,PlantType.CATTAIL,PlantType.COB_CANNON,PlantType.JALAPENO,PlantType.CHOMPER);
            for(PlantType type:wanted){Rectangle r=SeedChooserArt.gridBounds(types.indexOf(type));tap(panel,r.x+r.width/2,r.y+r.height/2);check(game.getBankPlants().get(game.getBankPlants().size()-1)==type,"新位置点击命中正确植物");}
            check(game.getBankPlants().equals(wanted),"显示排序不能改写玩家自己选定的十槽顺序");
            tap(panel,GamePanel.CARD_X+5*GamePanel.CARD_SPACING+15,GamePanel.CARD_Y+20);check(!game.getBankPlants().contains(PlantType.GATLING_PEA),"点击顶部紫卡正确放回");
            Rectangle r=SeedChooserArt.gridBounds(types.indexOf(PlantType.GATLING_PEA));tap(panel,r.x+10,r.y+10);check(game.getBankPlants().get(9)==PlantType.GATLING_PEA,"放回后仍可从末排重新选择");
            tap(panel,SeedChooserArt.START.x+30,SeedChooserArt.START.y+20);step(game,3.4);check(game.getState()==GameState.RUNNING && game.getBankPlants().size()==10,"普通/紫卡可以混选并正常开局");
        }
        System.out.println("PASS: original ordered full-roster lawn/pool screens, all purple cards on last row, real 150% mouse hits/remove/reselect/start and chosen ten-slot order preserved");
    }
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

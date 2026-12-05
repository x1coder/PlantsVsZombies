package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;
public final class ImitaterPresentationTest {
    private ImitaterPresentationTest(){}
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        for(double scale:new double[]{1,1.5}){
            GameModel model=GameModel.survival(71);model.startIntro();step(model,3.6);GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
            Rectangle card=SeedChooserArt.gridBounds(model.getSelectablePlants().indexOf(PlantType.IMITATER));tap(panel,card.x+20,card.y+20);
            check((boolean)get(panel,"imitaterChooserOpen"),"点击卡片打开复制选择");capture(panel,"imitater-chooser-"+scale+".png");
            for(int i=0;i<model.getImitaterChoices().size();i++){
                check(!ImitaterChooserArt.card(i).intersects(ImitaterChooserArt.CLOSE),"取消按钮不能遮住任何一张植物卡");
                Rectangle outlined=new Rectangle(ImitaterChooserArt.card(i));outlined.grow(3,3);
                check(ImitaterChooserArt.BODY.contains(outlined),"所有卡牌和选中描边必须完整位于弹窗内："+model.getImitaterChoices().get(i));
            }
            check(ImitaterChooserArt.PANEL.contains(ImitaterChooserArt.CLOSE) && ImitaterChooserArt.PANEL.getMaxY()<GamePanel.HEIGHT,"按钮和弹窗不能越过游戏窗口");
            tap(panel,(int)ImitaterChooserArt.CLOSE.getCenterX(),(int)ImitaterChooserArt.CLOSE.getCenterY());check(!(boolean)get(panel,"imitaterChooserOpen") && model.getBankPlants().isEmpty(),"取消不占卡槽");tap(panel,card.x+20,card.y+20);
            Rectangle melon=ImitaterChooserArt.card(model.getImitaterChoices().indexOf(PlantType.MELON_PULT));
            tap(panel,(int)melon.getCenterX(),(int)melon.getCenterY());check(model.getImitaterTarget()==PlantType.MELON_PULT && model.getBankPlants().contains(PlantType.IMITATER),"第五行西瓜投手完整显示且可以选择");
            tap(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20);check(model.getBankPlants().isEmpty(),"放回模仿卡");tap(panel,card.x+20,card.y+20);
            Rectangle pea=ImitaterChooserArt.card(model.getImitaterChoices().indexOf(PlantType.PEASHOOTER));
            tap(panel,(int)pea.getCenterX(),(int)pea.getCenterY());check(model.getImitaterTarget()==PlantType.PEASHOOTER && model.getBankPlants().contains(PlantType.IMITATER),"弹窗选择目标且占一个槽");
            for(PlantType type:new PlantType[]{PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.LILY_PAD,PlantType.FUME_SHROOM,PlantType.POTATO_MINE}){model.toggleSeed(type);}
            check(pvz.SeedTestSupport.confirm(model),"八卡确认");step(model,3.4);set(model,"sunshine",10000);set(model.getWaves(),"timer",100000.0);
            tap(panel,GamePanel.CARD_X+25,25);tap(panel,panel.fieldViewX(141),panel.fieldViewY(205));Plant copy=model.getPlant(2,1);
            check(copy!=null && copy.isTransforming() && !(boolean)get(panel,"selected"),"实际点击部署且单次释放卡片");capture(panel,"imitater-planted-"+scale+".png");
            step(model,2.9);capture(panel,"imitater-morph-"+scale+".png");step(model,.4);check(!copy.isTransforming(),"完成变身");capture(panel,"imitater-copied-"+scale+".png");
        }
        BufferedImage source=new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB_PRE);
        source.setRGB(0,0,0xff30ab28);
        int regular=SpriteBlitter.washed(source).getRGB(0,0);
        Graphics2D filter=source.createGraphics();filter.setRenderingHint(SpriteBlitter.IMITATED,PlantType.SQUASH);
        int mild=SpriteBlitter.plantColor(filter,source).getRGB(0,0);filter.dispose();
        check((regular>>8&255)==(regular>>16&255) && (regular&255)==(regular>>8&255)
                && regular==mild,"所有模仿植物统一白灰色，保留轮廓但不残留绿色");
        System.out.println("PASS: native/fallback Imitater chooser, single-use planting, transform and original pale color settings");
    }
    private static void tap(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,x*p.getWidth()/1160,y*p.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static Object get(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
    private static void capture(GamePanel p,String name)throws Exception{Path path=Path.of("out/proofs",(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name);Files.createDirectories(path.getParent());BufferedImage image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();p.paint(g);g.dispose();ImageIO.write(image,"png",path.toFile());}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

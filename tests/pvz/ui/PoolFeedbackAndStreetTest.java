package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 按最新原版交互检查边角不出现格框；保留真实鼠标命中、植物预览和铲子。 */
public final class PoolFeedbackAndStreetTest {
    private PoolFeedbackAndStreetTest(){ }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(Path.of("out/pool-feedback-street"));
        GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel.Art art=new GamePanel.Art(assets);BowlingArt belt=new BowlingArt(assets);
        for(double scale:new double[]{.75,1,1.5}){
            cells(assets,art,belt,false,scale);cells(assets,art,belt,true,scale);
            street(assets,art,belt,false,scale);street(assets,art,belt,true,scale);
        }
        dolphin(assets,art,belt);tallNut(assets,art);
        System.out.println("PASS: native plant/hand preview without grid corners for all 54 pool cells and every bottom-row lower edge, survival/conveyor at 75/100/150%; pool preview pixels stay beyond fence throughout pan/return; native dolphin idle retained; shared Tall-nut +8% with anchored feet");
    }
    private static void cells(GameAssets assets,GamePanel.Art art,BowlingArt belt,boolean conveyor,double scale)throws Exception{
        GameModel model=conveyor?GameModel.poolChallenge(42):GameModel.poolSurvival(42);model.start();GamePanel panel=panel(model,assets,art,belt,scale);
        verifyCells(model,panel,conveyor,scale);
    }
    static void verifyWindowCells(GameModel model,GamePanel panel)throws Exception{
        Files.createDirectories(Path.of("out/pool-feedback-street"));model.start();
        verifyCells(model,panel,true,panel.getWidth()/1160.0);panel.clearSelection();
    }
    private static void verifyCells(GameModel model,GamePanel panel,boolean conveyor,double scale)throws Exception{
        if(conveyor){
            LawnChallenge.Packet packet=null;
            for(int i=0;i<3000 && packet==null;i++){model.update(.02);for(var p:model.getLawnChallenge().packets()){
                if(p.x()<590 && !p.type().isAquatic()){packet=p;break;}
            }}check(packet!=null,"有可拿起的真实陆生卡片");
            click(panel,LawnConveyorArt.LEFT+(packet.x()+4)*LawnConveyorArt.SCALE,22);
            check(model.getLawnChallenge().selected()==packet,"真实鼠标取卡");
        }else{panel.selectPeashooter();}
        for(int row=0;row<6;row++)for(int col=0;col<9;col++){
            move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=paint(panel);
            move(panel,panel.fieldViewX((col+.5)*94),panel.fieldViewY((row+.5)*82),MouseEvent.MOUSE_MOVED);
            check((int)field(panel,"hoverRow")==row && (int)field(panel,"hoverCol")==col,"cell="+row+":"+col+" actual="+field(panel,"hoverRow")+":"+field(panel,"hoverCol"));
            BufferedImage after=paint(panel);Rectangle corner=corner(panel,row,col);
            check(difference(before,after,corner)==0,"原版不画格子边角：row="+row+" col="+col+" scale="+scale+" conveyor="+conveyor);
            if(row==5){
                move(panel,panel.fieldViewX((col+.5)*94),panel.fieldViewY(model.getBoardHeight())-2,MouseEvent.MOUSE_MOVED);
                check((int)field(panel,"hoverRow")==5 && difference(before,paint(panel),corner)==0,"第六排下沿也不出现格框");
            }
        }
        save(paint(panel),(conveyor?"conveyor":"survival")+"-bottom-grid-"+scale);
        click(panel,GamePanel.SHOVEL_X+20,20);check(panel.isShovelSelected(),"实际点击铲子");
        for(int col=0;col<9;col++){
            move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=paint(panel);
            move(panel,panel.fieldViewX((col+.5)*94),panel.fieldViewY(5.5*82),MouseEvent.MOUSE_MOVED);
            // 选择右上角区域，避开随鼠标绘制的铲子。
            Rectangle corner=corner(panel,5,col);check(difference(before,paint(panel),corner)==0,"铲子在末排不画格框");
        }
    }
    private static Rectangle corner(GamePanel panel,int row,int col){
        double sx=panel.getWidth()/1160.0,sy=panel.getHeight()/680.0;
        return new Rectangle((int)Math.floor(panel.fieldViewX(col*94+4)*sx),(int)Math.floor(panel.fieldViewY(row*82+4)*sy),Math.max(2,(int)(3*sx)),Math.max(2,(int)(3*sy)));
    }
    private static void street(GameAssets assets,GamePanel.Art art,BowlingArt belt,boolean conveyor,double scale)throws Exception{
        GameModel model=conveyor?GameModel.poolChallenge(42):GameModel.poolSurvival(42);model.startIntro();GamePanel panel=panel(model,assets,art,belt,scale);
        @SuppressWarnings("unchecked") List<Zombie> lineup=(List<Zombie>)field(model,"previewZombies");List<Zombie> original=List.copyOf(lineup);
        for(double time:new double[]{0,1.75,2.5,3.5,4,5.5,5.99,6.2}){
            set(model,"introTime",time);BufferedImage with=paint(panel);lineup.clear();BufferedImage without=paint(panel);lineup.addAll(original);
            double pan=model.getIntroPan();int boundary=(int)Math.floor((panel.fieldViewX(PlantPlacement.poolWorldX(PlantPlacement.POOL_STREET_SOURCE_LEFT))+pan)*scale);int changed=0;
            for(int y=0;y<with.getHeight();y++)for(int x=0;x<with.getWidth();x++){
                if(with.getRGB(x,y)==without.getRGB(x,y)){continue;}
                check(pan<0 && x>=boundary-2,"候场图像不可覆盖围栏或战场："+time+" x="+x+" boundary="+boundary);changed++;
            }
            if(time==3.5){check(changed>500,"右看后能完整看到街道上的候场角色");save(with,(conveyor?"conveyor":"survival")+"-street-"+scale);}
        }
        check(model.getElapsed()==0 && model.getZombies().isEmpty(),"候场不推进战斗或改变正式出场位置");
    }
    private static void dolphin(GameAssets assets,GamePanel.Art art,BowlingArt belt)throws Exception{
        GameModel model=GameModel.poolChallenge(42);model.startIntro();GamePanel panel=panel(model,assets,art,belt,1);
        DolphinRiderZombie zombie=model.getPreviewZombies().stream().filter(DolphinRiderZombie.class::isInstance).map(DolphinRiderZombie.class::cast).findFirst().orElseThrow();
        BufferedImage actual=new BufferedImage(500,500,BufferedImage.TYPE_INT_ARGB_PRE),expected=new BufferedImage(500,500,BufferedImage.TYPE_INT_ARGB_PRE);
        int baseline=model.zombieVisualBaseline(zombie.getRow());double x=240;
        var draw=GamePanel.class.getDeclaredMethod("drawPreviewZombie",Graphics2D.class,Zombie.class,double.class,int.class);draw.setAccessible(true);
        Graphics2D g=actual.createGraphics();draw.invoke(panel,g,zombie,x,0);g.dispose();g=expected.createGraphics();
        double size=GamePanel.ZOMBIE_SIZE*ActorGeometry.zombieSize(zombie);g.translate(x,baseline);g.scale(size*model.actorWidthScale(),size);g.translate(-zombie.getX(),-baseline);
        assets.drawIdleZombie(g,zombie,baseline,model.getPreviewTime(),0);g.dispose();
        check(java.util.Arrays.equals(pixels(actual),pixels(expected)),"海豚骑士使用自己的持海豚待机，不能换成普通泳圈身体");
    }
    private static void tallNut(GameAssets assets,GamePanel.Art art)throws Exception{
        check(ActorGeometry.plantSize(PlantType.TALL_NUT)==1.08,"高坚果适度放大8%");
        GameModel model=GameModel.poolSurvival(42);GamePanel panel=new GamePanel(model,assets,()->{},art);
        var image=new BufferedImage(420,240,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();
        for(int damage=0;damage<3;damage++){TallNut nut=new TallNut(5,0);nut.takeDamage(damage*3000);panel.drawPlantPose(g,nut,70+140*damage,160);}
        g.dispose();save(image,"tallnut-shared-three-states");
        // 放大围绕脚下连接点，不能把根部从莲叶/花盆/地面挪走。
        check(Math.abs(ActorGeometry.plantY(PlantType.TALL_NUT,35)-35)<1e-8,"脚下原点保持不变");
    }
    private static GamePanel panel(GameModel model,GameAssets assets,GamePanel.Art art,BowlingArt belt,double scale){GamePanel p=new GamePanel(GameModel.lawnChallenge(37),assets,()->{},art);p.setModel(model);p.setLawnConveyor(belt);p.setSize((int)(1160*scale),(int)(680*scale));return p;}
    private static void click(GamePanel p,double x,double y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*p.getWidth()/1160),(int)Math.round(y*p.getHeight()/680),1,false,MouseEvent.BUTTON1));}
    private static void move(GamePanel p,int x,int y,int event){p.dispatchEvent(new MouseEvent(p,event,0,0,(int)Math.round(x*p.getWidth()/1160.0),(int)Math.round(y*p.getHeight()/680.0),0,false));}
    private static BufferedImage paint(GamePanel p){var image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();p.paint(g);g.dispose();return image;}
    private static int difference(BufferedImage a,BufferedImage b,Rectangle box){int n=0;for(int y=box.y;y<box.y+box.height;y++)for(int x=box.x;x<box.x+box.width;x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){n++;}}return n;}
    private static int[] pixels(BufferedImage image){return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();}
    private static Object field(Object value,String name)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(value);}
    private static void set(Object value,String name,double number)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.setDouble(value,number);}
    private static void save(BufferedImage image,String name)throws Exception{ImageIO.write(image,"png",Path.of("out/pool-feedback-street/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

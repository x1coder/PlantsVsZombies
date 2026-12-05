package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 验证真实卡片点击、六路鼠标反馈、可见HUD与黑场/白闪，并导出画面人工核对。 */
public final class StormPresentationTest {
    private StormPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(Path.of("out/storm-review"));
        GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel.Art art=new GamePanel.Art(assets);
        BowlingArt belt=new BowlingArt(assets);
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            check(assets.pool.nightBackdrop()!=null && assets.image(GameAssets.Key.STORM_RAIN)!=null,"原夜间泳池和原雨线素材存在");
            check(assets.pool.nightBackdrop().getRGB(600,350)!=assets.pool.backdrop().getRGB(600,350),"夜水不使用白天水面");
        }
        for(double scale:new double[]{.75,1,1.5}){scene(assets,art,belt,scale);}
        System.out.println("PASS: storm night pool original background/water/rain; 75/100/150% peek, black/lit/white phases, visible HUD, six-row card/ghost/shovel feedback and trophy; actual eight-card natural mouse defense");
    }
    private static void scene(GameAssets assets,GamePanel.Art art,BowlingArt belt,double scale)throws Exception{
        GameModel g=GameModel.stormChallenge(42);g.startIntro();
        GamePanel panel=new GamePanel(g,assets,()->{},art);panel.setLawnConveyor(belt);panel.setSize((int)(1160*scale),(int)(680*scale));
        step(g,3.6);save(paint(panel),"preview-"+scale);
        step(g,4.4);boolean black=false,lit=false,white=false;
        for(int i=0;i<10000 && !(black && lit && white);i++){
            StormWeather w=g.getLawnChallenge().storm();String phase=null;
            if(!black && w.darkness()==255 && w.whiteness()==0){black=true;phase="black";}
            if(!lit && w.darkness()<70 && w.whiteness()<80){lit=true;phase="lit";}
            if(!white && w.whiteness()>220){white=true;phase="flash";}
            if(phase!=null){BufferedImage image=paint(panel);save(image,phase+"-"+scale);
                int x=(int)(100*scale),y=(int)(300*scale);Color sample=new Color(image.getRGB(x,y));
                if(phase.equals("black")){check(sample.getRed()+sample.getGreen()+sample.getBlue()==0,"全黑覆盖完整战场");
                    check(nonBlack(image,new Rectangle((int)(140*scale),0,(int)(500*scale),(int)(85*scale)))>500,"传送带不被黑幕遮住");}
            }
            for(Zombie z:g.getZombies()){z.takeDamage(100000);}g.update(.02);g.drainEvents();
        }
        check(black && lit && white,"三个天气画面都能自然出现");
        // 复用上次五行GamePanel后也必须接受六行输入；不因黑幕改变格子命中。
        GameModel natural=GameModel.stormChallenge(42);natural.start();panel.setModel(natural);
        int planted=0;java.util.Set<PlantType> kinds=java.util.EnumSet.noneOf(PlantType.class);
        for(int tick=0;tick<60000 && natural.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){for(var p:java.util.List.copyOf(natural.getLawnChallenge().packets())){
                if(p.x()>590){continue;}int[] cell=pvz.model.StormConveyorTest.defense(natural,p.type());if(cell==null){continue;}
                int bx=(int)Math.round(LawnConveyorArt.LEFT+(p.x()+4)*LawnConveyorArt.SCALE);
                click(panel,bx,30);check(natural.getLawnChallenge().selected()==p,"真实鼠标选择传送带卡");
                int x=panel.fieldViewX((cell[1]+.5)*94),y=panel.fieldViewY((cell[0]+.5)*82);
                move(panel,x,y);check((int)field(panel,"hoverRow")==cell[0],"六行含第六行命中正确");
                click(panel,x,y);check(natural.getLawnChallenge().selected()==null,"一次点击种植消耗实际卡");planted++;kinds.add(p.type());
            }}natural.update(.02);natural.drainEvents();
        }
        check(natural.getState()==GameState.WON && planted>40 && kinds.size()==8,"不清怪不加钱，实际鼠标八卡通关");
        save(paint(panel),"trophy-"+scale);
        natural.collectPuzzleReward();step(natural,8);save(paint(panel),"reward-"+scale);
        natural.reset();natural.start();panel.setModel(natural);panel.selectShovel();
        for(int row=0;row<6;row++){
            move(panel,panel.fieldViewX(4.5*94),panel.fieldViewY((row+.5)*82));
            check((int)field(panel,"hoverRow")==row,"黑夜泳池铲子六排命中");
        }
    }
    private static int nonBlack(BufferedImage image,Rectangle area){int n=0;for(int y=area.y;y<area.y+area.height;y++){for(int x=area.x;x<area.x+area.width;x++){if((image.getRGB(x,y)&0xffffff)!=0){n++;}}}return n;}
    private static BufferedImage paint(GamePanel p){BufferedImage image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();p.paint(g);g.dispose();return image;}
    private static void save(BufferedImage image,String name)throws Exception{ImageIO.write(image,"png",Path.of("out/storm-review/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());}
    private static void move(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_MOVED,0,0,(int)(x*p.getWidth()/1160.0),(int)(y*p.getHeight()/680.0),0,false));}
    private static void click(GamePanel p,int x,int y){p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,(int)(x*p.getWidth()/1160.0),(int)(y*p.getHeight()/680.0),1,false,MouseEvent.BUTTON1));}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void step(GameModel g,double t){for(int i=0;i<(int)Math.round(t/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

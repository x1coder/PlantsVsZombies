package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原泳池底图、实际鼠标取卡/种植和通关领奖截图；不向棋盘注入植物。 */
public final class PoolConveyorPresentationTest {
    private PoolConveyorPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(Path.of("out/pool-conveyor"));GameAssets assets=new GameAssets();assets.prepareGameplay();
        GamePanel.Art art=new GamePanel.Art(assets);BowlingArt belt=new BowlingArt(assets);
        if(!Boolean.getBoolean("pvz.assets.disabled")){backdrop(assets,art);}
        for(double scale:new double[]{.75,1,1.5}){preview(assets,art,belt,scale);menu(assets,scale);}
        play(assets,art,belt);
        System.out.println("PASS: pool native panorama alignment/bounded pan cache, fifteen menu tiles and last-row plant/shovel feedback at 75/100/150%, live six-row previews, natural 30-batch game through actual card/cell mouse clicks, trophy drop/travel/white fade/award page and last-row reward coordinates");
    }
    private static void backdrop(GameAssets assets,GamePanel.Art art)throws Exception{
        BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB),reference=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();art.poolBackdrop.draw(g,0);g.dispose();g=reference.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);assets.pool.background(g,1160,680,0);g.dispose();
        int[] a=pixels(image),b=pixels(reference);long error=0;for(int i=0;i<a.length;i++)for(int shift:new int[]{0,8,16}){error+=Math.abs((a[i]>>shift&255)-(b[i]>>shift&255));}
        check(error/(double)(a.length*3)<1,"水池岸线、草坪和原底图保持对齐："+error/(double)(a.length*3));
        art.prepareLawnView(1740,1020);Object raster=field(art.poolBackdrop,"displayRaster");BufferedImage large=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);
        for(int pan=-220;pan<=220;pan+=11){g=large.createGraphics();g.scale(1.5,1.5);art.poolBackdrop.draw(g,pan);g.dispose();check(field(art.poolBackdrop,"displayRaster")==raster,"巡视不反复分配高清泳池底图");}
    }
    private static void preview(GameAssets assets,GamePanel.Art art,BowlingArt belt,double scale)throws Exception{
        GameModel game=GameModel.poolChallenge(42);game.startIntro();GamePanel panel=panel(game,assets,art,belt,scale);
        check(DaveDialogue.introScene(game)==null,"原3-10没有固定戴夫对话");long[] times=new long[400];
        BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        for(int i=0;i<400;i++){
            Graphics2D g=image.createGraphics();long t=System.nanoTime();panel.paint(g);times[i]=System.nanoTime()-t;g.dispose();
            if(i==175){save(image,"preview-"+scale);}game.update(.02);
        }
        check(game.getState()==GameState.RUNNING && game.getBoardRows()==6,"泳池巡视后直接六路开战");
        lastRowFeedback(game,panel,scale);
        Arrays.sort(times);System.out.printf(Locale.ROOT,"POOL INTRO %.2fx median %.2f p95 %.2f ms%n",scale,times[200]/1e6,times[380]/1e6);
    }
    private static void lastRowFeedback(GameModel game,GamePanel panel,double scale)throws Exception{
        LawnChallenge.Packet card=null;
        for(int i=0;i<2000 && card==null;i++){
            game.update(.02);for(var p:game.getLawnChallenge().packets()){
                if(p.x()<590 && !p.type().isAquatic()){card=p;break;}
            }
        }
        check(card!=null,"取得可种在末排的实际卡");
        // 此处坐标仍以逻辑画布表达；事件按每种窗口尺寸换算。
        clickScaled(panel,(int)Math.round(LawnConveyorArt.LEFT+(card.x()+4)*LawnConveyorArt.SCALE),22);
        check(game.getLawnChallenge().selected()==card,"小窗口同样能拿卡");
        move(panel,0,0,MouseEvent.MOUSE_EXITED);BufferedImage before=render(panel);
        int x=panel.fieldViewX(.5*GameConfig.CELL_WIDTH),y=panel.fieldViewY(5.5*GameConfig.CELL_HEIGHT);
        move(panel,x,y,MouseEvent.MOUSE_MOVED);check((int)field(panel,"hoverRow")==5 && difference(before,render(panel))>150,"末排植物虚影与其他道路一致");
        paint(panel,"last-row-plant-"+scale);clickScaled(panel,GamePanel.SHOVEL_X+20,20);
        check(panel.isShovelSelected() && game.getLawnChallenge().selected()==null,"铲子与传送带选卡互斥");
        move(panel,0,0,MouseEvent.MOUSE_EXITED);before=render(panel);move(panel,x,y,MouseEvent.MOUSE_MOVED);
        check((int)field(panel,"hoverRow")==5 && difference(before,render(panel))>150,"末排铲子光标可见，不画格框");paint(panel,"last-row-shovel-"+scale);
    }
    private static void menu(GameAssets assets,double scale)throws Exception{
        Runnable nothing=()->{};PuzzleMenuPanel menu=new PuzzleMenuPanel(assets,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing,nothing);
        menu.setSize((int)(1160*scale),(int)(680*scale));menu.doLayout();List<Rectangle> tiles=new ArrayList<>();
        for(Component c:menu.getComponents()){if(c instanceof javax.swing.JButton b && !b.getText().contains("返回") && !b.getText().contains("F11")){
            check(new Rectangle(0,0,menu.getWidth(),menu.getHeight()).contains(b.getBounds()),"十五个小游戏按钮都在画面内");for(Rectangle other:tiles){check(!b.getBounds().intersects(other),"按钮不重叠");}tiles.add(b.getBounds());
        }}check(tiles.size()==15,"十五个入口");paint(menu,"menu-"+scale);
    }
    private static void play(GameAssets assets,GamePanel.Art art,BowlingArt belt)throws Exception{
        GameModel game=GameModel.poolChallenge(42);game.start();GamePanel panel=panel(game,assets,art,belt,1);
        int clicks=0;boolean mid=false;
        for(int tick=0;tick<30000 && game.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){for(var packet:List.copyOf(game.getLawnChallenge().packets())){
                if(packet.x()>590){continue;}int[] cell=PoolConveyorTest.defense(game,packet.type());if(cell==null){continue;}
                click(panel,(int)Math.round(LawnConveyorArt.LEFT+(packet.x()+4)*LawnConveyorArt.SCALE),22);
                check(game.getLawnChallenge().selected()==packet,"鼠标点击可拿起实际传送带卡片");
                click(panel,panel.fieldViewX((cell[1]+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((cell[0]+.5)*GameConfig.CELL_HEIGHT));
                check(game.getLawnChallenge().selected()==null && !game.getLawnChallenge().packets().contains(packet),"鼠标种植消耗同一张卡");clicks++;
            }}
            game.update(.02);if(!mid && game.getElapsed()>150){mid=true;paint(panel,"natural-battle");}
        }
        check(game.getState()==GameState.WON && clicks>30,"真实鼠标和自然发卡可守完泳池终战："+game.getState()+" wave="+game.getLawnChallenge().wave());
        check(WaveProgressView.label(game).contains("30/30") && WaveProgressView.label(game).contains("3面旗帜"),"进度显示三旗三十批");
        paint(panel,"trophy-drop");PuzzleReward reward=game.getPuzzleReward();var origin=PuzzleRewardArt.origin(game);
        check(reward.kind()==PuzzleReward.Kind.TROPHY,"实际通关发奖杯，不发植物或纸条");
        Rectangle bounds=panel.puzzleRewardArt().bounds(reward,origin,1160,680);click(panel,(int)bounds.getCenterX(),(int)bounds.getCenterY());check(reward.collected(),"实际点击统一奖杯");
        step(game,2);paint(panel,"trophy-travel");step(game,3.5);paint(panel,"white-fade");step(game,2.5);paint(panel,"trophy-award");check(game.isPuzzleRewardInteractive(),"过场完整结束");
        var row=GameModel.class.getDeclaredField("rewardRow");row.setAccessible(true);row.setInt(game,5);var bottom=PuzzleRewardArt.origin(game);
        double expected=(PoolArt.FIELD_TOP+game.getRewardY()*PoolArt.FIELD_SCALE)*600/680;check(Math.abs(bottom.y-Math.min(520,expected))<1e-8,"最下排掉落奖励按泳池坐标计算");
        System.out.printf(Locale.ROOT,"Pool real mouse natural victory %.2fs / %d plants%n",game.getElapsed(),clicks);
    }
    private static GamePanel panel(GameModel game,GameAssets assets,GamePanel.Art art,BowlingArt belt,double scale){
        GamePanel panel=new GamePanel(game,assets,()->{},art);panel.setLawnConveyor(belt);panel.setSize((int)(1160*scale),(int)(680*scale));art.prepareLawnView(panel.getWidth(),panel.getHeight());return panel;
    }
    private static void click(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));}
    private static void clickScaled(GamePanel panel,int x,int y){click(panel,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0));}
    private static void move(GamePanel panel,int x,int y,int event){panel.dispatchEvent(new MouseEvent(panel,event,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),0,false,MouseEvent.NOBUTTON));}
    private static BufferedImage render(GamePanel panel){var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static int difference(BufferedImage a,BufferedImage b){int different=0;int[] p=pixels(a),q=pixels(b);for(int i=0;i<p.length;i++){if(p[i]!=q[i]){different++;}}return different;}
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void paint(javax.swing.JComponent panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();save(image,name);}
    private static void save(BufferedImage image,String name)throws Exception{ImageIO.write(image,"png",Path.of("out/pool-conveyor/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());}
    private static int[] pixels(BufferedImage image){return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

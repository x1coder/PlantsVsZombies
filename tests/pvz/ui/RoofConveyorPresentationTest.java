package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 使用同一屋顶画布的真实鼠标卡片/花盆种植，三种比例自然通关并检查领奖过场。 */
public final class RoofConveyorPresentationTest {
    private RoofConveyorPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");Files.createDirectories(Path.of("out/roof-conveyor"));
        GameAssets assets=new GameAssets();assets.prepareGameplay();GamePanel actors=new GamePanel(new GameModel(),assets,()->{});
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            BufferedImage paper=(BufferedImage)field(actors.puzzleRewardArt(),"paper"),ink=(BufferedImage)field(actors.puzzleRewardArt(),"roofNote");
            check(paper!=null && (paper.getRGB(0,0)>>>24)==0,"原纸张边缘透明，不带黑色矩形");
            check(ink!=null && (ink.getRGB(0,0)>>>24)==0,"原僵王书法文字使用真实alpha遮罩");
        }
        try(AudioManager audio=new AudioManager()){
            for(double scale:new double[]{.75,1,1.5}){scene(assets,actors,audio,scale);}
        }
        System.out.println("PASS: roof single-cell native ghost/pots/hand cursor, actual eight-card mouse defense through thirty batches and original roof note/black fade/page at 75/100/150%, no extra boss/credits or campaign save");
    }
    private static void scene(GameAssets assets,GamePanel actors,AudioManager audio,double scale)throws Exception{
        ColumnPanel panel=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->{g.drainEvents();},()->{},()->{},()->{throw new AssertionError("白天屋顶不能进入僵王片尾");});
        panel.setSize((int)(1160*scale),(int)(680*scale));
        GameModel game=GameModel.roofConveyor(42);var f=ColumnPanel.class.getDeclaredField("game");f.setAccessible(true);f.set(panel,game);
        game.startIntro();step(game,2.8);save(panel,"preview-"+scale);step(game,5.2);
        check(game.getState()==GameState.RUNNING,"完成屋顶巡视");int clicks=0;java.util.Set<PlantType> kinds=java.util.EnumSet.noneOf(PlantType.class);boolean mid=false;
        for(int tick=0;tick<60000 && game.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){for(var packet:java.util.List.copyOf(game.getColumnChallenge().packets())){
                if(packet.x()>590){continue;}int[] cell=pvz.model.RoofConveyorTest.defense(game,packet.type());if(cell==null){continue;}
                click(panel,packet.x()+3,22);check(game.getColumnChallenge().selected()==packet,"实际鼠标拿卡");
                int x=PlantPlacement.ROOF_LEFT+cell[1]*PlantPlacement.ROOF_CELL_WIDTH+40;
                int y=PlantPlacement.roofTileTop(cell[0],cell[1])+40;move(panel,x,y);
                if(clicks==0){save(panel,"first-ghost-"+scale);}
                click(panel,x,y);check(game.getColumnChallenge().selected()==null,"实际鼠标种下卡片");kinds.add(packet.type());clicks++;
                if(clicks==1){for(int r=0;r<5;r++){check((game.getPlant(r,cell[1])!=null)==(r==cell[0]),"屋顶只种目标一格");}}
            }}game.update(.02);game.drainEvents();
            if(!mid && game.getElapsed()>280){mid=true;save(panel,"battle-"+scale);}
        }
        check(game.getState()==GameState.WON && clicks>50 && kinds.size()==8,"八卡自然鼠标通关，无清怪加钱");save(panel,"note-drop-"+scale);
        var point=PuzzleRewardArt.origin(game);click(panel,point.x,point.y);
        check(game.getPuzzleReward().collected(),"真实点击纸条");step(game,4.5);save(panel,"black-"+scale);step(game,3.5);save(panel,"reward-"+scale);
        check(game.isPuzzleRewardInteractive() && game.getPuzzleReward().kind()==PuzzleReward.Kind.NOTE_ROOF,"纸条页可操作，不发植物或金杯");
        game.reset();game.start();click(panel,640,34);
        move(panel,PlantPlacement.ROOF_LEFT+40,PlantPlacement.roofTileTop(4,0)+40);save(panel,"shovel-bottom-"+scale);
        check((boolean)field(panel,"shovel"),"铲子能在最后一排显示");panel.stop();
    }
    private static void click(ColumnPanel panel,double x,double y){event(panel,x,y,MouseEvent.MOUSE_PRESSED,MouseEvent.BUTTON1);}
    private static void move(ColumnPanel panel,double x,double y){event(panel,x,y,MouseEvent.MOUSE_MOVED,0);}
    private static void event(ColumnPanel panel,double x,double y,int type,int button){Rectangle v=panel.view();panel.dispatchEvent(new MouseEvent(panel,type,0,0,v.x+(int)Math.round(x*v.width/800.0),v.y+(int)Math.round(y*v.height/600.0),type==MouseEvent.MOUSE_PRESSED?1:0,false,button));}
    private static void save(ColumnPanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/roof-conveyor/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void step(GameModel g,double s){for(int i=0;i<(int)Math.round(s/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

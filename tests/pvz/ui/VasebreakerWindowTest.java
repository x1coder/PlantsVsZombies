package pvz.ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

public final class VasebreakerWindowTest {
    private VasebreakerWindowTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        SwingUtilities.invokeAndWait(()->{GameFrame frame=new GameFrame();try{frame.setVisible(true);verify(frame);}catch(Exception e){throw new IllegalStateException(e);}finally{frame.dispose();}});
        System.out.println("PASS: real puzzle entry, native 25 pots, neck hit/pick/plant, pause/mute, fullscreen clicks, random retry/R, trophy claim/back and unchanged adventure");
    }
    private static void verify(GameFrame frame)throws Exception{
        GameModel adventure=(GameModel)get(frame,"adventureModel");
        button(frame,"解谜模式").doClick(0);check(button(frame,"砸罐子").isShowing(),"解谜第四个小游戏入口");capture(frame.getRootPane(),"vase-puzzle-menu");
        button(frame,"砸罐子").doClick(0);check(((CrazyDaveOverlay)frame.getGlassPane()).active(),"未通关时戴夫按原版条件介绍砸罐子");((CrazyDaveOverlay)frame.getGlassPane()).skip();frame.validate();VasePanel panel=(VasePanel)get(frame,"vasePanel");panel.stop();
        GameModel game=(GameModel)get(panel,"game");GamePanel board=(GamePanel)get(panel,"board");var c=game.getVaseChallenge();
        check(game.getState()==GameState.RUNNING && c.vases().size()==25 && board.getWidth()>0,"直接进入原版夜间罐子阵");capture(frame.getRootPane(),"vase-live-window");
        var v=c.vases().stream().filter(a->a.row()==0 && a.plant()!=null).findFirst().orElseThrow();
        click(board,GamePanel.lawnViewX((v.col()+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(PlantPlacement.projectRowY(false,0,-10)),MouseEvent.BUTTON1);step(game,.22);
        check(c.at(v.row(),v.col())==null,"最上排突出草格的瓶口同样可以点击");var p=c.packets().get(0);
        click(board,GamePanel.lawnViewX(p.x()),GamePanel.lawnViewY(p.y()),MouseEvent.BUTTON1);
        click(board,GamePanel.lawnViewX(.5*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);check(game.getPlant(2,0)!=null,"实窗使用掉落卡");
        button(frame,"菜单").doClick(0);double time=game.getElapsed();step(game,.2);check(game.getState()==GameState.PAUSED && game.getElapsed()==time,"暂停冻结规则");button(frame,"继续游戏").doClick(0);
        key(frame,"sound");AudioManager audio=(AudioManager)get(frame,"audio");check(get(audio,"requestedScene")==AudioManager.Scene.VASE,"静音按钮不会切回大厅音乐");
        var before=List.copyOf(c.vases());key(frame,"restart");check(((CrazyDaveOverlay)frame.getGlassPane()).active(),"通关前重试仍出现戴夫");((CrazyDaveOverlay)frame.getGlassPane()).skip();game=(GameModel)get(panel,"game");panel.stop();check(game.getVaseChallenge().vases().size()==25 && !before.equals(game.getVaseChallenge().vases()),"R重新随机开局");
        button(frame,"菜单").doClick(0);button(frame,"全屏 F11").doClick(0);frame.validate();panel.doLayout();check(frame.isFullscreen(),"暂停菜单切换小游戏全屏");button(frame,"继续游戏").doClick(0);
        c=game.getVaseChallenge();v=c.vases().get(0);click(board,GamePanel.lawnViewX((v.col()+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY((v.row()+.5)*GameConfig.CELL_HEIGHT),MouseEvent.BUTTON1);step(game,.22);check(c.vases().size()==24,"全屏点击不偏移");button(frame,"菜单").doClick(0);button(frame,"窗口 F11").doClick(0);frame.validate();panel.doLayout();button(frame,"继续游戏").doClick(0);
        for(var vase:List.copyOf(c.vases())){
            if(c.at(vase.row(),vase.col())==null){continue;}c.open(game,vase.row(),vase.col());step(game,.22);for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}step(game,.1);
        }
        for(int i=0;i<350;i++){for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}game.update(.02);}
        check(game.getState()==GameState.WON,"窗口清场后获胜");capture(frame.getRootPane(),"vase-live-trophy");
        call(panel,"tick");panel.stop();check(adventure.isVasebreakerCompleted(),"通关后记录原版介绍条件");
        var prize=board.puzzleRewardArt().bounds(game.getPuzzleReward(),PuzzleRewardArt.origin(game),1160,680);
        click(board,(int)prize.getCenterX(),(int)prize.getCenterY(),MouseEvent.BUTTON1);step(game,8);call(panel,"controls");check(c.claimed() && button(frame,"再玩一次").isShowing(),"实际点击原版共用奖杯，过场完成后显示结果按钮");
        button(frame,"返回解谜模式").doClick(0);check(button(frame,"砸罐子").isShowing() && !((Boolean)get(frame,"playingVase")),"退出停止并回选择页");
        button(frame,"砸罐子").doClick(0);check(((CrazyDaveOverlay)frame.getGlassPane()).active(),"重新进入砸罐子仍按现有规则显示戴夫介绍");((CrazyDaveOverlay)frame.getGlassPane()).skip();
        check(adventure.getState()==GameState.READY && adventure.getLevel()==LevelConfig.FIRST,"小游戏不改变冒险进度");
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.ceil(seconds/.02);i++){game.update(.02);}}
    private static void key(GameFrame frame,String action){frame.getRootPane().getActionMap().get(action).actionPerformed(new ActionEvent(frame,0,action));}
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,button));}
    private static Object get(Object object,String name)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    private static void call(Object object,String name)throws Exception{var m=object.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(object);}
    private static JButton button(Container parent,String title){JButton result=find(parent,title);if(result==null){throw new AssertionError("button "+title);}return result;}
    private static JButton find(Container parent,String title){for(Component c:parent.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(title)){return b;}if(c instanceof Container child){JButton result=find(child,title);if(result!=null){return result;}}}return null;}
    private static void capture(JComponent component,String name)throws Exception{BufferedImage image=new BufferedImage(component.getWidth(),component.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();component.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

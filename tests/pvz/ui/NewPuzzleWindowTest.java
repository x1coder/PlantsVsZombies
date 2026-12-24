package pvz.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.BowlingModel;
import pvz.model.GameModel;
import pvz.model.GameState;

/** 实际系统窗口：原生最大化方框、十五个小游戏的公共F11、状态和布局保持。 */
public final class NewPuzzleWindowTest {
    private NewPuzzleWindowTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");AtomicReference<GameFrame> ref=new AtomicReference<>();
        try{
            SwingUtilities.invokeAndWait(()->{GameFrame f=new GameFrame();ref.set(f);f.setVisible(true);});
            Thread.sleep(300);AtomicReference<Rectangle> bounds=new AtomicReference<>();
            SwingUtilities.invokeAndWait(()->{GameFrame f=ref.get();bounds.set(f.getBounds());check(f.isResizable(),"系统最大化方框已启用");f.setExtendedState(JFrame.MAXIMIZED_BOTH);});
            for(int i=0;i<30;i++){Thread.sleep(100);AtomicReference<Boolean> full=new AtomicReference<>();SwingUtilities.invokeAndWait(()->full.set(ref.get().isFullscreen()));if(full.get()){break;}}
            SwingUtilities.invokeAndWait(()->{
                GameFrame f=ref.get();check(f.isFullscreen() && f.isUndecorated(),"点击系统最大化同样进入无边框全屏");f.toggleFullscreen();check(f.getBounds().equals(bounds.get()),"最大化退出后恢复原位置大小");
                try{verifyOrdinarySpeed(f);verifyPuzzles(f);}catch(Exception e){throw new IllegalStateException(e);}
            });
            System.out.println("PASS: maximize and F11 restore, repeated minimization pauses all fifteen puzzles, state and reward flows");
        }finally{SwingUtilities.invokeAndWait(()->{if(ref.get()!=null){ref.get().dispose();}});}
    }
    private static void verifyOrdinarySpeed(GameFrame frame)throws Exception{
        var sf=GameFrame.class.getDeclaredField("speedButton");sf.setAccessible(true);JButton speed=(JButton)sf.get(frame);
        var pf=GameFrame.class.getDeclaredField("gamePanel");pf.setAccessible(true);GamePanel board=(GamePanel)pf.get(frame);Dimension original=board.getSize();
        var layout=GameFrame.class.getDeclaredMethod("layoutBattleControls");layout.setAccessible(true);
        for(double scale:new double[]{.75,1,1.5}){
            board.setSize((int)(1160*scale),(int)(680*scale));layout.invoke(frame);
            Rectangle shovel=new Rectangle((int)(GamePanel.SHOVEL_X*scale),(int)(GamePanel.SHOVEL_Y*scale),(int)(GamePanel.SHOVEL_WIDTH*scale),(int)(GamePanel.SHOVEL_HEIGHT*scale));
            check(!speed.getBounds().intersects(shovel),"普通关卡缩放后倍速不能挡铲子");
            check(speed.getWidth()<100*scale && speed.getFontMetrics(speed.getFont()).stringWidth("速度 ×3")<speed.getWidth(),"倍速按钮缩小且文字仍完整");
        }
        board.setSize(original);layout.invoke(frame);
    }
    private static GameState state(Object model) {
        return model instanceof BowlingModel bowling ? bowling.state() : ((GameModel) model).getState();
    }

    private static void verifyMinimize(GameFrame frame, Object model, String name) {
        GameState before = state(model);
        check(before == GameState.RUNNING || before == GameState.INTRO, name + "已开局");
        for (int i = 0; i < 2; i++) {
            frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_ICONIFIED));
            check(state(model) == GameState.PAUSED, name + "重复最小化仍暂停");
        }
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_DEICONIFIED));
        check(state(model) == GameState.PAUSED, name + "返回窗口时等待手动继续");
        frame.getRootPane().getActionMap().get("toggle").actionPerformed(new ActionEvent(frame, 0, "SPACE"));
        check(state(model) == before, name + "按空格回到原状态");
    }

    private static void verifyPuzzles(GameFrame f)throws Exception{
        for(String name:new String[]{"坚果保龄球","排山倒海","排山倒海2.0","僵王博士","砸罐子","砸罐子2.0","砸罐子3.0","我是僵尸","我是僵尸2.0","我是僵尸3.0","草坪","黑夜草坪","泳池","黑夜泳池","屋顶"}){
            var choose=GameFrame.class.getDeclaredMethod("choosePuzzle");choose.setAccessible(true);choose.invoke(f);button(f,name).doClick(0);
            var daveField=GameFrame.class.getDeclaredField("daveOverlay");daveField.setAccessible(true);CrazyDaveOverlay dave=(CrazyDaveOverlay)daveField.get(f);
            boolean conveyor=name.endsWith("草坪") || name.endsWith("泳池");
            if(conveyor){check(dave.active()==name.equals("黑夜泳池"),"只有原4-10有专门的暴风雨戴夫对话");}
            if(dave.active()){dave.skip();}
            String panelName=conveyor?"lawnPanel":name.startsWith("我是僵尸")?"iZombiePanel":name.contains("砸罐子")?"vasePanel":name.equals("坚果保龄球")?"bowlingPanel":"columnPanel";
            var p=GameFrame.class.getDeclaredField(panelName);p.setAccessible(true);Object panel=p.get(f);var stop=panel.getClass().getDeclaredMethod("stop");stop.setAccessible(true);
            var m=panel.getClass().getDeclaredField(name.equals("坚果保龄球")?"model":"game");m.setAccessible(true);Object original=m.get(panel);Rectangle old=f.getBounds();
            verifyMinimize(f, original, name);
            stop.invoke(panel);
            if(conveyor){
                var lawn=(pvz.model.GameModel)original;check(lawn.getLawnChallenge()!=null && !lawn.isRoof() && lawn.getState()==pvz.model.GameState.INTRO,"草坪进入标准草坪预览");
                check(lawn.isNight()==name.startsWith("黑夜") && lawn.getLawnChallenge().isNight()==lawn.isNight(),"进入正确的昼夜地图与阵容");
                check(lawn.isPool()==name.endsWith("泳池") && lawn.getBoardRows()==(lawn.isPool()?6:5),"泳池六路和草坪五路正确切换");
                var audioField=GameFrame.class.getDeclaredField("audio");audioField.setAccessible(true);var audio=audioField.get(f);
                var requested=audio.getClass().getDeclaredField("requestedScene");requested.setAccessible(true);
                check(requested.get(audio)==(name.equals("黑夜泳池")?pvz.audio.AudioManager.Scene.STORM:pvz.audio.AudioManager.Scene.COLUMN),"草坪使用Ultimate Battle，沿用已有音乐");
                ((LawnPanel)panel).pause();check(lawn.getState()==pvz.model.GameState.PAUSED,"草坪暂停预览");
                ((LawnPanel)panel).pause();check(lawn.getState()==pvz.model.GameState.INTRO,"草坪恢复原预览");
                ((LawnPanel)panel).start();if(dave.active()){check(name.equals("黑夜泳池"),"重玩4-10重复戴夫");dave.skip();}stop.invoke(panel);original=m.get(panel);check(((pvz.model.GameModel)original).isNight()==name.startsWith("黑夜"),"重玩保留昼夜版本");
                check(((pvz.model.GameModel)original).isPool()==name.endsWith("泳池"),"R重玩泳池不能变成草坪");
                if(name.endsWith("泳池")){
                    var boardField=LawnPanel.class.getDeclaredField("board");boardField.setAccessible(true);
                    PoolFeedbackAndStreetTest.verifyWindowCells((pvz.model.GameModel)original,(GamePanel)boardField.get(panel));
                }
            }
            if(name.startsWith("排山倒海")){
                var game=(pvz.model.GameModel)original;
                check(game.getColumnChallenge().isAdvanced()==name.endsWith("2.0"),"排山倒海独立版本入口");
                ((ColumnPanel)panel).start();stop.invoke(panel);original=m.get(panel);
                check(((pvz.model.GameModel)original).getColumnChallenge().isAdvanced()==name.endsWith("2.0"),"排山倒海重玩保留版本");
                captureReward(f,name+"-start");
            }
            if(name.startsWith("我是僵尸")){
                check(((pvz.model.GameModel)original).getIZombieChallenge().version()==(name.endsWith("3.0")?3:name.endsWith("2.0")?2:1),"我是僵尸入口版本");
                ((IZombiePanel)panel).start();stop.invoke(panel);original=m.get(panel);
                check(((pvz.model.GameModel)original).getIZombieChallenge().version()==(name.endsWith("3.0")?3:name.endsWith("2.0")?2:1),"我是僵尸重玩保留版本");
                if(name.equals("我是僵尸2.0")){
                    var c=((pvz.model.GameModel)original).getIZombieChallenge();String[] actions={"cherry","potato","wallnut","snowpea","chomper"};
                    for(int i=0;i<actions.length;i++){f.getRootPane().getActionMap().get(actions[i]).actionPerformed(new ActionEvent(f,0,actions[i]));check(c.getSelected()==c.cards().get(i+3),"4至8键选择新增僵尸");}c.cancel();
                }
                if(name.equals("我是僵尸3.0")){
                    var game=(pvz.model.GameModel)original;var funds=game.getClass().getDeclaredField("sunshine");funds.setAccessible(true);funds.setInt(game,1000);
                    var c=game.getIZombieChallenge();String[] actions={"repeater","tenth-slot","eleventh-zombie","twelfth-zombie"};
                    for(int i=0;i<actions.length;i++){f.getRootPane().getActionMap().get(actions[i]).actionPerformed(new ActionEvent(f,0,actions[i]));check(c.getSelected()==c.cards().get(i+8),"9、0、Q、W选择新增四卡");}c.cancel();
                }
                captureReward(f,name+"-start");
            }
            if(name.contains("砸罐子")){check(((pvz.model.GameModel)original).getVaseChallenge().version()==(name.endsWith("3.0")?3:name.endsWith("2.0")?2:1),"菜单进入正确砸罐子版本");}
            if(name.equals("屋顶")){
                var roof=(pvz.model.GameModel)original;
                check(roof.isRoof() && !roof.isNight() && roof.getBossBattle()==null && roof.getColumnChallenge().isRoofDefense(),"进入白天屋顶防守，无Boss");
                ((ColumnPanel)panel).pause();check(roof.getState()==pvz.model.GameState.PAUSED,"屋顶暂停巡视");((ColumnPanel)panel).pause();
                check(roof.getState()==pvz.model.GameState.INTRO,"继续原巡视");((ColumnPanel)panel).start();stop.invoke(panel);original=m.get(panel);
                check(((pvz.model.GameModel)original).getColumnChallenge().isRoofDefense(),"重玩保留屋顶，不变成排山倒海或僵王");
                captureReward(f,"屋顶-start");
            }
            if(name.contains("砸罐子")){((VasePanel)panel).start();if(dave.active()){dave.skip();}stop.invoke(panel);check(((pvz.model.GameModel)m.get(panel)).getVaseChallenge().version()==(name.endsWith("3.0")?3:name.endsWith("2.0")?2:1),"R重玩保留精确版本");original=m.get(panel);}
            if(name.equals("砸罐子3.0")){
                var game=(pvz.model.GameModel)original;check(game.getVaseChallenge().vases().size()==35,"3.0实际窗口35罐");
                captureReward(f,"砸罐子3.0-start");
                var field=VasePanel.class.getDeclaredField("board");field.setAccessible(true);GamePanel board=(GamePanel)field.get(panel);
                var c=game.getVaseChallenge();var vase=c.vases().stream().filter(v->v.plant()==pvz.model.PlantType.TALL_NUT).findFirst().orElseThrow();
                clickBoard(board,GamePanel.lawnViewX((vase.col()+.5)*pvz.model.GameConfig.CELL_WIDTH),GamePanel.lawnViewY(pvz.model.PlantPlacement.projectRowY(false,vase.row(),-10)));
                for(int i=0;i<11;i++){game.update(.02);}check(c.at(vase.row(),vase.col())==null,"3.0实际挥锤砸罐");
                var packet=c.packets().get(0);clickBoard(board,GamePanel.lawnViewX(packet.x()),GamePanel.lawnViewY(packet.y()));
                clickBoard(board,GamePanel.lawnViewX(1.5*pvz.model.GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*pvz.model.GameConfig.CELL_HEIGHT));
                check(game.getPlant(2,1)!=null && game.getPlant(2,1).getType()==pvz.model.PlantType.TALL_NUT,"3.0拾取种植公共植物");
                for(var enemy:new pvz.model.VaseChallenge.Enemy[]{pvz.model.VaseChallenge.Enemy.DOOR,pvz.model.VaseChallenge.Enemy.POGO,pvz.model.VaseChallenge.Enemy.LADDER,pvz.model.VaseChallenge.Enemy.BALLOON,pvz.model.VaseChallenge.Enemy.DIGGER,pvz.model.VaseChallenge.Enemy.GARGANTUAR}){
                    var target=c.vases().stream().filter(v->v.enemy()==enemy).findFirst().orElseThrow();
                    clickBoard(board,GamePanel.lawnViewX((target.col()+.5)*pvz.model.GameConfig.CELL_WIDTH),GamePanel.lawnViewY(pvz.model.PlantPlacement.projectRowY(false,target.row(),-10)));
                    for(int i=0;i<11;i++){game.update(.02);}check(c.at(target.row(),target.col())==null,"实际鼠标释放新敌人："+enemy);
                }
                check(game.getZombies().size()==6,"六种公共新敌人在场");captureReward(f,"砸罐子3.0-new-enemies");
            }
            f.getRootPane().getActionMap().get("fullscreen").actionPerformed(new ActionEvent(f,0,"F11"));
            check(f.isFullscreen() && f.getBounds().equals(f.getGraphicsConfiguration().getBounds()),name+"占满显示器");check(m.get(panel)==original,name+"切换不丢战场");
            f.toggleFullscreen();check(f.getBounds().equals(old) && !f.isUndecorated(),name+"还原窗口");
            if(panel instanceof IZombiePanel z){
                check(find(f,c->c instanceof JButton b && b.isShowing() && b.getText().equals("全屏 F11"))==null,"战斗上方不再额外放全屏按钮");
                z.pause();check(button(f,"全屏 F11").isShowing(),"暂停菜单保留全屏入口");z.pause();
                BufferedImage image=new BufferedImage(f.getWidth(),f.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();f.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/current-review/i-zombie-window.png").toFile());
            }
            if(conveyor){captureReward(f,name+"-start");}
            verifyReward(f,name,panel,original);
        }
    }
    /** 结果页夹具只检查领奖交互；战斗胜负另由模型整局检查覆盖。 */
    private static void verifyReward(GameFrame frame,String name,Object panel,Object original)throws Exception{
        var kind=name.equals("屋顶")?pvz.model.PuzzleReward.Kind.NOTE_ROOF:pvz.model.PuzzleReward.Kind.TROPHY;
        var reward=new pvz.model.PuzzleReward(kind,name.contains("砸罐子"));
        var state=original.getClass().getDeclaredField("state");state.setAccessible(true);state.set(original,pvz.model.GameState.WON);
        var field=original.getClass().getDeclaredField(name.equals("坚果保龄球")?"reward":"puzzleReward");field.setAccessible(true);field.set(original,reward);
        javax.swing.JComponent target;Rectangle hit;String controls;
        if(panel instanceof BowlingPanel bowling){
            target=bowling;var model=(pvz.model.BowlingModel)original;
            var artField=BowlingPanel.class.getDeclaredField("rewardArt");artField.setAccessible(true);
            hit=((PuzzleRewardArt)artField.get(panel)).bounds(reward,new java.awt.geom.Point2D.Double(model.rewardX(),model.rewardY()),800,600);controls="updateButtons";
        }else if(panel instanceof ColumnPanel column){
            target=column;var actors=ColumnPanel.class.getDeclaredField("actors");actors.setAccessible(true);
            hit=((GamePanel)actors.get(panel)).puzzleRewardArt().bounds(reward,PuzzleRewardArt.origin((pvz.model.GameModel)original),800,600);controls="controls";
        }else{
            var boardField=panel.getClass().getDeclaredField("board");boardField.setAccessible(true);GamePanel board=(GamePanel)boardField.get(panel);target=board;
            hit=board.puzzleRewardArt().bounds(reward,PuzzleRewardArt.origin((pvz.model.GameModel)original),1160,680);controls="controls";
        }
        var update=panel.getClass().getDeclaredMethod(controls);update.setAccessible(true);update.invoke(panel);
        captureReward(frame,name+"-drop");
        int mx,my;
        if(target instanceof BowlingPanel bowling){var v=bowling.view();mx=v.x+(int)(hit.getCenterX()*v.width/800);my=v.y+(int)(hit.getCenterY()*v.height/600);}
        else if(target instanceof ColumnPanel column){var v=column.view();mx=v.x+(int)(hit.getCenterX()*v.width/800);my=v.y+(int)(hit.getCenterY()*v.height/600);}
        else{mx=(int)(hit.getCenterX()*target.getWidth()/1160);my=(int)(hit.getCenterY()*target.getHeight()/680);}
        target.dispatchEvent(new java.awt.event.MouseEvent(target,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,mx,my,1,false,java.awt.event.MouseEvent.BUTTON1));
        check(reward.collected(),name+"实际点击奖励生效");update.invoke(panel);
        check(find(frame,c->c instanceof JButton b && b.isShowing() && (b.getText().equals("再玩一次") || b.getText().equals("重新开始")))==null,name+"过场期间不提前显示结果按钮");
        reward.update(.25);captureReward(frame,name+"-pickup");
        reward.update(reward.transitionSeconds()+1.6);update.invoke(panel);
        check(reward.interactive(),name+"经过完整淡入才开放操作");
        check(find(frame,c->c instanceof JButton b && b.isShowing() && b.getText().equals("返回解谜模式"))!=null,name+"原版奖励页保留返回按钮");
        captureReward(frame,name+"-award");
    }
    private static void captureReward(GameFrame frame,String name)throws Exception{
        java.nio.file.Files.createDirectories(Path.of("out/puzzle-awards"));
        BufferedImage image=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();frame.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/puzzle-awards/"+(Boolean.getBoolean("pvz.assets.disabled")?"fallback-":"")+name+".png").toFile());
    }
    private static void clickBoard(GamePanel board,int x,int y){board.dispatchEvent(new java.awt.event.MouseEvent(board,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,x*board.getWidth()/1160,y*board.getHeight()/680,1,false,java.awt.event.MouseEvent.BUTTON1));}
    private static JButton button(Container root,String text){var b=(JButton)find(root,c->c instanceof JButton k && k.isShowing() && k.getText().equals(text));check(b!=null,"缺少按钮："+text);return b;}
    private static Component find(Container root,java.util.function.Predicate<Component> match){for(Component c:root.getComponents()){if(match.test(c)){return c;}if(c instanceof Container nested){Component hit=find(nested,match);if(hit!=null){return hit;}}}return null;}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

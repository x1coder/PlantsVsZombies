package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.util.function.Consumer;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 只协调小游戏的菜单和计时，战斗及角色画面全部复用普通关卡。 */
@SuppressWarnings("serial")
final class VasePanel extends JPanel {
    private final AudioManager audio;
    private final Consumer<GameModel> sounds;
    private final GamePanel board;
    private GameModel game;
    private Runnable onStart=()->{},onWin=()->{};
    private boolean storySuspended,winReported;
    private int version=1;
    void setStoryActions(Runnable start,Runnable win){onStart=start;onWin=win;}
    void setStorySuspended(boolean suspended){storySuspended=suspended;clock.advance(System.nanoTime(),false);if(suspended){timer.stop();}else{audio.setScene(AudioManager.Scene.VASE);timer.start();}}
    private final GameButton menu=new GameButton("菜单"),resume=new GameButton("继续游戏"),retry=new GameButton("再玩一次"),back=new GameButton("返回解谜模式"),fullscreen=new GameButton("全屏 F11");
    private final Timer timer=new Timer(16,event->tick());
    private final FrameClock clock=new FrameClock();
    VasePanel(GameAssets assets,AudioManager audio,Consumer<GameModel> sounds,Runnable onBack,Runnable onFullscreen){
        this.audio=audio;this.sounds=sounds;game=GameModel.vasebreaker(System.nanoTime());
        setLayout(null);setBackground(Color.BLACK);getAccessibleContext().setAccessibleName("砸罐子");
        board=new GamePanel(game,assets,()->{if(game.getState()==GameState.WON){audio.setScene(AudioManager.Scene.STOPPED);}else{audio.play(AudioManager.Cue.SELECT);}});add(board);
        menu.putClientProperty("stoneMenu",true);
        for(var button:new GameButton[]{menu,resume,retry,back,fullscreen}){button.setFont(new Font("Microsoft YaHei",Font.BOLD,18));board.add(button);}
        menu.addActionListener(e->pause());resume.addActionListener(e->pause());retry.addActionListener(e->{audio.play(AudioManager.Cue.CLICK);start();});back.addActionListener(e->onBack.run());fullscreen.addActionListener(e->onFullscreen.run());controls();
    }
    void start(boolean advanced){start(advanced?2:1);}
    void start(int version){this.version=version;start();}
    void start(){storySuspended=false;winReported=false;game=GameModel.vasebreaker(new java.util.Random().nextLong(),version);getAccessibleContext().setAccessibleName(game.getVaseChallenge().name());board.setModel(game);board.clearSelection();clock.advance(System.nanoTime(),false);audio.setScene(AudioManager.Scene.VASE);audio.setJackLoop(false);audio.setDiggerLoop(false);timer.start();controls();repaint();onStart.run();}
    void stop(){timer.stop();audio.setJackLoop(false);audio.setDiggerLoop(false);}
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}
    void selectShovel(){board.selectShovel();}
    GameState battleState() { return game.getState(); }
    void pause() {
        if (game.getState() != GameState.RUNNING && game.getState() != GameState.PAUSED) { return; }
        game.togglePause();
        clock.advance(System.nanoTime(), false);
        boolean paused = game.getState() == GameState.PAUSED;
        if (paused) { stop(); } else { timer.start(); }
        audio.setScene(paused ? AudioManager.Scene.PAUSED : AudioManager.Scene.VASE);
        audio.play(AudioManager.Cue.PAUSE);
        controls();
        board.repaint();
    }
    private void tick(){
        if(storySuspended){return;}
        GameState previous=game.getState();
        int steps=clock.advance(System.nanoTime(),true);for(int i=0;i<steps;i++){game.update(GameConfig.TICK_SECONDS);}
        board.setRenderFraction(game.getState()==GameState.RUNNING?clock.renderFraction():1);
        if (game.getState() != previous && (game.getState() == GameState.LOST || game.getState() == GameState.WON)) {
            audio.setScene(AudioManager.Scene.STOPPED);
        }
        audio.setJackLoop(game.getState()==GameState.RUNNING && game.getZombies().stream().anyMatch(z->z instanceof JackInTheBoxZombie jack && jack.isAlive() && jack.hasBox() && !jack.isOpening()));
        audio.setDiggerLoop(game.getState()==GameState.RUNNING && game.getZombies().stream().anyMatch(z->z instanceof DiggerZombie d && d.isAlive() && d.isUnderground()));
        sounds.accept(game);controls();board.repaint();
        if(game.getState()==GameState.WON && !winReported){winReported=true;onWin.run();}
        if(game.isLossInteractive()){timer.stop();}
    }
    private void controls(){
        boolean paused=game.getState()==GameState.PAUSED,result=game.isLossInteractive() || game.isPuzzleRewardInteractive();
        menu.setVisible(game.getState()==GameState.RUNNING);resume.setVisible(paused);retry.setVisible(paused || result);back.setVisible(paused || result);
        fullscreen.setVisible(paused);
        if(result){doLayout();}
    }
    @Override public void doLayout(){
        board.setBounds(0,0,getWidth(),getHeight());double x=getWidth()/1160.0,y=getHeight()/680.0;
        menu.setBounds((int)(1010*x),0,(int)(144*x),(int)(48*y));fullscreen.setBounds((int)(450*x),(int)(428*y),(int)(260*x),(int)(46*y));
        resume.setBounds((int)(450*x),(int)(245*y),(int)(260*x),(int)(46*y));retry.setBounds((int)(450*x),(int)(306*y),(int)(260*x),(int)(46*y));back.setBounds((int)(450*x),(int)(367*y),(int)(260*x),(int)(46*y));
        if(game.getState()==GameState.WON){retry.setBounds((int)(334*x),(int)(595*y),(int)(232*x),(int)(46*y));back.setBounds((int)(595*x),(int)(595*y),(int)(232*x),(int)(46*y));}
    }
}

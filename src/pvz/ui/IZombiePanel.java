package pvz.ui;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 菜单与帧时钟；植物攻击、僵尸啃食、阳光、角色绘制全部使用公共战斗实现。 */
@SuppressWarnings("serial")
final class IZombiePanel extends JPanel {
    private final GamePanel board;
    private GameModel game;
    private int version=1;
    private final AudioManager audio;
    private final Consumer<GameModel> sounds;
    private final FrameClock clock=new FrameClock();
    private final Timer timer=new Timer(16,e->tick());
    private final GameButton menu=new GameButton("菜单"),resume=new GameButton("继续游戏"),retry=new GameButton("重新开始"),back=new GameButton("返回解谜模式"),fullscreen=new GameButton("全屏 F11");
    IZombiePanel(GameAssets assets,AudioManager audio,Consumer<GameModel> sounds,Runnable onBack,Runnable onFullscreen){
        this.audio=audio;this.sounds=sounds;game=GameModel.iZombie(42);board=new GamePanel(game,assets,()->{if(game.getState()==GameState.WON){audio.setScene(AudioManager.Scene.STOPPED);}else{audio.play(AudioManager.Cue.SEED_PICK);}});setLayout(null);setBackground(Color.BLACK);add(board);getAccessibleContext().setAccessibleName("我是僵尸");
        for(var b:new GameButton[]{menu,resume,retry,back,fullscreen}){b.setFont(new Font("Microsoft YaHei",Font.BOLD,18));board.add(b);}
        menu.putClientProperty("stoneMenu",true);menu.addActionListener(e->pause());resume.addActionListener(e->pause());retry.addActionListener(e->{audio.play(AudioManager.Cue.CLICK);start();});back.addActionListener(e->onBack.run());fullscreen.addActionListener(e->onFullscreen.run());controls();
    }
    void start(int version){this.version=version;start();}
    void start(){game=GameModel.iZombie(new java.util.Random().nextLong(),version);getAccessibleContext().setAccessibleName(game.getIZombieChallenge().name());board.setModel(game);board.clearSelection();audio.setJackLoop(false);clock.advance(System.nanoTime(),false);audio.setScene(AudioManager.Scene.VASE);timer.start();controls();board.repaint();}
    void stop(){timer.stop();audio.setJackLoop(false);}
    void select(int index){var available=game.getIZombieChallenge().cards();if(index<0 || index>=available.size()){return;}if(game.getIZombieChallenge().select(available.get(index),game)){audio.play(AudioManager.Cue.SEED_PICK);}board.repaint();}
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}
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
    private void tick() {
        GameState before = game.getState();
        int steps = clock.advance(System.nanoTime(), true);
        for (int i = 0; i < steps; i++) { game.update(GameConfig.TICK_SECONDS); }
        GameState state = game.getState();
        // 先停背景乐，再派发本帧的胜利事件，避免停场景时关掉刚播放的音效。
        if (before != state && (state == GameState.LOST || state == GameState.WON)) {
            audio.setScene(AudioManager.Scene.STOPPED);
        }
        audio.setJackLoop(state == GameState.RUNNING && game.getZombies().stream()
                .anyMatch(z -> z instanceof JackInTheBoxZombie jack && jack.isAlive() && jack.hasBox() && !jack.isOpening()));
        sounds.accept(game);
        board.setRenderFraction(state == GameState.RUNNING ? clock.renderFraction() : 1);
        controls();
        board.repaint();
    }
    private void controls(){boolean paused=game.getState()==GameState.PAUSED,result=game.getState()==GameState.LOST || game.isPuzzleRewardInteractive();menu.setVisible(game.getState()==GameState.RUNNING);resume.setVisible(paused);retry.setVisible(paused || result);back.setVisible(paused || result);fullscreen.setVisible(paused);if(result){doLayout();}}
    @Override public void doLayout(){board.setBounds(0,0,getWidth(),getHeight());double x=getWidth()/1160.0,y=getHeight()/680.0;menu.setBounds((int)(1010*x),0,(int)(144*x),(int)(48*y));resume.setBounds((int)(450*x),(int)(260*y),(int)(260*x),(int)(44*y));retry.setBounds((int)(450*x),(int)(315*y),(int)(260*x),(int)(44*y));back.setBounds((int)(450*x),(int)(370*y),(int)(260*x),(int)(44*y));fullscreen.setBounds((int)(450*x),(int)(425*y),(int)(260*x),(int)(44*y));if(game.getState()==GameState.WON){retry.setBounds((int)(334*x),(int)(595*y),(int)(232*x),(int)(46*y));back.setBounds((int)(595*x),(int)(595*y),(int)(232*x),(int)(46*y));}}
}

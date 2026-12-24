package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.util.Random;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.GameConfig;
import pvz.model.GameModel;
import pvz.model.GameState;

/** 解谜“草坪”的窗口协调器；独立新局，不写入冒险或生存存档。 */
@SuppressWarnings("serial")
final class LawnPanel extends JPanel {
    private final AudioManager audio;
    private final Consumer<GameModel> sounds;
    private final GamePanel board;
    private GameModel game;
    private boolean night,pool;
    private Consumer<GameModel> onStart=game->{};
    void setStartAction(Consumer<GameModel> action){onStart=action;}
    void setStorySuspended(boolean suspended){
        clock.advance(System.nanoTime(),false);
        if(suspended){timer.stop();}else{audio.setScene(battleScene());timer.start();}
    }
    private AudioManager.Scene battleScene(){return night && pool?AudioManager.Scene.STORM:AudioManager.Scene.COLUMN;}
    private final GameButton menu=new GameButton("菜单"),resume=new GameButton("继续游戏"),
            retry=new GameButton("再玩一次"),back=new GameButton("返回解谜模式"),fullscreen=new GameButton("全屏 F11");
    private final Timer timer=new Timer(16,event->tick());
    private final FrameClock clock=new FrameClock();
    LawnPanel(GameAssets assets,BowlingArt conveyor,GamePanel.Art battleArt,AudioManager audio,
              Consumer<GameModel> sounds,Runnable onBack,Runnable onFullscreen){
        this.audio=audio;this.sounds=sounds;game=GameModel.lawnChallenge(new Random().nextLong());
        setLayout(null);setBackground(Color.BLACK);getAccessibleContext().setAccessibleName("草坪");
        board=new GamePanel(game,assets,()->{if(game.getState()==GameState.WON){audio.setScene(AudioManager.Scene.STOPPED);}else{audio.play(AudioManager.Cue.SEED_PICK);}},battleArt);
        board.setLawnConveyor(conveyor);add(board);
        menu.putClientProperty("stoneMenu",true);
        for(var b:new GameButton[]{menu,resume,retry,back,fullscreen}){b.setFont(new Font("Microsoft YaHei",Font.BOLD,18));board.add(b);}
        menu.addActionListener(e->pause());resume.addActionListener(e->pause());
        retry.addActionListener(e->{audio.play(AudioManager.Cue.CLICK);start();});
        back.addActionListener(e->onBack.run());fullscreen.addActionListener(e->onFullscreen.run());controls();
    }
    void start(boolean night){start(night,false);}
    void start(boolean night,boolean pool){this.night=night;this.pool=pool;start();}
    void start(){
        long seed=new Random().nextLong();game=night && pool?GameModel.stormChallenge(seed):pool?GameModel.poolChallenge(seed):GameModel.lawnChallenge(seed,night);game.startIntro();board.setModel(game);
        getAccessibleContext().setAccessibleName(game.getLawnChallenge().name());
        clock.advance(System.nanoTime(),false);audio.setJackLoop(false);audio.setDiggerLoop(false);
        audio.setScene(battleScene());timer.start();controls();repaint();onStart.accept(game);
    }
    void stop(){timer.stop();clock.advance(System.nanoTime(),false);audio.setJackLoop(false);audio.setDiggerLoop(false);}
    void selectShovel(){board.selectShovel();}
    GameState battleState() { return game.getState(); }
    void pause(){
        if(game.getState()!=GameState.RUNNING && game.getState()!=GameState.INTRO && game.getState()!=GameState.PAUSED){return;}
        game.togglePause();clock.advance(System.nanoTime(),false);
        // 暴风雨的天气和环境声在暂停时继续，其余关卡停止空转。
        boolean freeze = game.getState() == GameState.PAUSED && !(night && pool);
        if (freeze) { stop(); } else { timer.start(); }
        audio.setScene(freeze ? AudioManager.Scene.PAUSED : battleScene());
        audio.play(AudioManager.Cue.PAUSE);controls();board.repaint();
    }
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}
    private void tick(){
        GameState before=game.getState();
        int steps=clock.advance(System.nanoTime(),game.getState()!=GameState.PAUSED || night && pool);
        for(int i=0;i<steps;i++){game.update(GameConfig.TICK_SECONDS);}
        board.setRenderFraction(game.getState()==GameState.RUNNING?clock.renderFraction():1);
        if(game.getState()!=before && game.getState()==GameState.LOST){
            audio.setScene(AudioManager.Scene.STOPPED);
        }
        if(game.getState()==GameState.WON){audio.setScene(AudioManager.Scene.STOPPED);}
        boolean jack=false,digging=false;
        if(game.getState()==GameState.RUNNING){for(var z:game.getZombies()){
            if(z instanceof pvz.model.JackInTheBoxZombie j && j.isAlive() && j.hasBox() && !j.isOpening()){jack=true;}
            if(z instanceof pvz.model.DiggerZombie d && d.isAlive() && d.isUnderground() && d.getX()<GameConfig.LAWN_WIDTH){digging=true;}
        }}
        audio.setJackLoop(jack);audio.setDiggerLoop(digging);
        sounds.accept(game);controls();board.repaint();
        if(game.isLossInteractive()){timer.stop();}
    }
    private void controls(){
        boolean paused=game.getState()==GameState.PAUSED;
        boolean result=game.isLossInteractive() || game.isPuzzleRewardInteractive();
        menu.setVisible(game.getState()==GameState.RUNNING || game.getState()==GameState.INTRO);
        resume.setVisible(paused);retry.setVisible(paused || result);back.setVisible(paused || result);fullscreen.setVisible(paused);
        if(result){doLayout();}
    }
    @Override public void doLayout(){
        board.setBounds(0,0,getWidth(),getHeight());double sx=getWidth()/1160.0,sy=getHeight()/680.0;
        menu.setBounds((int)(1010*sx),0,(int)(144*sx),(int)(48*sy));
        resume.setBounds((int)(450*sx),(int)(245*sy),(int)(260*sx),(int)(46*sy));
        retry.setBounds((int)(450*sx),(int)(306*sy),(int)(260*sx),(int)(46*sy));
        back.setBounds((int)(450*sx),(int)(367*sy),(int)(260*sx),(int)(46*sy));
        fullscreen.setBounds((int)(450*sx),(int)(428*sy),(int)(260*sx),(int)(46*sy));
        if(game.getState()==GameState.WON){
            retry.setBounds((int)(334*sx),(int)(595*sy),(int)(232*sx),(int)(46*sy));
            back.setBounds((int)(595*sx),(int)(595*sy),(int)(232*sx),(int)(46*sy));
        }
    }
}

package pvz.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.GameConfig;
import pvz.model.GameEvent;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.persistence.GameSaveStore;

/** 用 CardLayout 切换开始菜单和战斗界面，同时协调输入、计时与声音。 */
public final class GameFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    @SuppressWarnings("serial") private final GameSaveStore saves = GameSaveStore.defaultStore();
    @SuppressWarnings("serial") private final GameSaveStore.SavedGame savedGame = saves.load().orElse(null);
    @SuppressWarnings("serial") private GameModel model = savedGame == null ? new GameModel() : savedGame.model();
    @SuppressWarnings("serial") private final GameModel adventureModel=model;
    @SuppressWarnings("serial") private final GameSaveStore survivalSaves=new GameSaveStore(saves.getFile().resolveSibling("survival-"+saves.getFile().getFileName()),!Boolean.getBoolean("pvz.save.disabled"));
    @SuppressWarnings("serial") private GameModel survivalModel=survivalSaves.load().map(GameSaveStore.SavedGame::model).orElse(null);
    @SuppressWarnings("serial") private final GameSaveStore poolSaves=new GameSaveStore(saves.getFile().resolveSibling("pool-"+saves.getFile().getFileName()),!Boolean.getBoolean("pvz.save.disabled"));
    @SuppressWarnings("serial") private GameModel poolModel=poolSaves.load().map(GameSaveStore.SavedGame::model).orElse(null);
    @SuppressWarnings("serial")
    private final AudioManager audio = new AudioManager();
    @SuppressWarnings("serial")
    private final GameAssets assets;
    private final GamePanel gamePanel;
    private final MenuPanel menuPanel;
    private final SurvivalMapPanel survivalMaps;
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final JButton pauseButton = new GameButton("暂停游戏");
    private final JButton soundButton = new GameButton("声音加载中");
    private final JButton fieldMenuButton = new GameButton("菜单");
    private final JButton resultButton = new GameButton("进入第二关");
    private final JButton speedButton = new GameButton("速度 ×1");
    private final JButton fullscreenButton = new GameButton("全屏 F11");
    private final JPanel battleMenu;
    private final Timer timer;
    private boolean showingMenu = true;
    private boolean choosingSurvivalMap;
    private double autosaveTime;
    private transient GameModel shownModel;
    private GameState shownState;
    private boolean shownChoosing,shownResult,shownLoss,shownAward,shownReward;
    private long nextStatusRefresh;
    @SuppressWarnings("serial") private final FrameClock frameClock=new FrameClock();
    private boolean disposed;
    private boolean fullScreen;
    private Rectangle windowBounds;

    /** 素材解码放到工作线程，加载窗口仍可重绘；点击冒险时不再临时处理草坪遮罩。 */
    public static void launch() {
        JFrame loading=new JFrame("植物大战僵尸");loading.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel panel=new JPanel(new BorderLayout(10,15));panel.setBorder(BorderFactory.createEmptyBorder(28,35,28,35));
        panel.add(new JLabel("正在准备花园和角色素材……",javax.swing.SwingConstants.CENTER),BorderLayout.NORTH);
        javax.swing.JProgressBar progress=new javax.swing.JProgressBar();progress.setIndeterminate(true);panel.add(progress,BorderLayout.CENTER);
        loading.add(panel);loading.setSize(380,155);loading.setResizable(false);loading.setLocationRelativeTo(null);loading.setVisible(true);
        new javax.swing.SwingWorker<GameAssets,Void>() {
            @Override protected GameAssets doInBackground(){GameAssets prepared=new GameAssets();prepared.prepareGameplay();return prepared;}
            @Override protected void done(){
                if(!loading.isDisplayable()){return;}
                try{new GameFrame(get()).setVisible(true);loading.dispose();}
                catch(Exception error){loading.dispose();javax.swing.JOptionPane.showMessageDialog(null,"启动失败："+error.getMessage());}
            }
        }.execute();
    }

    public GameFrame() { this(new GameAssets()); }
    GameFrame(GameAssets prepared) {
        super("植物大战僵尸 · 面向对象课程设计");
        assets=prepared;
        gamePanel=new GamePanel(model, assets, () -> audio.play(AudioManager.Cue.SELECT));
        menuPanel=new MenuPanel(assets,this::enterGame,this::showGuide,()->showGuide(2),this::toggleSound,this::exitWithSound,()->audio.play(AudioManager.Cue.GRAVE),this::showLevelSelection);
        menuPanel.setSurvivalAction(this::chooseSurvivalMap);
        survivalMaps=new SurvivalMapPanel(assets,()->enterSurvival(false),()->enterSurvival(true),this::closeSurvivalMaps);
        gamePanel.setSeedActions(()->audio.play(AudioManager.Cue.SEED_PICK),()->{audio.play(AudioManager.Cue.CLICK);saveProgress();});
        if(savedGame!=null){audio.setMuted(savedGame.muted());}
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        battleMenu = createBattleMenu();
        battleMenu.setVisible(false);
        gamePanel.add(battleMenu);
        fieldMenuButton.putClientProperty("stoneMenu", Boolean.TRUE);
        fieldMenuButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 27));
        fieldMenuButton.addActionListener(event -> togglePause());
        gamePanel.add(fieldMenuButton);
        speedButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        speedButton.addActionListener(event -> { model.cycleSpeed();refresh();audio.play(AudioManager.Cue.CLICK); });
        gamePanel.add(speedButton);
        fullscreenButton.setFont(new Font("Microsoft YaHei",Font.BOLD,14));
        fullscreenButton.addActionListener(event->{toggleFullscreen();audio.play(AudioManager.Cue.CLICK);});gamePanel.add(fullscreenButton);
        gamePanel.addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent event){layoutBattleControls();}
        });
        resultButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        resultButton.setVisible(false);
        resultButton.addActionListener(event -> {
            if(model.isSurvival()){
                model.reset();model.startIntro();gamePanel.clearSelection();battleMenu.setVisible(false);refresh();saveProgress();return;
            }
            if (model.getLevel().next() != null) {
                if (!model.advanceLevel()) { return; }
            } else { model.startNewCampaign(); }
            gamePanel.clearSelection();battleMenu.setVisible(false);refresh();
            saveProgress();
        });
        gamePanel.add(resultButton);
        Rectangle screen = getGraphicsConfiguration().getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        double scale = Math.min(1.0, Math.min((screen.width - insets.left - insets.right - 32) / 1160.0,
                (screen.height - insets.top - insets.bottom - 55) / 680.0));
        Dimension fieldSize = new Dimension((int) (1160 * scale), (int) (680 * scale));
        gamePanel.setPreferredSize(fieldSize);
        fieldMenuButton.setBounds((int) (1008 * scale), 0, (int) (142 * scale), (int) (49 * scale));
        speedButton.setBounds((int) (872 * scale), (int) (5 * scale), (int) (122 * scale), (int) (40 * scale));
        battleMenu.setBounds((int) (402 * scale), (int) (185 * scale), (int) (356 * scale), (int) (330 * scale));
        resultButton.setBounds((int) (430 * scale), (int) (583 * scale), (int) (300 * scale), (int) (42 * scale));
        menuPanel.setPreferredSize(fieldSize);
        screens.add(menuPanel, "menu");
        screens.add(survivalMaps, "survivalMaps");
        screens.add(gamePanel, "battle");
        // 两种显示状态共用同一个战场；全屏时等比例居中，剩余区域留黑边。
        JPanel viewport=new JPanel(null){
            private static final long serialVersionUID=1L;
            @Override public void doLayout(){
                double fit=Math.min(getWidth()/1160.0,getHeight()/680.0);
                int w=(int)Math.round(1160*fit),h=(int)Math.round(680*fit);
                screens.setBounds((getWidth()-w)/2,(getHeight()-h)/2,w,h);screens.doLayout();layoutBattleControls();
            }
        };
        viewport.setBackground(Color.BLACK);viewport.setPreferredSize(fieldSize);viewport.add(screens);add(viewport);
        bindKey("SPACE", "toggle", () -> { if (choosingSurvivalMap) { return; } if (showingMenu) { enterGame(); } else { togglePause(); } });
        bindKey("1", "select", () -> { if (!showingMenu) { gamePanel.selectPeashooter(); } });
        bindKey("2", "sunflower", () -> { if (!showingMenu) { gamePanel.selectSunflower(); } });
        bindKey("3", "shovel", () -> { if (!showingMenu) { gamePanel.selectShovel(); } });
        bindKey("4", "cherry", () -> { if (!showingMenu) { gamePanel.selectCherryBomb(); } });
        bindKey("5", "potato", () -> { if (!showingMenu) { gamePanel.selectPotatoMine(); } });
        bindKey("6","wallnut",()->{if(!showingMenu){gamePanel.selectWallNut();}});
        bindKey("7","snowpea",()->{if(!showingMenu){gamePanel.selectSnowPea();}});
        bindKey("8","chomper",()->{if(!showingMenu){gamePanel.selectChomper();}});
        bindKey("9","repeater",()->{if(!showingMenu){gamePanel.selectRepeater();}});
        bindKey("F11","fullscreen",this::toggleFullscreen);
        bindKey("alt ENTER","fullscreen-alt",this::toggleFullscreen);
        bindKey("F", "speed", () -> { if (!showingMenu) { speedButton.doClick(0); } });
        bindKey("R", "restart", () -> { if (!showingMenu) { restart(); } });
        bindKey("M", "sound", this::toggleSound);
        bindKey("ESCAPE", "menu", () -> { if (choosingSurvivalMap) { closeSurvivalMaps(); } else if (!showingMenu && !gamePanel.dismissImitaterChooser()) { togglePause(); } });
        pack();
        // 首次Java2D管线/字体准备留在加载阶段，避免第一次点击冒险时掉帧。
        var warm=new java.awt.image.BufferedImage(Math.max(1,gamePanel.getWidth()),Math.max(1,gamePanel.getHeight()),java.awt.image.BufferedImage.TYPE_INT_RGB);
        var warmGraphics=warm.createGraphics();gamePanel.paint(warmGraphics);warmGraphics.dispose();
        menuPanel.prepareCaches();
        setResizable(false);
        setLocationRelativeTo(null);
        // EDT 处理按钮、鼠标和规则更新；声卡操作交给 AudioManager 的后台线程。
        timer = new Timer(16, event -> {
            long now=System.nanoTime();
            int steps=frameClock.advance(now,!showingMenu && model.getState()!=GameState.PAUSED);
            for(int i=0;i<steps;i++){model.updateFrame(GameConfig.TICK_SECONDS);}
            boolean running=!showingMenu && model.getState()==GameState.RUNNING;
            gamePanel.setRenderFraction(running?frameClock.renderFraction():1);
            // 控件和音频场景在状态改变时立刻刷新，静态状态文字不用跟随战斗帧反复重算。
            if(now>=nextStatusRefresh || shownModel!=model || shownState!=model.getState()
                    || shownChoosing!=model.isChoosingSeeds() || shownResult!=model.isResultInteractive()
                    || shownLoss!=model.isLossInteractive() || shownAward!=model.isAwardVisible()
                    || shownReward!=model.isRewardPacketVisible()){
                refresh();
            }else{
                updateJackLoop();
                if(running || !showingMenu && steps>0){gamePanel.repaint();}
            }
            dispatchSounds();
            if(!showingMenu){autosaveTime+=steps*GameConfig.TICK_SECONDS;if(autosaveTime>=3){saveProgress();}}
        });
        timer.start();
        refresh();
    }

    private void layoutBattleControls(){
        double sx=gamePanel.getWidth()/1160.0,sy=gamePanel.getHeight()/680.0;
        fieldMenuButton.setBounds((int)(1008*sx),0,(int)(142*sx),(int)(49*sy));
        speedButton.setBounds((int)(872*sx),(int)(5*sy),(int)(122*sx),(int)(40*sy));
        fullscreenButton.setBounds((int)(760*sx),(int)(5*sy),(int)(104*sx),(int)(40*sy));
        battleMenu.setBounds((int)(402*sx),(int)(185*sy),(int)(356*sx),(int)(330*sy));
        resultButton.setBounds((int)(430*sx),(int)(583*sy),(int)(300*sx),(int)(42*sy));
    }
    public boolean isFullscreen(){return fullScreen;}
    public void toggleFullscreen(){
        boolean wasVisible=isVisible();Rectangle target;
        if(!fullScreen){windowBounds=getBounds();target=getGraphicsConfiguration().getBounds();}
        else{target=windowBounds;}
        fullScreen=!fullScreen;
        // 只重建原生窗口边框。不能调用本类dispose()，否则会关闭计时器、声音和存档线程。
        if(isDisplayable()){super.dispose();}
        setUndecorated(fullScreen);setBounds(target);fullscreenButton.setText(fullScreen?"窗口 F11":"全屏 F11");
        if(wasVisible){setVisible(true);}validate();layoutBattleControls();gamePanel.repaint();
    }

    private JPanel createBattleMenu() {
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(new Color(72, 75, 87));
        toolbar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(33, 35, 47), 5),
                BorderFactory.createEmptyBorder(18, 25, 18, 25)));
        JLabel title = new JLabel("游 戏 菜 单", javax.swing.SwingConstants.CENTER);
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        title.setForeground(new Color(245, 241, 208));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        toolbar.add(title, BorderLayout.NORTH);
        JPanel actions = new JPanel(new java.awt.GridLayout(5, 1, 0, 8));
        actions.setOpaque(false);
        JButton restartButton = new GameButton("重新开始");
        JButton menuButton = new GameButton("返回菜单");
        JButton guideButton = new GameButton("图鉴");
        for (JButton button : new JButton[]{pauseButton, restartButton, menuButton, soundButton, guideButton}) {
            button.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
            button.setFocusable(false);
            actions.add(button);
        }
        pauseButton.addActionListener(event -> togglePause());
        restartButton.addActionListener(event -> restart());
        menuButton.addActionListener(event -> returnToMenu());
        soundButton.addActionListener(event -> toggleSound());
        guideButton.addActionListener(event -> showGuide());
        toolbar.add(actions, BorderLayout.CENTER);
        return toolbar;
    }

    private void enterGame() {
        if(model!=adventureModel){saveProgress();model=adventureModel;gamePanel.setModel(model);}
        boolean fresh = model.getState() == GameState.READY;
        if (fresh) {
            gamePanel.clearSelection();
            model.startIntro();
        } else if (model.getState() == GameState.PAUSED) { model.togglePause(); }
        showingMenu = false;
        battleMenu.setVisible(false);
        cards.show(screens, "battle");
        refresh();
        if (!fresh) { audio.play(AudioManager.Cue.CLICK); }
        saveProgress();
    }

    private void chooseSurvivalMap(){
        choosingSurvivalMap=true;
        survivalMaps.showProgress(hasSurvivalProgress(survivalModel),hasSurvivalProgress(poolModel));
        cards.show(screens,"survivalMaps");
        refresh();
    }
    private void closeSurvivalMaps(){
        choosingSurvivalMap=false;
        cards.show(screens,"menu");
        audio.play(AudioManager.Cue.CLICK);
        refresh();
    }
    private static boolean hasSurvivalProgress(GameModel game){return game!=null && game.getState()!=GameState.READY;}
    private void enterSurvival(boolean pool){
        choosingSurvivalMap=false;
        if(pool && poolModel==null){poolModel=GameModel.poolSurvival();}
        if(!pool && survivalModel==null){survivalModel=GameModel.survival();}
        GameModel chosen=pool?poolModel:survivalModel;
        if(model!=chosen){saveProgress();model=chosen;gamePanel.setModel(model);}
        if(model.getState()==GameState.READY){model.startIntro();}
        else if(model.getState()==GameState.PAUSED){model.togglePause();}
        showingMenu=false;battleMenu.setVisible(false);cards.show(screens,"battle");refresh();audio.play(AudioManager.Cue.CLICK);saveProgress();
    }

    private void restart() {
        if (model.getState() == GameState.LOST && !model.isLossInteractive()) { return; }
        model.reset();
        model.startIntro();
        gamePanel.clearSelection();
        battleMenu.setVisible(false);
        refresh();
        saveProgress();
    }

    private void togglePause() {
        if (model.getState() == GameState.WON && !model.isResultInteractive()) { return; }
        if (model.getState() == GameState.LOST && !model.isLossInteractive()) { return; }
        if (model.getState() == GameState.RUNNING || model.getState() == GameState.INTRO || model.getState() == GameState.PAUSED) { model.togglePause(); }
        battleMenu.setVisible(model.getState() == GameState.PAUSED
                || model.getState() == GameState.WON || model.getState() == GameState.LOST);
        refresh();
        audio.play(AudioManager.Cue.PAUSE);
        saveProgress();
    }

    private void returnToMenu() {
        if (model.getState() == GameState.RUNNING || model.getState() == GameState.INTRO) { model.togglePause(); }
        model.drainEvents();
        showingMenu = true;
        battleMenu.setVisible(false);
        cards.show(screens, "menu");
        refresh();
        audio.play(AudioManager.Cue.CLICK);
        saveProgress();
    }

    private void toggleSound() {
        audio.setMuted(!audio.isMuted());
        refresh();
        if (!audio.isMuted()) { audio.play(AudioManager.Cue.CLICK); }
        saveProgress();
    }

    private void exitWithSound() {
        audio.play(AudioManager.Cue.CLICK);timer.stop();setVisible(false);
        Timer finish = new Timer(180, event -> dispose());finish.setRepeats(false);finish.start();
    }

    private void refresh() {
        GameState state = model.getState();
        shownModel=model;shownState=state;shownChoosing=model.isChoosingSeeds();
        shownResult=model.isResultInteractive();shownLoss=model.isLossInteractive();
        shownAward=model.isAwardVisible();shownReward=model.isRewardPacketVisible();
        nextStatusRefresh=System.nanoTime()+250_000_000L;
        pauseButton.setEnabled(state == GameState.RUNNING || state == GameState.INTRO || state == GameState.PAUSED);
        pauseButton.setText(state == GameState.PAUSED ? "继续游戏" : "暂停游戏");
        soundButton.setText(audio.getStatus());
        menuPanel.setAudioText(audio.getStatus());
        menuPanel.setSaveStatus(saves.getStatus());
        menuPanel.setCampaignCompleted(adventureModel.isCampaignCompleted());
        menuPanel.setLevelSelectionUnlocked(adventureModel.isLevelSelectionUnlocked());
        menuPanel.setResume(adventureModel.getState() == GameState.PAUSED || adventureModel.getState() == GameState.WON || adventureModel.getState() == GameState.LOST);
        menuPanel.setSurvivalResume(hasSurvivalProgress(survivalModel) || hasSurvivalProgress(poolModel));
        resultButton.setText(model.isSurvival()?"再挑战一次生存":model.getLevel().next() == null ? "重新冒险"
                : model.getLevel().next().isNight()?"进入 "+model.getLevel().next().getName()+" · 夜间":"进入第"+new String[]{"","一","二","三","四","五","六","七","八"}[model.getLevel().getNumber()+1]+"关");
        resultButton.setVisible(model.isResultInteractive() && !battleMenu.isVisible());
        String speedText = "速度 ×" + model.getSpeedMultiplier();
        if (!speedButton.getText().equals(speedText)) { speedButton.setText(speedText); }
        speedButton.setVisible(state == GameState.INTRO || state == GameState.RUNNING || state == GameState.PAUSED);
        fieldMenuButton.setVisible((state != GameState.WON || model.isResultInteractive())
                && (state != GameState.LOST || model.isLossInteractive()));
        getRootPane().setDefaultButton(showingMenu ? (choosingSurvivalMap?null:menuPanel.getStartButton())
                : resultButton.isVisible() ? resultButton : null);
        AudioManager.Scene battle = model.isPool()?AudioManager.Scene.POOL:model.isNight()?AudioManager.Scene.NIGHT:AudioManager.Scene.BATTLE;
        AudioManager.Scene scene = showingMenu ? AudioManager.Scene.MENU : model.isChoosingSeeds()?AudioManager.Scene.CHOOSING : switch (state) {
            case INTRO, RUNNING -> battle;
            case PAUSED -> AudioManager.Scene.PAUSED;
            case WON -> model.isRewardPacketVisible() ? battle
                    : model.isAwardVisible() ? AudioManager.Scene.AWARD : AudioManager.Scene.STOPPED;
            default -> AudioManager.Scene.STOPPED;
        };
        audio.setScene(scene);
        updateJackLoop();
        // 主菜单没有连续动画；悬停、通知与按钮自己请求重绘，不用50Hz重做整块石碑。
        if (!showingMenu) { gamePanel.repaint(); }
    }
    private void updateJackLoop(){
        boolean digging=false;
        if(!showingMenu && model.getState()==GameState.RUNNING){for(var z:model.getZombies()){if(z instanceof pvz.model.DiggerZombie d && d.isAlive() && d.isUnderground() && d.getX()<pvz.model.GameConfig.LAWN_WIDTH){digging=true;break;}}}
        audio.setDiggerLoop(digging);
        if(!showingMenu && model.getState()==GameState.RUNNING){
            for(var zombie:model.getZombies()){
                if(zombie instanceof pvz.model.JackInTheBoxZombie jack && jack.isAlive() && !jack.isOpening()){
                    audio.setJackLoop(true);return;
                }
            }
        }
        audio.setJackLoop(false);
    }

    private void dispatchSounds() {
        for (GameEvent event : model.drainEvents()) {
            if(event==GameEvent.BUNGEE_SCREAM){audio.playBungeeScream();continue;}
            if(event==GameEvent.SQUASH_HMM){audio.playSquashHmm();continue;}
            if(event==GameEvent.DIGGER_RISE){audio.play(AudioManager.Cue.MINE_ARM);audio.play(AudioManager.Cue.WAKEUP);continue;}
            if(event==GameEvent.PUFF_SHOOT){audio.playCombat(AudioManager.Cue.SHOOT);audio.playCombat(AudioManager.Cue.PUFF);continue;}
            if (event == GameEvent.GROAN) { audio.playGroan();continue; }
            if(event==GameEvent.VEHICLE_HIT){audio.playVehicleHit();continue;}
            if(event==GameEvent.ICE_SHOOT){audio.playCombat(AudioManager.Cue.SHOOT);}
            if (event == GameEvent.EXPLOSION) { audio.playCombat(AudioManager.Cue.EXPLOSION);audio.playCombat(AudioManager.Cue.JUICY);continue; }
            AudioManager.Cue cue = switch (event) {
                case DOLPHIN_APPEAR -> AudioManager.Cue.DOLPHIN_APPEAR;
                case DOLPHIN_JUMP -> AudioManager.Cue.DOLPHIN_JUMP;
                case VAULT_BLOCK -> AudioManager.Cue.BONK;
                case UMBRELLA_OPEN -> AudioManager.Cue.UMBRELLA_OPEN;
                case SQUASH_HMM -> AudioManager.Cue.SQUASH_HMM;
                case SQUASH_THUMP -> AudioManager.Cue.SQUASH_THUMP;
                case BASKETBALL_THROW -> AudioManager.Cue.BASKETBALL;
                case BASKETBALL_HIT -> AudioManager.Cue.HIT;
                case BUNGEE_SCREAM -> AudioManager.Cue.BUNGEE1;
                case BUNGEE_GRAB -> AudioManager.Cue.BUNGEE_GRAB;
                case BUNGEE_BOUNCE -> AudioManager.Cue.BUNGEE_BOUNCE;
                case LADDER_PLACE -> AudioManager.Cue.LADDER_PLACE;
                case BALLOON_POP -> AudioManager.Cue.BALLOON_POP;
                case DIGGER_RISE -> AudioManager.Cue.MINE_ARM;
                case PLANT -> AudioManager.Cue.PLANT;
                case PLANT_WATER -> AudioManager.Cue.PLANT_WATER;
                case ZOMBIE_SPLASH -> AudioManager.Cue.ZOMBIE_SPLASH;
                case POOL_CLEANER -> AudioManager.Cue.POOL_CLEANER;
                case PUFF_SHOOT -> throw new IllegalStateException("小喷菇已同时播放吐射与孢子声音");
                case SHROOM_GROW -> AudioManager.Cue.SHROOM_GROW;
                case FUME_SHOOT -> AudioManager.Cue.FUME;
                case IMITATER_MORPH -> AudioManager.Cue.PUFF;
                case GLOOM_HIT -> AudioManager.Cue.GLOOM_HIT;
                case GRAVE_CHOMP -> AudioManager.Cue.GRAVE_CHOMP;
                case GRAVE_RUMBLE -> AudioManager.Cue.GRAVE_RUMBLE;
                case COFFEE_USE -> AudioManager.Cue.COFFEE;
                case COFFEE_WAKE -> AudioManager.Cue.WAKEUP;
                case NUT_BREAK -> AudioManager.Cue.ARMOR_BREAK;
                case IGNITE -> AudioManager.Cue.IGNITE;
                case LOB_THROW -> AudioManager.Cue.LOB_THROW;
                case COB_LOAD -> AudioManager.Cue.COB_LOAD;
                case COB_LAUNCH -> AudioManager.Cue.COB_LAUNCH;
                case COB_EXPLOSION -> AudioManager.Cue.COB_BOOM;
                case WINTER_THROW -> AudioManager.Cue.ICE_SHOOT;
                case GARG_LIFT -> AudioManager.Cue.GARG_LIFT;
                case GARG_THUMP -> AudioManager.Cue.GARG_THUMP;
                case GARG_SWING -> AudioManager.Cue.GARG_SWING;
                case IMP_THROW -> AudioManager.Cue.IMP_THROW;
                case GARG_DEATH -> AudioManager.Cue.GARG_DEATH;
                case JACK_POP -> AudioManager.Cue.JACK_POP;
                case JACK_SURPRISE -> AudioManager.Cue.JACK_SURPRISE;
                case JACK_EXPLOSION -> AudioManager.Cue.VEHICLE_EXPLOSION;
                case DANCER_SUMMON -> AudioManager.Cue.DANCER;
                case DANCER_RISE -> AudioManager.Cue.DANCER_RISE;
                case KERNEL_HIT -> AudioManager.Cue.KERNEL_HIT;
                case BUTTER_HIT -> AudioManager.Cue.BUTTER_HIT;
                case MELON_HIT -> AudioManager.Cue.MELON_HIT;
                case ZAMBONI -> AudioManager.Cue.ZAMBONI;
                case CRUSH -> AudioManager.Cue.CRUSH;
                case VEHICLE_EXPLOSION -> AudioManager.Cue.VEHICLE_EXPLOSION;
                case VEHICLE_HIT -> throw new IllegalStateException("车辆受击已随机选择原版shieldhit音效");
                case COLLECT -> AudioManager.Cue.COLLECT;
                case SHOOT -> AudioManager.Cue.SHOOT;
                case ICE_SHOOT -> AudioManager.Cue.ICE_SHOOT;
                case CHILL, ICE_BURST -> AudioManager.Cue.CHILL;
                case BIG_CHOMP -> AudioManager.Cue.BIG_CHOMP;
                case PAPER_HIT -> AudioManager.Cue.PAPER_HIT;
                case PAPER_RIP -> AudioManager.Cue.PAPER_RIP;
                case PAPER_RAGE -> AudioManager.Cue.PAPER_RAGE;
                case HIT -> AudioManager.Cue.HIT;
                case METAL_HIT -> AudioManager.Cue.METAL_HIT;
                case PLASTIC_HIT -> AudioManager.Cue.PLASTIC_HIT;
                case FIRE_HIT -> AudioManager.Cue.FIRE_HIT;
                case BITE_SOFT -> AudioManager.Cue.BITE_SOFT;
                case BITE -> AudioManager.Cue.BITE;
                case PLANT_EATEN -> AudioManager.Cue.SWALLOW;
                case ARMOR_BREAK -> AudioManager.Cue.ARMOR_BREAK;
                case HUGE_WAVE -> AudioManager.Cue.HUGE_WAVE;
                case FINAL_WAVE -> AudioManager.Cue.FINAL_WAVE;
                case SHOVEL -> AudioManager.Cue.SHOVEL;
                case SHOVEL_PICK -> AudioManager.Cue.SHOVEL_PICK;
                // UNLOCK 表示奖励页已揭晓；refresh 已切换到独立的领奖音乐场景。
                case UNLOCK -> null;
                case MOWER -> AudioManager.Cue.MOWER;
                case GROAN -> throw new IllegalStateException("嘶吼已单独随机选择");
                case WIN -> AudioManager.Cue.WIN;
                case LOSE -> AudioManager.Cue.LOSE;
                case READY -> AudioManager.Cue.READY;
                case BOMB_ARM -> AudioManager.Cue.BOMB_ARM;
                case DEFEAT -> AudioManager.Cue.DEFEAT;
                case BRAIN_BITE -> AudioManager.Cue.BRAIN_BITE;
                case MINE_ARM -> AudioManager.Cue.MINE_ARM;
                case MINE_EXPLOSION -> AudioManager.Cue.MINE_EXPLOSION;
                case POLE_VAULT -> AudioManager.Cue.POLE_VAULT;
                case EXPLOSION -> throw new IllegalStateException("爆炸已同时播放两种原版音效");
            };
            if (cue != null) { audio.playCombat(cue); }
        }
    }

    private void bindKey(String key, String actionName, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), actionName);
        getRootPane().getActionMap().put(actionName, new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }

    private void showGuide() {
        showGuide(0);
    }

    private void showLevelSelection() {
        if(!adventureModel.isLevelSelectionUnlocked()){return;}
        new LevelSelectDialog(this,level->{
            if(model!=adventureModel){saveProgress();model=adventureModel;gamePanel.setModel(model);}
            if(!model.selectLevel(level)){return;}
            gamePanel.clearSelection();showingMenu=false;battleMenu.setVisible(false);
            cards.show(screens,"battle");refresh();audio.play(AudioManager.Cue.CLICK);saveProgress();
        }).setVisible(true);
    }

    private void showGuide(int initialTab) {
        boolean resumeAfter = !showingMenu && (model.getState() == GameState.RUNNING || model.getState() == GameState.INTRO);
        if (resumeAfter) { model.togglePause(); }
        refresh();
        audio.play(AudioManager.Cue.CLICK);
        new AlmanacDialog(this, assets, initialTab).setVisible(true);
        if (resumeAfter && model.getState() == GameState.PAUSED) { model.togglePause(); }
        refresh();
    }

    @Override
    public void dispose() {
        if(disposed){return;}disposed=true;
        if (timer != null) { timer.stop(); }
        saveProgress();saves.close();survivalSaves.close();poolSaves.close();
        if (audio != null) { audio.close(); }
        super.dispose();
    }
    private void saveProgress() { autosaveTime=0;(model.isPool()?poolSaves:model.isSurvival()?survivalSaves:saves).save(model,audio.isMuted()); }
}

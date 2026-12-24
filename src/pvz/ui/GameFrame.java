package pvz.ui;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import pvz.audio.AudioManager;
import pvz.model.GameConfig;
import pvz.model.GameEvent;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.DaveDialogue;
import pvz.persistence.GameSaveStore;
import pvz.persistence.GardenStore;
import pvz.garden.BattleRewards;
import pvz.garden.Garden;

/** 用 CardLayout 切换开始菜单和战斗界面，同时协调输入、计时与声音。 */
public final class GameFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    @SuppressWarnings("serial") private final GameSaveStore saves;
    @SuppressWarnings("serial") private GameModel model;
    @SuppressWarnings("serial") private final GameModel adventureModel;
    @SuppressWarnings("serial") private final GameSaveStore survivalSaves;
    @SuppressWarnings("serial") private GameModel survivalModel;
    @SuppressWarnings("serial") private final GameSaveStore poolSaves;
    @SuppressWarnings("serial") private GameModel poolModel;
    @SuppressWarnings("serial") private final GameSaveStore roofSaves;
    @SuppressWarnings("serial") private GameModel roofModel;
    @SuppressWarnings("serial")
    private final AudioManager audio;
    @SuppressWarnings("serial")
    private final GameAssets assets;
    private final GamePanel gamePanel;
    private final MenuPanel menuPanel;
    @SuppressWarnings("serial") private final GardenStore gardenStore;
    private GardenPanel gardenPanel;
    private final SurvivalMapPanel survivalMaps;
    private final BowlingPanel bowlingPanel;
    private final ColumnPanel columnPanel;
    private VasePanel vasePanel;
    private LawnPanel lawnPanel;
    private boolean playingLawn;
    @SuppressWarnings("serial") private final GamePanel.Art battleArt;
    @SuppressWarnings("serial") private final BowlingArt conveyorArt;
    private IZombiePanel iZombiePanel;
    private boolean playingIZombie;
    private final PuzzleMenuPanel puzzleMenu;
    private final CreditsPanel credits;
    private final CrazyDaveOverlay daveOverlay;
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final JButton pauseButton = BattleMenu.button("暂停游戏", true);
    private final JButton soundButton = BattleMenu.button("声音加载中", false);
    private final JButton fieldMenuButton = BattleMenu.button("菜单", false);
    private final JButton resultButton = BattleMenu.button("进入第二关", true);
    private final JButton survivalBossButton = BattleMenu.button("挑战僵王博士", false);
    private final JButton speedButton = BattleMenu.button("速度 ×1", false);
    private final JButton fullscreenButton = BattleMenu.button("全屏 F11", false);
    private final BattleMenu battleMenu;
    private final Timer timer;
    private final Timer menuStatus;
    private boolean showingMenu = true;
    private boolean choosingSurvivalMap;
    private boolean playingBowling;
    private boolean playingVase;
    private boolean playingColumn,choosingPuzzle,playingCredits;
    private boolean survivalBoss;
    private boolean playingRoofSurvival;
    private boolean creditsFromLobby;
    private double autosaveTime;
    private transient GameModel shownModel;
    private GameState shownState;
    private boolean shownChoosing,shownResult,shownLoss,shownAward,shownReward;
    private long nextStatusRefresh;
    @SuppressWarnings("serial") private final FrameClock frameClock=new FrameClock();
    private boolean disposed;
    private boolean activated;
    private boolean fullScreen;
    private boolean changingDisplay;
    @SuppressWarnings("serial") private final MenuOpeningArt openingArt;
    private Rectangle windowBounds;
    private int displayRevision;
    private boolean restoringWindow;

    public static void launch() { new GameStartup().show(); }

    public GameFrame() { this(new GameAssets()); }
    GameFrame(GameAssets prepared) {
        this(prepared, GameSaveStore.defaultStore(), new AudioManager());
        activate();
    }
    private GameFrame(GameAssets prepared, GameSaveStore store, AudioManager audio) {
        this(new GameStartup.Prepared(prepared,new GamePanel.Art(prepared),SurvivalMapPanel.preview(prepared,false),
                SurvivalMapPanel.preview(prepared,true),store.load().orElse(null),
                GameStartup.Progress.read(store,"survival-"),GameStartup.Progress.read(store,"pool-"),null,new BowlingArt(prepared),GameStartup.Progress.read(store,"roof-")),store,audio);
    }
    GameFrame(GameStartup.Prepared prepared,GameSaveStore store,AudioManager audio) {
        super("植物大战僵尸 · 面向对象课程设计");
        assets=prepared.assets();
        battleArt=prepared.battleArt();conveyorArt=prepared.bowling();
        openingArt=prepared.opening();
        this.audio=audio;
        saves=store;
        GameSaveStore.SavedGame savedGame=prepared.saved();
        model=savedGame==null?new GameModel():savedGame.model();
        adventureModel=model;
        survivalSaves=prepared.survival().store();
        poolSaves=prepared.poolProgress().store();
        survivalModel=prepared.survival().model();
        poolModel=prepared.poolProgress().model();
        roofSaves=prepared.roofProgress().store();roofModel=prepared.roofProgress().model();
        gardenStore=new GardenStore(saves);
        for (GameModel saved : new GameModel[]{adventureModel,survivalModel,poolModel,roofModel}) {
            BattleRewards.record(gardenStore.garden(),saved);
        }
        gardenStore.save();
        gamePanel=new GamePanel(model, assets, () -> audio.play(AudioManager.Cue.SELECT),prepared.battleArt());
        menuPanel=new MenuPanel(assets,this::startAdventure,this::showGuide,()->showGuide(2),this::toggleSound,this::exitWithSound,()->audio.play(AudioManager.Cue.GRAVE),this::showLevelSelection);
        menuPanel.setSurvivalAction(this::chooseSurvivalMap);
        menuPanel.setPuzzleAction(()->choosePuzzle(false));
        menuPanel.setCreditsAction(()->showCredits(true));
        menuPanel.setGardenAction(this::enterGarden);
        bowlingPanel=new BowlingPanel(assets,prepared.bowling(),audio,this::choosePuzzle,this::togglePuzzleFullscreen);
        bowlingPanel.setWinAction(()->{
            if (gardenStore.garden().clearPuzzle(Garden.Challenge.BOWLING)) { gardenStore.save(); }
        });
        bowlingPanel.setCoinAction(value->{
            if (gardenStore.garden().collectBowlingCoins(value)) { gardenStore.save(); }
        });
        columnPanel=new ColumnPanel(assets,prepared.bowling(),gamePanel,audio,this::dispatchGameEvents,this::leaveRoof,
                this::togglePuzzleFullscreen,()->showCredits(false));
        puzzleMenu=new PuzzleMenuPanel(assets,this::enterBowling,()->enterRoof(false),()->enterRoof(false,false,true),()->enterRoof(true),this::enterVase,()->enterVase(true),()->enterVase(3),this::enterIZombie,()->enterIZombie(2),()->enterIZombie(3),this::enterLawn,()->enterLawn(true),()->enterLawn(false,true),()->enterLawn(true,true),()->enterRoof(false,true),this::closePuzzle,this::togglePuzzleFullscreen);
        credits=new CreditsPanel(audio,gamePanel,this::leaveCredits);
        survivalMaps=new SurvivalMapPanel(prepared.lawn(),prepared.pool(),SurvivalMapPanel.roofPreview(assets),()->enterSurvival(false),()->enterSurvival(true),this::enterRoofSurvival,this::closeSurvivalMaps);
        gamePanel.setSeedActions(()->audio.play(AudioManager.Cue.SEED_PICK),()->{audio.play(AudioManager.Cue.CLICK);saveProgress();});
        if(savedGame!=null){audio.setMuted(savedGame.muted());}
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        battleMenu = createBattleMenu();
        battleMenu.setVisible(false);
        gamePanel.add(battleMenu);
        fieldMenuButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 27));
        fieldMenuButton.addActionListener(event -> togglePause());
        gamePanel.add(fieldMenuButton);
        speedButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        speedButton.addActionListener(event -> { model.cycleSpeed();refresh();audio.play(AudioManager.Cue.CLICK); });
        gamePanel.add(speedButton);
        fullscreenButton.setFont(new Font("Microsoft YaHei",Font.BOLD,14));
        fullscreenButton.addActionListener(event->{toggleFullscreen();audio.play(AudioManager.Cue.CLICK);});
        gamePanel.addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent event){layoutBattleControls();}
        });
        resultButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        resultButton.setVisible(false);
        resultButton.addActionListener(event -> {
            audio.play(AudioManager.Cue.CLICK);
            if(model.isSurvival()){
                model.reset();model.startIntro();gamePanel.clearSelection();battleMenu.setVisible(false);showLevelDave();refresh();saveProgress();return;
            }
            if (model.getLevel().next() != null) {
                if (!model.advanceLevel()) { return; }
            } else { model.startNewCampaign(); }
            gamePanel.clearSelection();battleMenu.setVisible(false);showLevelDave();refresh();
            saveProgress();
        });
        gamePanel.add(resultButton);
        survivalBossButton.setVisible(false);
        survivalBossButton.setFont(resultButton.getFont());
        survivalBossButton.addActionListener(event->enterSurvivalBoss());
        gamePanel.add(survivalBossButton);
        Dimension fieldSize = preferredFieldSize(getGraphicsConfiguration());
        double scale = fieldSize.width / 1160.0;
        gamePanel.setPreferredSize(fieldSize);
        fieldMenuButton.setBounds((int) (1008 * scale), 0, (int) (142 * scale), (int) (49 * scale));
        speedButton.setBounds((int) (910 * scale), (int) (5 * scale), (int) (82 * scale), (int) (32 * scale));
        layoutMenu(scale, scale);
        resultButton.setBounds((int) (430 * scale), (int) (583 * scale), (int) (300 * scale), (int) (42 * scale));
        menuPanel.setPreferredSize(fieldSize);
        screens.add(menuPanel, "menu");
        screens.add(survivalMaps, "survivalMaps");
        screens.add(gamePanel, "battle");
        screens.add(bowlingPanel, "bowling");
        screens.add(columnPanel,"column");
        screens.add(puzzleMenu,"puzzleMenu");
        screens.add(credits,"credits");
        // 两种显示状态共用同一个战场；全屏时等比例居中，剩余区域留黑边。
        JPanel viewport=new JPanel(null){
            private static final long serialVersionUID=1L;
            @Override public void doLayout(){
                if(fullScreen && (choosingPuzzle || playingBowling || playingColumn || playingCredits)){
                    screens.setBounds(0,0,getWidth(),getHeight());screens.doLayout();return;
                }
                double fit=Math.min(getWidth()/1160.0,getHeight()/680.0);
                int w=(int)Math.round(1160*fit),h=(int)Math.round(680*fit);
                screens.setBounds((getWidth()-w)/2,(getHeight()-h)/2,w,h);screens.doLayout();layoutBattleControls();
            }
        };
        viewport.setBackground(Color.BLACK);viewport.setPreferredSize(fieldSize);viewport.add(screens);add(viewport);
        daveOverlay=new CrazyDaveOverlay(assets.crazyDaveArt,audio,this::saveDaveProgress);
        setGlassPane(daveOverlay);
        // 入口和“再玩一次”共用start回调，避免重试时漏掉戴夫。
        bowlingPanel.setStartAction(()->showDave(adventureModel,DaveDialogue.Scene.BOWLING));
        columnPanel.setStartAction(()->{if(columnPanel.isBoss()){showDave(adventureModel,DaveDialogue.Scene.BOSS);}});
        columnPanel.setSurvivalActions(this::saveProgress, this::enterSurvivalBoss, this::requestRestart);
        bindKey("SPACE", "toggle", () -> {
            PauseTarget target = activeBattle();
            if (target != null) { target.toggle().run(); }
            else if (menuPanel.isVisible() && showingMenu) { menuPanel.getStartButton().doClick(0); }
        });
        // 保留已有 ActionMap 名称，键盘主区与小键盘走同一条路径。
        String[] actions = {"select", "sunflower", "shovel", "cherry", "potato", "wallnut",
                "snowpea", "chomper", "repeater", "tenth-slot"};
        for (int index = 0; index < actions.length; index++) {
            int number = index;
            String digit = String.valueOf(BattleKeys.DIGITS.charAt(index));
            bindKey(digit, actions[index], () -> selectNumber(number));
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke("NUMPAD" + digit), actions[index]);
        }
        bindKey("S", "shovel-tool", this::selectShovel);
        bindKey("G", "garden", this::enterGarden);
        bindKey("BACK_SPACE", "undo-seed", () -> {
            if (gamePanel.isVisible() || playingRoofSurvival) {
                gamePanel.undoSeed();
                if (playingRoofSurvival) { columnPanel.repaint(); }
            }
        });
        bindKey("ENTER", "confirm-seeds", () -> {
            if ((gamePanel.isVisible() || playingRoofSurvival) && model.isChoosingSeeds()) {
                gamePanel.confirmSeeds();
                if (playingRoofSurvival) { columnPanel.repaint(); }
            } else {
                JButton button = getRootPane().getDefaultButton();
                if (button != null && button.isShowing() && button.isEnabled()) { button.doClick(0); }
            }
        });
        bindKey("Q","eleventh-zombie",()->{if(playingIZombie){iZombiePanel.select(10);}});
        bindKey("W","twelfth-zombie",()->{if(playingIZombie){iZombiePanel.select(11);}});
        bindKey("F11","fullscreen",this::toggleFullscreen);
        bindKey("F1","fullscreen-f1",this::toggleFullscreen);
        bindKey("alt ENTER","fullscreen-alt",this::toggleFullscreen);
        bindKey("F", "speed", () -> { if(playingRoofSurvival){columnPanel.cycleSpeed();}else if (gamePanel.isVisible() && speedButton.isVisible()) { speedButton.doClick(0); } });
        bindKey("R", "restart", () -> { if(playingLawn){lawnPanel.start();}else if(playingIZombie){iZombiePanel.start();}else if(playingVase){vasePanel.start();}else if(playingBowling){bowlingPanel.start();}else if(playingColumn && !playingRoofSurvival){columnPanel.start();}else if(playingRoofSurvival || gamePanel.isVisible()){requestRestart();} });
        bindKey("M", "sound", this::toggleSound);
        bindKey("ESCAPE", "menu", () -> {
            if (inGarden()) { leaveGarden(); return; }
            if (playingCredits) { leaveCredits(); return; }
            if (choosingPuzzle) { closePuzzle(); return; }
            if (choosingSurvivalMap) { closeSurvivalMaps(); return; }
            if ((playingRoofSurvival || gamePanel.isVisible()) && gamePanel.dismissImitaterChooser()) {
                if (playingRoofSurvival) { columnPanel.repaint(); }
                return;
            }
            PauseTarget target = activeBattle();
            if (target != null) { target.toggle().run(); }
        });
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowIconified(java.awt.event.WindowEvent event) {
                if (changingDisplay || daveOverlay.active() || disposed) { return; }
                PauseTarget target = activeBattle();
                if (target != null && (target.state() == GameState.RUNNING || target.state() == GameState.INTRO)) {
                    target.toggle().run();
                }
            }
        });
        pack();
        // 保留系统标题栏的最大化方框；点击它进入与F11相同的全屏状态。
        setResizable(true);
        setLocationRelativeTo(null);
        windowBounds=getBounds();
        addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentMoved(java.awt.event.ComponentEvent e){rememberWindowBounds();}
            @Override public void componentResized(java.awt.event.ComponentEvent e){rememberWindowBounds();}
        });
        addWindowStateListener(event->{
            if(!changingDisplay && !fullScreen && (event.getNewState()&MAXIMIZED_BOTH)==MAXIMIZED_BOTH && (getExtendedState()&MAXIMIZED_BOTH)==MAXIMIZED_BOTH){
                Rectangle restore=windowBounds==null?new Rectangle(getBounds()):new Rectangle(windowBounds);
                changingDisplay=true;setExtendedState(NORMAL);setBounds(restore);changingDisplay=false;toggleFullscreen();windowBounds=restore;
            }
        });
        // EDT 处理按钮、鼠标和规则更新；声卡操作交给 AudioManager 的后台线程。
        timer = new Timer(16, event -> {
            long now=System.nanoTime();
            if(daveOverlay.active()){frameClock.advance(now,false);return;}
            if (model.getState() == GameState.PAUSED && shownState == GameState.PAUSED && shownModel == model) {
                frameClock.advance(now, false);
                battleMenu.update(model, storeFor(model).getStatus());
                return;
            }
            int steps=frameClock.advance(now,!showingMenu && model.getState()!=GameState.PAUSED);
            int previousDay = model.getSurvivalRound();
            for(int i=0;i<steps;i++){model.updateFrame(GameConfig.TICK_SECONDS);}
            if (steps > 0) { gamePanel.afterBattleStep(previousDay); }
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
            dispatchGameEvents(model);
            if(!showingMenu){autosaveTime+=steps*GameConfig.TICK_SECONDS;if(autosaveTime>=3 && !gamePanel.isSeedSelectionAnimating()){saveProgress();}}
        });
        menuStatus=new Timer(250,event->refreshMenuStatus());
        refreshMenuStatus();
        menuPanel.prepareCaches();
    }

    void activate() {
        activated=true;
        refresh();
        menuStatus.start();
    }

    void playMenuOpening(){menuPanel.playOpening(openingArt);}

    static Dimension preferredFieldSize(GraphicsConfiguration configuration) {
        Rectangle screen = configuration.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        double scale = Math.min(1.0, Math.min((screen.width - insets.left - insets.right - 32) / 1160.0,
                (screen.height - insets.top - insets.bottom - 55) / 680.0));
        return new Dimension((int) (1160 * scale), (int) (680 * scale));
    }

    private void layoutBattleControls(){
        double sx=gamePanel.getWidth()/1160.0,sy=gamePanel.getHeight()/680.0;
        fieldMenuButton.setBounds((int)(1008*sx),0,(int)(142*sx),(int)(49*sy));
        speedButton.setBounds((int)(910*sx),(int)(5*sy),(int)(82*sx),(int)(32*sy));
        layoutMenu(sx, sy);
        if(survivalBossButton.isVisible()){
            resultButton.setBounds((int)(341*sx),(int)(583*sy),(int)(226*sx),(int)(42*sy));
            survivalBossButton.setBounds((int)(593*sx),(int)(583*sy),(int)(226*sx),(int)(42*sy));
        }else{
            resultButton.setBounds((int)(430*sx),(int)(583*sy),(int)(300*sx),(int)(42*sy));
        }
    }
    public boolean isFullscreen(){return fullScreen;}
    private void rememberWindowBounds(){if(!changingDisplay && !restoringWindow && !fullScreen && getExtendedState()==NORMAL && isShowing()){windowBounds=new Rectangle(getBounds());}}
    public void toggleFullscreen(){
        if(changingDisplay){return;}changingDisplay=true;
        try{
        boolean wasVisible=isVisible();Rectangle target;int revision=++displayRevision;
        if(!fullScreen){if(!restoringWindow){windowBounds=new Rectangle(getBounds());}target=new Rectangle(getGraphicsConfiguration().getBounds());}
        else{target=new Rectangle(windowBounds);}
        fullScreen=!fullScreen;
        restoringWindow=true;
        // 只重建原生窗口边框。不能调用本类dispose()，否则会关闭计时器、声音和存档线程。
        if(isDisplayable()){super.dispose();}
        setExtendedState(NORMAL);setUndecorated(fullScreen);setBounds(target);fullscreenButton.setText(fullScreen?"窗口 F11":"全屏 F11");
        bowlingPanel.setFullscreen(fullScreen);columnPanel.setFullscreen(fullScreen);puzzleMenu.setFullscreen(fullScreen);
        if(vasePanel!=null){vasePanel.setFullscreen(fullScreen);}
        if(iZombiePanel!=null){iZombiePanel.setFullscreen(fullScreen);}
        if(lawnPanel!=null){lawnPanel.setFullscreen(fullScreen);}
        if(wasVisible){setVisible(true);}
        // Windows 重建有边框的窗口时会再次安排位置；显示后重新应用原来的外框坐标。
        setBounds(target);validate();layoutBattleControls();gamePanel.repaint();
        javax.swing.SwingUtilities.invokeLater(()->javax.swing.SwingUtilities.invokeLater(()->{
            if(disposed || revision!=displayRevision){return;}
            setBounds(target);restoringWindow=false;
        }));
        if(daveOverlay.active()){daveOverlay.requestFocusInWindow();}
        if(playingBowling){bowlingPanel.repaint();}
        if(playingColumn){columnPanel.repaint();}
        javax.swing.SwingUtilities.invokeLater(()->{if(!disposed && !daveOverlay.active()){screens.requestFocusInWindow();}});
        }finally{changingDisplay=false;}
    }
    private void togglePuzzleFullscreen(){
        toggleFullscreen();
        audio.play(AudioManager.Cue.CLICK);
    }

    private void layoutMenu(double sx, double sy) {
        int w = BattleMenu.WIDTH, h = BattleMenu.HEIGHT;
        battleMenu.setBounds((int) ((GamePanel.WIDTH - w) * sx / 2), (int) ((GamePanel.HEIGHT - h) * sy / 2),
                (int) (w * sx), (int) (h * sy));
    }

    private BattleMenu createBattleMenu() {
        pauseButton.addActionListener(event -> togglePause());
        soundButton.addActionListener(event -> toggleSound());
        return new BattleMenu(pauseButton, soundButton, fullscreenButton,
                this::showGuide, this::requestRestart, this::returnToMenu);
    }

    private void startAdventure(){
        if(!showingMenu || !menuPanel.isVisible() || choosingSurvivalMap || choosingPuzzle || playingLawn || playingBowling || playingVase || playingIZombie || playingColumn || playingCredits || menuPanel.opening()){return;}
        if(adventureModel.getState()==GameState.READY && openingArt!=null){
            menuPanel.playAdventureOpening(openingArt,()->audio.play(AudioManager.Cue.ADVENTURE_LAUGH),this::enterGame);
            audio.setScene(AudioManager.Scene.ADVENTURE_OPENING);
            return;
        }
        enterGame();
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
        showLevelDave();
        refresh();
        startBattleTimer();
        saveProgress();
    }

    private void chooseSurvivalMap(){
        choosingSurvivalMap=true;
        survivalMaps.showProgress(hasSurvivalProgress(survivalModel),hasSurvivalProgress(poolModel),hasSurvivalProgress(roofModel));
        cards.show(screens,"survivalMaps");
        refresh();
    }

    private boolean inGarden() { return gardenPanel != null && gardenPanel.isVisible(); }

    private void enterGarden() {
        if (!showingMenu || !menuPanel.isVisible() || menuPanel.opening()) { return; }
        if (gardenPanel == null) {
            gardenPanel = new GardenPanel(assets,gardenStore,this::leaveGarden,()->audio.play(AudioManager.Cue.CLICK));
            screens.add(gardenPanel,"garden");
        }
        timer.stop();
        menuStatus.stop();
        getRootPane().setDefaultButton(null);
        cards.show(screens,"garden");
        screens.getParent().doLayout();
        gardenPanel.open();
        audio.play(AudioManager.Cue.CLICK);
    }

    private void leaveGarden() {
        if (!inGarden()) { return; }
        gardenPanel.stop();
        showLobby();
    }

    private void enterBowling(){
        audio.play(AudioManager.Cue.CLICK);
        choosingPuzzle=false;
        playingBowling=true;
        menuStatus.stop();
        getRootPane().setDefaultButton(null);
        cards.show(screens,"bowling");
        screens.getParent().doLayout();
        bowlingPanel.start();
    }
    private void enterLawn(){
        enterLawn(false);
    }
    private void enterLawn(boolean night){
        enterLawn(night,false);
    }
    private void enterLawn(boolean night,boolean pool){
        audio.play(AudioManager.Cue.CLICK);
        choosingPuzzle=false;playingLawn=true;timer.stop();menuStatus.stop();getRootPane().setDefaultButton(null);
        if(lawnPanel==null){
            lawnPanel=new LawnPanel(assets,conveyorArt,battleArt,audio,this::dispatchGameEvents,this::choosePuzzle,this::togglePuzzleFullscreen);
            lawnPanel.setStartAction(game->{if(game.getLawnChallenge().isStormNight()){showDave(game,DaveDialogue.Scene.STORM);}});
            screens.add(lawnPanel,"lawn");
        }
        lawnPanel.setFullscreen(fullScreen);cards.show(screens,"lawn");screens.getParent().doLayout();lawnPanel.doLayout();lawnPanel.start(night,pool);
    }

    private void enterVase(){
        enterVase(false);
    }
    private void enterVase(boolean advanced){enterVase(advanced?2:1);}
    private void enterVase(int version){
        audio.play(AudioManager.Cue.CLICK);
        choosingPuzzle=false;playingVase=true;menuStatus.stop();timer.stop();getRootPane().setDefaultButton(null);
        if(vasePanel==null){vasePanel=new VasePanel(assets,audio,this::dispatchGameEvents,this::choosePuzzle,this::togglePuzzleFullscreen);
            vasePanel.setStoryActions(()->showDave(adventureModel,DaveDialogue.Scene.VASE),()->{adventureModel.completeVasebreaker();saveDaveProgress(adventureModel);});screens.add(vasePanel,"vase");}
        vasePanel.setFullscreen(fullScreen);cards.show(screens,"vase");screens.getParent().doLayout();vasePanel.doLayout();vasePanel.start(version);
    }
    private void enterIZombie(){enterIZombie(1);}
    private void enterIZombie(int version){
        audio.play(AudioManager.Cue.CLICK);
        choosingPuzzle=false;playingIZombie=true;menuStatus.stop();timer.stop();getRootPane().setDefaultButton(null);
        if(iZombiePanel==null){iZombiePanel=new IZombiePanel(assets,audio,this::dispatchGameEvents,this::choosePuzzle,this::togglePuzzleFullscreen);screens.add(iZombiePanel,"izombie");}
        iZombiePanel.setFullscreen(fullScreen);cards.show(screens,"izombie");screens.getParent().doLayout();iZombiePanel.doLayout();iZombiePanel.start(version);
    }

    private void enterRoof(boolean boss){
        enterRoof(boss,false);
    }
    private void enterRoof(boolean boss,boolean roofDefense){enterRoof(boss,roofDefense,false);}
    private void enterRoof(boolean boss,boolean roofDefense,boolean advanced){
        audio.play(AudioManager.Cue.CLICK);
        playingRoofSurvival=false;
        choosingPuzzle=false;playingColumn=true;
        columnPanel.setSurvivalReturn(survivalBoss);
        menuStatus.stop();
        getRootPane().setDefaultButton(null);cards.show(screens,"column");
        screens.getParent().doLayout();
        if(boss){credits.prepare();}
        columnPanel.start(boss,roofDefense,advanced);
    }

    private void enterSurvivalBoss(){
        if(!model.isSurvival() || !model.isResultInteractive()){return;}
        survivalBoss=true;
        timer.stop();
        enterRoof(true);
    }

    private void leaveRoof(){
        if(playingRoofSurvival){
            if(model.getState()==GameState.RUNNING || model.getState()==GameState.INTRO){model.togglePause();}
            saveProgress();columnPanel.stop();playingColumn=false;playingRoofSurvival=false;showingMenu=true;chooseSurvivalMap();menuStatus.start();return;
        }
        if(!survivalBoss){choosePuzzle();return;}
        survivalBoss=false;
        playingColumn=false;
        playingCredits=false;
        columnPanel.stop();
        credits.stop();
        if(model.isRoof()){enterRoofSurvival();return;}
        cards.show(screens,"battle");
        screens.getParent().doLayout();
        refresh();
        startBattleTimer();
    }

    private void showCredits(boolean fromLobby){
        if(fromLobby){audio.play(AudioManager.Cue.CLICK);}
        playingColumn=false;playingCredits=true;
        creditsFromLobby=fromLobby;
        menuStatus.stop();
        getRootPane().setDefaultButton(null);
        cards.show(screens,"credits");
        screens.getParent().doLayout();
        credits.start(fromLobby?"返回大厅":survivalBoss?"返回生存模式":"返回解谜模式");
    }

    private void leaveCredits(){
        if(creditsFromLobby){
            credits.stop();
            playingCredits=false;
            showLobby();
        }else{leaveRoof();}
    }

    private void choosePuzzle(){
        choosePuzzle(true);
    }
    private void choosePuzzle(boolean sound){
        if(lawnPanel!=null){lawnPanel.stop();}playingLawn=false;
        if(iZombiePanel!=null){iZombiePanel.stop();}playingIZombie=false;
        if(daveOverlay.active()){daveOverlay.skip();}
        if(vasePanel!=null){vasePanel.stop();}playingVase=false;
        bowlingPanel.stop();
        columnPanel.stop();
        credits.stop();playingCredits=false;
        playingBowling=false;playingColumn=false;playingRoofSurvival=false;choosingPuzzle=true;
        menuStatus.stop();getRootPane().setDefaultButton(null);
        cards.show(screens,"puzzleMenu");audio.setScene(AudioManager.Scene.MENU);
        screens.getParent().doLayout();
        if(sound){audio.play(AudioManager.Cue.CLICK);}
    }
    private void closePuzzle(){
        choosingPuzzle=false;
        showLobby();
    }
    private void showLobby(){
        if(daveOverlay.active()){daveOverlay.skip();}
        cards.show(screens,"menu");
        screens.getParent().doLayout();
        refresh();
        audio.play(AudioManager.Cue.CLICK);
        menuStatus.start();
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
        showingMenu=false;battleMenu.setVisible(false);cards.show(screens,"battle");showLevelDave();refresh();startBattleTimer();audio.play(AudioManager.Cue.CLICK);saveProgress();
    }
    private void enterRoofSurvival(){
        choosingSurvivalMap=false;choosingPuzzle=false;playingRoofSurvival=true;playingColumn=true;showingMenu=false;timer.stop();menuStatus.stop();
        if(roofModel==null){roofModel=GameModel.roofSurvival();}
        if(model!=roofModel){saveProgress();model=roofModel;gamePanel.setModel(model);}
        cards.show(screens,"column");screens.getParent().doLayout();columnPanel.setSurvivalReturn(true);columnPanel.startSurvival(model);
        saveProgress();
    }

    private void requestRestart() {
        if (getGlassPane() instanceof BattleMenu.RestartPrompt || daveOverlay.active()) { return; }
        GameState state = model.getState();
        if (state == GameState.LOST && !model.isLossInteractive()
                || state == GameState.WON && !model.isResultInteractive()) { return; }
        if (!model.isSurvival() || state == GameState.LOST || state == GameState.WON) {
            restart();
            return;
        }
        boolean wasPlaying = state == GameState.RUNNING || state == GameState.INTRO;
        if (wasPlaying) { pauseSurvival(); }
        if (playingRoofSurvival) { columnPanel.setRestartPromptVisible(true); }
        else { battleMenu.setVisible(false); }
        var prompt = new BattleMenu.RestartPrompt(model, confirmed -> {
            getGlassPane().setVisible(false);
            setGlassPane(daveOverlay);
            if (playingRoofSurvival) { columnPanel.setRestartPromptVisible(false); }
            if (confirmed) { restart(); }
            else if (wasPlaying && model.getState() == GameState.PAUSED) { pauseSurvival(); }
            else if (!playingRoofSurvival) { battleMenu.setVisible(model.getState() == GameState.PAUSED); }
        });
        setGlassPane(prompt);
        prompt.setVisible(true);
    }

    /** 在按键或最小化事件到达时取当前战场，小游戏有各自的模型和计时器。 */
    private record PauseTarget(GameState state, Runnable toggle) { }

    private PauseTarget activeBattle() {
        if (playingLawn) { return new PauseTarget(lawnPanel.battleState(), lawnPanel::pause); }
        if (playingIZombie) { return new PauseTarget(iZombiePanel.battleState(), iZombiePanel::pause); }
        if (playingVase) { return new PauseTarget(vasePanel.battleState(), vasePanel::pause); }
        if (playingBowling) { return new PauseTarget(bowlingPanel.battleState(), bowlingPanel::togglePause); }
        if (playingColumn) { return new PauseTarget(columnPanel.battleState(), columnPanel::pause); }
        if (gamePanel.isVisible() && !showingMenu) { return new PauseTarget(model.getState(), this::togglePause); }
        return null;
    }

    private void pauseSurvival() {
        if (playingRoofSurvival) { columnPanel.pause(); } else { togglePause(); }
    }

    private void restart() {
        if (playingRoofSurvival) { columnPanel.start(); return; }
        if (model.getState() == GameState.LOST && !model.isLossInteractive()) { return; }
        audio.play(AudioManager.Cue.CLICK);
        model.reset();
        model.startIntro();
        gamePanel.clearSelection();
        battleMenu.setVisible(false);
        showLevelDave();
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
        timer.stop();
        frameClock.advance(System.nanoTime(),false);
        menuStatus.start();
        battleMenu.setVisible(false);
        cards.show(screens, "menu");
        refresh();
        audio.play(AudioManager.Cue.CLICK);
        saveProgress();
    }

    private void toggleSound() {
        audio.setMuted(!audio.isMuted());
        if (inGarden()) {
            gardenPanel.notifyPlayer(audio.getStatus());
            if (!audio.isMuted()) { audio.play(AudioManager.Cue.CLICK); }
            return;
        }
        if(!playingLawn && !playingBowling && !playingVase && !playingIZombie && !playingColumn && !choosingPuzzle && !playingCredits){refresh();}
        if (!audio.isMuted()) { audio.play(AudioManager.Cue.CLICK); }
        saveProgress();
    }

    private void exitWithSound() {
        audio.play(AudioManager.Cue.CLICK);timer.stop();menuStatus.stop();setVisible(false);
        Timer finish = new Timer(180, event -> dispose());finish.setRepeats(false);finish.start();
    }

    private void refresh() {
        GameState state = model.getState();
        int delay = state == GameState.PAUSED ? 250 : 16;
        if (timer.getDelay() != delay) {
            timer.setDelay(delay);
            frameClock.advance(System.nanoTime(), false);
            if (timer.isRunning()) { timer.restart(); }
        }
        if (battleMenu.isVisible()) { battleMenu.update(model, storeFor(model).getStatus()); }
        shownModel=model;shownState=state;shownChoosing=model.isChoosingSeeds();
        shownResult=model.isResultInteractive();shownLoss=model.isLossInteractive();
        shownAward=model.isAwardVisible();shownReward=model.isRewardPacketVisible();
        nextStatusRefresh=System.nanoTime()+250_000_000L;
        pauseButton.setEnabled(state == GameState.RUNNING || state == GameState.INTRO || state == GameState.PAUSED);
        pauseButton.setText(state == GameState.PAUSED ? "继续游戏" : "暂停游戏");
        soundButton.setText(audio.getStatus());
        if(showingMenu){refreshMenuStatus();}
        resultButton.setText(model.isSurvival()?"再挑战一次生存":model.getLevel().next() == null ? "重新冒险"
                : model.getLevel().next().isNight()?"进入 "+model.getLevel().next().getName()+" · 夜间":"进入第"+new String[]{"","一","二","三","四","五","六","七","八"}[model.getLevel().getNumber()+1]+"关");
        resultButton.setVisible(model.isResultInteractive() && !battleMenu.isVisible());
        boolean showSurvivalBoss=model.isSurvival() && resultButton.isVisible();
        if(showSurvivalBoss!=survivalBossButton.isVisible()){
            survivalBossButton.setVisible(showSurvivalBoss);
            layoutBattleControls();
        }
        String speedText = "速度 ×" + model.getSpeedMultiplier();
        if (!speedButton.getText().equals(speedText)) { speedButton.setText(speedText); }
        speedButton.setVisible(state == GameState.INTRO || state == GameState.RUNNING || state == GameState.PAUSED);
        fieldMenuButton.setVisible((state != GameState.WON || model.isResultInteractive())
                && (state != GameState.LOST || model.isLossInteractive()));
        getRootPane().setDefaultButton(showingMenu ? (choosingSurvivalMap?null:menuPanel.getStartButton())
                : resultButton.isVisible() ? resultButton : null);
        AudioManager.Scene battle = model.isPool()?AudioManager.Scene.POOL:model.isNight()?AudioManager.Scene.NIGHT:AudioManager.Scene.BATTLE;
        AudioManager.Scene scene = showingMenu ? (menuPanel.adventureOpening()?AudioManager.Scene.ADVENTURE_OPENING:AudioManager.Scene.MENU)
                : model.isChoosingSeeds()?AudioManager.Scene.CHOOSING : switch (state) {
            case INTRO, RUNNING -> battle;
            case PAUSED -> AudioManager.Scene.PAUSED;
            case WON -> model.isRewardPacketVisible() ? battle
                    : model.isAwardVisible() ? AudioManager.Scene.AWARD : AudioManager.Scene.STOPPED;
            default -> AudioManager.Scene.STOPPED;
        };
        audio.setScene(daveOverlay.active()?AudioManager.Scene.MENU:scene);
        updateJackLoop();
        // 主菜单没有连续动画；悬停、通知与按钮自己请求重绘，不用50Hz重做整块石碑。
        if (!showingMenu) { gamePanel.repaint(); }
    }

    private void refreshMenuStatus(){
        Garden garden = gardenStore.garden();
        String note = garden.battleBonus() > 0 ? "收入 +" + garden.battleBonus() :
                garden.availableBadges() > 0 ? "可领奖" : "按 G 进入";
        menuPanel.setGardenStatus(garden.balance()+" 金币  ·  "+note);
        menuPanel.setAudioText(audio.getStatus());
        menuPanel.setSaveStatus(saves.getStatus());
        menuPanel.setCampaignCompleted(adventureModel.isCampaignCompleted());
        menuPanel.setLevelSelectionUnlocked(adventureModel.isLevelSelectionUnlocked());
        menuPanel.setAdventureLevel(adventureModel.getLevel().getName());
        GameState state=adventureModel.getState();
        menuPanel.setResume(state==GameState.PAUSED || state==GameState.WON || state==GameState.LOST);
        menuPanel.setSurvivalResume(hasSurvivalProgress(survivalModel) || hasSurvivalProgress(poolModel) || hasSurvivalProgress(roofModel));
    }

    private void startBattleTimer(){
        menuStatus.stop();
        frameClock.advance(System.nanoTime(),false);
        timer.start();
    }
    private void updateJackLoop(){
        boolean digging=false;
        if(!showingMenu && model.getState()==GameState.RUNNING){for(var z:model.getZombies()){if(z instanceof pvz.model.DiggerZombie d && d.isAlive() && d.isUnderground() && d.getX()<pvz.model.GameConfig.LAWN_WIDTH){digging=true;break;}}}
        audio.setDiggerLoop(digging);
        if(!showingMenu && model.getState()==GameState.RUNNING){
            for(var zombie:model.getZombies()){
                if(zombie instanceof pvz.model.JackInTheBoxZombie jack && jack.isAlive() && jack.hasBox() && !jack.isOpening()){
                    audio.setJackLoop(true);return;
                }
            }
        }
        audio.setJackLoop(false);
    }

    private void dispatchGameEvents(GameModel current) {
        if ((current.getState()==GameState.WON || current.isSurvivalTransition())
                && BattleRewards.record(gardenStore.garden(),current)) {
            gardenStore.save();
        }
        for (GameEvent event : current.drainEvents()) {
            if(event==GameEvent.STORM_THUNDER){audio.play(AudioManager.Cue.THUNDER);continue;}
            if(event==GameEvent.WIN && current.getPuzzleReward()!=null && !current.getPuzzleReward().collected()){continue;}
            if(event==GameEvent.PUZZLE_PICKUP){
                var reward=current.getPuzzleReward();
                if(reward.isNote() || reward.isPlant()){audio.play(AudioManager.Cue.AWARD_SEED);audio.play(AudioManager.Cue.AWARD_TAP);}
                else{audio.play(reward.goldCoins()?AudioManager.Cue.BOWLING_COIN:AudioManager.Cue.AWARD_GEM);}
                continue;
            }
            if(event==GameEvent.VASE_BREAK){audio.play(AudioManager.Cue.BONK);audio.play(AudioManager.Cue.VASE_BREAK);continue;}
            if(event==GameEvent.GARLIC_DISGUST){audio.playGarlicDisgust();continue;}
            if(event==GameEvent.BUNGEE_SCREAM){audio.playBungeeScream();continue;}
            if(event==GameEvent.SQUASH_HMM){audio.playSquashHmm();continue;}
            if(event==GameEvent.DIGGER_RISE){audio.play(AudioManager.Cue.MINE_ARM);audio.play(AudioManager.Cue.WAKEUP);continue;}
            if(event==GameEvent.PUFF_SHOOT){audio.playCombat(AudioManager.Cue.SHOOT);audio.playCombat(AudioManager.Cue.PUFF);continue;}
            if(event==GameEvent.HYPNOTIZE){audio.play(AudioManager.Cue.BUNGEE_GRAB);audio.play(AudioManager.Cue.MIND_CONTROLLED);continue;}
            if (event == GameEvent.GROAN) { audio.playGroan();continue; }
            if(event==GameEvent.VEHICLE_HIT){audio.playVehicleHit();continue;}
            if(event==GameEvent.ICE_SHOOT){audio.playCombat(AudioManager.Cue.SHOOT);}
            if (event == GameEvent.EXPLOSION) { audio.playCombat(AudioManager.Cue.EXPLOSION);audio.playCombat(AudioManager.Cue.JUICY);continue; }
            AudioManager.Cue cue = switch (event) {
                case STORM_THUNDER -> AudioManager.Cue.THUNDER;
                case PUZZLE_LIGHT -> AudioManager.Cue.AWARD_LIGHT;
                case PUZZLE_PICKUP -> throw new IllegalStateException("领奖声已按奖励种类播放");
                case VASE_BREAK -> throw new IllegalStateException("砸罐子已同时播放原版敲击和破碎声");
                case VASE_SWING -> AudioManager.Cue.VASE_SWING;
                case BOSS_ENTRY_STEP -> AudioManager.Cue.GARG_THUMP;
                case BOSS_HYDRAULIC -> AudioManager.Cue.BOSS_HYDRAULIC;
                case BOSS_BALL -> AudioManager.Cue.BOSS_BALL;
                case BOSS_RV -> AudioManager.Cue.BOSS_RV;
                case BOSS_DEATH -> AudioManager.Cue.BOSS_DEATH;
                case DOLPHIN_APPEAR -> AudioManager.Cue.DOLPHIN_APPEAR;
                case DOLPHIN_JUMP -> AudioManager.Cue.DOLPHIN_JUMP;
                case VAULT_BLOCK -> AudioManager.Cue.BONK;
                case POGO_BOUNCE -> AudioManager.Cue.POGO_BOUNCE;
                case UMBRELLA_OPEN -> AudioManager.Cue.UMBRELLA_OPEN;
                case SQUASH_HMM -> AudioManager.Cue.SQUASH_HMM;
                case SQUASH_THUMP -> AudioManager.Cue.SQUASH_THUMP;
                case BASKETBALL_THROW -> AudioManager.Cue.BASKETBALL;
                case BASKETBALL_HIT -> AudioManager.Cue.HIT;
                case BUNGEE_SCREAM -> AudioManager.Cue.BUNGEE1;
                case BUNGEE_GRAB -> AudioManager.Cue.BUNGEE_GRAB;
                case BUNGEE_BOUNCE -> AudioManager.Cue.BUNGEE_BOUNCE;
                case LADDER_PLACE -> AudioManager.Cue.LADDER_PLACE;
                case MAGNET_PULL -> AudioManager.Cue.MAGNET_PULL;
                case COLUMN_SIREN -> AudioManager.Cue.COLUMN_SIREN;
                case BALLOON_POP -> AudioManager.Cue.BALLOON_POP;
                case DIGGER_RISE -> AudioManager.Cue.MINE_ARM;
                case PLANT -> AudioManager.Cue.PLANT;
                case PLANT_WATER -> AudioManager.Cue.PLANT_WATER;
                case ZOMBIE_SPLASH -> AudioManager.Cue.ZOMBIE_SPLASH;
                case POOL_CLEANER -> AudioManager.Cue.POOL_CLEANER;
                case PUFF_SHOOT -> throw new IllegalStateException("小喷菇已同时播放吐射与孢子声音");
                case SHROOM_GROW -> AudioManager.Cue.SHROOM_GROW;
                case FUME_SHOOT -> AudioManager.Cue.FUME;
                case IMITATER_MORPH -> AudioManager.Cue.PLANT;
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
                case TIRE_POP -> AudioManager.Cue.TIRE_POP;
                case PLANTERN -> AudioManager.Cue.PLANTERN;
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
                case GARLIC_DISGUST -> throw new IllegalStateException("大蒜嫌弃声已选择原声变体");
                case PLANT_EATEN -> AudioManager.Cue.SWALLOW;
                case ARMOR_BREAK -> AudioManager.Cue.ARMOR_BREAK;
                case HUGE_WAVE -> AudioManager.Cue.HUGE_WAVE;
                case FINAL_WAVE -> AudioManager.Cue.FINAL_WAVE;
                case SHOVEL -> AudioManager.Cue.SHOVEL;
                case SHOVEL_PICK -> AudioManager.Cue.SHOVEL_PICK;
                // UNLOCK 表示奖励页已揭晓；refresh 已切换到独立的领奖音乐场景。
                case HYPNOTIZE -> throw new IllegalStateException("魅惑已同时播放原版吞食与倒戈声音");
                case BLOVER -> AudioManager.Cue.BLOVER;
                case KELP_GRAB -> AudioManager.Cue.BUNGEE_GRAB;
                case KELP_SPLASH -> AudioManager.Cue.ZOMBIE_SPLASH;
                case UNLOCK -> null;
                case MOWER -> AudioManager.Cue.MOWER;
                case GROAN -> throw new IllegalStateException("嘶吼已单独随机选择");
                case WIN -> AudioManager.Cue.WIN;
                case LOSE -> AudioManager.Cue.LOSE;
                case READY -> AudioManager.Cue.READY;
                case BOMB_ARM -> AudioManager.Cue.BOMB_ARM;
                case DOOM_EXPLOSION -> AudioManager.Cue.DOOM_EXPLOSION;
                case JALAPENO_FIRE -> { audio.playCombat(AudioManager.Cue.JUICY); yield AudioManager.Cue.JALAPENO_FIRE; }
                case DEFEAT -> AudioManager.Cue.DEFEAT;
                case BRAIN_BITE -> AudioManager.Cue.BRAIN_BITE;
                case MINE_ARM -> AudioManager.Cue.MINE_ARM;
                case MINE_EXPLOSION -> AudioManager.Cue.MINE_EXPLOSION;
                case POLE_VAULT -> AudioManager.Cue.POLE_VAULT;
                case EXPLOSION -> throw new IllegalStateException("爆炸已同时播放两种原版音效");
            };
            // 博士过场还未开始战斗背景音乐，脚步需要在此时直接播放。
            if(event==GameEvent.BOSS_ENTRY_STEP){audio.play(cue);}
            else if(cue!=null){audio.playCombat(cue);}
        }
    }

    private void selectNumber(int index) {
        if (inGarden()) { gardenPanel.shortcut(index); return; }
        if (playingIZombie) { iZombiePanel.select(index); return; }
        if (playingLawn && index == 2) { lawnPanel.selectShovel(); return; }
        if (!gamePanel.isVisible() && !playingRoofSurvival) { return; }
        if (model.isChoosingSeeds()) {
            if (BattleKeys.ACTIVE == BattleKeys.SLOTS) { gamePanel.placeHoveredSeed(index); }
            if (playingRoofSurvival) { columnPanel.repaint(); }
            return;
        }
        int slot = BattleKeys.ACTIVE.slot(model, index);
        if (slot == BattleKeys.SHOVEL) { selectShovel(); }
        else if (slot >= 0) {
            if (playingRoofSurvival) { columnPanel.selectBankSlot(slot); }
            else { gamePanel.selectBankSlot(slot); }
        }
    }

    private void selectShovel() {
        if (playingColumn) { columnPanel.selectShovel(); }
        else if (playingLawn) { lawnPanel.selectShovel(); }
        else if (playingVase) { vasePanel.selectShovel(); }
        else if (gamePanel.isVisible()) { gamePanel.selectShovel(); }
    }

    private void bindKey(String key, String actionName, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), actionName);
        getRootPane().getActionMap().put(actionName, new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent event) {
                if (getGlassPane() instanceof BattleMenu.RestartPrompt prompt) {
                    if (key.equals("ESCAPE") || key.equals("ENTER")) { prompt.cancel(); }
                    return;
                }
                if(daveOverlay.active() && !key.equals("F11") && !key.equals("F1") && !key.equals("alt ENTER") && !key.equals("M")){
                    if(key.equals("ESCAPE")){daveOverlay.skip();}else if(key.equals("SPACE") || key.equals("ENTER")){daveOverlay.next();}
                    return;
                }
                action.run();
            }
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
            cards.show(screens,"battle");showLevelDave();refresh();startBattleTimer();audio.play(AudioManager.Cue.CLICK);saveProgress();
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
        if(daveOverlay!=null){daveOverlay.suspend();}
        if (timer != null) { timer.stop(); }
        if(menuStatus!=null){menuStatus.stop();}
        if(menuPanel!=null){menuPanel.stopAnimation();}
        if(gardenPanel!=null){gardenPanel.stop();}
        if(bowlingPanel!=null){bowlingPanel.stop();}
        if(vasePanel!=null){vasePanel.stop();}
        if(lawnPanel!=null){lawnPanel.stop();}
        if(iZombiePanel!=null){iZombiePanel.stop();}
        if(columnPanel!=null){columnPanel.stop();}
        if(credits!=null){credits.stop();}
        if(activated){saveProgress();}
        gardenStore.close();
        saves.close();survivalSaves.close();poolSaves.close();roofSaves.close();
        if (audio != null) { audio.close(); }
        super.dispose();
    }
    private GameSaveStore storeFor(GameModel owner){return owner.isSurvival() && owner.isRoof()?roofSaves:owner.isPool()?poolSaves:owner.isSurvival()?survivalSaves:saves;}
    private void saveProgress() { autosaveTime=0;storeFor(model).save(model,audio.isMuted()); }
    private void saveDaveProgress(GameModel owner){if(owner.getLawnChallenge()==null){storeFor(owner).save(owner,audio.isMuted());}}
    private void showLevelDave(){
        DaveDialogue.Scene scene=DaveDialogue.levelScene(model);if(scene!=null){showDave(model,scene);}
    }
    private void showDave(GameModel owner,DaveDialogue.Scene scene){
        if(!daveOverlay.open(owner,scene,()->{
            if(playingVase){vasePanel.setStorySuspended(false);}
            else if(playingBowling){bowlingPanel.setStorySuspended(false);}
            else if(playingColumn){columnPanel.setStorySuspended(false);}
            else if(playingLawn){lawnPanel.setStorySuspended(false);}
            else{frameClock.advance(System.nanoTime(),false);refresh();startBattleTimer();}
        })){return;}
        if(playingVase){vasePanel.setStorySuspended(true);}
        else if(playingBowling){bowlingPanel.setStorySuspended(true);}
        else if(playingColumn){columnPanel.setStorySuspended(true);}
        else if(playingLawn){lawnPanel.setStorySuspended(true);}
        frameClock.advance(System.nanoTime(),false);
    }
}

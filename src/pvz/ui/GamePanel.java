package pvz.ui;

import java.awt.BasicStroke;
import java.awt.AlphaComposite;
import pvz.model.PlantType;
import pvz.model.BobsledZombie;
import pvz.model.BungeeZombie;
import pvz.model.CobCannon;
import pvz.model.ConeheadZombie;
import pvz.model.FlagZombie;
import pvz.model.FumePlant;
import pvz.model.IceShroom;
import pvz.model.Pumpkin;
import pvz.model.RedEyeGargantuarZombie;
import pvz.model.VisualEffect;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GradientPaint;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import pvz.model.GameConfig;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.Peashooter;
import pvz.model.Plant;
import pvz.model.PlantPlacement;
import pvz.model.PoleVaultingZombie;
import pvz.model.Projectile;
import pvz.model.Sun;
import pvz.model.WaveManager;
import pvz.model.Zombie;

/** 优先使用项目内素材；素材缺失时使用 Java2D 绘图，仍可独立运行。 */
public final class GamePanel extends JPanel {
    private final java.util.ArrayList<Zombie> visibleZombies=new java.util.ArrayList<>();
    private final java.util.ArrayList<Zombie> visiblePreviewZombies=new java.util.ArrayList<>();
    @SuppressWarnings("serial") private final BattleRenderOrder renderOrder=new BattleRenderOrder();
    private static final BufferedImage ZOMBIE_SHADOW=makeZombieShadow();
    private static final BufferedImage[][] ZOMBIE_HEALTH=makeHealthBars(42);
    private static final BufferedImage[][] PLANT_HEALTH=makeHealthBars(46);
    private final transient BattleSurface battleSurface=new BattleSurface(WIDTH,HEIGHT);
    private double renderFraction=1;
    void setRenderFraction(double fraction){renderFraction=fraction;}
    @SuppressWarnings("serial") private final java.util.WeakHashMap<Projectile,Integer> shotHeights=new java.util.WeakHashMap<>();
    private static final long serialVersionUID = 1L;
    public static final int WIDTH = PlantPlacement.VIEW_WIDTH;
    public static final int HEIGHT = 680;
    public static final int LAWN_X = PlantPlacement.LAWN_VIEW_LEFT;
    // 卡槽放大后向下留出角色头顶空间，草坪底边仍保持在同一位置。
    public static final int LAWN_Y = 176;
    public static final double FIELD_SCALE_X = PlantPlacement.LAWN_VIEW_SCALE_X, FIELD_SCALE_Y = 1.135;
    public static final int CARD_X = 98;
    public static final int CARD_Y = 5;
    public static final int CARD_SPACING = 74;
    public static final int CARD_WIDTH = 58;
    public static final int CARD_HEIGHT = 80;
    public static final int BANK_HEIGHT = 90;
    static final int FIRE_CORE_SIZE=24;
    public static final int SHOVEL_X = 836, SHOVEL_Y = 5;
    public static final int SHOVEL_WIDTH = 64, SHOVEL_HEIGHT = 79;
    private static final Color INK = new Color(39, 65, 45);
    private static final RenderingHints.Key SCENE=new RenderingHints.Key(0x50565a){@Override public boolean isCompatibleValue(Object value){return value instanceof GameModel;}};
    /** 共用画笔读取当前场景，不能把大厅上一次玩的泳池比例带进屋顶小游戏。 */
    static void renderScene(Graphics2D g,GameModel scene){g.setRenderingHint(SCENE,scene);}
    private GameModel renderModel(Graphics2D g){return g.getRenderingHint(SCENE) instanceof GameModel scene?scene:model;}
    private static final Color MUTED = new Color(105, 122, 102);
    @SuppressWarnings("serial")
    private GameModel model;
    @SuppressWarnings("serial")
    private final GameAssets assets;
    @SuppressWarnings("serial") private final ExplosionArt explosionArt;
    @SuppressWarnings("serial") private final DeathArt deathArt;
    @SuppressWarnings("serial") private final SeedBankArt seedBankArt;
    @SuppressWarnings("serial") private final SeedChooserArt seedChooserArt;
    @SuppressWarnings("serial") private final JackExplosionArt jackExplosionArt;
    @SuppressWarnings("serial") private final PuzzleRewardArt puzzleRewardArt;
    @SuppressWarnings("serial") private final LawnBackdrop dayBackdrop,nightBackdrop,poolBackdrop,stormBackdrop;
    @SuppressWarnings("serial") private final StormArt stormArt;
    @SuppressWarnings("serial") private final PlantingArt plantingArt;
    PuzzleRewardArt puzzleRewardArt(){return puzzleRewardArt;}
    @SuppressWarnings("serial") private Runnable onSeedPick=()->{};
    @SuppressWarnings("serial") private Runnable onSeedStart=()->{};
    @SuppressWarnings("serial")
    private final Runnable onSelect;
    private final transient BattleHud hud = new BattleHud();
    private boolean selected;
    private boolean shovelSelected;
    private int pointerX, pointerY;
    private boolean pointerInView;
    private PlantType selectedType = PlantType.PEASHOOTER;
    private int hoverRow = -1;
    private int hoverCol = -1;
    private pvz.model.CobCannon aimedCannon;
    private final Rectangle[] cannonFootprints=new Rectangle[3];
    private double aimX,aimY;
    private transient java.awt.image.BufferedImage scenery;
    private transient java.awt.image.BufferedImage deviceScenery;
    private double sceneryScaleX,sceneryScaleY;
    private boolean sceneryDirty=true;
    private boolean imitaterChooserOpen;
    private transient IZombieArt iZombieArt;
    private IZombieArt iZombieArt(){if(iZombieArt==null){iZombieArt=new IZombieArt(assets);}return iZombieArt;}
    private int sceneryPan=Integer.MIN_VALUE;
    private pvz.model.LevelConfig sceneryLevel;

    public GamePanel(GameModel model) {
        this(model, new GameAssets(), () -> { });
    }

    /** 准备纯 Java2D 素材，可在工作线程完成。真正的 Swing 面板仍在事件线程创建。 */
    static final class Art {
        final ExplosionArt explosion;
        final DeathArt death;
        final SeedBankArt seedBank;
        final SeedChooserArt seedChooser;
        final JackExplosionArt jackExplosion;
        final PuzzleRewardArt puzzleReward;
        final LawnBackdrop dayBackdrop,nightBackdrop,poolBackdrop,stormBackdrop;
        final StormArt storm;
        final PlantingArt planting;

        Art(GameAssets assets) {
            explosion=new ExplosionArt(assets);
            death=new DeathArt(assets);
            seedBank=new SeedBankArt(assets);
            seedChooser=new SeedChooserArt(assets,seedBank);
            jackExplosion=new JackExplosionArt(assets);
            puzzleReward=new PuzzleRewardArt(assets,seedBank);
            dayBackdrop=new LawnBackdrop(assets.image(GameAssets.Key.LAWN));
            nightBackdrop=new LawnBackdrop(assets.image(GameAssets.Key.NIGHT_LAWN));
            poolBackdrop=new LawnBackdrop(assets.pool.backdrop(),true);
            stormBackdrop=new LawnBackdrop(assets.pool.nightBackdrop(),true);storm=new StormArt(assets);
            planting=new PlantingArt(assets);
        }
        void prepareLawnView(int pixelWidth,int pixelHeight){
            double sx=pixelWidth/(double)WIDTH,sy=pixelHeight/(double)HEIGHT;
            dayBackdrop.prepare(sx,sy);nightBackdrop.prepare(sx,sy);poolBackdrop.prepare(sx,sy);
            stormBackdrop.prepare(sx,sy);
        }
    }

    GamePanel(GameModel model, GameAssets assets, Runnable onSelect) {
        this(model,assets,onSelect,new Art(assets));
    }

    GamePanel(GameModel model, GameAssets assets, Runnable onSelect, Art art) {
        this.model = model;
        this.assets = assets;
        explosionArt=art.explosion;
        deathArt=art.death;
        seedBankArt=art.seedBank;
        seedChooserArt=art.seedChooser;
        jackExplosionArt=art.jackExplosion;
        puzzleRewardArt=art.puzzleReward;
        dayBackdrop=art.dayBackdrop;nightBackdrop=art.nightBackdrop;poolBackdrop=art.poolBackdrop;
        stormBackdrop=art.stormBackdrop;stormArt=art.storm;
        plantingArt=art.planting;
        this.onSelect = onSelect;
        setLayout(null);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(236, 241, 225));
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) { updatePointer(event);handleClick(event); }
            @Override public void mouseEntered(MouseEvent event) { updatePointer(event); }
            @Override public void mouseDragged(MouseEvent event) { updatePointer(event); }
            @Override public void mouseMoved(MouseEvent event) { updatePointer(event); }
            private void updatePointer(MouseEvent event) {
                // 面板会在草坪、夜间和六排泳池之间复用。不能捕获构造时的旧model参数。
                GameModel current=GamePanel.this.model;
                int viewX = logicalX(event.getX());
                int viewY = logicalY(event.getY());
                pointerX=viewX;pointerY=viewY;
                pointerInView=contains(event.getPoint());
                seedChooserArt.setHover(current.isChoosingSeeds()?SeedChooserArt.cardAt(current,viewX,viewY):null);
                seedChooserArt.setStartHovered(current.isChoosingSeeds() && SeedChooserArt.START.contains(viewX,viewY));
                int x = (int) Math.floor((viewX - fieldLeft() - getCameraPan()) / fieldScaleX());
                int y = (int) Math.floor((viewY - fieldTop()) / fieldScaleY());
                boolean inside = insideLawn(x, y) && current.isRowActive(y / GameConfig.CELL_HEIGHT);
                hoverRow = inside ? y / GameConfig.CELL_HEIGHT : -1;
                hoverCol = inside ? x / GameConfig.CELL_WIDTH : -1;
                aimX=x;aimY=y;
                boolean puzzlePrize=current.getPuzzleReward()!=null && !current.getPuzzleReward().collected()
                        && puzzleRewardArt.bounds(current.getPuzzleReward(),PuzzleRewardArt.origin(current),WIDTH,HEIGHT).contains(viewX,viewY);
                setCursor(Cursor.getPredefinedCursor(puzzlePrize || current.isRewardPacketVisible() && rewardBounds().contains(viewX, viewY)
                        || inside || insideCard(viewX, viewY) || insideShovel(viewX, viewY)
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                repaint();
            }
            @Override public void mouseExited(MouseEvent event) {
                pointerInView=false;
                seedChooserArt.setHover(null);
                seedChooserArt.setStartHovered(false);
                hoverRow = -1;
                hoverCol = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void selectPeashooter() { selectPlant(PlantType.PEASHOOTER); }
    public void selectSunflower() { selectPlant(model.isNight() && model.isPlantAvailable(PlantType.SUN_SHROOM)?PlantType.SUN_SHROOM:PlantType.SUNFLOWER); }
    public void selectCherryBomb() { selectPlant(PlantType.CHERRY_BOMB); }
    public void selectPotatoMine() { selectPlant(PlantType.POTATO_MINE); }
    public void selectWallNut(){selectPlant(PlantType.WALL_NUT);}
    public void selectSnowPea(){selectPlant(PlantType.SNOW_PEA);}
    public void selectChomper(){selectPlant(PlantType.CHOMPER);}
    public void selectRepeater(){selectPlant(PlantType.REPEATER);}
    void selectBankSlot(int index) {
        var bank = model.getBankPlants();
        if (index >= 0 && index < bank.size()) { selectPlant(bank.get(index)); }
    }
    public void selectShovel() {
        if (model.getState() != GameState.RUNNING || model.isSurvivalTransition()) { return; }
        if (model.getLawnChallenge() != null) { model.getLawnChallenge().cancel(); }
        if (model.getVaseChallenge() != null) { model.getVaseChallenge().cancel(); }
        hud.clear();
        shovelSelected = !shovelSelected;selected = false;aimedCannon=null;
        if (shovelSelected) { model.pickShovel(); }
        repaint();
    }
    public boolean isShovelSelected() { return shovelSelected; }
    @SuppressWarnings("serial") private LawnConveyorArt lawnConveyorArt;
    void setLawnConveyor(BowlingArt conveyor){lawnConveyorArt=new LawnConveyorArt(conveyor,seedBankArt);}
    private LawnConveyorArt lawnConveyorArt(){
        if(lawnConveyorArt==null){setLawnConveyor(new BowlingArt(assets));}return lawnConveyorArt;
    }
    boolean dismissImitaterChooser(){if(!imitaterChooserOpen){return false;}imitaterChooserOpen=false;onSelect.run();repaint();return true;}
    void setModel(GameModel value) {
        model = value;
        shotHeights.clear();
        sceneryPan = Integer.MIN_VALUE;
        resetBattleInput();
    }
    private void resetBattleInput() {
        pointerInView = false;
        seedChooserArt.reset();
        clearSelection();
    }
    void afterBattleStep(int previousDay) {
        if (previousDay != model.getSurvivalRound()) { resetBattleInput(); }
        else if (model.isSurvivalTransition()) { clearSelection(); }
        else if (aimedCannon != null && !model.canAimCobCannon(aimedCannon)) { aimedCannon = null; }
    }
    void setSeedActions(Runnable pick,Runnable start){onSeedPick=pick;onSeedStart=start;}
    void selectPlant(PlantType type) {
        if (model.isConveyor() || model.getVaseChallenge() != null || model.isSurvivalTransition()
                || model.getState() != GameState.RUNNING || !model.isPlantAvailable(type)) { return; }
        if (model.getPlantCooldown(type) > 0 || model.getSunshine() < model.getPlantCost(type)) {
            hud.unavailable(type);
            repaint();
            return;
        }
        hud.clear();
        selected = !selected || selectedType != type;
        selectedType = type;
        aimedCannon=null;
        shovelSelected = false;
        onSelect.run();
        repaint();
    }
    public void clearSelection() { hud.clear();imitaterChooserOpen=false; selected = false; shovelSelected = false; aimedCannon=null;selectedType = PlantType.PEASHOOTER; hoverRow = -1; hoverCol = -1; }
    public boolean isPlantSelected(){return selected;}
    PlantType selectedPlant(){return selectedType;}
    /** 屋顶已换算到工具栏坐标，避免经过不可见战场二次缩放。 */
    void seedClick(int x, int y) {
        if (model.isChoosingSeeds()) { chooseSeed(x, y); }
        else if (insideShovel(x, y)) { selectShovel(); }
        else { selectBankSlot(slotAt(x, y)); }
    }

    private void chooseSeed(int x, int y) {
        if (imitaterChooserOpen) {
            PlantType target = ImitaterChooserArt.cardAt(model, x, y);
            if (target != null && model.chooseImitater(target)) {
                imitaterChooserOpen = false;
                seedBankArt.refreshImitater(model);
                seedChooserArt.animate(model, PlantType.IMITATER, -1);
                onSeedPick.run();
            } else if (ImitaterChooserArt.CLOSE.contains(x, y)) { dismissImitaterChooser(); }
        } else if (SeedChooserArt.START.contains(x, y)) {
            confirmSeeds();
        } else {
            PlantType type = cardAt(x, y);
            if (type == null) { type = SeedChooserArt.cardAt(model, x, y); }
            if (type != null) { toggleSeed(type); }
        }
        repaint();
    }

    private void toggleSeed(PlantType type) {
        int previous = model.getBankPlants().indexOf(type);
        if (type == PlantType.IMITATER && previous < 0 && model.getBankPlants().size() < model.getRequiredSeedCount()) {
            imitaterChooserOpen = true;
            onSelect.run();
        } else if (model.toggleSeed(type)) {
            seedChooserArt.animate(model, type, previous);
            onSeedPick.run();
        }
    }

    void placeHoveredSeed(int slot) {
        if (!model.isChoosingSeeds() || imitaterChooserOpen || slot < 0) { return; }
        PlantType type = seedChooserArt.hoveredCard();
        if (type == null) { return; }
        var bank = model.getBankPlants();
        PlantType displaced = slot < bank.size() ? bank.get(slot) : null;
        int previous = bank.indexOf(type);
        if (!model.placeSeedInSlot(type, slot)) { return; }
        if (displaced != null) { seedChooserArt.animate(model, displaced, slot); }
        seedChooserArt.animate(model, type, previous);
        onSeedPick.run();
        repaint();
    }

    void undoSeed() {
        if (!model.isChoosingSeeds() || dismissImitaterChooser()) { return; }
        var bank = model.getBankPlants();
        if (!bank.isEmpty()) { toggleSeed(bank.get(bank.size() - 1)); repaint(); }
    }

    void confirmSeeds() {
        if (model.isChoosingSeeds() && !imitaterChooserOpen && model.confirmSeeds()) {
            clearSelection();
            onSeedStart.run();
            repaint();
        }
    }

    void seedHover(int x,int y){seedChooserArt.setHover(SeedChooserArt.cardAt(model,x,y));seedChooserArt.setStartHovered(SeedChooserArt.START.contains(x,y));}
    void drawRoofBank(Graphics2D g) {
        seedChooserArt.update(model);
        drawDashboard(g);
    }
    boolean isSeedSelectionAnimating(){return model.isChoosingSeeds() && seedChooserArt.isAnimating(model);}
    boolean drawConveyorPacket(Graphics2D g,PlantType type,int x,int y,int width,int height){return seedBankArt.drawConveyorPacket(g,type,x,y,width,height);}
    void drawRoofChooser(Graphics2D g){seedChooserArt.draw(g,model);if(imitaterChooserOpen){ImitaterChooserArt.draw(g,model,seedBankArt);}}
    public static int lawnViewX(double x) { return LAWN_X + (int) Math.round(x * FIELD_SCALE_X); }
    public static int lawnViewY(double y) { return LAWN_Y + (int) Math.round(y * FIELD_SCALE_Y); }
    private int fieldLeft(){return model.isPool()?PoolArt.FIELD_LEFT:LAWN_X;}
    private int fieldTop(){return model.isPool()?PoolArt.FIELD_TOP:LAWN_Y;}
    private double fieldScaleX(){return model.isPool()?PlantPlacement.POOL_VIEW_SCALE_X:FIELD_SCALE_X;}
    private double fieldScaleY(){return model.isPool()?PoolArt.FIELD_SCALE:FIELD_SCALE_Y;}
    int fieldViewX(double x){return fieldLeft()+(int)Math.round(x*fieldScaleX());}
    int fieldViewY(double y){return fieldTop()+(int)Math.round(y*fieldScaleY());}
    /** 越过草坪后逐渐展示房屋入口；顶部工具条保持固定，输入同步换算。 */
    int getHousePan() {
        if(model.getIZombieChallenge()!=null){return 0;}
        double leftmost=0;
        for(Zombie zombie:model.getZombies()){if(zombie.isEnemy()){leftmost=Math.min(leftmost,zombie.getX());}}
        return (int) Math.round(220 * Math.max(0, Math.min(1, leftmost / GameConfig.HOUSE_ENTRY_X)));
    }
    private int getCameraPan() { return model.isIntroPhase() ? (int) Math.round(model.getIntroPan()) : getHousePan(); }
    private int logicalX(int x) { return (int) (x * (double) WIDTH / Math.max(1, getWidth())); }
    private int logicalY(int y) { return (int) (y * (double) HEIGHT / Math.max(1, getHeight())); }

    private boolean insideCard(int x, int y) { return cardAt(x, y) != null; }
    static int slotAt(int x, int y) {
        int offset = x - CARD_X;
        if (offset < 0 || offset >= GameModel.SEED_CAPACITY * CARD_SPACING || offset % CARD_SPACING >= CARD_WIDTH
                || y < CARD_Y || y >= CARD_Y + CARD_HEIGHT) { return -1; }
        return offset / CARD_SPACING;
    }

    private PlantType cardAt(int x, int y) {
        int index = slotAt(x, y);
        if (index < 0) { return null; }
        var bank = model.getBankPlants();
        return index < bank.size() ? bank.get(index) : null;
    }

    private boolean insideLawn(double x, double y) {
        return x >= 0 && x < GameConfig.LAWN_WIDTH && y >= 0 && y < model.getBoardHeight();
    }
    private boolean insideShovel(int x, int y) { return x >= SHOVEL_X && x < SHOVEL_X + SHOVEL_WIDTH && y >= SHOVEL_Y && y < SHOVEL_Y + SHOVEL_HEIGHT; }

    private void handleClick(MouseEvent event) {
        if(model.getState()==GameState.WON && model.getPuzzleReward()!=null){
            var reward=model.getPuzzleReward();
            if(event.getButton()==MouseEvent.BUTTON1 && !reward.collected() && puzzleRewardArt.bounds(reward,PuzzleRewardArt.origin(model),WIDTH,HEIGHT).contains(logicalX(event.getX()),logicalY(event.getY()))){
                if(model.collectPuzzleReward()){onSelect.run();clearSelection();}
            }
            repaint();return;
        }
        if(model.getIZombieChallenge()!=null){
            var challenge=model.getIZombieChallenge();if(event.getButton()==MouseEvent.BUTTON3){challenge.cancel();repaint();return;}if(event.getButton()!=MouseEvent.BUTTON1){return;}
            if(model.getState()!=GameState.RUNNING){return;}
            int vx=logicalX(event.getX()),vy=logicalY(event.getY());double x=(vx-fieldLeft())/fieldScaleX(),y=(vy-fieldTop())/fieldScaleY();
            if(model.collectSun(x,y)){repaint();return;}for(var card:challenge.cards()){if(IZombieArt.card(card.ordinal()).contains(vx,vy)){if(challenge.select(card,model)){onSelect.run();}repaint();return;}}
            if(insideLawn(x,y)){challenge.deploy(model,(int)y/GameConfig.CELL_HEIGHT,(int)x/GameConfig.CELL_WIDTH);}repaint();return;
        }
        pointerX=logicalX(event.getX());pointerY=logicalY(event.getY());pointerInView=contains(event.getPoint());
        if(model.getLawnChallenge()!=null){handleLawnClick(event);return;}
        if(model.getVaseChallenge()!=null){handleVaseClick(event);return;}
        if (event.getButton() == MouseEvent.BUTTON3) { imitaterChooserOpen=false;clearSelection();repaint();return; }
        if (event.getButton() != MouseEvent.BUTTON1) { return; }
        int viewX = logicalX(event.getX());
        int viewY = logicalY(event.getY());
        if (model.isChoosingSeeds()) { chooseSeed(viewX, viewY); return; }
        if (model.isRewardPacketVisible() && rewardBounds().contains(viewX, viewY)) {
            model.collectRewardPacket();clearSelection();repaint();return;
        }
        if (model.getState() != GameState.RUNNING || model.isSurvivalTransition()) { return; }
        if (aimedCannon != null && !model.canAimCobCannon(aimedCannon)) { aimedCannon = null; }
        double x = (viewX - fieldLeft() - getCameraPan()) / fieldScaleX();
        double y = (viewY - fieldTop()) / fieldScaleY();
        if (insideShovel(viewX, viewY)) { selectShovel();return; }
        if (shovelSelected && insideLawn(x, y)) {
            int row=(int)y/GameConfig.CELL_HEIGHT,col=(int)x/GameConfig.CELL_WIDTH;
            int centerX=model.plantVisualX(PlantType.PUMPKIN,row,col);
            int plantY=plantDrawY(PlantType.PUMPKIN,row,col);
            double shellDistance=Math.hypot(x-centerX+6,y-plantY-14);
            boolean selectShell=y>=plantY+3 && shellDistance>=25 && shellDistance<=50;
            if (model.shovel(row,col,selectShell)) { shovelSelected = false; }
            repaint();return;
        }
        if(aimedCannon!=null && viewY>=BANK_HEIGHT && viewY<HEIGHT){
            // 准心可以落在第一排头顶、右侧道路等可见战场区域，边缘落点夹回模型范围。
            double targetX=Math.max(0,Math.min(GameConfig.LAWN_WIDTH-.01,x)),targetY=Math.max(0,Math.min(model.getBoardHeight()-.01,y));
            if(model.fireCobCannon(aimedCannon,targetX,targetY)){aimedCannon=null;onSelect.run();}repaint();return;
        }
        if (model.collectSun(x, y)) { repaint(); return; }
        PlantType card = cardAt(viewX, viewY);
        if (card != null) { selectPlant(card); return; }
        pvz.model.CobCannon cannon=selected || shovelSelected?null:readyCannonAt(model,x,y);
        if(cannon!=null){
            aimedCannon=cannon;aimX=x;aimY=y;onSelect.run();repaint();return;
        }
        if (selected && insideLawn(x, y)) {
            boolean placed=model.plant(selectedType, (int) y / GameConfig.CELL_HEIGHT, (int) x / GameConfig.CELL_WIDTH);
            if(placed){selected=false;}
            if(placed && selectedType==PlantType.CHERRY_BOMB) {
                selected=false;
                // 按下就显示已部署的炸弹，不等下一次20ms定时刷新。
                repaint();if(isShowing()){paintImmediately(0,0,getWidth(),getHeight());}return;
            }
        }
        repaint();
    }
    private void handleLawnClick(MouseEvent event){
        var challenge=model.getLawnChallenge();
        if(event.getButton()==MouseEvent.BUTTON3){challenge.cancel();clearSelection();repaint();return;}
        if(event.getButton()!=MouseEvent.BUTTON1){return;}
        int vx=logicalX(event.getX()),vy=logicalY(event.getY());
        if(model.getState()!=GameState.RUNNING){return;}
        double x=(vx-fieldLeft())/fieldScaleX(),y=(vy-fieldTop())/fieldScaleY();
        if(insideShovel(vx,vy)){selectShovel();}
        else if(challenge.pick(LawnConveyorArt.beltX(vx),LawnConveyorArt.beltY(vy))){
            selected=true;selectedType=challenge.selected().type();shovelSelected=false;onSelect.run();
        }else if(insideLawn(x,y)){
            int row=(int)y/GameConfig.CELL_HEIGHT,col=(int)x/GameConfig.CELL_WIDTH;
            if(shovelSelected){if(model.shovel(row,col)){shovelSelected=false;}}
            else if(challenge.selected()!=null && model.plant(challenge.selected().type(),row,col)){selected=false;}
        }
        repaint();
        if(selectedType==PlantType.CHERRY_BOMB && isShowing()){paintImmediately(0,0,getWidth(),getHeight());}
    }

    private void handleVaseClick(MouseEvent event){
        var challenge=model.getVaseChallenge();
        if(event.getButton()==MouseEvent.BUTTON3){challenge.cancel();clearSelection();repaint();return;}
        if(event.getButton()!=MouseEvent.BUTTON1){return;}
        int vx=logicalX(event.getX()),vy=logicalY(event.getY());
        if(model.getState()!=GameState.RUNNING){return;}
        double x=(vx-fieldLeft())/fieldScaleX(),y=(vy-fieldTop())/fieldScaleY();
        if(insideShovel(vx,vy)){selectShovel();}
        else if(shovelSelected){
            var vase=challenge.hit(x,y);boolean used=vase!=null?challenge.open(model,vase.row(),vase.col()):insideLawn(x,y) && model.shovel((int)y/GameConfig.CELL_HEIGHT,(int)x/GameConfig.CELL_WIDTH);
            if(used){shovelSelected=false;}
        }
        else if(challenge.pick(x,y)){selected=true;selectedType=challenge.selected().type();onSelect.run();}
        else if(challenge.selected()==null){var vase=challenge.hit(x,y);if(vase!=null){challenge.open(model,vase.row(),vase.col());}}
        else if(insideLawn(x,y)){
            int row=(int)y/GameConfig.CELL_HEIGHT,col=(int)x/GameConfig.CELL_WIDTH;
            if(challenge.selected()!=null){if(model.plant(challenge.selected().type(),row,col)){clearSelection();}}
            else{challenge.open(model,row,col);}
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        seedChooserArt.update(model);
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        boolean opaqueGiants=BattleSurface.needsOpaqueCompositing(model);
        Graphics2D world=battleSurface.begin(g,opaqueGiants);
        boolean sharpHeader = battleSurface.isBuffered() && !opaqueGiants && model.getIZombieChallenge() == null
                && model.getVaseChallenge() == null && !model.isChoosingSeeds();
        // 留两像素给爆炸震动和非整数缩放接缝。高清卡槽只在最终显示层绘制一次。
        if (sharpHeader) { world.clipRect(0, BANK_HEIGHT - 2, WIDTH, HEIGHT); }
        drawBattleWorld(world, !sharpHeader);
        if (battleSurface.usesLogicalBuffer()) {
            // 高清卡槽和底部提示条会完全覆盖相应区域。保留一行重叠避免非整数缩放留缝。
            int top = sharpHeader ? BANK_HEIGHT - 1 : 0;
            boolean footer = model.getLawnChallenge() == null && model.getVaseChallenge() == null
                    && model.getIZombieChallenge() == null && !model.isResultRevealed();
            Graphics2D visible = (Graphics2D) g.create();
            visible.clipRect(0, top, WIDTH, (footer ? WaveProgressView.TOP + 1 : HEIGHT) - top);
            battleSurface.finish(visible, world);
            visible.dispose();
        } else {
            battleSurface.finish(g,world);
        }
        if(sharpHeader){
            // 只重绘顶部狭条；角色仍在卡槽前面，卡图按屏幕分辨率采样。
            Graphics2D header=(Graphics2D)g.create();header.clipRect(0,0,WIDTH,BANK_HEIGHT);
            drawBattleWorld(header, true);header.dispose();
        }
        if(model.getLawnChallenge()!=null && model.getLawnChallenge().isStormNight()
                && model.getState()!=GameState.INTRO && model.getState()!=GameState.READY && model.getState()!=GameState.WON){
            stormArt.draw(g,model.getLawnChallenge().storm());
            drawDashboard(g);
        }
        // 操作提示按窗口分辨率最后绘制，不随战场缓冲、角色或水池边缘被裁掉。
        drawHoverFeedback(g);
        if(model.getIZombieChallenge()!=null){drawSunPickups(g);iZombieArt().hud(g,model);drawPuzzleReward(g);g.dispose();return;}
        if(model.getLawnChallenge()!=null){
            drawWaveProgress(g);drawWaveNotice(g);drawStateOverlay(g);
            lawnConveyorArt().overlay(g,model,pointerX,pointerY);
            drawPuzzleReward(g);
            drawHeldPlant(g);
            if(shovelSelected && pointerInView && model.getState()==GameState.RUNNING){drawShovelCursor(g,pointerX,pointerY,WIDTH,HEIGHT);}
            g.dispose();return;
        }
        if(model.getVaseChallenge()!=null){
            assets.vaseArt.hud(g,model,seedBankArt,pointerX,pointerY);
            if(model.getState()==GameState.RUNNING){
                assets.drawStretch(GameAssets.Key.SHOVEL_SLOT,g,SHOVEL_X,SHOVEL_Y,SHOVEL_WIDTH,SHOVEL_HEIGHT);drawShovel(g,SHOVEL_X+5,SHOVEL_Y+3,54,68);
                if(shovelSelected && pointerInView){drawShovelCursor(g,pointerX,pointerY,WIDTH,HEIGHT);}
            }
            drawStateOverlay(g);drawPuzzleReward(g);drawHeldPlant(g);g.dispose();return;
        }
        if(model.isChoosingSeeds()){drawDashboard(g);}
        drawVictorySunCollection(g);
        drawSunPickups(g);
        drawWaveNotice(g);
        if (!model.isResultRevealed()) {
            drawBattleHud(g, pointerInView ? pointerX : -1, pointerInView ? pointerY : -1,
                    hoverRow, hoverCol, aimedCannon != null);
            drawWaveProgress(g);
        }
        drawStateOverlay(g);
        drawPuzzleReward(g);
        drawHeldPlant(g);
        if(shovelSelected && pointerInView && model.getState()==GameState.RUNNING){
            // 工具随光标显示，底部石沿与进度栏不参与种植，但仍属于可见游戏区域。
            drawShovelCursor(g,pointerX,pointerY,WIDTH,HEIGHT);
        }
        if(model.isChoosingSeeds()){seedChooserArt.draw(g,model);if(imitaterChooserOpen){ImitaterChooserArt.draw(g,model,seedBankArt);}}
        double flash = model.getVictoryFlash();
        if (flash > 0) { g.setColor(new Color(255, 255, 255, (int) (255 * flash)));g.fillRect(0, 0, WIDTH, HEIGHT); }
        g.dispose();
    }

    /** 战斗工具栏先画、角色后画；顶部高清重绘也复用这个顺序。 */
    private void drawBattleWorld(Graphics2D world, boolean includeBank){
        double explosionAge=1,iceAge=1,doomFlash=0;
        for(VisualEffect effect:model.getEffects()){
            if(effect.getKind()==VisualEffect.Kind.EXPLOSION){explosionAge=Math.min(explosionAge,effect.getAge());}
            if(effect.getKind()==VisualEffect.Kind.ICE_BURST){iceAge=Math.min(iceAge,effect.getAge());}
            if(effect.getKind()==VisualEffect.Kind.EXPLOSION && effect.getPlantType()==PlantType.DOOM_SHROOM){
                doomFlash=Math.max(doomFlash,1-effect.getAge()/.22);
            }
        }
        if (explosionAge < .18) {
            world.setColor(getBackground());world.fillRect(0,0,WIDTH,HEIGHT);
            world.translate(Math.sin(explosionAge * 130) * 2.4 * (1-explosionAge/.18),
                    Math.cos(explosionAge * 105) * 1.5 * (1-explosionAge/.18));
        }
        drawScenery(world);
        if(includeBank && model.getIZombieChallenge()==null && model.getVaseChallenge()==null && !model.isChoosingSeeds()){drawDashboard(world);}
        // 先裁剪战场，再平移到草坪坐标；模型坐标不需要知道界面留了多少边距。
        Graphics2D field = (Graphics2D) world.create();
        field.translate(fieldLeft() + getCameraPan(), fieldTop());
        field.scale(fieldScaleX(),fieldScaleY());
        int right=(int)Math.ceil((WIDTH-fieldLeft()-getCameraPan())/fieldScaleX());
        field.clipRect(-210, -160, Math.max(GameConfig.LAWN_WIDTH+520,right+210), model.getBoardHeight() + 167);
        drawIceTrails(field);
        // 分界线属于地面，必须先于植物、僵尸绘制。
        if(model.getIZombieChallenge()!=null){iZombieArt().line(field,model);}
        drawEntities(field);
        if(model.getIZombieChallenge()!=null){iZombieArt().preview(field,model,hoverRow,hoverCol);}
        if(model.getVaseChallenge()!=null){assets.vaseArt.fragments(field,model.getVaseChallenge());}
        drawPreviewLineup(field);
        if(aimedCannon!=null && aimedCannon.isReady() && model.getState()==GameState.RUNNING){
            int tx=(int)Math.max(0,Math.min(GameConfig.LAWN_WIDTH-1,aimX)),ty=(int)Math.max(0,Math.min(model.getBoardHeight()-1,aimY));
            if(!assets.draw(GameAssets.Key.COB_TARGET,field,tx-44,ty-44,88,88,0)){field.setColor(new Color(220,38,30));field.setStroke(new BasicStroke(2));field.drawOval(tx-30,ty-30,60,60);field.drawLine(tx-40,ty,tx+40,ty);field.drawLine(tx,ty-40,tx,ty+40);}
        }
        field.dispose();
        IceShroomArt.flash(world,WIDTH,HEIGHT,iceAge);
        if(doomFlash>0){world.setColor(new Color(239,211,255,(int)(175*doomFlash*doomFlash)));world.fillRect(0,0,WIDTH,HEIGHT);}
    }

    /** 六排共用同一输入坐标及提示层；只让角色画面进入低分辨率战场缓冲。 */
    private void drawHoverFeedback(Graphics2D screen){
        if(model.getIZombieChallenge()!=null || model.getState()!=GameState.RUNNING || hoverRow<0){return;}
        if(selected){
            Graphics2D preview=(Graphics2D)screen.create();
            preview.translate(fieldLeft()+getCameraPan(),fieldTop());preview.scale(fieldScaleX(),fieldScaleY());
            drawPlantGhost(preview);preview.dispose();
        }
    }

    private void drawHeldPlant(Graphics2D g){
        if(selected && pointerInView && model.getState()==GameState.RUNNING){drawHeldPlant(g,selectedType,pointerX,pointerY,model);}
    }
    /** 原版完整植物跟随鼠标，合法格中另有100/255透明落点；两者均不画格框。 */
    void drawHeldPlant(Graphics2D graphics,PlantType type,double mouseX,double mouseY,GameModel scene){
        Graphics2D cursor=(Graphics2D)graphics.create();renderScene(cursor,scene);
        double sx=scene.isRoof()?1:scene.isPool()?PlantPlacement.POOL_VIEW_SCALE_X:FIELD_SCALE_X;
        double sy=scene.isRoof()?1:scene.isPool()?PoolArt.FIELD_SCALE:FIELD_SCALE_Y;
        cursor.translate(mouseX+18*sx,mouseY+8*sy);cursor.scale(sx,sy);
        drawPlantPreviewPose(cursor,type,0,type==PlantType.FLOWER_POT?-20:0,scene);
        cursor.dispose();
    }
    /** 所有模式的手持与落点使用同一张静态种子姿态，不新建会进入攻击/准备状态的植物。 */
    void drawPlantPreviewPose(Graphics2D graphics,PlantType type,int x,int y,GameModel scene){
        Graphics2D g=(Graphics2D)graphics.create();renderScene(g,scene);
        if(type==PlantType.COFFEE_BEAN){drawCoffee(g,x,y,.67,false);}
        else if(type==PlantType.LILY_PAD){Graphics2D leaf=actorGraphics(g,x,y);assets.pool.lily(leaf,x,y,0);leaf.dispose();}
        else if(type==PlantType.PUMPKIN){Graphics2D shell=actorGraphics(g,x,y);assets.drawPumpkinLayer(shell,x,y,0,0,true);assets.drawPumpkinLayer(shell,x,y,0,0,false);shell.dispose();}
        else{drawPlantAtTime(g,type,x,y,0);}
        g.dispose();
    }

    /** 在界面最上层绘制工具，允许光标停在卡槽或底边，图像始终留在可见范围。 */
    void drawShovelCursor(Graphics2D g,double mouseX,double mouseY,int viewWidth,int viewHeight){
        int x=(int)Math.max(3,Math.min(viewWidth-55,mouseX-12)),y=(int)Math.max(3,Math.min(viewHeight-63,mouseY-46));
        drawShovel(g,x,y,52,60);
    }
    private void drawDashboard(Graphics2D g) {
        if(model.getLawnChallenge()!=null){lawnConveyorArt().header(g,model);}
        else{seedBankArt.draw(g,model,selected?selectedType:null);}
        if (!assets.drawStretch(GameAssets.Key.SHOVEL_SLOT, g, SHOVEL_X, SHOVEL_Y, SHOVEL_WIDTH, SHOVEL_HEIGHT)) {
            rounded(g, SHOVEL_X, SHOVEL_Y, SHOVEL_WIDTH, SHOVEL_HEIGHT, 5, new Color(118, 67, 31));
        }
        drawShovel(g, SHOVEL_X + 5, SHOVEL_Y + 3, 54, 68);
        if (model.getState() == GameState.RUNNING) {
            BattleHud.badge(g, "S", SHOVEL_X + 1, SHOVEL_Y + 1, shovelSelected);
        }
        if (shovelSelected) {
            g.setColor(new Color(255, 232, 116));g.setStroke(new BasicStroke(3));
            g.drawRoundRect(SHOVEL_X, SHOVEL_Y, SHOVEL_WIDTH, SHOVEL_HEIGHT, 6, 6);
        }
    }
    private void drawIceTrails(Graphics2D graphics){
        for(int row=0;row<model.getBoardRows();row++){
            double remaining=model.getIceRemaining(row);if(remaining<=0){continue;}
            assets.drawIceTrail(graphics,model.getIceStartX(row),row,remaining);
        }
    }

    private void drawSunPickups(Graphics2D g){
        for(pvz.model.SunPickup pickup:model.getSunPickups()){
            if(pickup.isPlantTarget()){
                double p=pickup.getProgress(),t=p*p;int x=fieldViewX(pickup.getX()*(1-t)+pickup.getTargetX()*t)+getCameraPan(),y=fieldViewY(pickup.getY()*(1-t)+pickup.getTargetY()*t),size=(int)Math.max(6,58*pickup.getInitialScale()*(1-.85*t));
                if(!assets.draw(GameAssets.Key.SUN,g,x-size/2,y-size/2,size,size,pickup.getAnimationTime())){drawSun(g,x,y,size/2);}continue;
            }
            double p=pickup.getProgress(),t=p*p*(3-2*p);int x=(int)Math.round(fieldViewX(pickup.getX())*(1-t)+48*t),y=(int)Math.round(fieldViewY(pickup.getY())*(1-t)+42*t),size=(int)Math.round(58*pickup.getInitialScale()*(1-t)+27*t);
            if(!assets.draw(GameAssets.Key.SUN,g,x-size/2,y-size/2,size,size,pickup.getAnimationTime())){drawSun(g,x,y,size/2);}
        }
    }
    private void drawVictorySunCollection(Graphics2D g) {
        if (model.getState() != GameState.WON) { return; }
        int index = 0;
        for (Sun sun : model.getVictorySuns()) {
            double t = Math.max(0, (model.getVictoryAmbientTime() - index++ * .025) / .65);
            if (t >= 1) { continue; }
            double eased = t * t * (3 - 2 * t);
            double startX = fieldViewX(sun.getX()), startY = fieldViewY(sun.getY());
            int x = (int) Math.round(startX + (48 - startX) * eased);
            int y = (int) Math.round(startY + (35 - startY) * eased - Math.sin(Math.PI * t) * 32);
            int size = (int) Math.round(58*sun.getScale()*(1-eased)+34*eased);
            if (!assets.draw(GameAssets.Key.SUN, g, x - size / 2, y - size / 2, size, size, sun.getAnimationTime()+model.getVictoryAmbientTime())) { drawSun(g, x, y, size / 2); }
        }
    }

    private void drawShovel(Graphics2D g, int x, int y, int width, int height) {
        if (assets.draw(GameAssets.Key.SHOVEL, g, x, y, width, height, 0)) { return; }
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(g, x + width * 2 / 3, y + 10, x + width / 3, y + height * 2 / 3, new Color(118, 74, 34));
        g.setColor(new Color(198, 206, 201));
        g.fillPolygon(new int[]{x + 8, x + width / 2, x + width * 2 / 3, x + width / 3},
                new int[]{y + height * 2 / 3, y + height / 2, y + height * 4 / 5, y + height}, 4);
    }

    private void drawGarden(Graphics2D g) {
        boolean drawn=model.isPool()?assets.pool.background(g,WIDTH,HEIGHT,getCameraPan())
                :assets.drawBattleBackground(g, WIDTH, HEIGHT, model.getLevel().getRowCount() < 5, getCameraPan(),model.isNight());
        if (!drawn) {
            g.setPaint(new GradientPaint(0, 0, model.isNight()?new Color(22,33,67):new Color(154, 200, 214), 0, HEIGHT, model.isNight()?new Color(43,62,54):new Color(165, 181, 115)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setColor(new Color(199, 195, 156));
            g.fillRect(0, fieldTop(), fieldLeft() + getCameraPan(), HEIGHT - fieldTop());
            if (getHousePan() > 0) {
                g.setColor(new Color(141, 82, 43));g.fillRect(0, LAWN_Y, 82, HEIGHT - LAWN_Y - 30);
                g.setColor(new Color(77, 49, 35));g.fillRect(12, LAWN_Y + 80, 58, 210);
                text(g, "房屋", 18, LAWN_Y + 70, 17, new Color(255, 234, 176), true);
            }
            g.fillRect(fieldViewX(GameConfig.LAWN_WIDTH), 0, WIDTH, HEIGHT);
        }
    }

    void drawBattleHud(Graphics2D g, int x, int y, int row, int col, boolean aiming) {
        hud.draw(g, model, cardAt(x, y), selected ? selectedType : null, row, col, shovelSelected, aiming);
    }

    void drawWaveProgress(Graphics2D g) {
        WaveProgressView.draw(g, assets, model);
    }
    String getWaveNotice() {
        WaveNotice notice=waveNotice();
        return notice==null?"":notice.text;
    }
    private WaveNotice waveNotice() {
        if(model.isSurvivalTransition()){return WaveNotice.MORE;}
        if(model.getState()!=GameState.RUNNING){return null;}
        if(model.getLawnChallenge()!=null){var lawn=model.getLawnChallenge();return lawn.warning()?WaveNotice.HUGE:lawn.finalWarning()?WaveNotice.FINAL:null;}
        if(model.getWaves().isHugeWaveWarning()){return WaveNotice.HUGE;}
        return model.getWaves().isFinalBanner()?WaveNotice.FINAL:null;
    }
    private void drawWaveNotice(Graphics2D g) {
        WaveNotice notice=waveNotice();
        if(notice!=null){notice.draw(g,WIDTH,HEIGHT,model.getVictoryAmbientTime());}
    }

    /** 草坪纹理、道路和封闭行不随战斗变化，不必为每只僵尸所在的每一帧重新缩放背景。 */
    private void drawScenery(Graphics2D g){
        int pan=getCameraPan();
        // 两个传送带终战共用加载阶段准备的昼夜全景，避免镜头平移使两级底图缓存每帧失效。
        if(model.isPool() && (model.getLawnChallenge()!=null && model.getLawnChallenge().isStormNight()?stormBackdrop:poolBackdrop).draw(g,pan)){return;}
        if(model.getLawnChallenge()!=null && (model.isNight()?nightBackdrop:dayBackdrop).draw(g,pan)){return;}
        if(scenery==null || sceneryPan!=pan || sceneryLevel!=model.getLevel()){
            if(scenery==null){scenery=new java.awt.image.BufferedImage(WIDTH,HEIGHT,java.awt.image.BufferedImage.TYPE_INT_RGB);}
            Graphics2D background=scenery.createGraphics();background.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            background.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawGarden(background);drawLawn(background,true);background.dispose();sceneryPan=pan;sceneryLevel=model.getLevel();sceneryDirty=true;
        }
        var transform=g.getTransform();double sx=transform.getScaleX(),sy=transform.getScaleY();
        if(Math.abs(transform.getShearX())>1e-7 || Math.abs(transform.getShearY())>1e-7 || sx<=0 || sy<=0){g.drawImage(scenery,0,0,null);return;}
        // 原尺寸战场直接用底图；不能与高清卡槽交替覆盖同一个缩放缓存。
        if(sx==1 && sy==1){g.drawImage(scenery,0,0,null);return;}
        // 大窗口的战场已在逻辑尺寸绘制，高清层只需保存顶栏及震动余量。
        int visibleHeight = battleSurface.usesLogicalBuffer() ? BANK_HEIGHT + 4 : HEIGHT;
        int deviceHeight = Math.max(1, (int) Math.ceil(visibleHeight * sy));
        if(deviceScenery==null || sx!=sceneryScaleX || sy!=sceneryScaleY || deviceScenery.getHeight()!=deviceHeight){
            deviceScenery=new java.awt.image.BufferedImage(Math.max(1,(int)Math.ceil(WIDTH*sx)),deviceHeight,java.awt.image.BufferedImage.TYPE_INT_RGB);
            sceneryScaleX=sx;sceneryScaleY=sy;sceneryDirty=true;
        }
        if(sceneryDirty){
            Graphics2D cached=deviceScenery.createGraphics();cached.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);cached.scale(sx,sy);cached.drawImage(scenery,0,0,null);cached.dispose();sceneryDirty=false;
        }
        g.setTransform(new java.awt.geom.AffineTransform());g.drawImage(deviceScenery,(int)Math.round(transform.getTranslateX()),(int)Math.round(transform.getTranslateY()),null);g.setTransform(transform);
    }
    private void drawLawn(Graphics2D graphics,boolean background) {
        if(!background){return;}
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(fieldLeft() + getCameraPan(), fieldTop());g.scale(fieldScaleX(),fieldScaleY());
        boolean nativeThree = background && assets.drawLimitedLawn(g, model.getLevel());
        boolean textured = model.isPool()?assets.pool.hasBackground():nativeThree || assets.has(GameAssets.Key.LAWN);
        if (background && model.getLevel().getRowCount()<5 && !nativeThree && textured) {
            assets.drawLawn(g, 0, 0, GameConfig.LAWN_WIDTH, model.getBoardHeight());
        }
        if (background && !textured) {
            g.setPaint(new GradientPaint(0, 0, model.isNight()?new Color(35,83,76):new Color(153, 185, 99),
                    0, model.getBoardHeight(), model.isNight()?new Color(30,63,67):new Color(132, 170, 83)));
            g.fillRect(0, 0, GameConfig.LAWN_WIDTH, model.getBoardHeight());
            if(model.isPool()){
                int y=2*GameConfig.CELL_HEIGHT;
                g.setColor(new Color(219,214,192));g.fillRect(0,y,GameConfig.LAWN_WIDTH,2*GameConfig.CELL_HEIGHT);
                g.setPaint(new GradientPaint(0,y,new Color(83,196,225),0,2*y,new Color(26,128,183)));
                g.fillRect(0,y+6,GameConfig.LAWN_WIDTH,2*GameConfig.CELL_HEIGHT-12);
            }
        }
        // 以宽而柔和的明暗带提示格子，保留连续草纹；相邻格之间不再描边叠线。
        for (int row = 0; row < model.getBoardRows(); row++) {
            if (!model.isRowActive(row)) { if (background && !nativeThree) { drawClosedRow(g, row); }continue; }
            for (int col = 0; col < GameConfig.COLS; col++) {
                int x = col * GameConfig.CELL_WIDTH;
                int y = row * GameConfig.CELL_HEIGHT;
                if (background && (row + col) % 2 == 0 && !textured && !model.isWaterRow(row)) {
                    java.awt.Shape previousClip = g.getClip();
                    g.clipRect(x, y, GameConfig.CELL_WIDTH, GameConfig.CELL_HEIGHT);
                    float radius = GameConfig.CELL_WIDTH * 0.72f;
                    g.setPaint(new java.awt.RadialGradientPaint(
                            new java.awt.geom.Point2D.Float(x + GameConfig.CELL_WIDTH / 2f,
                                    y + GameConfig.CELL_HEIGHT / 2f), radius,
                            new float[]{0, 0.58f, 1},
                            new Color[]{new Color(226, 248, 168, textured ? 18 : 28),
                                    new Color(226, 248, 168, textured ? 8 : 12),
                                    new Color(226, 248, 168, 0)}));
                    g.fillRect(x, y, GameConfig.CELL_WIDTH, GameConfig.CELL_HEIGHT);
                    g.setClip(previousClip);
                }
                if (background && !textured && !model.isWaterRow(row)) {
                    for (int i = 0; i < 3; i++) {
                        int gx = x + 17 + i * 26, gy = y + 23 + (i * 19 + row * 7) % 47;
                        g.setStroke(new BasicStroke(1.1f));
                        line(g, gx, gy, gx - 3, gy - 5, new Color(105, 148, 67, 90));
                        line(g, gx, gy, gx + 3, gy - 4, new Color(190, 208, 129, 80));
                    }
                }
            }
        }
        g.dispose();
    }

    private void drawPlantGhost(Graphics2D g) {
        PlantType target = model.effectivePlant(selectedType);
        if (selected && selectedType!=PlantType.GRAVE_BUSTER && hoverRow >= 0 && model.getState() == GameState.RUNNING
                && model.canPlantAt(selectedType,hoverRow,hoverCol)
                && (model.getVaseChallenge()!=null || model.getLawnChallenge()!=null || model.getPlantCooldown(selectedType) <= 0 && model.getSunshine() >= model.getPlantCost(selectedType))) {
            Graphics2D ghost = (Graphics2D) g.create();
            ghost.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 100/255f));
            int col=model.upgradeColumn(target,hoverRow,hoverCol);
            int x=model.plantVisualX(selectedType,hoverRow,col);
            int y=plantDrawY(selectedType,hoverRow,col);
            if(selectedType==PlantType.COFFEE_BEAN){
                drawCoffee(ghost,x,y,.67,false);
            }else if(selectedType==PlantType.IMITATER && target==PlantType.COFFEE_BEAN){
                assets.imitaterArt.draw(ghost, model.plantVisualX(PlantType.COFFEE_BEAN,hoverRow,col),
                        plantDrawY(PlantType.COFFEE_BEAN,hoverRow,col)-18, 0);
            }else{
                drawPlantPreviewPose(ghost,selectedType,x,y,model);
            }
            ghost.dispose();
        }
    }
    private void drawClosedRow(Graphics2D g, int row) { LawnSoil.draw(g, row); }

    private void drawEntities(Graphics2D g) {
        boolean previewBuster=selected && selectedType==PlantType.GRAVE_BUSTER && hoverRow>=0
                && model.getState()==GameState.RUNNING && model.canPlantAt(selectedType,hoverRow,hoverCol)
                && (model.isConveyor() || model.getPlantCooldown(selectedType)<=0 && model.getSunshine()>=model.getPlantCost(selectedType));
        for (int row = 0; row < model.getBoardRows(); row++) {
            for (int col = 0; col < GameConfig.COLS; col++) {
                double remaining = model.getCraterRemaining(row,col);
                if (remaining > 0) {
                    DoomShroomArt.crater(assets,g,row,col,remaining,model.getElapsed(),
                            model.isNight(),model.isPool(),model.isWaterRow(row));
                }
            }
        }
        // 压扁的植物属于地面层，保持原位和固定厚度，不能盖在车轮上方。
        var effects=model.getEffects();
        for(VisualEffect effect:effects){
            if(effect.getKind()==VisualEffect.Kind.BLAST_MARK){Graphics2D mark=(Graphics2D)g.create();mark.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(1-effect.getProgress())/.25)));assets.draw(GameAssets.Key.BLAST_MARK,mark,(int)effect.getX()-65,(int)effect.getWorldY()-30,130,60,0);mark.dispose();continue;}
            if(effect.getKind()!=VisualEffect.Kind.CRUSHED_PLANT){continue;}
            int x=effectPlantX(model,effect),y=effectPlantY(model,effect);Graphics2D flat=(Graphics2D)g.create();
            flat.translate(x,y+35);flat.scale(1,.25);flat.translate(-x,-y-35);
            drawPlantAtTime(flat,effect.getPlantType(),x,y,0);flat.dispose();
        }
        // 可见对象只收集、排序一次。排号越大越靠前，同一排保持原来的横向遮挡顺序。
        visibleZombies.clear();
        Rectangle view=g.getClipBounds();
        for(Zombie zombie:model.getZombies()){
            int x=(int)zombie.getX(),y=rowCenter(zombie.getRow());
            if(zombie instanceof BungeeZombie bungee){
                if(view!=null && (x+155<=view.x || x-155>=view.x+view.width)){continue;}
                visibleZombies.add(bungee);
            }else if(view==null || view.intersects(x-155,y-215,310,280)){
                visibleZombies.add(zombie);
            }
        }
        visibleZombies.sort(BattleRenderOrder.ZOMBIES);
        renderOrder.collectEffects(effects);
        var graves=model.getGraves();
        var ladders=model.getLadders();
        var mowers=model.getMowers();
        int first=0;
        for(int row=0;row<model.getBoardRows();row++){
            int end=first;
            while(end<visibleZombies.size() && visibleZombies.get(end).getRow()==row){end++;}
            for(var grave:graves){
                if(grave.row()!=row){continue;}
                double rise=model.isIntroPhase()?Math.min(1,model.getIntroTime()-grave.style()*.045):model.getGraveRise(grave);
                boolean preview=previewBuster && grave.row()==hoverRow && grave.col()==hoverCol;
                assets.graves.stone(g,grave,model.getPlant(row,grave.col()),rise,preview);
            }
            for(int i=first;i<end;i++){
                if(visibleZombies.get(i) instanceof BungeeZombie bungee && bungee.hangsBehindPlants()){
                    drawZombie(g,bungee);
                }
            }
            drawRowPlants(g,row);
            if(model.getIZombieChallenge()!=null){iZombieArt().row(g,model,row);}
            if(model.getVaseChallenge()!=null){assets.vaseArt.row(g,model.getVaseChallenge(),row,hoverRow==row?hoverCol:-1);}
            for(pvz.model.PlacedLadder ladder:ladders){
                if(ladder.getRow()==row && model.getLadderAt(row,ladder.getCol())==ladder){
                    LadderArt.placed(g,assets,model,ladder);
                }
            }
            for(int i=first;i<end;i++){
                Zombie zombie=visibleZombies.get(i);
                if(!(zombie instanceof BungeeZombie bungee)
                        || (!bungee.hangsBehindPlants() && bungee.getBungeeState()!=BungeeZombie.State.WARNING)){
                    drawRowZombie(g,zombie);
                }
            }
            for(int i=first;i<end;i++){
                if(visibleZombies.get(i) instanceof BungeeZombie bungee){
                    assets.roofArt.target(g,bungee,bungee.getX(),model.zombieVisualBaseline(row)-24);
                }
            }
            first=end;
            for(var mower:mowers){if(mower.getRow()==row){drawRowMower(g,mower);}}
            // 死亡动画和掉落物沿用原角色的排，前一排仍会挡住它们。
            for(var effect:renderOrder.effectsInRow(row)){drawFieldEffect(g,effect,model);}
        }
        for (Projectile projectile : model.getProjectiles()) {
            int x = (int)Math.round(projectile.drawX(renderFraction));
            if(projectile.isCactus()){
                int spikeY=(int)Math.round(projectile.visualLaunchY(plantDrawY(PlantType.CACTUS,projectile.getRow(),0)+pvz.model.ActorGeometry.cactusLaunch(projectile.isHighSpike()).y()));
                drawStraightShot(g,projectile,x,spikeY);continue;
            }
            int y=projectile.isFromPlant()?shotHeights.computeIfAbsent(projectile,
                    shot->(int)Math.round(assets.peaShotY(shot,shotPlantY(shot))))
                    :rowCenter(projectile.getRow())-8;
            if(projectile.isThreepeater()){y=(int)Math.round(projectile.threepeaterY());}
            if(projectile.isPuff()){
                y=shotHeights.computeIfAbsent(projectile,shot->(int)Math.round(shotPlantY(shot)+pvz.model.ActorGeometry.sporeLaunch(shot.getSourceType()).y()));
            }
            y=(int)Math.round(projectile.visualLaunchY(y));
            drawStraightShot(g,projectile,x,y);
        }
        for(pvz.model.HomingSpike shot:model.getSpikes()){
            Graphics2D needle=actorGraphics(g,shot.getDrawX(),shot.getDrawY());needle.translate(shot.getDrawX(),shot.getDrawY());needle.rotate(shot.getAngle());
            if(!assets.drawSmallShot(GameAssets.Key.SPIKE,needle,-13,-6,26,12)){needle.setColor(new Color(199,64,38));needle.fillPolygon(new int[]{13,-11,-11},new int[]{0,-4,4},3);}needle.dispose();
        }
        for(pvz.model.StarProjectile star:model.getStars()){
            Graphics2D shot=actorGraphics(g,star.getX(),star.getY());shot.rotate(star.getAngle(),star.getX(),star.getY());
            assets.drawSmallShot(GameAssets.Key.STAR_BALL,shot,(int)star.getX()-11,(int)star.getY()-11,22,22);shot.dispose();
        }
        for(pvz.model.LobbedProjectile shot:model.getLobbedProjectiles()){
            drawLobbedShot(g,shot,(int)shot.getDrawX(),(int)(rowCenter(shot.getRow())-shot.getHeight()));
        }
        for(pvz.model.CobProjectile shot:model.getCobProjectiles()){Graphics2D ball=actorGraphics(g,shot.getX(),shot.getY());assets.cobArt.projectile(ball,shot);ball.dispose();}
        for(var shot:model.getBasketballs()){Graphics2D ball=actorGraphics(g,shot.getX(),shot.getY());assets.roofArt.basketball(ball,shot.getX(),shot.getY(),shot.getRotation());ball.dispose();}
        drawOverlayEffects(g,effects,false);
        drawOverlayEffects(g,effects,true);
        for (Sun sun : model.getSuns()) {
            Graphics2D glow = actorGraphics(g,sun.getX(),sun.getY());
            glow.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, sun.getOpacity()));
            int size=(int)Math.round(58*sun.getScale());
            if(!assets.draw(GameAssets.Key.SUN,glow,(int)sun.getX()-size/2,(int)sun.getY()-size/2,size,size,sun.getAnimationTime())){
                drawSun(glow, (int) sun.getX(), (int) sun.getY(), (int)Math.round(22*sun.getScale()));
            }
            glow.dispose();
        }
    }

    void drawStraightShot(Graphics2D graphics,Projectile projectile,int x,int y){
        Graphics2D g=actorGraphics(graphics,x,y);
        try{
            if(projectile.getDirection()<0){g.translate(2*x,0);g.scale(-1,1);}
            if(projectile.isCactus()){assets.drawSmallShot(GameAssets.Key.SPIKE,g,x-13,y-6,26,12);return;}
            if(projectile.isPuff()){
                if(!assets.drawSmallShot(GameAssets.Key.PUFF_BALL,g,x-12,y-10,24,20)){g.setColor(new Color(184,127,207,200));g.fillOval(x-10,y-7,20,14);}return;
            }
            if(projectile.isFire()){
                GameAssets.Key flame=switch((int)(model.getElapsed()*24)%3){case 0->GameAssets.Key.FIRE_FLAME1;case 1->GameAssets.Key.FIRE_FLAME2;default->GameAssets.Key.FIRE_FLAME3;};
                // 火球的实体与普通豌豆等大，火焰额外向后延伸；不把核心缩成一颗小黑点。
                if(assets.drawSmallShot(flame,g,x-28,y-15,44,30)){
                    assets.drawSmallShot(GameAssets.Key.FIRE_PEA,g,x-FIRE_CORE_SIZE/2,y-FIRE_CORE_SIZE/2,FIRE_CORE_SIZE,FIRE_CORE_SIZE);return;
                }
                g.setColor(new Color(255,117,29));g.fillOval(x-14,y-8,23,16);g.setColor(new Color(255,234,92));g.fillOval(x-5,y-5,12,10);return;
            }
            if (assets.drawSmallShot(projectile.isIce()?GameAssets.Key.ICE_PEA:GameAssets.Key.PEA, g, x - 8, y - 8, 16, 16)) { return; }
            g.setColor(projectile.isIce()?new Color(66,150,228):new Color(57, 111, 46));
            g.fillOval(x - 8, y - 8, 16, 16);
            g.setColor(new Color(187, 232, 96));
            g.fillOval(x - 6, y - 6, 11, 11);
            g.setColor(new Color(242, 255, 211));
            g.fillOval(x - 4, y - 5, 4, 4);
        }finally{g.dispose();}
    }

    private void drawRowPlants(Graphics2D g,int row) {
        // 两格炮跨过相邻花盆，整行支撑层必须先画完，不能让右盆盖住炮身。
        for(int col=0;col<GameConfig.COLS;col++){
            var pot=model.getFlowerPot(row,col);if(pot!=null && !pot.isHeldByBungee()){drawSupportPot(g,pot,model.plantVisualX(PlantType.FLOWER_POT,col),plantDrawY(PlantType.FLOWER_POT,row,col),model.getPlant(row,col)==null);}
        }
        if(model.isWaterRow(row)){
            // 先画整行莲叶。两格炮的右叶也在炮轮后面，两片叶用同一浮动相位。
            for(int col=0;col<GameConfig.COLS;col++){
                var pad=model.getLilyPad(row,col);
                if(pad!=null && !pad.isHeldByBungee()){
                    Plant host=model.getPlant(row,col);
                    int phaseCol=host instanceof CobCannon?host.getCol():col;
                    if(pad.isTransforming()){drawBoardPlant(g,pad);}
                    else{Graphics2D leaf=actorGraphics(g,model.plantVisualX(PlantType.LILY_PAD,col),plantDrawY(PlantType.LILY_PAD,row,col));leaf.setRenderingHint(SpriteBlitter.IMITATED,pad.isImitated()?pad.getType():false);
                        assets.pool.lily(leaf,model.plantVisualX(PlantType.LILY_PAD,col),plantDrawY(PlantType.LILY_PAD,row,col),model.getElapsed()+model.getVictoryAmbientTime()+phaseCol*.13+row*.07);leaf.dispose();}
                }
            }
        }
        for (int col = 0; col < GameConfig.COLS; col++) {
            Pumpkin shell=model.getPumpkin(row,col);
            Plant plant = model.getPlant(row, col);
            if (shell==null && plant==null) { continue; }
            int shellY=shell==null?0:plantDrawY(PlantType.PUMPKIN,row,col);
            int shellX=shell==null?0:model.plantVisualX(PlantType.PUMPKIN,row,col);
            if(shell!=null && !shell.isHeldByBungee()){drawPumpkinLayer(g,shell,shellX,shellY,true);}
            if(plant!=null && plant.getCol()!=col){continue;}
            if (plant != null && !plant.isHeldByBungee() && (!(plant instanceof pvz.model.GraveBuster) || plant.isTransforming())) {
                drawBoardPlant(g, plant);
                if (plant.getHealth() < plant.getMaxHealth()) {
                    PlantType visibleType = visiblePlantType(plant);
                    int x = model.plantVisualX(visibleType,row,col) + (visibleType == PlantType.COB_CANNON ? GameConfig.CELL_WIDTH/2 : 0);
                    int y = plantDrawY(visibleType,row,col);
                    healthBar(g, x - 23, y - 39, 46, plant.getHealth() / plant.getMaxHealth());
                }
            }
            if(shell!=null && !shell.isHeldByBungee()){drawPumpkinLayer(g,shell,shellX,shellY,false);}
        }
    }

    private void drawRowMower(Graphics2D graphics,pvz.model.LawnMower mower) {
        if (mower.getState() == pvz.model.LawnMower.State.SPENT) { return; }
        int x = (int) mower.getX(), y = rowCenter(mower.getRow()) - 10;
        double roll = mower.isMoving() ? Math.sin((model.getElapsed() + model.getVictoryAmbientTime()) * 50) * .8 : 0;
        Graphics2D g=actorGraphics(graphics,x,y);
        if(model.isWaterRow(mower.getRow())){assets.pool.cleaner(g,x,y,mower.isMoving(),model.getElapsed()+model.getVictoryAmbientTime());g.dispose();return;}
        if (!assets.draw(GameAssets.Key.MOWER, g, x - 30, y + (int) roll, 61, 51, 0)) {
            g.setColor(new Color(153, 44, 34));g.fillRoundRect(x - 25, y + 18, 51, 22, 8, 8);
            g.setColor(new Color(38, 36, 36));g.fillOval(x - 27, y + 32, 19, 19);g.fillOval(x + 12, y + 32, 19, 19);
            g.setStroke(new BasicStroke(3));g.drawLine(x - 12, y + 20, x - 29, y - 5);
        }
        g.dispose();
    }

    private void drawRowZombie(Graphics2D g,Zombie zombie) {
        // 最后几步进入房门后逐渐隐去，不能停在草坪边就弹出失败框。
        float visible = (float) Math.max(0, Math.min(1, (zombie.getX() - GameConfig.HOUSE_ENTRY_X) / 45));
        boolean separate=visible<1 || zombie.isRisingFromGrave();
        Graphics2D actor=separate?(Graphics2D)g.create():g;
        if(visible<1){actor.setComposite(AlphaComposite.SrcOver.derive(visible));}
        if(zombie.isRisingFromGrave()){
            int ground=model.zombieVisualBaseline(zombie.getRow());
            actor.clipRect((int)zombie.getX()-100,ground-210,200,210);
            double p=zombie.getGraveRiseProgress(),reveal=model.isWaterRow(zombie.getRow())?p*p*(3-2*p):Math.max(0,3*p-2);
            actor.translate(0,(model.isWaterRow(zombie.getRow())?110:160)*(1-reveal));
            drawZombie(actor,zombie);
            actor.dispose();
            return;
        }
        drawZombie(actor,zombie);
        // 脚下血条保留；巨人和血条在同一张不透明战场画面内合成。
        double armor=zombie instanceof ConeheadZombie cone?cone.getArmor():zombie instanceof pvz.model.BucketheadZombie bucket?bucket.getArmor():0;
        double fullArmor=zombie instanceof pvz.model.BucketheadZombie?pvz.model.BucketheadZombie.ARMOR:ConeheadZombie.ARMOR;
        if(!zombie.isEntangled() && armor>0 && armor<fullArmor){healthBar(actor,(int)zombie.getX()-21,(zombie.getRow()+1)*GameConfig.CELL_HEIGHT-2,42,armor/fullArmor);}
        else if(!zombie.isEntangled() && zombie.getHealth()<zombie.getMaxHealth()){healthBar(actor,(int)zombie.getX()-21,(zombie.getRow()+1)*GameConfig.CELL_HEIGHT-2,42,zombie.getHealth()/zombie.getMaxHealth());}
        if(separate){actor.dispose();}
    }

    void drawLobbedShot(Graphics2D g,pvz.model.LobbedProjectile shot,int x,int y){
        GameAssets.Key key=switch(shot.getKind()){
            case WINTER_MELON -> GameAssets.Key.WINTER_BALL;
            case MELON -> GameAssets.Key.MELON_BALL;
            case BUTTER -> GameAssets.Key.BUTTER;
            case KERNEL -> GameAssets.Key.KERNEL;
            case CABBAGE -> GameAssets.Key.CABBAGE_BALL;
        };
        int width=shot.getWidth(),height=shot.getSpriteHeight();
        Graphics2D ball=actorGraphics(g,x,y);ball.rotate(shot.getRotation(),x,y);
        if(!assets.draw(key,ball,x-width/2,y-height/2,width,height,0)){
            ball.setColor(key==GameAssets.Key.CABBAGE_BALL || key==GameAssets.Key.MELON_BALL?new Color(47,143,48):new Color(255,218,78));
            ball.fillOval(x-width/2,y-height/2,width,height);
        }
        ball.dispose();
    }

    private void drawPlant(Graphics2D g, PlantType type, int x, int y) {
        drawPlantAtTime(g, type, x, y, model.getElapsed());
    }

    private static PlantType visiblePlantType(Plant plant) {
        return plant.isTransforming() ? PlantType.IMITATER : plant.getType();
    }

    private void drawBoardPlant(Graphics2D g, Plant plant) {
        int row = plant.getRow(), col = plant.getCol();
        PlantType type = visiblePlantType(plant);
        drawLivingPlant(g, plant, model.plantVisualX(type, row, col), plantDrawY(type, row, col));
        if (plant.getCoffee() == null) { return; }
        drawCoffeeOverlay(g,plant,model.plantVisualX(PlantType.COFFEE_BEAN,row,col),plantDrawY(PlantType.COFFEE_BEAN,row,col));
    }
    void drawCoffeeOverlay(Graphics2D g,Plant plant,int x,int y){
        var bean = plant.getCoffee();
        if(bean==null){return;}
        if (bean.isTransforming()) {
            assets.imitaterArt.draw(g,x,y-18,bean.getImitation().getAnimationTime());
        } else if (bean.getAnimationTime() < 1.7) {
            drawCoffee(g,x,y,bean.getAnimationTime(),bean.isImitated());
        }
    }

    private void drawLivingPlant(Graphics2D g, Plant plant, int x, int y) {
        if(!plant.isTransforming() && plant instanceof pvz.model.Squash squash){
            x+=(int)Math.round(squash.getDrawX()-squash.getX());y-=(int)Math.round(squash.getAltitude());
        }
        if(model.getIZombieChallenge()!=null){iZombieArt().plant(g,plant,x,y,this,model);return;}
        drawPlantPose(g,plant,x,y);
    }
    void drawPlantPose(Graphics2D g,Plant plant,int x,int y){
        if(plant.isTransforming()){Graphics2D actor=actorGraphics(g,x,y);assets.imitaterArt.draw(actor,x,y,plant.getImitation().getAnimationTime());actor.dispose();return;}
        if(plant instanceof pvz.model.FlowerPot pot){drawSupportPot(g,pot,x,y,true);return;}
        x=mapPlantX(g,plant.getType(),x);
        Graphics2D body=plantGraphics(g,plant.getType(),x,y);
        if(plant.isImitated()){body.setRenderingHint(SpriteBlitter.IMITATED,plant.getType());}
        double condition=plant instanceof pvz.model.TwinSunflower twin?twin.getGlow():plant.getHealth()/plant.getMaxHealth();
        if(!assets.localCharacters.plant(body,plant,x,y)
                && !SurvivalCharacterArt.plant(body,plant.getType(),x,y,plant.getAnimationTime(),condition)){
            drawLivingPlantRaw(body,plant,x,y);
        }
        body.dispose();
    }
    /** 南瓜先后两层、变身与白灰滤镜在所有地图使用同一个入口。 */
    void drawPumpkinLayer(Graphics2D g,Pumpkin shell,int x,int y,boolean rear){
        GameModel scene=renderModel(g);
        if(shell.isTransforming()){
            if(!rear){int row=shell.getRow(),col=shell.getCol();
                int dx=scene.isRoof()?PlantPlacement.roofPottedPlantX(PlantType.IMITATER,col)-PlantPlacement.roofPottedPlantX(PlantType.PUMPKIN,col):scene.plantVisualX(PlantType.IMITATER,row,col)-scene.plantVisualX(PlantType.PUMPKIN,row,col);
                int dy=scene.isRoof()?PlantPlacement.roofPottedPlantY(PlantType.IMITATER,row,col)-PlantPlacement.roofPottedPlantY(PlantType.PUMPKIN,row,col):scene.plantVisualOffset(PlantType.IMITATER,row,col)-scene.plantVisualOffset(PlantType.PUMPKIN,row,col);
                drawPlantPose(g,shell,x+dx,y+dy);}return;
        }
        Graphics2D cover=actorGraphics(g,x,y);cover.setRenderingHint(SpriteBlitter.IMITATED,shell.isImitated()?shell.getType():false);assets.drawPumpkinLayer(cover,x,y,shell.getAnimationTime(),shell.getDamageStage(),rear);cover.dispose();
    }
    void drawSupportPot(Graphics2D g,pvz.model.FlowerPot pot,int x,int y,boolean empty){
        if(pot.isTransforming()){drawPlantPose(g,pot,x,y+21);return;}
        Graphics2D support=actorGraphics(g,x,y);support.setRenderingHint(SpriteBlitter.IMITATED,pot.isImitated()?pot.getType():false);
        assets.flowerPotArt.draw(support,x,y+56,empty,pot.getAnimationTime()*(10+(pot.getRow()*3+pot.getCol()*5)%6)+pot.getRow()*7+pot.getCol()*5);support.dispose();
    }
    private int mapPlantX(Graphics2D g,PlantType type,int x){return x+(renderModel(g).isRoof() && type==PlantType.COB_CANNON?(PlantPlacement.ROOF_CELL_WIDTH-GameConfig.CELL_WIDTH)/2:0);}
    void drawCoffee(Graphics2D graphics,int x,int y,double age,boolean imitated){
        Graphics2D g = actorGraphics(graphics,x,y);
        g.setRenderingHint(SpriteBlitter.IMITATED, imitated);
        assets.fumes.plant(g,PlantType.COFFEE_BEAN,x,y,age,age<1?-1:age-1,.7,false);
        g.dispose();
    }
    private Graphics2D plantGraphics(Graphics2D g,PlantType type,int x,int y) {
        if(type==PlantType.COB_CANNON){x+=GameConfig.CELL_WIDTH/2;}
        Graphics2D body=(Graphics2D)g.create();double scale=PlantArt.SCALE*(type==PlantType.GRAVE_BUSTER?1:pvz.model.ActorGeometry.plantSize(type))*(type==PlantType.POTATO_MINE?PlantArt.MINE_FACTOR:type==PlantType.CHOMPER?PlantArt.CHOMPER_FACTOR:1);
        body.translate(x,y+35);body.scale(scale*renderModel(g).actorWidthScale(),scale);body.translate(-x,-y-35);return body;
    }
    /** 背景格子可以展开，角色与道具仍围绕自己的连接点等比显示。 */
    private Graphics2D actorGraphics(Graphics2D g,double x,double y){
        Graphics2D actor=(Graphics2D)g.create();actor.translate(x,y);actor.scale(renderModel(g).actorWidthScale(),1);actor.translate(-x,-y);return actor;
    }
    private void drawLivingPlantRaw(Graphics2D g, Plant plant, int x, int y) {
        if(plant instanceof pvz.model.MagnetShroom magnet){
            assets.magnetArt.draw(g,x,y,magnet.getAnimationTime(),magnet.isAsleep(),
                    magnet.getMetal()==null?-1:magnet.getPullAge());
            return;
        }
        if (plant instanceof pvz.model.Jalapeno pepper) {
            JalapenoArt.plant(assets,g,x,y,pepper.getAnimationTime(),pepper.getFuse());
            return;
        }
        if (plant instanceof pvz.model.DoomShroom doom) {
            DoomShroomArt.plant(assets,g,x,y,doom.getAnimationTime(),doom.getFuse(),doom.isAsleep());
            return;
        }
        if(plant instanceof pvz.model.TallNut nut){assets.poolDefense.tallNut(g,x,y,nut.getAnimationTime(),nut.getDamageStage());return;}
        if(plant instanceof pvz.model.Squash || plant instanceof pvz.model.UmbrellaLeaf){assets.roofArt.plant(g,plant,x,y);return;}
        if(plant instanceof pvz.model.Cattail cat){assets.thirtyArt.cattail(g,x,y,cat.getAnimationTime(),cat.getActionAge());return;}
        if(plant instanceof IceShroom ice){
            assets.iceShroom.plant(g,x,y,ice.getAnimationTime(),ice.getFuse(),ice.isAsleep());return;
        }
        if(plant instanceof pvz.model.MagnetShroom magnet){
            assets.magnetArt.draw(g,x,y,magnet.getAnimationTime(),magnet.isAsleep(),
                    magnet.getMetal()==null?-1:magnet.getPullAge());return;
        }
        if(plant instanceof pvz.model.FumePlant fume){
            assets.fumes.plant(g,plant.getType(),x,y,plant.getAnimationTime(),fume.getActionAge(),fume.getActionDuration(),plant.isAsleep());return;
        }
        if(plant instanceof pvz.model.PuffShroom puff){assets.drawPuff(g,puff,x,y);return;}
        if(plant instanceof pvz.model.SunShroom mushroom){
            if(assets.drawSunShroom(g,mushroom,x,y)){return;}
            drawMushroomFallback(g,x,y,mushroom.isMature()?1:.62,mushroom.isAsleep());return;
        }
        if(plant instanceof pvz.model.Marigold marigold && assets.drawMarigold(g,marigold,x,y)){return;}
        if(plant instanceof pvz.model.CobCannon cannon){
            if(!assets.drawCannon(g,cannon,x,y)){drawPlantAtTimeRaw(g,plant.getType(),x,y,plant.getAnimationTime());}
            return;
        }
        if(plant instanceof pvz.model.PultPlant pult && assets.drawPult(g,plant.getType(),x,y,pult.getIdleTime(),pult.getActionAge(),pult.isButterPose())){return;}
        if(plant instanceof pvz.model.Chomper chomper && assets.drawChomper(g,chomper,x,y)){return;}
        if(plant instanceof pvz.model.WallNut nut){
            GameAssets.Key key=nut.getDamageStage()==0?GameAssets.Key.WALL_NUT:nut.getDamageStage()==1?GameAssets.Key.WALL_CRACK1:GameAssets.Key.WALL_CRACK2;
            if(assets.draw(key,g,x-32,y-34,64,72,plant.getAnimationTime())){return;}
        }
        if (plant instanceof pvz.model.PotatoMine mine) { drawPotatoMine(g, mine, x, y);return; }
        if (plant instanceof pvz.model.CherryBomb cherry) {
            if (assets.drawPhase(GameAssets.Key.CHERRY, g, x - 43, y - 39, 86, 81,
                    cherry.getAge() / pvz.model.CherryBomb.FUSE_SECONDS)) { return; }
        }
        double glow = plant instanceof pvz.model.Sunflower flower ? flower.getGlow() : 0;
        if (plant instanceof Peashooter pea) {
            if (assets.drawPeashooter(g, x, y, plant.getAnimationTime(), pea.isShooting() ? pea.getActionAge() : -1,pea.getType())) { return; }
            // 缺素材时也不通过缩放整株制造攻击，根部仍固定。
            drawPlantAtTimeRaw(g, plant.getType(), x, y, plant.getAnimationTime());
            return;
        }
        // 发光与不发光使用同一套定位，避免产阳光时整株横向跳一个像素。
        if (plant instanceof pvz.model.Sunflower && assets.drawPlantGlow(g, x, y, plant.getAnimationTime(), glow)) { return; }
        drawPlantAtTimeRaw(g, plant.getType(), x, y, plant.getAnimationTime());
    }

    private void drawPotatoMine(Graphics2D graphics, pvz.model.PotatoMine mine, int x, int y) {
        if(assets.drawMine(graphics,mine,x,y)){return;}
        double rise = mine.getRiseProgress();
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(new Color(86, 67, 31, 100));g.fillOval(x - 24, y + 24, 48, 12);
        if (rise > 0) {
            g.clipRect(x - 42, y + 31 - (int) (rise * 55), 84, 59);
            if (!assets.draw(GameAssets.Key.POTATO, g, x - 37, y - 22 + (int)((1-rise)*37), 75, 55, mine.getAnimationTime())) { drawMineFallback(g,x,y+10); }
        } else {
            g.setColor(new Color(118,87,41));g.fillOval(x-17,y+22,34,11);
            g.setStroke(new BasicStroke(3));line(g,x,y+22,x,y+10,new Color(69,66,52));
            g.setColor(new Color(148,45,28));g.fillOval(x-6,y+6,12,10);
            g.setColor(new Color(241,139,95));g.fillOval(x-4,y+7,4,3);
        }
        g.dispose();
    }
    private void drawMineFallback(Graphics2D g, int x, int y) {
        g.setColor(new Color(145,94,45));g.fillOval(x-29,y-12,58,36);
        g.setColor(new Color(206,153,85));g.fillOval(x-26,y-11,52,30);
        g.setColor(Color.BLACK);g.fillOval(x-14,y-3,5,7);g.fillOval(x+7,y-3,5,7);
        line(g,x,y-12,x,y-26,Color.DARK_GRAY);g.setColor(new Color(226,45,27));g.fillOval(x-6,y-31,12,9);
    }
    private void drawMineExplosion(Graphics2D graphics, int x, int y, double age) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(2-age)/.2)));
        assets.draw(GameAssets.Key.POTATO_MASHED,g,x-59,y-44,119,84,age);
        // 土豆碎块向上抛，再落到本格，SPUDOW与樱桃的POWIE分别显示。
        for(int i=0;i<30;i++) {
            double t=Math.min(age,.8), vx=(i*47%131-65)*1.8, vy=-100-i*13%150;
            double px=x+vx*t/(1+t*3), py=y+18+vy*t+235*t*t;
            if(py>y+32 || age>.9) {continue;}
            g.setColor(i%2==0?new Color(201,153,91):new Color(139,94,45));
            g.fillOval((int)px-3,(int)py-2,5+i%4,4+i%3);
        }
        if(age<.7) {assets.draw(GameAssets.Key.POTATO_WORD,g,x-93,y-65,186,58,age);}
        g.dispose();
    }

    /** 此区域只用于未领取的草坪奖励；领取后移动，但不能再点第二次。 */
    public java.awt.Rectangle rewardBounds() {
        int cx=Math.max(40,Math.min(WIDTH-40,fieldViewX(model.getRewardX())));
        int cy=Math.max(150,Math.min(HEIGHT-70,fieldViewY(model.getRewardY())));
        int half=model.getAwardPlants().size()>1?64:36;
        return new java.awt.Rectangle(cx-half,cy-47,half*2,94);
    }
    private void drawRewardPacket(Graphics2D graphics) {
        java.awt.Rectangle start=rewardBounds();double t=model.getRewardTravelProgress(),scale=model.getRewardScale();
        int x=(int)Math.round(start.getCenterX()+(WIDTH/2.0-start.getCenterX())*t);
        int y=(int)Math.round(start.getCenterY()+(HEIGHT/2.0-start.getCenterY())*t);
        java.awt.Rectangle box=new java.awt.Rectangle(x-(int)(36*scale),y-(int)(47*scale),(int)(72*scale),(int)(94*scale));
        Graphics2D g=(Graphics2D)graphics.create();int halo=(int)(70*scale);
        // 原版奖励使用柔和光晕，不自行添加放射状线条。
        assets.draw(GameAssets.Key.SEED_GLOW,g,x-halo,y-halo,halo*2,halo*2,0);
        PlantType reward=model.getAwardPlant();
        if(model.getAwardPlants().size()>1){
            for(int i=0;i<model.getAwardPlants().size();i++){
                int dx=(int)((i-.5)*54*scale);PlantType type=model.getAwardPlants().get(i);
                if(!drawPlantCard(g,type,box.x+dx,box.y,box.width,box.height)){drawPlant(g,type,x+dx,y);}
            }
        }else if(reward!=null) {
            if(!drawPlantCard(g,reward,box.x,box.y,box.width,box.height)) {
                rounded(g,box.x,box.y,box.width,box.height,5,new Color(243,231,173));drawPlant(g,reward,x,y);
            }
        } else {
            if(!assets.drawSilverTrophy(g,box.x+7,box.y,box.width-14,box.height)) {
                drawSilverTrophyFallback(g,x,y,(int)(95*scale));
            }
        }
        g.dispose();if(model.isRewardPacketVisible()){centeredText(graphics,reward==null?model.isSurvival()?"守住了全部"+model.getSurvivalRounds()+"天！点击奖杯":"防守成功！点击奖杯完成冒险":"防守成功！点击草坪上的新卡片领取",613,19,new Color(255,245,177),true);}
    }
    private void drawSilverTrophyFallback(Graphics2D graphics,int x,int y,int height) {
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.scale(height/95.0,height/95.0);
        g.setColor(new Color(196,212,222));for(int i=0;i<12;i++){double a=i*Math.PI/6;g.fillOval((int)(Math.cos(a)*22)-8,(int)(Math.sin(a)*22)-31,16,16);}
        g.setColor(new Color(117,150,169));g.fillOval(-21,-41,42,42);g.fillRect(-4,0,8,29);g.fillRoundRect(-25,27,50,15,4,4);
        g.setColor(new Color(235,244,248));g.fillOval(-8,-28,4,7);g.fillOval(7,-28,4,7);g.drawArc(-10,-28,22,18,190,160);g.dispose();
    }

    void drawPlantAtTime(Graphics2D g, PlantType type, int x, int y, double time) {
        x=mapPlantX(g,type,x);
        Graphics2D body=plantGraphics(g,type,x,y);drawPlantAtTimeRaw(body,type,x,y,time);body.dispose();
    }
    private void drawPlantAtTimeRaw(Graphics2D g, PlantType type, int x, int y, double time) {
        if(type==PlantType.FLOWER_POT){assets.flowerPotArt.draw(g,x,y+56,true,time*12);return;}
        double condition=type==PlantType.GARLIC?1:0;
        if(assets.localCharacters.plant(g,type,x,y,time,condition)
                || SurvivalCharacterArt.plant(g,type,x,y,time,condition)){return;}
        if(type==PlantType.PEASHOOTER || type==PlantType.SNOW_PEA || type==PlantType.REPEATER || type==PlantType.GATLING_PEA){
            if(assets.drawPeashooter(g,x,y,time,-1,type)){return;}
        }
        if(type==PlantType.SUNFLOWER && assets.drawPlantGlow(g,x,y,time,0)){return;}
        if(type==PlantType.MAGNET_SHROOM){assets.magnetArt.draw(g,x,y,time,false,-1);return;}
        if(type==PlantType.TALL_NUT){assets.poolDefense.tallNut(g,x,y,time,0);return;}
        if(type==PlantType.UMBRELLA_LEAF || type==PlantType.SQUASH){assets.roofArt.preview(g,type,x,y,time);return;}
        if(type==PlantType.IMITATER){assets.imitaterArt.draw(g,x,y,time%1.5);return;}
        if(type==PlantType.CATTAIL){assets.thirtyArt.cattail(g,x,y,time,-1);return;}
        if(type==PlantType.LILY_PAD){assets.pool.lily(g,x,y,time);return;}
        if(type==PlantType.PUMPKIN){
            assets.drawPumpkinLayer(g,x,y,time,0,true);assets.drawPumpkinLayer(g,x,y,time,0,false);return;
        }
        if(type==PlantType.ICE_SHROOM){assets.iceShroom.plant(g,x,y,time,0,false);return;}
        if(type==PlantType.DOOM_SHROOM){DoomShroomArt.plant(assets,g,x,y,time,0,false);return;}
        if(type==PlantType.JALAPENO){JalapenoArt.plant(assets,g,x,y,time,0);return;}
        if(type==PlantType.GRAVE_BUSTER){assets.graves.buster(g,x,y,-1);return;}
        if(type==PlantType.FUME_SHROOM || type==PlantType.GLOOM_SHROOM || type==PlantType.COFFEE_BEAN){
            assets.fumes.plant(g,type,x,y,time,-1,1,false);return;
        }
        if(type==PlantType.PUFF_SHROOM){assets.drawPuffPreview(g,x,y,time);return;}
        if(type==PlantType.SUN_SHROOM){if(!assets.drawSunShroomPreview(g,x,y,time)){drawMushroomFallback(g,x,y,1,false);}return;}
        if(type==PlantType.COB_CANNON){
            if(assets.drawCannonPreview(g,x,y,time)){return;}g.setColor(new Color(103,72,38));g.fillRoundRect(x-27,y+10,151,25,12,12);g.setColor(new Color(64,111,32));g.fillOval(x-23,y-16,144,48);g.setColor(new Color(246,209,69));g.fillRoundRect(x+24,y-67,39,93,26,26);return;
        }
        if((type==PlantType.KERNEL_PULT || type==PlantType.MELON_PULT || type==PlantType.WINTER_MELON
                || type==PlantType.CABBAGE_PULT) && assets.drawPult(g,type,x,y,time,-1,false)){return;}
        g.setColor(new Color(52, 79, 33, 35));
        g.fillOval(x - 25, y + 28, 52, 10);
        GameAssets.Key key=pictureKey(type);
        if (assets.draw(key, g, x - 36, y - 32, 72, 72, time)) { return; }
        if(type==PlantType.FLOWER_POT){
            g.setColor(new Color(170,84,45));g.fillRoundRect(x-27,y+5,54,29,12,12);
            g.setColor(new Color(224,128,64));g.fillOval(x-31,y-2,62,20);g.setColor(new Color(96,45,28));g.fillOval(x-25,y+1,50,14);
            return;
        }
        if(type==PlantType.KERNEL_PULT || type==PlantType.MELON_PULT || type==PlantType.WINTER_MELON || type==PlantType.CABBAGE_PULT){
            g.setColor(new Color(53,127,44));g.fillOval(x-30,y+23,61,15);g.setStroke(new BasicStroke(7));g.drawLine(x+13,y+23,x-19,y-29);
            g.setColor(type==PlantType.KERNEL_PULT?new Color(246,200,45):new Color(53,151,50));g.fillOval(x-17,y-6,36,37);
            g.fillOval(x-30,y-41,25,22);g.setColor(Color.BLACK);g.fillOval(x-9,y+4,4,6);g.fillOval(x+6,y+4,4,6);return;
        }
        if(type==PlantType.WALL_NUT){
            g.setColor(new Color(164,109,48));g.fillOval(x-25,y-32,50,68);g.setColor(new Color(214,164,88));g.fillOval(x-21,y-29,42,62);
            g.setColor(Color.BLACK);g.fillOval(x-10,y-9,5,8);g.fillOval(x+7,y-9,5,8);return;
        }
        if (type == PlantType.POTATO_MINE) { drawMineFallback(g, x, y + 10);return; }
        if (type == PlantType.CHERRY_BOMB) {
            g.setColor(new Color(181, 29, 34));g.fillOval(x - 32, y - 14, 35, 39);g.fillOval(x + 1, y - 8, 35, 39);
            g.setStroke(new BasicStroke(4));g.setColor(new Color(62, 108, 35));g.drawLine(x - 15, y - 14, x + 7, y - 35);g.drawLine(x + 18, y - 8, x + 7, y - 35);
            g.setColor(Color.BLACK);g.fillOval(x - 22, y, 5, 8);g.fillOval(x + 12, y + 5, 5, 8);return;
        }
        if (type == PlantType.CHOMPER) {
            g.setColor(new Color(93,142,44));g.fillOval(x-24,y+23,48,14);g.fillRect(x-4,y,8,31);
            g.setColor(new Color(118,55,157));g.fillOval(x-28,y-31,58,51);g.setColor(new Color(34,38,43));g.fillArc(x-22,y-29,49,43,175,180);
            g.setColor(new Color(246,241,201));for(int i=0;i<5;i++){g.fillPolygon(new int[]{x-19+i*9,x-12+i*9,x-16+i*9},new int[]{y-6,y-6,y+3},3);}return;
        }
        if(type==PlantType.TORCHWOOD){
            g.setColor(new Color(112,66,31));g.fillRoundRect(x-22,y-3,44,39,13,13);g.setColor(new Color(255,134,26));g.fillOval(x-19,y-30,38,42);
            g.setColor(new Color(255,227,69));g.fillOval(x-9,y-23,18,28);g.setColor(Color.BLACK);g.fillOval(x-11,y+8,5,7);g.fillOval(x+7,y+8,5,7);return;
        }
        if (type == PlantType.PEASHOOTER || type==PlantType.SNOW_PEA || type==PlantType.REPEATER || type==PlantType.GATLING_PEA) {
            drawPeashooter(g,x,y);if(type==PlantType.SNOW_PEA){g.setColor(new Color(85,180,241,170));g.fillOval(x-22,y-23,43,36);}return;
        }
        g.setStroke(new BasicStroke(6));
        line(g, x, y + 29, x, y - 5, new Color(58, 125, 50));
        g.setColor(new Color(58, 135, 47));
        g.fillOval(x - 25, y + 14, 26, 12);
        g.fillOval(x + 1, y + 18, 26, 12);
        g.setColor(new Color(248, 194, 43));
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            g.fillOval(x + (int) (Math.cos(angle) * 22) - 9, y - 9 + (int) (Math.sin(angle) * 22) - 9, 18, 18);
        }
        g.setColor(new Color(128, 76, 36));
        g.fillOval(x - 21, y - 30, 42, 42);
        g.setColor(new Color(216, 145, 64));
        g.fillOval(x - 18, y - 27, 36, 36);
        g.setColor(INK);
        g.fillOval(x - 9, y - 16, 4, 7);
        g.fillOval(x + 5, y - 16, 4, 7);
        g.setStroke(new BasicStroke(2));
        g.drawArc(x - 9, y - 11, 18, 15, 190, 160);
        if(type==PlantType.MARIGOLD){g.setFont(new Font("Microsoft YaHei",Font.BOLD,11));g.drawString("金盏花",x-17,y+47);}
    }

    private void drawMushroomFallback(Graphics2D graphics,int x,int y,double size,boolean asleep){
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y+35);g.scale(size,size);g.setColor(new Color(241,207,126));g.fillRoundRect(-17,-37,34,37,15,15);
        g.setColor(new Color(209,146,44));g.fillArc(-34,-66,68,56,0,180);g.fillOval(-34,-40,68,17);g.setColor(new Color(253,225,137));g.fillOval(-16,-59,13,9);g.fillOval(13,-45,10,7);g.setColor(new Color(57,42,34));
        if(asleep){g.setStroke(new BasicStroke(2));g.drawLine(-10,-20,-3,-20);g.drawLine(4,-20,11,-20);}else{g.fillOval(-10,-25,4,7);g.fillOval(5,-25,4,7);}g.dispose();
    }
    private void drawPeashooter(Graphics2D g, int x, int y) {
        if (assets.draw(GameAssets.Key.PEASHOOTER, g, x - 36, y - 32, 72, 72, model.getElapsed())) { return; }
        g.setColor(new Color(72, 109, 45, 55));
        g.fillOval(x - 29, y + 24, 60, 14);
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(g, x - 2, y + 25, x, y - 4, new Color(47, 111, 52));
        g.setColor(new Color(58, 132, 55));
        g.fillOval(x - 29, y + 12, 29, 14);
        g.fillOval(x + 1, y + 15, 30, 14);
        g.setColor(new Color(48, 113, 53));
        g.fillOval(x - 23, y - 25, 46, 42);
        g.setColor(new Color(112, 182, 74));
        g.fillOval(x - 20, y - 23, 41, 36);
        g.setColor(new Color(95, 162, 65));
        g.fillRoundRect(x + 7, y - 18, 27, 25, 12, 12);
        g.setColor(new Color(43, 98, 48));
        g.fillOval(x + 24, y - 16, 13, 22);
        g.setColor(new Color(28, 68, 38));
        g.fillOval(x + 28, y - 11, 6, 13);
        g.fillOval(x - 6, y - 16, 6, 9);
        g.setColor(Color.WHITE);
        g.fillOval(x - 5, y - 15, 2, 3);
    }

    // 旧图集的基础单位；各体型再用ActorGeometry换算，始终围绕脚底缩放。
    static final double ZOMBIE_SIZE = pvz.model.ActorGeometry.ZOMBIE_SCALE;
    static Graphics2D zombieGraphics(Graphics2D graphics,double x,double baseline){
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,baseline);g.scale(ZOMBIE_SIZE,ZOMBIE_SIZE);g.translate(-x,-baseline);return g;
    }
    private void drawZombie(Graphics2D graphics, Zombie zombie) {
        int baseline=model.zombieVisualBaseline(zombie.getRow())-(zombie instanceof BungeeZombie?RoofThreatArt.LAWN_HANG_LIFT:0)
                -(zombie.isBlownAway()?(int)(zombie.getBlowAge()*zombie.getBlowAge()*65):0);
        Graphics2D g=(Graphics2D)graphics.create();
        if(zombie.isEntangled()){
            // 保持水面裁切线不动，只把身体往下拖，不能把整张贴图透明淡出。
            int waterline=baseline+4;g.clipRect((int)zombie.getX()-180,waterline-350,360,350);g.translate(0,zombie.getKelpSink());
        }
        double scale=ZOMBIE_SIZE*pvz.model.ActorGeometry.zombieSize(zombie);
        double direction=zombie.isHypnotized() && !(zombie instanceof pvz.model.DiggerZombie && zombie.isFacingRight())?-1:1;
        g.setRenderingHint(SpriteBlitter.HYPNOTIZED,zombie.isHypnotized());
        g.translate(zombie.drawX(renderFraction)-zombie.getX()*scale*model.actorWidthScale()*direction,
                baseline*(1-scale)-zombie.getLadderAltitude()*scale+zombie.getLaneDrawOffset());
        g.scale(scale*model.actorWidthScale()*direction,scale);
        try{
            boolean swimming=model.isSwimming(zombie);
            assets.localCharacters.aquatic.grab(g,zombie,baseline,false);
            if(zombie.isFrozen()){assets.iceShroom.trap(g,zombie,baseline,false);}
            if(zombie instanceof pvz.model.SnorkelZombie snorkel){
                if(!assets.localCharacters.snorkel(g,snorkel,baseline,swimming,false)){
                    SurvivalCharacterArt.snorkel(g,snorkel,baseline,swimming,model.getElapsed());
                }
            }else if(zombie instanceof pvz.model.BalloonZombie || zombie instanceof pvz.model.DiggerZombie || zombie instanceof pvz.model.BungeeZombie || zombie instanceof pvz.model.CatapultZombie || zombie instanceof pvz.model.DolphinRiderZombie){
                assets.drawZombie(g,zombie,baseline,model.getElapsed());
            }else if(!model.isWaterRow(zombie.getRow()) || !assets.pool.duck(g,zombie,baseline,swimming)){
                if(swimming){
                    int x=(int)zombie.getX();
                    Graphics2D body=(Graphics2D)g.create();
                    body.clipRect(x-80,baseline-130,160,130);body.translate(0,PoolArt.SWIM_DEPTH);
                    drawZombieAtOriginalSize(body,zombie);body.dispose();
                    g.setColor(new Color(254,202,52));g.fillOval(x-32,baseline-16,59,17);
                    g.fillOval(x-39,baseline-26,20,20);
                    g.setColor(new Color(230,123,39));g.fillOval(x-46,baseline-17,14,7);
                }else{drawZombieAtOriginalSize(g,zombie);}
            }
            if(zombie instanceof BungeeZombie bungee && bungee.getHeldPlant()!=null){
                drawBungeePlant(graphics,bungee.getHeldPlant(),(int)Math.round(bungee.getAltitude()*scale));
                assets.roofArt.bungeeHands(g,bungee,baseline);
            }
            if(zombie.isFrozen()){assets.iceShroom.trap(g,zombie,baseline,true);}
            else if(zombie.isChilled()){
                // 少量霜光说明仍在减速，不用大块冰层遮住角色或护甲。
                double time=model.getElapsed(),fade=Math.min(1,zombie.getChillSeconds());int x=(int)zombie.getX(),y=model.zombieVisualBaseline(zombie.getRow())-40;
                g.setColor(new Color(218,245,255,(int)(110*fade)));g.setStroke(new BasicStroke(1.2f));
                for(int i=0;i<2;i++){int px=x-14+i*23,py=y-28+i*21;double pulse=.45+.55*Math.sin(time*3.2+x*.04+i*2);if(pulse>.4){int arm=2+(int)(pulse*2);g.drawLine(px-arm,py,px+arm,py);g.drawLine(px,py-arm,px,py+arm);}}
            }
            drawButter(g,zombie,baseline,swimming);
            assets.localCharacters.aquatic.grab(g,zombie,baseline,true);
        }finally{g.dispose();}
    }
    private void drawBungeePlant(Graphics2D g,Plant cargo,int lift){
        PlantType type=visiblePlantType(cargo);
        int row=cargo.getRow(),col=cargo.getCol();
        int x=model.plantVisualX(type,row,col),y=plantDrawY(type,row,col)-lift;
        if(cargo instanceof Pumpkin shell && !cargo.isTransforming()){
            Graphics2D carried=actorGraphics(g,x,y);
            carried.setRenderingHint(SpriteBlitter.IMITATED,shell.isImitated());
            assets.drawPumpkinLayer(carried,x,y,shell.getAnimationTime(),shell.getDamageStage(),true);
            assets.drawPumpkinLayer(carried,x,y,shell.getAnimationTime(),shell.getDamageStage(),false);
            carried.dispose();
        }else{drawLivingPlant(g,cargo,x,y);}
        drawCoffeeOverlay(g,cargo,model.plantVisualX(PlantType.COFFEE_BEAN,row,col),
                plantDrawY(PlantType.COFFEE_BEAN,row,col)-lift);
    }
    void drawButter(Graphics2D g,Zombie zombie,int baseline,boolean swimming){
        if(!zombie.isButtered()){return;}
        var head=pvz.model.ActorGeometry.unscaledHead(zombie);
        int x=(int)Math.round(zombie.getX()+head.x());
        double depth=zombie instanceof pvz.model.DolphinRiderZombie?0:PoolArt.SWIM_DEPTH*zombie.getWaterDepth(swimming);
        int y=(int)Math.round(baseline+head.y()+depth);
        // 黄油跟随同一套头部坐标，屋顶只改变角色脚底的高度。
        double scale=zombie instanceof pvz.model.GargantuarZombie?1.2:zombie instanceof pvz.model.ImpZombie?.65:1;
        int w=(int)(48*scale),h=(int)(45*scale);
        if(!assets.draw(GameAssets.Key.BUTTER_SPLAT,g,x-w/2,y-(int)(32*scale),w,h,0)){
            g.setColor(new Color(255,226,105));g.fillRoundRect(x-w/2,y-h/2,w,h,7,7);
        }
    }
    private void drawZombieAtOriginalSize(Graphics2D g, Zombie zombie) {
        drawZombieAtBaseline(g,zombie,model.zombieVisualBaseline(zombie.getRow()),model.getElapsed());
    }
    void drawZombieAtBaseline(Graphics2D g,Zombie zombie,int baseline,double time){
        int x = (int) zombie.getX();
        int y=baseline-40;
        if(zombie instanceof pvz.model.PogoZombie pogo){
            if(assets.drawZombie(g,zombie,baseline,time)){return;}
            var body=(Graphics2D)g.create();
            body.translate(x,y-17-pogo.getAltitude());body.scale(1.4,1.4);
            drawZombieFallback(body,0,0,pogo.isEating(),pogo.isArmLost(),false);
            if(pogo.hasPogo()){
                body.setColor(new Color(178,30,29));body.fillRoundRect(-8,3,7,39,4,4);
                body.setColor(new Color(79,87,81));body.fillRoundRect(-18,22,27,5,4,4);
            }
            body.dispose();return;
        }
        if(zombie instanceof pvz.model.GargantuarZombie || zombie instanceof pvz.model.JackInTheBoxZombie || zombie instanceof pvz.model.ImpZombie || zombie instanceof pvz.model.DancingZombie || zombie instanceof pvz.model.BackupDancerZombie){
            if(assets.drawZombie(g,zombie,baseline,time)){return;}Graphics2D body=(Graphics2D)g.create();
            double scale=zombie instanceof pvz.model.GargantuarZombie?1.55:zombie instanceof pvz.model.ImpZombie?.57:1;
            body.translate(x,y+40-(zombie instanceof pvz.model.ImpZombie imp?imp.getAltitude():0));body.scale(scale,scale);drawZombieFallback(body,0,-38,zombie.isEating(),zombie.isArmLost(),false);
            if(zombie instanceof pvz.model.GargantuarZombie){body.setColor(new Color(100,81,48));body.fillRect(-39,-71,13,80);}
            if(zombie instanceof RedEyeGargantuarZombie){body.setColor(new Color(218,28,32));body.fillOval(-16,-59,4,5);body.fillOval(3,-58,4,5);}
            if(zombie instanceof pvz.model.JackInTheBoxZombie){body.setColor(new Color(161,65,53));body.fillRect(-33,-55,35,29);body.setColor(new Color(241,207,124));body.drawRect(-33,-55,35,29);}
            if(zombie instanceof pvz.model.DancingZombie || zombie instanceof pvz.model.BackupDancerZombie){body.setColor(zombie instanceof pvz.model.DancingZombie?new Color(142,30,34):new Color(95,40,126));body.setFont(new Font("Microsoft YaHei",Font.BOLD,12));body.drawString(zombie instanceof pvz.model.DancingZombie?"舞王":"伴舞",-14,16);}body.dispose();return;
        }
        if(zombie instanceof pvz.model.Zomboni){
            if(assets.drawZombie(g,zombie,baseline,time)){return;}
            if(assets.draw(GameAssets.Key.ZAMBONI,g,x-72,y-108,156,151,time)){return;}
            g.setColor(new Color(183,50,37));g.fillRoundRect(x-64,y-46,132,66,13,13);g.setColor(new Color(50,48,48));g.fillOval(x-52,y+5,36,36);g.fillOval(x+30,y+5,36,36);
            g.setColor(new Color(149,171,121));g.fillOval(x+6,y-99,38,40);g.setColor(new Color(49,67,63));g.fillRect(x+11,y-64,32,41);return;
        }
        boolean cone = zombie instanceof ConeheadZombie && ((ConeheadZombie) zombie).hasCone();
        boolean flag = zombie instanceof FlagZombie;
        SpriteBlitter.drawAt(g,ZOMBIE_SHADOW,x-20,y+34);
        if(assets.drawZombie(g,zombie,baseline,time)){return;}
        Graphics2D body = (Graphics2D) g.create();
        body.translate(x, y - 17);
        body.scale(1.4, 1.4);
        boolean nutHead = zombie instanceof pvz.model.WallNutZombie nut && nut.getArmor()>0;
        drawZombieFallback(body, 0, 0, zombie.isEating(), zombie.isArmLost(), cone,
                cone ? ((ConeheadZombie) zombie).getConeStage() : 3, nutHead);
        if(nutHead){ drawFallbackNutHead(body,(pvz.model.WallNutZombie)zombie); }
        if (zombie instanceof pvz.model.BucketheadZombie bucket && bucket.getArmor() > 0) {
            body.setColor(new Color(167, 174, 180));
            body.fillPolygon(new int[]{-25, 21, 15, -18}, new int[]{-28, -28, -56, -56}, 4);
            body.setStroke(new BasicStroke(2));body.setColor(new Color(76, 81, 89));
            body.drawLine(-25, -28, 21, -28);
            if(bucket.getBucketStage()>0){body.drawLine(-8,-52,-3,-39);}
            if(bucket.getBucketStage()>1){body.drawLine(9,-51,3,-42);}
        }
        if (flag) { drawFlag(body); }
        if(zombie instanceof pvz.model.FootballZombie football){
            body.setColor(zombie instanceof pvz.model.BlackFootballZombie?new Color(35,35,42):new Color(174,38,35));body.fillRoundRect(-21,-4,42,31,9,9);body.setColor(new Color(240,229,199));body.fillRect(-17,7,34,4);
            if(football.getArmor()>0){body.setColor(zombie instanceof pvz.model.BlackFootballZombie?new Color(28,29,38):new Color(191,42,40));body.fillArc(-25,-43,49,32,0,180);body.setColor(Color.LIGHT_GRAY);body.setStroke(new BasicStroke(2));body.drawLine(-25,-24,-4,-14);}
        }
        if(zombie instanceof pvz.model.NewspaperZombie paper && paper.getPaper()>0){
            body.setColor(new Color(222,219,193));body.fillRect(-29,-10,43,32);body.setColor(new Color(89,89,76));body.setStroke(new BasicStroke(1));
            for(int line=0;line<5;line++){body.drawLine(-25,-5+line*5,10,-5+line*5);}
        }else if(zombie instanceof pvz.model.NewspaperZombie paper && paper.isMad()){
            body.setColor(new Color(210,45,39));body.fillOval(-17,-22,6,5);body.fillOval(3,-21,6,5);
        }
        if(zombie instanceof pvz.model.ScreenDoorZombie door && door.getShield()>0){
            body.setColor(new Color(104,110,116));body.fillRoundRect(-38,-52,29,85,3,3);
            body.setColor(new Color(176,184,184));body.fillRect(-34,-47,21,56);body.setColor(Color.DARK_GRAY);
            for(int row=-43;row<6;row+=7){body.drawLine(-34,row,-13,row);}body.fillOval(-17,14,3,3);
        }
        body.dispose();
    }

    private void drawZombieFallback(Graphics2D g, int x, int y, boolean eating, boolean armLost, boolean cone) {
        drawZombieFallback(g, x, y, eating, armLost, cone, cone ? 0 : 3);
    }

    private void drawZombieFallback(Graphics2D g, int x, int y, boolean eating, boolean armLost, boolean cone, int stage) {
        drawZombieFallback(g,x,y,eating,armLost,cone,stage,false);
    }

    private void drawZombieFallback(Graphics2D g, int x, int y, boolean eating, boolean armLost, boolean cone, int stage, boolean nutHead) {
        g.setColor(new Color(56, 77, 46, 65));
        g.fillOval(x - 25, y + 31, 53, 11);
        g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(g, x - 8, y + 20, x - 13, y + 34, new Color(62, 69, 78));
        line(g, x + 10, y + 21, x + 15, y + 34, new Color(62, 69, 78));
        rounded(g, x - 19, y - 5, 39, 33, 9, new Color(112, 88, 77));
        g.setColor(new Color(226, 215, 188));
        g.fillRect(x - 5, y - 4, 12, 20);
        g.setColor(new Color(162, 69, 47));
        g.fillPolygon(new int[]{x - 1, x + 5, x + 9, x + 2}, new int[]{y - 2, y - 2, y + 15, y + 20}, 4);
        if (!armLost) { line(g, x - 14, y + 1, x - 32, y + (eating ? -5 : 8), new Color(127, 145, 102)); }
        if (nutHead) { return; }
        g.setColor(new Color(112, 137, 97));
        g.fillRoundRect(x - 22, y - 33, 42, 34, 15, 15);
        g.setColor(new Color(151, 167, 120));
        g.fillRoundRect(x - 20, y - 32, 37, 29, 13, 13);
        g.setColor(new Color(246, 242, 211));
        g.fillOval(x - 18, y - 25, 12, 12);
        g.fillOval(x + 1, y - 24, 12, 12);
        g.setColor(new Color(49, 61, 41));
        g.fillOval(x - 16, y - 21, 4, 5);
        g.fillOval(x + 3, y - 20, 4, 5);
        g.fillRoundRect(x - 13, y - 8, 20, eating ? 8 : 4, 3, 3);
        g.setColor(new Color(235, 227, 192));
        g.fillRect(x - 8, y - 8, 4, 4);
        g.fillRect(x + 1, y - 8, 4, 3);
        if (cone) {
            Graphics2D hat = (Graphics2D) g.create();
            int top = stage == 0 ? -55 : stage == 1 ? -44 : -35;
            hat.clipRect(x - 26, y + top, 53, -29 - top + 2);
            hat.setColor(new Color(231, 123, 32));
            hat.fillPolygon(new int[]{x - 23, x + 19, x + 8}, new int[]{y - 29, y - 29, y - 55}, 3);
            hat.setStroke(new BasicStroke(4));
            line(hat, x - 16, y - 37, x + 13, y - 37, new Color(250, 227, 189));
            hat.dispose();
        }
    }

    private void drawFallbackNutHead(Graphics2D g, pvz.model.WallNutZombie nut) {
        boolean tall = nut instanceof pvz.model.TallNutZombie;
        int top = tall ? -65 : -45;
        int left = nut.isEating() ? -28 : -20;
        g.setColor(new Color(150,100,51));
        g.fillOval(left,top,39,4-top);
        g.setColor(new Color(220,169,85));
        g.fillOval(left+3,top+3,33,-1-top);
        g.setColor(new Color(246,235,199));
        g.fillOval(left+6,top+13,9,11);
        g.fillOval(left+18,top+15,8,10);
        g.setColor(INK);
        g.fillOval(left+8,top+16,3,4);
        g.fillOval(left+20,top+18,3,4);
        if(nut.getNutStage()>0){g.drawPolyline(new int[]{left+30,left+25,left+31,left+24},new int[]{top+5,top+12,top+22,top+30},4);}
        if(nut.getNutStage()>1){g.drawPolyline(new int[]{left+4,left+10,left+5,left+12},new int[]{-18,-12,-5,1},4);}
    }

    private void drawOverlayEffects(Graphics2D g,java.util.List<VisualEffect> effects,boolean explosions){
        for (VisualEffect effect : effects) {
            var kind=effect.getKind();
            if(explosions!=(kind==VisualEffect.Kind.EXPLOSION || kind==VisualEffect.Kind.COB_EXPLOSION)
                    || kind==VisualEffect.Kind.BLAST_MARK || kind==VisualEffect.Kind.CRUSHED_PLANT
                    || BattleRenderOrder.followsRow(kind)){continue;}
            if(kind==VisualEffect.Kind.COB_EXPLOSION){
                assets.cobArt.impact(g,(int)effect.getX(),(int)effect.getWorldY(),effect.getAge());continue;
            }
            drawFieldEffect(g,effect,model);
        }
    }

    void drawFieldEffect(Graphics2D g,VisualEffect effect,GameModel scene){
        if(plantingArt.draw(g,effect,scene)){return;}
        Graphics2D fx = (Graphics2D) g.create();
        fx.setRenderingHint(SpriteBlitter.HYPNOTIZED,effect.wasHypnotized());
        if(effect.wasHypnotized() && !"digger".equals(effect.getMonsterKind())){fx.translate(2*effect.getX(),0);fx.scale(-1,1);}
        double progress = effect.getProgress();
        int x = (int) effect.getX();
        int y = rowCenter(effect.getRow());
        switch(effect.getKind()){
            case ZOMBIE_DEATH,CHARRED,MOWED,MOWER_PUFF,ARM_DROP,CONE_DROP,BUCKET_DROP,DOOR_DROP,FOOTBALL_HELMET,ZAMBONI_DEATH,LADDER_DROP,NUT_DROP ->
                    y+=scene.zombieVisualBaseline(effect.getRow())-(rowCenter(effect.getRow())+40);
            default -> { }
        }
        if(!scene.isRoof() && "bungee".equals(effect.getMonsterKind())){y-=RoofThreatArt.LAWN_HANG_LIFT;}
        switch(effect.getKind()){
            case ZOMBIE_DEATH,CHARRED,MOWED,MOWER_PUFF,ARM_DROP,CONE_DROP,BUCKET_DROP,DOOR_DROP,FOOTBALL_HELMET,ZAMBONI_DEATH,LADDER_DROP,NUT_DROP -> {
                double base=scene.isRoof()?pvz.model.ActorGeometry.ROOF_ZOMBIE_SCALE:ZOMBIE_SIZE;
                double size=base*effect.getActorSize();fx.translate(x,y+40);fx.scale(size*scene.actorWidthScale(),size);fx.translate(-x,-y-40);
            }
            default -> { }
        }
        fx.translate(0,-effect.getLadderFallOffset());
        float opacity = effect.getKind()==VisualEffect.Kind.ZAMBONI_DEATH?1:(float) (progress < 0.65 ? 1 : (1 - progress) / 0.35);
        fx.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, opacity)));
        switch (effect.getKind()) {
            case SQUASH_DUST -> assets.roofArt.squashDust(fx,effect,y);
            case ZAMBONI_DEATH -> assets.drawCarDeath(fx,effect,y+40);
            case CRUSHED_PLANT -> { /* 已在地面层绘制。 */ }
            case MELON_HIT -> assets.drawMelonImpact(fx,x,y,effect.getAge(),effect.getPlantType()==PlantType.WINTER_MELON);
            case LADDER_DROP -> assets.ladderArt.drop(fx,effect,y+40);
            case BUCKET_DROP -> assets.drawBucketDrop(fx,effect,y+40);
            case DOOR_DROP -> assets.drawDoorDrop(fx,effect,y+40);
            case KELP_SPLASH -> {
                int splashY=plantDrawY(PlantType.TANGLE_KELP,effect.getRow(),effectPlantColumn(effect))+35;
                Graphics2D water=actorGraphics(fx,x,splashY);assets.localCharacters.aquatic.splash(water,x,splashY,effect.getAge());water.dispose();
            }
            case SWALLOWED -> { /* 吞入口中不生成倒地尸体。 */ }
            case FOOTBALL_HELMET -> {
                double age=effect.getAge();int hx=(int)(x-28*age),hy=(int)Math.min(y+27,y-92-40*age+150*age*age);
                Graphics2D hat=(Graphics2D)fx.create();hat.rotate(age*2,hx,hy);assets.draw(effect.isBlackFootball()?GameAssets.Key.BLACK_HELMET:GameAssets.Key.FOOTBALL_HELMET,hat,hx-26,hy-25,53,50,0);hat.dispose();
            }
            case ICE_HIT -> {
                for(int i=0;i<6;i++){
                    double angle=i*Math.PI/3+.2,range=3+progress*20;
                    int px=x+(int)(Math.cos(angle)*range),py=y-14+(int)(Math.sin(angle)*range);
                    fx.setColor(effect.isChilledTarget()?(i%2==0?new Color(223,249,255):new Color(108,202,248)):new Color(219,229,226));
                    int size=Math.max(1,(int)(3*(1-progress)));fx.fillPolygon(new int[]{px,px+size,px,px-size},new int[]{py-size-1,py,py+size,py},4);
                }
            }
            case ARM_DROP -> {
                if (!assets.bossArt.pogoArm(fx,effect,y+40) && !assets.drawAdvancedArm(fx,effect,y+40)
                        && !assets.drawFallingPart(fx, effect, y + 40, true)) {
                    fx.translate(x - 24 - 14 * progress, y + 3 + 35 * progress);
                    fx.rotate(progress * 2.0);
                    fx.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    line(fx, -7, -8, 6, 3, new Color(112, 88, 77));
                    fx.setColor(new Color(145, 162, 115));
                    fx.fillOval(2, -1, 14, 10);
                }
            }
            case NUT_DROP -> {
                if(assets.drawNutShellDrop(fx,effect,y+40)){break;}
                double age=effect.getAge(),hx=x+18*age,hy=Math.min(y+29,y-77-24*age+130*age*age);
                Graphics2D shell=(Graphics2D)fx.create();shell.translate(hx,hy);shell.rotate(age*2.2);
                if(effect.getPlantType()==PlantType.TALL_NUT){shell.scale(.88,.88);assets.poolDefense.tallNut(shell,0,0,0,2);shell.dispose();break;}
                if(!assets.draw(GameAssets.Key.WALL_CRACK2,shell,-23,-31,46,59,0)){shell.setColor(new Color(183,132,66));shell.fillOval(-20,-28,40,56);}shell.dispose();
            }
            case CONE_DROP -> {
                if (!assets.drawFallingPart(fx, effect, y + 40, false)) {
                    fx.translate(x + 15 + progress * 22, y - 47 + progress * progress * 86);
                    fx.rotate(progress * 1.8);
                    drawCone(fx);
                }
            }
            case ZOMBIE_DEATH -> {
                if("snorkel".equals(effect.getMonsterKind())){
                    double p=effect.getProgress();
                    if(!assets.localCharacters.snorkelDeath(fx,x,y+40,p)){
                        fx.setComposite(AlphaComposite.SrcOver.derive((float)(1-p)));
                        fx.rotate(-.78*p,x,y+40);
                        SurvivalCharacterArt.diver(fx,x,y+40,scene.isPoolWaterAt(effect.getRow(),effect.getX()),
                            false,1-p,effect.getAge(),false,effect.wasArmLost());
                    }
                }else if("bungee".equals(effect.getMonsterKind()) || "dolphin".equals(effect.getMonsterKind()) || !scene.isPoolWaterAt(effect.getRow(),effect.getX()) || !assets.pool.duckDeath(fx,effect,x,y+40)){
                    drawZombieDeath(fx, effect, x, y);
                }
            }
            case MINE_DEATH,VANISHED -> { /* 无尸体；仍保留逻辑收尾，用于最后一只敌人的奖励落点。 */ }
            case MOWED, MOWER_PUFF -> {if(!assets.drawHeavyEffect(fx,effect,x,y+40,true)){deathArt.draw(fx,effect,x,y+40);}}
            case PLANT_DEATH -> drawPlantEaten(fx, effect, effectPlantX(scene,effect), effectPlantY(scene,effect));
            case BLASTED_PLANT -> {
                int px = effectPlantX(scene,effect), py = effectPlantY(scene,effect);
                Graphics2D fragment=(Graphics2D)fx.create();fragment.translate(px+(progress-.5)*12,py);fragment.rotate(progress*.15);fragment.translate(-px,-py);drawPlantAtTime(fragment,effect.getPlantType(),px,py,0);fragment.dispose();
            }
            case JACK_EXPLOSION -> jackExplosionArt.draw(fx,x,y-15,effect.getAge());
            case EXPLOSION -> {
                if (effect.getPlantType() == PlantType.POTATO_MINE) { drawMineExplosion(fx, x, y, effect.getAge()); }
                else if (effect.getPlantType() == PlantType.DOOM_SHROOM) {
                    DoomShroomArt.cloud(assets, fx, effectPlantX(scene,effect), effectPlantY(scene,effect), effect.getAge());
                }
                else if (effect.getPlantType() == PlantType.JALAPENO) {
                    JalapenoArt.fire(assets,g,effect.getRow(),effect.getAge(),scene.isPool());
                }
                else { explosionArt.draw(fx,x,y-12,effect.getAge()); }
            }
            case GRAVE_DUST, GRAVE_CRUMBLE -> assets.graves.dust(fx,x,(int)effect.getWorldY(),effect);
            case FUME_CLOUD, GLOOM_CLOUD -> assets.fumes.cloud(fx,effect,x,(int)Math.round(effect.getWorldY()));
            case ICE_BURST -> assets.iceShroom.burst(fx,x,y,progress);
            case ICE_RELEASE -> assets.iceShroom.release(fx,x,y+40,progress);
            case POGO_DROP -> assets.bossArt.pogoDrop(assets,fx,effect,x,y+40);
            case BLAST_MARK -> { /* 爆炸痕迹位于植物和角色下方的地面层。 */ }
            case CHARRED -> {
                fx.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)(Math.min(1,effect.getAge()/.08)*Math.min(1,(1-progress)/.12))));
                if(assets.drawHeavyEffect(fx,effect,x,y+40,true)){break;}
                if("imp".equals(effect.getMonsterKind())){fx.translate(x,y+40);fx.scale(.57,.57);fx.translate(-x,-y-40);}
                if (!assets.drawCharred(fx, x, y+40, effect.getAge())) {
                    fx.setColor(new Color(34, 30, 27));fx.fillOval(x - 20, y - 65, 38, 40);fx.fillRoundRect(x - 16, y - 25, 33, 66, 6, 6);
                }
            }
        }
        fx.dispose();
    }

    private void drawZombieDeath(Graphics2D g, VisualEffect effect, int x, int y) {
        if("catapult".equals(effect.getMonsterKind())){assets.drawHeavyEffect(g,effect,x,y+40,true);return;}
        double age = effect.getAge();
        double progress = effect.getProgress();
        float fade = (float) Math.max(0, Math.min(1, (1 - progress) / 0.18));
        double blend = Math.max(0, Math.min(1, (age - 0.14) / 0.16));
        blend = blend * blend * (3 - 2 * blend);
        // 在死亡坐标直接过渡，不能先向右退一步再倒地。
        if (blend < 1) {
            Graphics2D living = (Graphics2D) g.create();
            living.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade * (float) (1 - blend)));
            if (!assets.drawLastPose(living, effect, x, y + 40)) {
                living.translate(x, y - 17);
                living.scale(1.4, 1.4);
                drawZombieFallback(living, 0, 0, effect.wasEating(), effect.wasArmLost(), false);
            }
            living.dispose();
        }
        if (blend > 0) {
            Graphics2D dying = (Graphics2D) g.create();
            dying.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade * (float) blend));
            double animationTime = Math.max(0, (age - 0.14) * 0.90);
            boolean pole = effect.wasPoleVaulter() && assets.drawPoleDeath(dying, x, y + 40, animationTime);
            boolean advanced=!pole && assets.drawAdvancedDeath(dying,effect,x,y+40);
            boolean heldFlag = !pole && !advanced && effect.wasFlag() && assets.drawFlagDeath(dying, x, y + 40, animationTime, effect.wasArmLost());
            if (pole) { /* 撑杆僵尸使用自己的运动服倒地动作和头部。 */ }
            else if(advanced){ /* 原版运动服/西装死亡动作，保持完整角色。 */ }
            else if (heldFlag || !effect.wasFlag() && assets.drawDeathBody(dying, x, y + 40, animationTime)) {
                assets.drawDeathHead(dying, x, y + 40, Math.max(0, (age - 0.22) * 0.90));
            } else {
                dying.translate(x, y + 39);
                dying.rotate(-Math.PI / 2 * Math.min(1, animationTime / 0.75));
                dying.scale(1.4, 1.4);
                drawZombieFallback(dying, 0, -40, false, effect.wasArmLost(), false);
                if (effect.wasFlag()) { dying.translate(0, -40);drawFlag(dying); }
            }
            dying.dispose();
        }
    }

    private void drawPlantEaten(Graphics2D g, VisualEffect effect, int x, int y) {
        double progress = effect.getProgress();
        // 不再旋转、缩小整株植物。先留下极短的最后姿态，再显示碎叶与落地尘屑。
        if (progress < 0.28) {
            Graphics2D last = (Graphics2D) g.create();
            last.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - progress / 0.28)));
            Area remaining = new Area(new java.awt.Rectangle(x - 38, y - 35, 76, 77));
            remaining.subtract(new Area(new Ellipse2D.Double(x + 15 - 18 * progress, y - 28, 35, 40)));
            last.clip(remaining);
            drawPlantAtTime(last, effect.getPlantType(), x, y, effect.getPoseTime());
            last.dispose();
        }
        float alpha = (float) Math.max(0, 1 - progress);
        Graphics2D debris = (Graphics2D) g.create();
        debris.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        debris.setColor(new Color(181, 180, 105, 110));
        int puff = (int) (14 + progress * 23);
        debris.fillOval(x - puff / 2, y + 29, puff, 9);
        for (int i = 0; i < 9; i++) {
            double side = (i % 2 == 0 ? -1 : 1);
            double px = x + side * (4 + i * 1.9) * progress;
            double py = y + 14 + i % 3 * 5 - Math.sin(progress * Math.PI) * (10 + i)
                    + progress * progress * 23;
            Graphics2D leaf = (Graphics2D) debris.create();
            leaf.translate(px, Math.min(y + 35, py));
            leaf.rotate(side * (0.3 + progress * 1.1));
            leaf.setColor(i % 3 == 0 && effect.getPlantType() == PlantType.SUNFLOWER
                    ? new Color(230, 182, 54) : new Color(78 + i * 5, 128 + i * 3, 49));
            leaf.fillOval(-4, -2, 8 - i % 3, 4);
            leaf.dispose();
        }
        debris.dispose();
    }

    private int rowCenter(int row) { return row * GameConfig.CELL_HEIGHT + GameConfig.CELL_HEIGHT / 2; }
    /** 按实际炮身的绘制范围命中，不能把炮头误当成上一排的格子。屋顶使用屋面坐标。 */
    CobCannon readyCannonAt(GameModel scene,double x,double y){
        int map=scene.isRoof()?2:scene.isPool()?1:0;Rectangle footprint=cannonFootprints[map];
        for(int row=scene.getBoardRows()-1;row>=0;row--){for(int col=GameConfig.COLS-1;col>=0;col--){
            Plant plant=scene.getPlant(row,col);
            if(!(plant instanceof CobCannon cannon) || cannon.getCol()!=col || !cannon.isReady() || cannon.isTransforming() || cannon.isHeldByBungee()){continue;}
            if(footprint==null){
                BufferedImage image=new BufferedImage(480,360,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();
                renderScene(g,scene);for(double time:new double[]{0,.4,.8}){drawPlantAtTime(g,PlantType.COB_CANNON,160,190,time);}g.dispose();
                footprint=SpriteBlitter.bounds(image);footprint.translate(-160,-190);footprint.grow(6,6);cannonFootprints[map]=footprint;
            }
            int px=scene.isRoof()?PlantPlacement.roofPottedPlantX(PlantType.COB_CANNON,col):scene.plantVisualX(PlantType.COB_CANNON,row,col);
            int py=scene.isRoof()?PlantPlacement.roofPottedPlantY(PlantType.COB_CANNON,row,col):row*GameConfig.CELL_HEIGHT+GameConfig.CELL_HEIGHT/2+scene.plantVisualOffset(PlantType.COB_CANNON,row,col);
            if(footprint.contains(x-px,y-py)){return cannon;}
        }}return null;
    }
    int plantDrawY(PlantType type,int row,int col) {
        return rowCenter(row)+model.plantVisualOffset(type,row,col);
    }
    private int effectPlantColumn(VisualEffect effect) {
        return Math.max(0,Math.min(GameConfig.COLS-1,(int)(effect.getX()/GameConfig.CELL_WIDTH)));
    }
    private int effectPlantX(GameModel scene,VisualEffect effect) {
        return scene.plantVisualX(effect.getPlantType(), effect.getRow(),effectPlantColumn(effect));
    }
    private int effectPlantY(GameModel scene,VisualEffect effect) {
        return rowCenter(effect.getRow())+scene.plantVisualOffset(effect.getPlantType(),effect.getRow(),effectPlantColumn(effect));
    }
    private int shotPlantY(Projectile shot) {
        int col = (int)(shot.getSourceX() / GameConfig.CELL_WIDTH);
        int fallback=model.plantVisualOffset(shot.getSourceType(),shot.getRow(),col);
        return rowCenter(shot.getRow())+shot.getPlantVisualOffset(fallback);
    }

    private void drawFlag(Graphics2D g) {
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line(g, 12, 2, 20, -9, new Color(112, 88, 77));
        g.setColor(new Color(145, 162, 115)); g.fillOval(15, -16, 10, 10);
        g.setStroke(new BasicStroke(2));
        line(g, 18, -48, 18, 7, new Color(91, 68, 42));
        g.setColor(new Color(184, 56, 45));
        g.fillPolygon(new int[]{18, 44, 37, 18}, new int[]{-48, -45, -28, -30}, 4);
        g.setColor(new Color(234, 226, 198)); g.fillOval(24, -42, 12, 8);
    }

    private void drawCone(Graphics2D g) {
        java.awt.Polygon cone = new java.awt.Polygon(new int[]{-20, 21, 2}, new int[]{16, 16, -28}, 3);
        g.setColor(new Color(222, 116, 27)); g.fillPolygon(cone);
        Graphics2D stripe = (Graphics2D) g.create(); stripe.clip(cone);
        stripe.setColor(new Color(247, 226, 182)); stripe.fillRect(-20, 0, 42, 6); stripe.dispose();
        g.setColor(new Color(151, 80, 27)); g.setStroke(new BasicStroke(2)); g.drawPolygon(cone);
    }

    void drawSun(Graphics2D g, int x, int y, int radius) {
        int size = 2 * (radius + 7);
        if (assets.draw(GameAssets.Key.SUN, g, x - size / 2, y - size / 2, size, size, model.getElapsed())) { return; }
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI / 5;
            line(g, x + (int) (Math.cos(angle) * (radius + 3)), y + (int) (Math.sin(angle) * (radius + 3)),
                    x + (int) (Math.cos(angle) * (radius + 7)), y + (int) (Math.sin(angle) * (radius + 7)),
                    new Color(232, 174, 42));
        }
        g.setColor(new Color(229, 166, 36));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
        g.setColor(new Color(255, 218, 92));
        g.fillOval(x - radius + 3, y - radius + 3, radius * 2 - 6, radius * 2 - 6);
        g.setColor(new Color(255, 243, 170));
        g.fillOval(x - radius / 2, y - radius / 2, radius - 1, radius - 1);
    }

    private void drawStateOverlay(Graphics2D g) {
        if(model.getPuzzleReward()!=null && model.getState()==GameState.WON){return;}
        if(model.isSurvivalTransition()){return;}
        if(model.getVaseChallenge()!=null && model.getState()==GameState.WON){return;}
        if(model.getLawnChallenge()!=null && model.getState()==GameState.WON){return;}
        if (model.getState() == GameState.RUNNING) { return; }
        if (model.getState() == GameState.INTRO) {
            if(model.isChoosingSeeds()){return;}
            String caption = model.getIntroTime() < 6 ? model.getStageName()+" · 看看即将到来的僵尸"
                    : model.getIntroTime() < 6.6 ? "准备……" : model.getIntroTime() < 7.2 ? "安放……" : "种植！";
            centeredText(g, caption, 614, model.getIntroTime() < 6 ? 20 : 37, new Color(255, 236, 157), true);
            return;
        }
        if (model.getState() == GameState.WON) {
            if (model.isRewardOnField()) { drawRewardPacket(g); }
            if (model.isResultRevealed()) { drawLevelResult(g); }
            return;
        }
        g.setColor(new Color(27, 49, 29, 116));
        g.fillRect(0, 106, WIDTH, HEIGHT - 106);
        if (model.getState() == GameState.PAUSED) { return; }
        if (model.getState() == GameState.LOST && !model.isLossInteractive()) {
            if (model.getLostTime() < 6) {
                centeredText(g, "僵尸闯进了房子……", 350, 31, new Color(255, 220, 155), true);
            } else {
                double shake = model.getLostTime() >= 7 && model.getLostTime() < 8 ? Math.sin(model.getLostTime() * 55) * 3 : 0;
                if (!assets.draw(GameAssets.Key.ZOMBIES_WON, g, 300 + (int) shake, 200, 560, 255, 0)) {
                    centeredText(g, "僵尸吃掉了你的脑子！", 355, 39, new Color(221, 48, 31), true);
                }
            }
            return;
        }
        rounded(g, 455, 300, 450, 153, 22, new Color(250, 250, 237));
        String title;
        String detail;
        switch (model.getState()) {
            case READY -> { title = "准备好守护草坪了吗？"; detail = "点击“开始游戏”，建立你的第一道防线"; }
            case PAUSED -> { title = "休息一下，防线已暂停"; detail = "点击“继续游戏”或按空格键恢复"; }
            case WON -> { title = "防守成功！"; detail = "全部 30 只僵尸已被消灭 · 点击“重新开始”再玩"; }
            case LOST -> { title = "僵尸进入了你的房子！"; detail = "每一行都需要植物 · 点击“重新开始”再试一次"; }
            default -> { return; }
        }
        text(g, title, 486, 354, 25, INK, true);
        text(g, detail, 486, 397, 15, MUTED, false);
        text(g, "守住每一行，抵御最终大波", 486, 427, 12, MUTED, false);
    }
    private void drawPuzzleReward(Graphics2D g){
        if(model.getState()==GameState.WON && model.getPuzzleReward()!=null){
            puzzleRewardArt.draw(g,model.getPuzzleReward(),PuzzleRewardArt.origin(model),WIDTH,HEIGHT);
        }
    }

    void drawLevelResult(Graphics2D g) {
        if (!assets.drawStretch(GameAssets.Key.AWARD_BACKGROUND, g, 0, 0, WIDTH, HEIGHT)) {
            g.setPaint(new GradientPaint(0, 0, new Color(147, 83, 40), 0, HEIGHT, new Color(239, 189, 109)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            rounded(g, 345, 105, 470, 453, 16, new Color(116, 56, 23));
            rounded(g, 370, 397, 412, 137, 8, new Color(255, 212, 154));
        }
        String title = model.isSurvival()?"生存："+model.getSurvivalMapName()+" · 挑战成功！":model.isAwardVisible() ? model.getAwardPlants().size()>1?"你获得了两种新植物！":"你获得了一种新植物！" : "冒险关卡全部完成！";
        centeredText(g, title, 66, 29, new Color(255, 221, 117), true);
        if(model.isAwardVisible() && model.getAwardPlants().size()>1){drawTwoPlantAward(g);return;}
        if (model.isAwardVisible()) {
            PlantType reward = model.getAwardPlant();
            if (!drawPlantCard(g,reward,519,143,122,171)) { drawPlant(g, reward, 580, 225); }
            centeredText(g, reward.getName(), 369, 25, new Color(255, 245, 194), true);
            if (reward == PlantType.SUNFLOWER) {
                centeredText(g, "生产阳光，帮助你种植更多植物。", 424, 17, INK, true);
                centeredText(g, "消耗 50 阳光 · 冷却 4 秒", 452, 16, INK, false);
                centeredText(g, "首次 6 秒，之后每 10 秒产出 25 阳光", 480, 16, INK, false);
                centeredText(g, "点击收集；第二关可选择这张卡片", 508, 16, INK, false);
            } else if (reward == PlantType.CHERRY_BOMB) {
                centeredText(g, "炸掉周围的僵尸，适合紧急救场！", 424, 17, INK, true);
                centeredText(g, "消耗 150 阳光 · 冷却 50 秒", 452, 16, INK, false);
                centeredText(g, "1 秒引爆 · 约 3×3 范围 · 伤害 " + (int)pvz.model.CherryBomb.DAMAGE, 480, 16, INK, false);
                centeredText(g, "一次性使用；第三关可选择这张卡片", 508, 16, INK, false);
            } else if(reward==PlantType.POTATO_MINE) {
                centeredText(g, "提前埋好，准备完成后炸掉踩来的僵尸！", 424, 17, INK, true);
                centeredText(g, "消耗 25 阳光 · 冷却 30 秒", 452, 16, INK, false);
                centeredText(g, "约 14 秒准备 · 同行近距离 · 伤害 " + (int)pvz.model.PotatoMine.DAMAGE, 480, 16, INK, false);
                centeredText(g, "一次性使用；第四关小心撑杆跳僵尸", 508, 16, INK, false);
            } else if(reward==PlantType.WALL_NUT) {
                centeredText(g,"坚硬的外壳能长时间阻挡僵尸。",424,17,INK,true);
                centeredText(g,"消耗50阳光 · 冷却30秒 · 生命4000",452,16,INK,false);
                centeredText(g,"受伤后出现两档裂纹，不会主动攻击",480,16,INK,false);
                centeredText(g,"第五关可用；撑杆仍能跳过它",508,16,INK,false);
            } else if(reward==PlantType.ICE_SHROOM){
                centeredText(g,"用寒冰冻住草坪上的僵尸！",424,17,INK,true);
                centeredText(g,"消耗75阳光 · 冷却50秒",452,16,INK,false);
                centeredText(g,"蓄力1秒 · 全场冻结并造成20伤害 · 解冻后减速",480,16,INK,false);
                centeredText(g,"夜间2-5可用；白天需要咖啡豆唤醒",508,16,INK,false);
            } else if(reward==PlantType.DOOM_SHROOM){
                centeredText(g,"大范围爆炸 · 爆炸中心留下弹坑",472,20,INK,true);
                centeredText(g,"夜间2-6可用，白天用咖啡豆唤醒",508,16,INK,false);
            } else if(reward==PlantType.GRAVE_BUSTER){
                centeredText(g,"啃掉墓碑，腾出可以种植的格子！",424,17,INK,true);
                centeredText(g,"消耗75阳光 · 冷却7.5秒",452,16,INK,false);
                centeredText(g,"只能种在墓碑上 · 落下后啃食约4秒",480,16,INK,false);
                centeredText(g,"赶在末波前清掉墓碑，伏兵就无处出现",508,16,INK,false);
            } else if(reward==PlantType.FUME_SHROOM){
                centeredText(g,"喷出可以穿过铁门的紫色烟雾！",424,17,INK,true);
                centeredText(g,"消耗75阳光 · 冷却7.5秒 · 生命300",452,16,INK,false);
                centeredText(g,"前方约四格 · 同行每只僵尸受"+FumePlant.DAMAGE_PER_PULSE+"伤害",480,16,INK,false);
                centeredText(g,"夜间2-3可用，白天需要咖啡豆唤醒",508,16,INK,false);
            } else if(reward==PlantType.PUFF_SHROOM){
                centeredText(g,"免费的近距离防守伙伴！",424,17,INK,true);
                centeredText(g,"消耗0阳光 · 冷却7.5秒 · 生命300",452,16,INK,false);
                centeredText(g,"约三格射程 · 每1.5秒发射20伤害孢子",480,16,INK,false);
                centeredText(g,"夜间2-2可用，白天会睡觉；孢子不会被点燃",508,16,INK,false);
            } else if(reward==PlantType.SUN_SHROOM){
                centeredText(g,"夜间的阳光来源，会慢慢长大！",424,17,INK,true);
                centeredText(g,"消耗25阳光 · 冷却7.5秒 · 生命300",452,16,INK,false);
                centeredText(g,"先产15阳光，约120秒后长大产25阳光",480,16,INK,false);
                centeredText(g,"接下来进入夜间2-1；夜间没有天空阳光",508,16,INK,false);
            } else {
                centeredText(g,"发射冰豌豆，减慢僵尸的移动和啃食。",424,17,INK,true);
                centeredText(g,"消耗175阳光 · 冷却7.5秒 · 伤害20",452,16,INK,false);
                centeredText(g,"减速50%，持续10秒；再次命中刷新时间",480,16,INK,false);
                centeredText(g,"第六关可用；铁门未破时能挡住寒冷",508,16,INK,false);
            }
        } else {
            if(!assets.drawSilverTrophy(g,522,128,116,200)){drawSilverTrophyFallback(g,580,225,190);}
            centeredText(g, model.hasEndlessCertification()?"无尽生存认证":"银色向日葵奖杯", 369, 25, new Color(255, 245, 194), true);
            centeredText(g, model.isSurvival()?"你守住了连续"+model.getSurvivalRounds()+"天！":"你守住了白天与夜晚，冒险完成！", 451, 21, INK, true);
            centeredText(g, model.hasEndlessCertification()?"更多的僵尸要来了！":model.isSurvival()?"已消灭 "+model.getDefeated()+" 只僵尸，可以再次挑战。":"可以重新冒险，再试试不同的布阵。", 491, 20, INK, true);
        }
    }

    private void drawTwoPlantAward(Graphics2D g){
        rounded(g,168,112,824,444,18,new Color(105,54,27));rounded(g,183,126,794,416,13,new Color(239,202,139));
        for(int i=0;i<2;i++){
            PlantType type=model.getAwardPlants().get(i);int cx=380+i*400;
            drawPlantCard(g,type,cx-53,145,106,149);
            String[] lines=type==PlantType.CHOMPER?new String[]{"大嘴花","近距离吞掉一只僵尸，护甲也挡不住","150阳光 · 冷却7.5秒 · 生命300","吞下后咀嚼40秒，期间不能再次进攻","适合拦截高护甲敌人，需要后排保护"}
                    :new String[]{"双发射手","每轮连续吐出两颗独立豌豆","200阳光 · 冷却7.5秒 · 生命300","每颗伤害20，两发相隔0.25秒","比普通射手更适合集中火力破甲"};
            for(int line=0;line<lines.length;line++){
                g.setFont(new Font("Microsoft YaHei",line==0?Font.BOLD:Font.PLAIN,line==0?24:15));g.setColor(INK);
                g.drawString(lines[line],cx-g.getFontMetrics().stringWidth(lines[line])/2,334+line*38);
            }
        }
    }
    private boolean drawPlantCard(Graphics2D g,PlantType type,int x,int y,int width,int height){
        return seedBankArt.drawProvidedPacket(g,type,x,y,width,height)
                || assets.draw(cardKey(type),g,x,y,width,height,0);
    }

    static GameAssets.Key pictureKey(PlantType type){
        return switch(type){
            case SCAREDY_SHROOM->GameAssets.Key.SCAREDY_SHROOM;
            case PLANTERN->GameAssets.Key.PLANTERN;
            case SPLIT_PEA->GameAssets.Key.SPLIT_PEA;
            case HYPNO_SHROOM -> GameAssets.Key.HYPNO;
            case BLOVER -> GameAssets.Key.BLOVER;
            case TANGLE_KELP -> GameAssets.Key.TANGLE_KELP;
            case SEA_SHROOM -> GameAssets.Key.SEA_SHROOM;
            case PEASHOOTER -> GameAssets.Key.PEASHOOTER;
            case SUNFLOWER -> GameAssets.Key.SUNFLOWER;
            case CHERRY_BOMB -> GameAssets.Key.CHERRY;
            case POTATO_MINE -> GameAssets.Key.POTATO;
            case WALL_NUT -> GameAssets.Key.WALL_NUT;
            case TALL_NUT -> GameAssets.Key.TALL_NUT;
            case SNOW_PEA -> GameAssets.Key.SNOW_PEA;
            case CHOMPER -> GameAssets.Key.CHOMPER;
            case REPEATER -> GameAssets.Key.REPEATER;
            case GATLING_PEA -> GameAssets.Key.GATLING;
            case TORCHWOOD -> GameAssets.Key.TORCHWOOD;
            case KERNEL_PULT -> GameAssets.Key.CORN;
            case MELON_PULT -> GameAssets.Key.MELON;
            case WINTER_MELON -> GameAssets.Key.WINTER;
            case COB_CANNON -> GameAssets.Key.COB;
            case MARIGOLD -> GameAssets.Key.MARIGOLD;
            case SUN_SHROOM -> GameAssets.Key.SUN_SHROOM;
            case PUFF_SHROOM -> GameAssets.Key.PUFF_SHROOM;
            case FUME_SHROOM -> GameAssets.Key.FUME_SHROOM;
            case GLOOM_SHROOM -> GameAssets.Key.GLOOM_SHROOM;
            case COFFEE_BEAN -> GameAssets.Key.COFFEE_BEAN;
            case GRAVE_BUSTER -> GameAssets.Key.GRAVE_BUSTER;
            case ICE_SHROOM -> GameAssets.Key.ICE_SHROOM;
            case DOOM_SHROOM -> GameAssets.Key.DOOM_SHROOM;
            case JALAPENO -> GameAssets.Key.JALAPENO;
            case PUMPKIN -> GameAssets.Key.PUMPKIN;
            case LILY_PAD -> GameAssets.Key.LILY_PAD;
            case CATTAIL -> GameAssets.Key.CATTAIL;
            case IMITATER -> GameAssets.Key.IMITATER;
            case UMBRELLA_LEAF -> GameAssets.Key.UMBRELLA;
            case SQUASH -> GameAssets.Key.SQUASH;
            case FLOWER_POT -> GameAssets.Key.ROOF_POT;
            case MAGNET_SHROOM -> GameAssets.Key.ROOF_MAGNET;
            case CABBAGE_PULT -> GameAssets.Key.CABBAGE;
            case GARLIC -> GameAssets.Key.GARLIC;
            case SPIKEWEED -> GameAssets.Key.SPIKEWEED;
            case SPIKEROCK -> GameAssets.Key.SPIKEROCK;
            case CACTUS -> GameAssets.Key.CACTUS;
            case THREEPEATER -> GameAssets.Key.THREEPEATER;
            case STARFRUIT -> GameAssets.Key.STARFRUIT;
            case TWIN_SUNFLOWER -> GameAssets.Key.TWIN_SUNFLOWER;
        };
    }

    static GameAssets.Key cardKey(PlantType type) {
        return switch (type) {
            case SCAREDY_SHROOM->GameAssets.Key.SCAREDY_CARD;
            case PLANTERN->GameAssets.Key.PLANTERN_CARD;
            case SPLIT_PEA->GameAssets.Key.SPLIT_CARD;
            case HYPNO_SHROOM -> GameAssets.Key.HYPNO_CARD;
            case BLOVER -> GameAssets.Key.BLOVER;
            case TANGLE_KELP -> GameAssets.Key.TANGLE_KELP;
            case SEA_SHROOM -> GameAssets.Key.SEA_SHROOM;
            case TALL_NUT -> GameAssets.Key.TALL_CARD;
            case PEASHOOTER -> GameAssets.Key.CARD;
            case SUNFLOWER -> GameAssets.Key.SUNFLOWER_CARD;
            case CHERRY_BOMB -> GameAssets.Key.CHERRY_CARD;
            case POTATO_MINE -> GameAssets.Key.POTATO_CARD;
            case WALL_NUT -> GameAssets.Key.WALL_CARD;
            case SNOW_PEA -> GameAssets.Key.SNOW_CARD;
            case CHOMPER -> GameAssets.Key.CHOMPER_CARD;
            case REPEATER -> GameAssets.Key.REPEATER_CARD;
            case GATLING_PEA -> GameAssets.Key.GATLING_CARD;
            case TORCHWOOD -> GameAssets.Key.TORCH_CARD;
            case KERNEL_PULT -> GameAssets.Key.CORN_CARD;
            case MELON_PULT -> GameAssets.Key.MELON_CARD;
            case WINTER_MELON -> GameAssets.Key.WINTER_CARD;
            case COB_CANNON -> GameAssets.Key.COB_CARD;
            case MARIGOLD -> GameAssets.Key.MARIGOLD_CARD;
            case SUN_SHROOM -> GameAssets.Key.SHROOM_CARD;
            case PUFF_SHROOM -> GameAssets.Key.PUFF_CARD;
            case FUME_SHROOM -> GameAssets.Key.FUME_CARD;
            case GLOOM_SHROOM -> GameAssets.Key.GLOOM_CARD;
            case COFFEE_BEAN -> GameAssets.Key.COFFEE_CARD;
            case GRAVE_BUSTER -> GameAssets.Key.GRAVE_BUSTER_CARD;
            case ICE_SHROOM -> GameAssets.Key.ICE_SHROOM_CARD;
            case DOOM_SHROOM -> GameAssets.Key.DOOM_CARD;
            case JALAPENO -> GameAssets.Key.JALAPENO_CARD;
            case PUMPKIN -> GameAssets.Key.PUMPKIN_CARD;
            case LILY_PAD -> GameAssets.Key.LILY_CARD;
            case CATTAIL -> GameAssets.Key.CATTAIL_CARD;
            case IMITATER -> GameAssets.Key.IMITATER_CARD;
            case UMBRELLA_LEAF -> GameAssets.Key.UMBRELLA_CARD;
            case SQUASH -> GameAssets.Key.SQUASH_CARD;
            case FLOWER_POT -> GameAssets.Key.ROOF_POT;
            case MAGNET_SHROOM -> GameAssets.Key.ROOF_MAGNET;
            case CABBAGE_PULT -> GameAssets.Key.CABBAGE;
            case GARLIC -> GameAssets.Key.GARLIC;
            case SPIKEWEED -> GameAssets.Key.SPIKEWEED_CARD;
            case SPIKEROCK -> GameAssets.Key.SPIKEROCK;
            case CACTUS -> GameAssets.Key.CACTUS;
            case THREEPEATER -> GameAssets.Key.THREEPEATER;
            case STARFRUIT -> GameAssets.Key.STARFRUIT;
            case TWIN_SUNFLOWER -> GameAssets.Key.TWIN_SUNFLOWER;
        };
    }

    private void drawPreviewLineup(Graphics2D graphics) {
        if(!model.isIntroPhase()){return;}
        int pan=getCameraPan();
        if(pan>=0){return;}
        // 候场队列只画在右侧。镜头回到草坪时，准备提示下也不会露出候场僵尸。
        int left=(int)Math.ceil(model.isPool()?PlantPlacement.poolWorldX(PlantPlacement.POOL_STREET_SOURCE_LEFT):
                Math.max(GameConfig.LAWN_WIDTH,PlantPlacement.projectX(false,GameConfig.COLS,0))+12);
        Graphics2D street=(Graphics2D)graphics.create();
        street.clipRect(left,-160,GameConfig.LAWN_WIDTH,model.getBoardHeight()+167);
        if(pan>-42){street.setComposite(AlphaComposite.SrcOver.derive(-pan/42f));}
        visiblePreviewZombies.clear();
        visiblePreviewZombies.addAll(model.getPreviewZombies());
        visiblePreviewZombies.sort(BattleRenderOrder.ZOMBIES);
        for(int i=0;i<visiblePreviewZombies.size();i++){
            Zombie zombie=visiblePreviewZombies.get(i);
            double x=zombie.getX();
            if(model.isPool()){
                boolean wide=zombie instanceof pvz.model.Zomboni || zombie instanceof BobsledZombie
                        || zombie instanceof pvz.model.GargantuarZombie || zombie instanceof pvz.model.CatapultZombie
                        || zombie instanceof pvz.model.DolphinRiderZombie;
                x=Math.max(x,PlantPlacement.poolWorldX(wide?1290:1228+i%2*32));
            }
            if(zombie instanceof BobsledZombie){
                // 雪橇的车头比其他僵尸伸得远，整辆车从镜头右缘进入。
                double homeRight=(WIDTH-fieldLeft())/fieldScaleX();
                x=Math.max(x,homeRight+50);
            }else if(zombie instanceof PoleVaultingZombie){
                x=Math.max(x,left+125);
            }
            drawPreviewZombie(street,zombie,x,i);
        }
        street.dispose();
    }

    private void drawPreviewZombie(Graphics2D graphics,Zombie zombie,double previewX,int index) {
        int baseline=model.zombieVisualBaseline(zombie.getRow());
        Graphics2D g=(Graphics2D)graphics.create();
        double size=ZOMBIE_SIZE*pvz.model.ActorGeometry.zombieSize(zombie);
        if(zombie instanceof BobsledZombie){size*=.86;}
        g.translate(previewX,baseline);g.scale(size*model.actorWidthScale(),size);g.translate(-zombie.getX(),-baseline);
        try {
            if(zombie instanceof pvz.model.SnorkelZombie snorkel){
                if(!assets.localCharacters.snorkel(g,snorkel,baseline,false,true)){
                    SurvivalCharacterArt.snorkel(g,snorkel,baseline,false,0);
                }
                return;
            }
            if(zombie instanceof pvz.model.DolphinRiderZombie && assets.drawIdleZombie(g,zombie,baseline,model.getPreviewTime(),index)){return;}
            if (model.isWaterRow(zombie.getRow()) && (zombie instanceof pvz.model.NormalZombie
                    || zombie instanceof ConeheadZombie || zombie instanceof pvz.model.BucketheadZombie || zombie instanceof FlagZombie)) {
                g.rotate(Math.sin(model.getPreviewTime()*2.3+index)*.009,zombie.getX(),baseline);
                if(assets.pool.duck(g,zombie,baseline,false)){return;}
            }
            if (zombie instanceof PoleVaultingZombie) {
                if(assets.drawIdleZombie(g,zombie,baseline,model.getPreviewTime(),index)){return;}
                Graphics2D idle = (Graphics2D) g.create();
                idle.rotate(Math.sin(model.getPreviewTime() * 2.1 + index+1) * .008, zombie.getX(), baseline);
                if (!assets.drawPole(idle, zombie.getX(), baseline, true, false, -1, .05)) { drawZombieAtOriginalSize(idle, zombie); }
                idle.dispose();return;
            }
            GameAssets.Key key = zombie instanceof ConeheadZombie ? GameAssets.Key.CONE_WALK
                    : zombie instanceof FlagZombie ? GameAssets.Key.FLAG_WALK : GameAssets.Key.ZOMBIE_WALK;
            if (!assets.drawIdleZombie(g,zombie,baseline,model.getPreviewTime(),index)) {
                // 素材缺失也保持站立：固定腿部姿势，整个人只有轻微重心晃动。
                Graphics2D idle=(Graphics2D)g.create();idle.rotate(Math.sin(model.getPreviewTime()*2.5+index+1)*.006,
                        zombie.getX(),baseline);
                if (!assets.drawZombiePose(key,idle,zombie.getX(),baseline,0,false,false,zombie instanceof ConeheadZombie)) { drawZombieAtOriginalSize(idle,zombie); }
                idle.dispose();
            }
        } finally {g.dispose();}
    }

    private void centeredText(Graphics2D g, String value, int y, int size, Color color, boolean bold) {
        g.setFont(new Font("Microsoft YaHei", bold ? Font.BOLD : Font.PLAIN, size));
        text(g, value, WIDTH / 2 - g.getFontMetrics().stringWidth(value) / 2, y, size, color, bold);
    }

    private void healthBar(Graphics2D g, int x, int y, int width, double ratio) {
        int fill = (int) (width * Math.max(0, Math.min(1, ratio)));
        var bars=width==42?ZOMBIE_HEALTH:PLANT_HEALTH;
        SpriteBlitter.drawAt(g,bars[ratio>.4?0:1][fill],x,y);
    }

    private static BufferedImage makeZombieShadow(){
        var image=new BufferedImage(49,9,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(48,70,32,42));
        g.fillOval(0,0,49,9);
        g.dispose();
        return image;
    }

    private static BufferedImage[][] makeHealthBars(int width){
        var bars=new BufferedImage[2][width+1];
        for(int color=0;color<bars.length;color++){
            Color fillColor=color==0?new Color(225,241,133):new Color(235,127,77);
            for(int fill=0;fill<=width;fill++){
                var image=new BufferedImage(width,5,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(69,91,49,130));
                g.fillRoundRect(0,0,width,5,5,5);
                g.setColor(fillColor);
                g.fillRoundRect(0,0,fill,5,5,5);
                g.dispose();
                bars[color][fill]=image;
            }
        }
        return bars;
    }

    private void rounded(Graphics2D g, int x, int y, int w, int h, int arc, Color color) {
        g.setColor(color);
        g.fillRoundRect(x, y, w, h, arc, arc);
    }

    private void line(Graphics2D g, int x1, int y1, int x2, int y2, Color color) {
        g.setColor(color);
        g.drawLine(x1, y1, x2, y2);
    }

    private void text(Graphics2D g, String text, int x, int y, int size, Color color, boolean bold) {
        g.setFont(new Font("Microsoft YaHei", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(color);
        g.drawString(text, x, y);
    }
}


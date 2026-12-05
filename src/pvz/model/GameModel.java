package pvz.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** 游戏规则与数据，不依赖 Swing，因此可以脱离窗口进行规则检查。 */
public final class GameModel implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private Plant[][] plants = new Plant[GameConfig.ROWS][GameConfig.COLS];
    private final ArrayList<Zombie> zombies = new ArrayList<>();
    private ArrayList<Zombie> hypnotizedZombies=new ArrayList<>();
    private double fogClearSeconds;
    private transient ArrayList<ArrayList<Zombie>> zombieLanes;
    private transient boolean lanesDirty;
    private final ArrayList<Projectile> projectiles = new ArrayList<>();
    private ArrayList<LobbedProjectile> lobbedProjectiles=new ArrayList<>();
    private ArrayList<CobProjectile> cobProjectiles=new ArrayList<>();
    private ArrayList<Zombie> pendingZombies=new ArrayList<>();
    private Random specialRandom;
    private Random pultRandom;
    private double[] iceRemaining=new double[GameConfig.ROWS];
    private double[] iceMinX=new double[GameConfig.ROWS];
    private final ArrayList<Sun> suns = new ArrayList<>();
    private ArrayList<SunPickup> sunPickups=new ArrayList<>();
    private final ArrayList<Sun> victorySuns = new ArrayList<>();
    private int speedMultiplier = 1;
    // 射击/咬击等战斗事件适当合并；收阳光、种植、每只撑杆起跳必须逐次保留。
    private final ArrayList<GameEvent> events = new ArrayList<>();
    private final EnumSet<GameEvent> coalesced = EnumSet.noneOf(GameEvent.class);
    private WaveManager waves;
    private Random random;
    private Random encounterSeeds;
    private GameState state;
    private int sunshine;
    private int defeated;
    private double elapsed;
    private final EnumMap<PlantType, Double> plantCooldowns = new EnumMap<>(PlantType.class);
    private final ArrayList<VisualEffect> effects = new ArrayList<>();
    private final ArrayList<LawnMower> mowers = new ArrayList<>();
    // 声音随机数与阳光分开，增加嘶吼不能改变阳光落点或关卡难度。
    private final Random voiceRandom = new Random();
    private double groanCooldown;
    private double sunTimer;
    private String message;
    private LevelConfig level;
    private final EnumSet<PlantType> unlocked = EnumSet.noneOf(PlantType.class);
    private double victoryTime;
    private boolean awardPending;
    private boolean rewardCollected;
    private boolean campaignCompleted;
    // 首次领取最终奖杯后开放选关；旧版已经通关的记录同样有效。
    private int campaignRevision = 12;
    // 与普通植物分层。旧存档没有这个字段，第一次种南瓜时才分配。
    private Pumpkin[][] pumpkins;
    private LilyPad[][] lilyPads;
    private FlowerPot[][] flowerPots;
    private ColumnChallenge columnChallenge;
    private LawnChallenge lawnChallenge;
    private PuzzleReward puzzleReward;
    public PuzzleReward getPuzzleReward(){return puzzleReward;}
    public boolean isPuzzleRewardInteractive(){return puzzleReward!=null && puzzleReward.interactive();}
    public boolean collectPuzzleReward(){
        if(state!=GameState.WON || puzzleReward==null || !puzzleReward.collect()){return false;}
        if(lawnChallenge!=null){lawnChallenge.markClaimed();}
        if(vaseChallenge!=null){vaseChallenge.markClaimed();}
        if(iZombie!=null){iZombie.markClaimed();}
        recordEvent(GameEvent.PUZZLE_PICKUP);recordEvent(GameEvent.WIN);return true;
    }
    public LawnChallenge getLawnChallenge(){return lawnChallenge;}
    public boolean isConveyor(){return columnChallenge!=null || lawnChallenge!=null;}
    private VaseChallenge vaseChallenge;
    private IZombieChallenge iZombie;
    public IZombieChallenge getIZombieChallenge(){return iZombie;}
    boolean spendZombieSun(int cost){if(sunshine<cost){return false;}sunshine-=cost;return true;}
    void addIZombieSun(Plant plant,double offset){suns.add(Sun.fromPlant(plant,offset,random,true));}
    void finishIZombie(boolean won){if(state!=GameState.RUNNING){return;}state=won?GameState.WON:GameState.LOST;victoryTime=0;lostTime=won?0:6.1;if(won){puzzleReward=new PuzzleReward(PuzzleReward.Kind.TROPHY,false);}recordEvent(won?GameEvent.WIN:GameEvent.DEFEAT);message=won?"五个脑子都吃到了！":"阳光不足，僵尸的进攻结束了。";}
    public VaseChallenge getVaseChallenge(){return vaseChallenge;}
    private Graveyard graveyard;
    private double[][] craterUntil;
    private long graveLayoutSeed;
    public boolean isCampaignCompleted() { return campaignCompleted; }
    public boolean isLevelSelectionUnlocked() { return campaignCompleted; }
    private double victoryAmbientTime;
    private double rewardX = 600;
    private int rewardRow = 2;
    private double introTime, lostTime;
    private DaveDialogue daveDialogue;
    private boolean vasebreakerCompleted;
    public boolean isVasebreakerCompleted(){return vasebreakerCompleted;}
    public void completeVasebreaker(){vasebreakerCompleted=true;}
    private java.util.EnumSet<DaveDialogue.Scene> seenDaveScenes=java.util.EnumSet.noneOf(DaveDialogue.Scene.class);
    public DaveDialogue getDaveDialogue(){return daveDialogue;}
    public boolean hasSeenDave(DaveDialogue.Scene scene){return seenDaveScenes!=null && seenDaveScenes.contains(scene);}
    public boolean beginDaveDialogue(DaveDialogue.Scene scene){
        // 每次进入指定场景都可以重新说话；未完成的同场景对话则接着当前页。
        if(scene==null){return false;}
        if(daveDialogue==null || daveDialogue.done() || daveDialogue.scene()!=scene){daveDialogue=new DaveDialogue(scene);}
        return true;
    }
    public void updateDaveDialogue(double seconds){if(daveDialogue!=null){daveDialogue.update(seconds);finishDaveDialogue();}}
    public void nextDaveLine(){if(daveDialogue!=null){daveDialogue.next();finishDaveDialogue();}}
    public void skipDaveDialogue(){if(daveDialogue!=null){daveDialogue.skip();finishDaveDialogue();}}
    private void finishDaveDialogue(){
        if(daveDialogue!=null && daveDialogue.done()){
            if(seenDaveScenes==null){seenDaveScenes=java.util.EnumSet.noneOf(DaveDialogue.Scene.class);}
            seenDaveScenes.add(daveDialogue.scene());
        }
    }
    private GameState pausedFrom = GameState.RUNNING;
    public static final double INTRO_SECONDS = 7.8;
    private final ArrayList<Zombie> previewZombies = new ArrayList<>();
    public static final int SEED_CAPACITY=10, SURVIVAL_ROUNDS=70, POOL_SURVIVAL_ROUNDS=100, ROOF_SURVIVAL_ROUNDS=40;
    private static final int SURVIVAL_REVISION=28;
    private static final PlantType[] PLANT_TYPES=PlantType.values();
    // 普通植物按初代种子编号排序，模仿者随后，七种紫卡集中在最后一排。
    private static final List<PlantType> ALL_PLANTS=java.util.Arrays.stream(PLANT_TYPES)
            .sorted(java.util.Comparator.comparing((PlantType type)->type.upgradeBase()!=null)
                    .thenComparingInt(PlantType::originalSeedOrder)).toList();
    public static int survivalPrelude(int day){return 4+day*2;}
    public static int survivalHorde(int day){return 10+day*4+(day>1?4:0);}
    /** 每五天递增，后期最多15面旗帜，仍通过每波数量和强敌占比提升难度。 */
    public static int survivalHugeWaves(int day){return Math.min(15,1+(Math.max(1,day)-1)/5+(day>=WaveManager.CONTINUOUS_HORDE_DAY?1:0));}
    /** 固定的难度基线。实际新局叠加随机名额。 */
    public static int[] survivalWaveCounts(int day){
        int flags=survivalHugeWaves(day);
        int denseDays=Math.max(0,day-WaveManager.CONTINUOUS_HORDE_DAY+1);
        int[] counts=new int[1+flags];counts[0]=survivalPrelude(day)+denseDays;
        for(int i=1;i<=flags;i++){counts[i]=18+Math.max(1,day)+(Math.max(1,day)-1)/3+denseDays+(i-1)/2;}return counts;
    }
    static int[] survivalWaveCounts(int day, Random random) {
        int[] counts = survivalWaveCounts(day);
        for (int i = 1; i < counts.length; i++) { counts[i] += 3; }
        int extra = day / 3 + random.nextInt(4);
        for (int i = 0; i < extra; i++) { counts[1 + random.nextInt(counts.length - 1)]++; }
        // 每相邻两波之间随机调配名额；总量仍随天数增加，生成后随战斗存档。
        for (int i = 1; i < counts.length - 1; i++) {
            int moved = random.nextInt(7) - 3;
            counts[i] += moved;
            counts[i+1] -= moved;
        }
        return counts;
    }
    private boolean survival;
    private boolean pool;
    private boolean roof;
    private Zombie roofBreachingZombie;
    public boolean isRoof(){return roof || columnChallenge!=null;}
    public Zombie getRoofBreachingZombie(){return columnChallenge!=null?columnChallenge.getBreachingZombie():roofBreachingZombie;}
    private int survivalRound=1;
    public static final double SURVIVAL_TRANSITION_SECONDS=5;
    private double survivalTransitionRemaining;
    private boolean survivalClearAnnounced;
    /** 清场后先保留战场播放提示，再进入下一天选卡；该计时随存档保存。 */
    public boolean isSurvivalTransition(){return survival && survivalTransitionRemaining>0;}
    private int survivalRevision=SURVIVAL_REVISION;
    private ArrayList<HomingSpike> spikes=new ArrayList<>();
    private ArrayList<StarProjectile> stars=new ArrayList<>();
    private ArrayList<PlacedLadder> ladders=new ArrayList<>();
    private ArrayList<BasketballProjectile> basketballs=new ArrayList<>();
    public List<BasketballProjectile> getBasketballs(){return basketballs==null?List.of():Collections.unmodifiableList(basketballs);}
    /** 伞不消耗次数，也不抵挡普通啃食；变身中或被吊走时尚不能保护。 */
    public UmbrellaLeaf findUmbrella(int row,int col){
        UmbrellaLeaf first=null;
        for(int r=Math.max(0,row-1);r<=Math.min(getBoardRows()-1,row+1);r++){
            for(int c=Math.max(0,col-1);c<=Math.min(GameConfig.COLS-1,col+1);c++){
                if(plants[r][c] instanceof UmbrellaLeaf leaf && leaf.covers(row,col) && (first==null || leaf.getAnimationTime()>first.getAnimationTime())){first=leaf;}
            }
        }return first;
    }
    /** 空中攻击优先打上层植物，再外壳，最后底座。 */
    public Plant catapultPlantAt(int row,int col){
        if(row<0 || row>=getBoardRows() || col<0 || col>=GameConfig.COLS){return null;}
        Plant base=getPlant(row,col);if(base!=null && base.isAlive() && !base.isOffGround()){return base;}
        Pumpkin shell=getPumpkin(row,col);if(shell!=null && shell.isAlive() && !shell.isOffGround()){return shell;}
        Plant support=getLilyPad(row,col);
        if(support==null){support=getFlowerPot(row,col);}
        return support!=null && support.isAlive() && !support.isOffGround()?support:null;
    }
    public Plant findCatapultTarget(CatapultZombie source){
        for(int col=0;col<GameConfig.COLS;col++){Plant plant=catapultPlantAt(source.getRow(),col);if(plant!=null && !(plant instanceof Spikeweed) && plant.getX()+100<source.getX()){return plant;}}return null;
    }
    public void launchBasketball(CatapultZombie source,Plant target){if(basketballs==null){basketballs=new ArrayList<>();}basketballs.add(new BasketballProjectile(source,target,this));recordEvent(GameEvent.BASKETBALL_THROW);}
    private void updateBasketballs(double seconds){if(basketballs!=null){for(BasketballProjectile ball:basketballs){ball.update(seconds,this);}basketballs.removeIf(BasketballProjectile::isFinished);}}
    public Plant findBungeePlant(int row,int col){
        Plant target=catapultPlantAt(row,col);
        return target instanceof CobCannon || target instanceof GraveBuster?null:target;
    }
    public int chooseBungeeColumn(int row){
        if(specialRandom==null){specialRandom=new Random(encounterSeeds.nextLong());}int selected=-1,count=0;
        int available=(1<<GameConfig.COLS)-1;
        for(Zombie zombie:zombiesInRow(row)){
            if(zombie instanceof BungeeZombie bungee && bungee.isAlive() && bungee.getTargetCol()>=0
                    && bungee.getBungeeState()!=BungeeZombie.State.RISING){
                available&=~(1<<bungee.getTargetCol());
            }
        }
        if(available==0){available=(1<<GameConfig.COLS)-1;}
        for(int col=0;col<GameConfig.COLS;col++){
            if((available&(1<<col))!=0 && findBungeePlant(row,col)!=null && specialRandom.nextInt(++count)==0){selected=col;}
        }
        if(selected>=0){return selected;}
        int slot=specialRandom.nextInt(Integer.bitCount(available));
        for(int i=0;i<slot;i++){available&=available-1;}
        return Integer.numberOfTrailingZeros(available);
    }
    public void releaseBungeePlant(Plant plant,boolean stolen){
        plant.setGrabbedByBungee(false);
        plant.setCarried(false);if(!stolen || !plant.isAlive()){return;}
        int row=plant.getRow(),col=plant.getCol();removeLadderAt(row,col);
        if(plant instanceof Pumpkin){if(getPumpkin(row,col)==plant){pumpkins[row][col]=null;}}
        else if(plant instanceof LilyPad){if(getLilyPad(row,col)==plant){lilyPads[row][col]=null;}}
        else if(plant instanceof FlowerPot){if(getFlowerPot(row,col)==plant){flowerPots[row][col]=null;}}
        else if(plants[row][col]==plant){plants[row][col]=null;if(plant instanceof Cattail && getPumpkin(row,col)!=null){lilyPads[row][col]=new LilyPad(row,col);}}
        plant.takeDamage(plant.getHealth());
    }
    public Zombie findSquashTarget(Squash squash){
        Zombie best=null;double closest=Double.POSITIVE_INFINITY;
        for(Zombie z:zombiesInRow(squash.getRow())){
            double distance=Math.abs(z.getX()-squash.getX());
            if(z.isAlive() && !z.isAirborne() && !(z instanceof BungeeZombie) && !(z instanceof BobsledZombie sled && sled.hasSled())
                    && distance<=GameConfig.CELL_WIDTH+(z.isEating()?40:10)){
                if(z==squash.getLockedTarget()){return z;}if(distance<closest){best=z;closest=distance;}
            }
        }return best;
    }
    public void squashImpact(Squash squash,double x){
        for(Zombie z:zombiesInRow(squash.getRow())){if(z.isAlive() && !z.isAirborne() && !(z instanceof BungeeZombie) && Math.abs(z.getX()-x)<=38+z.getProjectileRadius()){z.hitBySquash(Squash.DAMAGE);}}
        effects.add(new VisualEffect(VisualEffect.Kind.SQUASH_DUST,x,squash.getRow(),PlantType.SQUASH));
    }
    public boolean hasPlacedLadders(){return ladders!=null && !ladders.isEmpty();}
    public List<PlacedLadder> getLadders(){return ladders==null?List.of():Collections.unmodifiableList(ladders);}
    /** 同一株、仍存活的陆路防御植物，才能继续支撑原来的梯子。 */
    public boolean isLadderSupport(Plant plant){
        return plant!=null && plant.isAlive() && !plant.isTransforming() && !plant.isOffGround() && !isWaterRow(plant.getRow())
                && (plant instanceof WallNut || plant instanceof TallNut || plant instanceof Pumpkin)
                && (getPlant(plant.getRow(),plant.getCol())==plant || getPumpkin(plant.getRow(),plant.getCol())==plant);
    }
    public PlacedLadder getLadderAt(int row,int col){
        if(ladders!=null){for(PlacedLadder ladder:ladders){
            if(ladder.getRow()==row && ladder.getCol()==col && isLadderSupport(ladder.getSupport())){return ladder;}
        }}return null;
    }
    public boolean placeLadder(Plant support){
        if(!isLadderSupport(support) || getLadderAt(support.getRow(),support.getCol())!=null){return false;}
        if(ladders==null){ladders=new ArrayList<>();}ladders.add(new PlacedLadder(support));recordEvent(GameEvent.LADDER_PLACE);return true;
    }
    void removeLadderAt(int row,int col){if(ladders!=null){ladders.removeIf(l->l.getRow()==row && l.getCol()==col);}}
    PlacedLadder findMetalLadder(int row,double x){
        PlacedLadder nearest=null;
        double best=270;
        for(PlacedLadder ladder:getLadders()){
            int rows=Math.abs(ladder.getRow()-row);
            double distance=Math.hypot((ladder.getX()-x)*80/GameConfig.CELL_WIDTH,rows*85);
            if(rows<=2 && distance<best){nearest=ladder;best=distance;}
        }
        return nearest;
    }
    private void clearLaddersInBlast(double x,double y,double radiusX,double radiusY){if(ladders!=null){ladders.removeIf(l->Math.abs(l.getX()-x)<=radiusX && Math.abs((l.getRow()+.5)*GameConfig.CELL_HEIGHT-y)<=radiusY);}}
    public List<HomingSpike> getSpikes(){return spikes==null?List.of():Collections.unmodifiableList(spikes);}
    public List<StarProjectile> getStars(){return stars==null?List.of():Collections.unmodifiableList(stars);}
    void fireStars(Starfruit plant){
        if(stars==null){stars=new ArrayList<>();}
        for(int i=0;i<5;i++){stars.add(new StarProjectile(plant,i,this));}recordEvent(GameEvent.SHOOT);
    }
    public Zombie findSpikeTarget(double x,double y){
        Zombie best=null;double bestScore=Double.NEGATIVE_INFINITY;
        for(Zombie z:zombies){
            if(!z.isEnemy() || z.isUnderground() || z.isRisingFromGrave() || z.getX()>GameConfig.LAWN_WIDTH+55 || z.getX()<GameConfig.HOUSE_ENTRY_X){continue;}
            double score=-Math.hypot(z.getX()-x,(z.getRow()+.5)*GameConfig.CELL_HEIGHT-y);
            if(z instanceof BalloonZombie balloon && balloon.hasBalloon()){score+=10000;}
            else if(z.isAirborne()){continue;}
            if(score>bestScore){bestScore=score;best=z;}
        }return best;
    }
    public void fireSpike(Cattail plant,Zombie target){if(spikes==null){spikes=new ArrayList<>();}spikes.add(new HomingSpike(plant,target,this));recordEvent(GameEvent.SHOOT);}
    private void updateSpikes(double seconds){if(spikes!=null){for(HomingSpike spike:spikes){spike.update(seconds,this);}spikes.removeIf(HomingSpike::isFinished);}}
    private ArrayList<PlantType> seedDeck;
    private ArrayList<PlantType> seedChoices;
    private boolean seedSelectionPending, choosingSeeds;
    private double previewTime;
    private PlantType imitaterTarget;
    public PlantType getImitaterTarget(){return imitaterTarget;}
    public PlantType effectivePlant(PlantType type){return type==PlantType.IMITATER?imitaterTarget:type;}
    public int getPlantCost(PlantType type){PlantType target=effectivePlant(type);return target==null?0:target.getCost();}
    public double getSeedRecharge(PlantType type){PlantType target=effectivePlant(type);return target==null?7.5:target.getCooldown();}
    public List<PlantType> getImitaterChoices(){return getSelectablePlants().stream().filter(PlantType::canBeImitated).toList();}
    public boolean chooseImitater(PlantType target){
        if(!isChoosingSeeds() || target==null || !getImitaterChoices().contains(target)){return false;}
        if(!seedChoices.contains(PlantType.IMITATER) && seedChoices.size()>=SEED_CAPACITY){message="卡槽已满，请先移除一张卡。";return false;}
        imitaterTarget=target;
        if(!seedChoices.contains(PlantType.IMITATER)){seedChoices.add(PlantType.IMITATER);}
        message="变身茄子将复制"+target.getName()+"，使用独立冷却。";return true;
    }

    public static GameModel survival(){
        return survival(new Random().nextLong());
    }
    /** 与冒险相同：正式入口每局随机，规则检查可指定种子复现。 */
    public static GameModel survival(long seed){
        GameModel game=new GameModel(LevelConfig.EIGHTH,seed);game.survival=true;game.reset();return game;
    }
    public static GameModel poolSurvival(){return poolSurvival(new Random().nextLong());}
    public static GameModel poolSurvival(long seed){
        GameModel game=new GameModel(LevelConfig.EIGHTH,seed);
        game.survival=true;game.pool=true;
        game.plants=new Plant[GameConfig.POOL_ROWS][GameConfig.COLS];
        game.reset();return game;
    }
    public boolean isSurvival(){return survival;}
    public static GameModel roofSurvival(){return roofSurvival(new Random().nextLong());}
    public static GameModel roofSurvival(long seed){GameModel game=new GameModel(LevelConfig.EIGHTH,seed);game.survival=true;game.roof=true;game.reset();return game;}
    public boolean isPool(){return pool;}
    public int getBoardRows(){return plants.length;}
    public int getBoardHeight(){return getBoardRows()*GameConfig.CELL_HEIGHT;}
    /** 原普通僵尸图集锚点155，烘焙平移32；原行坐标再减30，故参考脚线为93。 */
    public int zombieVisualBaseline(int row){
        return isRoof()?row*GameConfig.CELL_HEIGHT+81:
                (int)Math.round(PlantPlacement.projectRowY(pool,row,93));
    }
    public boolean isWaterRow(int row){return pool && (row==2 || row==3);}
    /** 镜头改变列间距时，角色仍用等比像素；连接点也必须使用这份横向补偿。 */
    public double actorWidthScale(){return pool?PlantPlacement.POOL_VIEW_SCALE/PlantPlacement.POOL_VIEW_SCALE_X:1;}
    public int plantVisualX(PlantType type, int col) {
        if(isRoof()){return (int)Math.round(PlantPlacement.roofWorldX(PlantPlacement.roofPottedPlantX(type,col)));}
        return PlantPlacement.x(type, pool, col);
    }
    public int plantVisualX(PlantType type,int row,int col){
        if(!isRoof() && type==PlantType.COFFEE_BEAN && getFlowerPot(row,col)!=null && getPlant(row,col)!=null){Plant host=getPlant(row,col);return plantVisualX(host.isTransforming()?PlantType.IMITATER:host.getType(),row,col)+(int)Math.round(8*actorWidthScale());}
        if(!isRoof() && type!=PlantType.FLOWER_POT && getFlowerPot(row,col)!=null){
            // 炮身原点仍以逻辑94像素格宽绘制，屋顶元数据按80像素格宽校准。
            double offset=PlantPlacement.pottedOffset(type).x()+(type==PlantType.COB_CANNON?(PlantPlacement.ROOF_CELL_WIDTH-GameConfig.CELL_WIDTH)/2.0:0);
            return (int)Math.round(PlantPlacement.x(PlantType.FLOWER_POT,pool,col)+offset*actorWidthScale());
        }
        return plantVisualX(type,col);
    }

    /** 同一格的莲叶、南瓜和上层植物共用水面相位。两格炮跟随左格。 */
    public int plantVisualOffset(PlantType type,int row,int col) {
        if(!isRoof() && type==PlantType.COFFEE_BEAN && getFlowerPot(row,col)!=null && getPlant(row,col)!=null){Plant host=getPlant(row,col);return plantVisualOffset(host.isTransforming()?PlantType.IMITATER:host.getType(),row,col)+35;}
        if(isRoof()){
            double x=PlantPlacement.roofX(plantVisualX(type,col));
            return PlantPlacement.roofPottedPlantY(type,row,col)-(PlantPlacement.roofGroundY(row,x)-40);
        }
        double bob = 0;
        if (isWaterRow(row) && type != PlantType.COFFEE_BEAN) {
            int floatingColumn = col;
            if (type == PlantType.LILY_PAD && getPlant(row, col) instanceof CobCannon cannon) {
                floatingColumn = cannon.getCol();
            }
            bob = 2 * Math.sin(Math.PI * (elapsed + victoryAmbientTime + row + floatingColumn * .25));
        }
        double visualY=type!=PlantType.FLOWER_POT && getFlowerPot(row,col)!=null
                ?PlantPlacement.y(PlantType.FLOWER_POT,pool,row,col,bob)+PlantPlacement.pottedOffset(type).y():PlantPlacement.y(type,pool,row,col,bob);
        return (int)Math.round(visualY)-(row*GameConfig.CELL_HEIGHT+GameConfig.CELL_HEIGHT/2);
    }
    public boolean isSwimming(Zombie zombie) {
        return !(zombie instanceof BalloonZombie) && !(zombie instanceof DiggerZombie) && !(zombie instanceof BungeeZombie) && isPoolWaterAt(zombie.getRow(),zombie.getX());
    }
    /** 南瓜套在高坚果外面也不能降低其高度；变身中的模仿者还没有阻跳能力。 */
    public boolean isVaultBlocked(int row,int col){
        Plant plant=getPlant(row,col);
        return plant instanceof TallNut && plant.isAlive() && !plant.isTransforming() && !plant.isOffGround();
    }
    public boolean isPoolWaterAt(int row,double x) {
        return isWaterRow(row) && x >= GameConfig.POOL_EXIT_X && x <= GameConfig.POOL_ENTRY_X;
    }
    public boolean isNight(){return lawnChallenge!=null?lawnChallenge.isNight():getBossBattle()!=null || !survival && level.isNight();}
    public int getSurvivalRound(){return survivalRound;}
    public int getSurvivalRounds(){return roof?ROOF_SURVIVAL_ROUNDS:pool?POOL_SURVIVAL_ROUNDS:SURVIVAL_ROUNDS;}
    public boolean hasEndlessCertification(){return survival && survivalRound>=getSurvivalRounds() && state==GameState.WON;}
    public String getSurvivalMapName(){return roof?"屋顶":pool?"泳池":"白天";}
    public String getStageName(){return lawnChallenge!=null?lawnChallenge.name()+" · 传送带终战":survival?"生存："+getSurvivalMapName()+" · 第"+survivalRound+"天 / "+getSurvivalRounds()+"天":"关卡"+level.getName()+(isNight()?" · 夜间":"");}
    public List<PlantType> getSelectablePlants(){return lawnChallenge!=null?lawnChallenge.plants():columnChallenge!=null?columnChallenge.plants():survival?ALL_PLANTS:level.getPlants();}
    /** 老存档没有牌组字段时，沿用当时关卡的全部卡片。 */
    public List<PlantType> getSeedDeck(){return seedDeck==null?level.getPlants():Collections.unmodifiableList(seedDeck);}
    public List<PlantType> getBankPlants(){return choosingSeeds && seedChoices!=null?Collections.unmodifiableList(seedChoices):getSeedDeck();}
    public boolean isChoosingSeeds(){return choosingSeeds && state==GameState.INTRO;}
    public double getPreviewTime(){return previewTime;}
    public int getRequiredSeedCount(){return Math.min(SEED_CAPACITY,getSelectablePlants().size());}
    public boolean toggleSeed(PlantType type){
        if(!isChoosingSeeds() || !getSelectablePlants().contains(type)){return false;}
        if(seedChoices.remove(type)){message="已移除"+type.getName();return true;}
        if(type==PlantType.IMITATER && imitaterTarget==null){message="请先指定变身茄子要复制的植物。";return false;}
        if(seedChoices.size()>=SEED_CAPACITY){message="卡槽已满，请先点击上方卡片移除。";return false;}
        seedChoices.add(type);message="已选择"+type.getName();return true;
    }
    public boolean canConfirmSeeds(){
        if(!isChoosingSeeds() || seedChoices.size()!=getRequiredSeedCount() || seedChoices.contains(PlantType.IMITATER) && imitaterTarget==null){return false;}
        return true;
    }
    public String getSeedSelectionProblem(){
        if(!isChoosingSeeds()){return "";}if(seedChoices.size()<getRequiredSeedCount()){return "还需选择 "+(getRequiredSeedCount()-seedChoices.size())+" 张植物卡片";}
        if(!pool && seedChoices.contains(PlantType.CATTAIL)){return "提示：猫尾草只能升级水中的莲叶，本地图没有水路，仍可携带。";}
        if(!pool && seedChoices.stream().anyMatch(type->effectivePlant(type)!=null && effectivePlant(type).isAquatic())){return "提示：所选水生植物只能种在泳池中，本地图没有水路。";}
        if(pool && !seedChoices.contains(PlantType.LILY_PAD)){return "提示：普通植物在水格需先放莲叶，水生植物可直接种植。";}
        String problem=seedUpgradeError();if(problem!=null){return problem;}
        if(!isNight() && seedChoices.stream().anyMatch(type->effectivePlant(type)==PlantType.SCAREDY_SHROOM) && !seedChoices.contains(PlantType.COFFEE_BEAN)){return "提示：胆小菇白天会睡眠，需要咖啡豆唤醒；仍可携带。";}
        if(seedChoices.stream().anyMatch(type->effectivePlant(type)==PlantType.PLANTERN)){return "提示：路灯花用于照明驱雾，当前地图没有浓雾；仍可携带。";}
        return "";
    }
    private String seedUpgradeError(){
        for(PlantType upgrade:seedChoices){
            PlantType base=upgrade.upgradeBase();if(base==null){continue;}
            if(seedChoices.contains(base)){continue;}boolean found=false;
            for(int row=0;row<getBoardRows();row++){for(int col=0;col<GameConfig.COLS;col++){
                Plant plant=base==PlantType.LILY_PAD?getLilyPad(row,col):plants[row][col];if(plant!=null && plant.getType()==base && (upgrade!=PlantType.COB_CANNON || kernelPair(row,col))){found=true;}
            }}
            if(!found){return "提示："+upgrade.getName()+"种植需要"+(upgrade==PlantType.COB_CANNON?"相邻两株":"")+base.getName()+"底座，仍可直接携带此卡。";}
        }return null;
    }
    public boolean confirmSeeds(){
        if(!canConfirmSeeds()){
            message="请选择"+getRequiredSeedCount()+"张植物卡片。";return false;
        }
        seedDeck=new ArrayList<>(seedChoices);
        if(survival && !roof && seedDeck.contains(PlantType.GRAVE_BUSTER) && getGraves().isEmpty()){
            prepareSurvivalGrave();
        }
        choosingSeeds=false;seedSelectionPending=false;introTime=4.5;return true;
    }
    private void prepareSurvivalGrave(){
        for(int col=GameConfig.COLS-1;col>=4;col--){
            for(int row=0;row<getBoardRows();row++){
                if(!isWaterRow(row) && outerPlant(row,col)==null && !hasCraterAt(row,col)){
                    graveyard=Graveyard.survival(row,col,encounterSeeds.nextLong());
                    return;
                }
            }
        }
    }
    private WaveManager createWaves(){
        long seed = encounterSeeds.nextLong();
        return survival ? new WaveManager(level,seed,survivalWaveCounts(survivalRound,new Random(seed)))
                : new WaveManager(level,seed);
    }
    private void continueSurvival(){
        survivalTransitionRemaining=0;survivalClearAnnounced=false;
        if(stars!=null){stars.clear();}
        survivalRound++;waves=createWaves();projectiles.clear();if(basketballs!=null){basketballs.clear();}if(spikes!=null){spikes.clear();}effects.removeIf(e->e.getKind()!=VisualEffect.Kind.CRUSHED_PLANT);victorySuns.clear();
        victoryTime=0;victoryAmbientTime=0;rewardCollected=false;awardPending=false;
        if(lobbedProjectiles!=null){lobbedProjectiles.clear();}if(cobProjectiles!=null){cobProjectiles.clear();}preparePreview();
        introTime=0;previewTime=0;choosingSeeds=false;state=GameState.READY;startIntro();
        message="已守住上一面旗帜！保留阵地，重新选卡。";
    }

    public GameModel() { this(LevelConfig.FIRST); }
    public static GameModel lawnChallenge(long seed){
        return lawnChallenge(seed,false);
    }
    public static GameModel lawnChallenge(long seed,boolean night){
        return lawnChallenge(seed,night,false);
    }
    public static GameModel poolChallenge(long seed){return lawnChallenge(seed,false,true);}
    public static GameModel stormChallenge(long seed){return lawnChallenge(seed,true,true);}
    private static GameModel lawnChallenge(long seed,boolean night,boolean pool){
        GameModel game=new GameModel(night && !pool?LevelConfig.FOURTEENTH:LevelConfig.EIGHTH,seed);
        game.pool=pool;
        if(pool){game.plants=new Plant[GameConfig.POOL_ROWS][GameConfig.COLS];}
        game.lawnChallenge=new LawnChallenge(seed,night,pool);game.reset();return game;
    }
    public static GameModel columnChallenge(long seed){
        return roofChallenge(seed,false);
    }
    public static GameModel columnChallenge(long seed,boolean advanced){
        if(!advanced){return columnChallenge(seed);}
        GameModel game=new GameModel(LevelConfig.EIGHTH,seed);
        game.columnChallenge=new ColumnChallenge(seed,false,false,true);game.reset();return game;
    }
    public static GameModel roofConveyor(long seed){
        GameModel game=new GameModel(LevelConfig.EIGHTH,seed);
        game.columnChallenge=new ColumnChallenge(seed,false,true);game.reset();return game;
    }
    public static GameModel vasebreaker(long seed){
        return vasebreaker(seed,false);
    }
    public static GameModel vasebreaker(long seed,boolean advanced){return vasebreaker(seed,advanced?2:1);}
    public static GameModel vasebreaker(long seed,int version){
        GameModel game=new GameModel(LevelConfig.NINTH,seed);
        game.vaseChallenge=new VaseChallenge(seed,version);game.reset();game.start();return game;
    }
    public static GameModel iZombie(long seed){return iZombie(seed,1);}
    public static GameModel iZombie(long seed,int version){GameModel game=new GameModel(LevelConfig.NINTH,seed);game.iZombie=new IZombieChallenge(seed,version);game.reset();game.start();return game;}
    public static GameModel bossChallenge(long seed){
        return roofChallenge(seed,true);
    }
    private static GameModel roofChallenge(long seed,boolean boss){
        GameModel game=new GameModel(LevelConfig.EIGHTH,seed);
        game.columnChallenge=new ColumnChallenge(seed,boss);
        game.reset();
        return game;
    }
    public ColumnChallenge getColumnChallenge(){return columnChallenge;}
    public BossBattle getBossBattle(){return columnChallenge==null?null:columnChallenge.boss();}
    /** 可指定关卡供独立演示与规则检查；正式窗口默认从第一关开始。 */
    public GameModel(LevelConfig level) {
        this(level,new Random().nextLong());
    }
    /** 检查程序可以指定种子复现问题；每次重开仍消耗下一个种子，不重复上一局。 */
    public GameModel(LevelConfig level,long seed) {
        this.level = java.util.Objects.requireNonNull(level);
        encounterSeeds=new Random(seed);
        graveLayoutSeed=seed;
        unlocked.addAll(level.getPlants());
        reset();
    }
    public LevelConfig getLevel() { return level; }
    public List<Graveyard.Grave> getGraves(){return graveyard==null?List.of():graveyard.graves();}
    public int getGraveSpawned(){return graveyard==null?0:graveyard.spawned();}
    public boolean hasGraveAt(int row,int col){return graveyard!=null && graveyard.hasAt(row,col);}
    public double getGraveRise(Graveyard.Grave grave) { return graveyard == null ? 1 : graveyard.rise(grave, elapsed); }
    void growGrave() { if (!survival && graveyard != null) { graveyard.grow(this); } }
    void scheduleGraveRise(boolean finalWave){if(!survival && graveyard!=null){graveyard.schedule(elapsed,finalWave);}}
    void addGraveDust(Zombie zombie){
        addGraveDust(zombie.getX(), zombie.getRow());
    }
    void addGraveDust(double x, int row) { effects.add(new VisualEffect(VisualEffect.Kind.GRAVE_DUST, x, row, null)); }
    void addPoolRiseSplash(Zombie zombie){effects.add(new VisualEffect(VisualEffect.Kind.KELP_SPLASH,zombie.getX(),zombie.getRow(),PlantType.TANGLE_KELP));}
    void displacePlantsForGrave(int row, int col) {
        removePlantsAt(row, col);
    }

    public double getCraterRemaining(int row, int col) {
        return craterUntil == null ? 0 : Math.max(0, craterUntil[row][col] - elapsed);
    }
    public boolean hasCraterAt(int row, int col) { return getCraterRemaining(row, col) > 0; }

    private void removePlantsAt(int row, int col) {
        Plant plant = getPlant(row, col);
        if (plant != null) {
            plant.takeDamage(plant.getHealth());
            plants[row][plant.getCol()] = null;
            removeLadderAt(row, plant.getCol());
        }
        Pumpkin shell = getPumpkin(row, col);
        if (shell != null) {
            shell.takeDamage(shell.getHealth());
            pumpkins[row][col] = null;
        }
        LilyPad pad = getLilyPad(row, col);
        if (pad != null) {
            pad.takeDamage(pad.getHealth());
            lilyPads[row][col] = null;
        }
        FlowerPot pot=getFlowerPot(row,col);
        if(pot!=null){pot.takeDamage(pot.getHealth());flowerPots[row][col]=null;}
        removeLadderAt(row, col);
    }
    boolean clearGrave(int row,int col){
        Graveyard.Grave grave=graveyard==null?null:graveyard.remove(row,col);
        if(grave==null){return false;}
        double x=(col+.5)*GameConfig.CELL_WIDTH+grave.offsetX();
        double y=(row+.5)*GameConfig.CELL_HEIGHT+grave.offsetY();
        effects.add(new VisualEffect(VisualEffect.Kind.GRAVE_CRUMBLE,x,row,PlantType.GRAVE_BUSTER).atY(y));
        return true;
    }
    public int getSpeedMultiplier() { return speedMultiplier; }
    public void cycleSpeed() { speedMultiplier = speedMultiplier % 3 + 1; }
    /** 倍速增加固定小步的次数，保持碰撞稳定；预览、白光和失败声音仍按正常时间。 */
    public void updateFrame(double realSeconds) {
        int steps = state == GameState.RUNNING && !isSurvivalTransition() ? speedMultiplier : 1;
        for (int i = 0; i < steps; i++) { update(realSeconds);if (state != GameState.RUNNING) { break; } }
    }
    public boolean isRowActive(int row) { return pool?row>=0 && row<getBoardRows():level.isRowActive(row); }
    public boolean isPlantAvailable(PlantType type) { return getSeedDeck().contains(type); }
    /** 雾层可直接查询原版路灯范围；当前三张生存地图无浓雾，不额外制造雾或伤害。 */
    public boolean isCellIlluminated(int row,int col){if(!isInside(row,col)){return false;}for(Plant[] lane:plants){for(Plant p:lane){if(p instanceof Plantern lantern && lantern.illuminates(row,col)){return true;}}}return false;}
    public boolean isSunflowerUnlocked() { return unlocked.contains(PlantType.SUNFLOWER); }
    public boolean isCherryUnlocked() { return unlocked.contains(PlantType.CHERRY_BOMB); }
    public boolean isPotatoUnlocked() { return unlocked.contains(PlantType.POTATO_MINE); }
    public PlantType getAwardPlant() { return survival || isConveyor()?null:level.getReward(); }
    public List<PlantType> getAwardPlants(){return survival || isConveyor()?List.of():level.getRewards();}
    public boolean isUnlocked(PlantType type){return unlocked.contains(type);}
    public double getIntroTime() { return introTime; }
    public boolean isIntroPhase() { return state == GameState.INTRO || state == GameState.PAUSED && pausedFrom == GameState.INTRO; }
    public List<Zombie> getPreviewZombies() { return Collections.unmodifiableList(previewZombies); }
    public double getLostTime() { return lostTime; }
    public boolean isLossInteractive() { return state == GameState.LOST && lostTime >= 11; }
    /** 原版式右看、停留、返回。只移动镜头，不推进战斗时间。 */
    public double getIntroPan() {
        if (!isIntroPhase()) { return 0; }
        double p = introTime < 1.5 ? 0 : introTime < 3.5 ? (introTime - 1.5) / 2
                : introTime < 4.5 ? 1 : introTime < 6 ? 1 - (introTime - 4.5) / 1.5 : 0;
        double distance=pool?(PlantPlacement.POOL_SOURCE_LEFT-PlantPlacement.POOL_PREVIEW_SOURCE_LEFT)
                *PlantPlacement.VIEW_WIDTH/(double)PlantPlacement.POOL_SOURCE_WIDTH:-220;
        return distance * p * p * (3 - 2 * p);
    }
    public double getVictoryTime() { return victoryTime; }
    public double getVictoryAmbientTime() { return victoryAmbientTime; }
    public double getRewardX() { return rewardX; }
    public double getRewardY() { return (rewardRow + .5) * GameConfig.CELL_HEIGHT - 15; }
    public boolean isRewardPacketVisible() { return lawnChallenge==null && state == GameState.WON && !rewardCollected; }
    public boolean isRewardOnField() { return lawnChallenge==null && state == GameState.WON && !isResultRevealed(); }
    public double getRewardTravelProgress() {
        if (!rewardCollected) { return 0; }
        double t = Math.min(1, victoryTime / GameConfig.REWARD_TRAVEL_SECONDS);
        return 1 - (1 - t) * (1 - t);
    }
    public double getRewardScale() {
        double t = Math.min(1, victoryTime / 4);return rewardCollected ? 1 + t * t * (3 - 2 * t) : 1;
    }
    /** 磁盘恢复后先在菜单等待玩家继续，防止读档时僵尸就已经开始前进。 */
    public void prepareToResume() {
        if(stars==null){stars=new ArrayList<>();}
        if(lobbedProjectiles==null){lobbedProjectiles=new ArrayList<>();}
        if(cobProjectiles==null){cobProjectiles=new ArrayList<>();}
        if(pendingZombies==null){pendingZombies=new ArrayList<>();}
        // 旧版泳池的终局变为中间轮次；保留阵地，从下一天的选卡预览继续。
        if(spikes==null){spikes=new ArrayList<>();}
        if(survival && survivalRevision<SURVIVAL_REVISION){
            if(state==GameState.WON && survivalRound<getSurvivalRounds()){continueSurvival();}
            waves.capHugeWaves(15);
            survivalRevision=SURVIVAL_REVISION;
        }
        events.clear();coalesced.clear();
        if(campaignRevision < 8){
            // 旧版第七关混合了读报和双发。尚在战斗时重建这一关，避免新第七关出现第八关角色。
            if(level==LevelConfig.SEVENTH && state!=GameState.WON){reset();startIntro();}
            unlocked.remove(PlantType.REPEATER);
            campaignRevision=8;
        }
        if(campaignRevision<11){
            // 老存档的蘑菇睡眠字段原在子类，恢复时按昼夜重算，避免暂停画面闪醒。
            for(Plant[] row:plants){for(Plant plant:row){if(plant!=null){plant.shouldSleep(this);}}}
        }
        if(campaignRevision<12){
            graveLayoutSeed=new Random().nextLong();
            // 旧战斗可能已有植物占着预定墓位，保留阵地，下一局再生成墓碑。
            if(isNight() && (state==GameState.READY || isIntroPhase())){graveyard=new Graveyard(level,graveLayoutSeed);}
        }
        campaignRevision=12; // 旧版奖杯与选关权限保留；结算页按新奖励补发蘑菇。
        // 旧版最后一关曾以奖杯结尾；扩关后沿用领奖进度补发新增植物。
        if(state==GameState.WON && !unlocked.containsAll(getAwardPlants())){
            if(rewardCollected && victoryTime>=GameConfig.AWARD_REVEAL_AT){unlocked.addAll(getAwardPlants());awardPending=false;}
            else {awardPending=true;}
        }
        if (state == GameState.RUNNING || state == GameState.INTRO) { pausedFrom = state;state = GameState.PAUSED; }
    }
    /** 获胜先把卡片留在草坪上，只有玩家领取才开始音乐与白光过场。 */
    public boolean collectRewardPacket() {
        if (!isRewardPacketVisible()) { return false; }
        rewardCollected = true;
        if(!survival && level.next()==null){campaignCompleted=true;}
        victoryTime = 0;recordEvent(GameEvent.WIN);return true;
    }
    public boolean isResultRevealed() { return state == GameState.WON && rewardCollected && victoryTime >= GameConfig.AWARD_REVEAL_AT; }
    public boolean isAwardVisible() { return isResultRevealed() && !getAwardPlants().isEmpty() && unlocked.containsAll(getAwardPlants()); }
    public boolean isResultInteractive() { return isResultRevealed()
            && victoryTime >= GameConfig.AWARD_REVEAL_AT + GameConfig.AWARD_FADE_SECONDS; }
    public boolean canAdvanceLevel() { return isAwardVisible() && isResultInteractive(); }
    public double getVictoryFlash() {
        if (state != GameState.WON) { return 0; }
        if (victoryTime < GameConfig.VICTORY_FADE_START) { return 0; }
        if (victoryTime < GameConfig.VICTORY_WHITE_AT) {
            return (victoryTime - GameConfig.VICTORY_FADE_START)
                    / (GameConfig.VICTORY_WHITE_AT - GameConfig.VICTORY_FADE_START);
        }
        return victoryTime < GameConfig.AWARD_REVEAL_AT ? 1
                : Math.max(0, 1 - (victoryTime - GameConfig.AWARD_REVEAL_AT) / GameConfig.AWARD_FADE_SECONDS);
    }
    public boolean advanceLevel() {
        if (!canAdvanceLevel()) { return false; }
        level = level.next();reset();startIntro();return true;
    }
    public void startNewCampaign() {
        survival=false;
        level = LevelConfig.FIRST;unlocked.clear();unlocked.add(PlantType.PEASHOOTER);reset();startIntro();
    }
    /** 首轮只能沿advanceLevel顺序前进；通关后的选关仍使用该关自己的卡片和出怪规则。 */
    public boolean selectLevel(LevelConfig selected) {
        if(selected==null || !isLevelSelectionUnlocked()){return false;}
        level=selected;unlocked.clear();unlocked.addAll(selected.getPlants());reset();startIntro();return true;
    }
    public void pickShovel() {
        if (state == GameState.RUNNING) { recordEvent(GameEvent.SHOVEL_PICK); }
    }

    public void reset() {
        puzzleReward=null;
        ladders=new ArrayList<>();
        pumpkins=null;
        lilyPads=pool?new LilyPad[getBoardRows()][GameConfig.COLS]:null;
        flowerPots=null;
        if(isRoof()){
            roofBreachingZombie=null;
            if(columnChallenge!=null){columnChallenge=new ColumnChallenge(encounterSeeds.nextLong(),columnChallenge.boss()!=null,columnChallenge.isRoofDefense(),columnChallenge.isAdvanced());}
            flowerPots=new FlowerPot[GameConfig.ROWS][GameConfig.COLS];
            int columns=roof || columnChallenge!=null && columnChallenge.isRoofDefense()?5:getBossBattle()==null?8:3;
            for(int row=0;row<GameConfig.ROWS;row++){
                for(int col=0;col<columns;col++){flowerPots[row][col]=new FlowerPot(row,col);}
            }
        }
        if(survival){survivalRound=1;}survivalTransitionRemaining=0;survivalClearAnnounced=false;
        seedDeck=new ArrayList<>(survival?List.of(PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.REPEATER,PlantType.WALL_NUT,
                PlantType.CHERRY_BOMB,pool?PlantType.LILY_PAD:PlantType.POTATO_MINE,PlantType.TORCHWOOD,PlantType.GATLING_PEA):level.getDefaultDeck());
        if(roof){seedDeck=new ArrayList<>(List.of(PlantType.SUNFLOWER,PlantType.FLOWER_POT,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.COFFEE_BEAN));}
        seedChoices=new ArrayList<>();seedSelectionPending=false;choosingSeeds=false;previewTime=0;
        if(columnChallenge!=null){seedDeck=new ArrayList<>(columnChallenge.plants());}
        if(lawnChallenge!=null){lawnChallenge=new LawnChallenge(encounterSeeds.nextLong(),lawnChallenge.isNight(),lawnChallenge.isPool());seedDeck=new ArrayList<>(lawnChallenge.plants());}
        for (int row = 0; row < getBoardRows(); row++) {
            for (int col = 0; col < GameConfig.COLS; col++) { plants[row][col] = null; }
        }
        zombies.clear();if(hypnotizedZombies!=null){hypnotizedZombies.clear();}
        lanesDirty=true;
        projectiles.clear();if(stars!=null){stars.clear();}if(basketballs!=null){basketballs.clear();}if(spikes!=null){spikes.clear();}
        lobbedProjectiles=new ArrayList<>();cobProjectiles=new ArrayList<>();pendingZombies=new ArrayList<>();specialRandom=null;pultRandom=null;iceRemaining=new double[getBoardRows()];iceMinX=new double[getBoardRows()];
        java.util.Arrays.fill(iceMinX,GameConfig.LAWN_WIDTH);
        suns.clear();
        if(sunPickups!=null){sunPickups.clear();}
        victorySuns.clear();
        events.clear();
        coalesced.clear();
        if(encounterSeeds==null){encounterSeeds=new Random();}
        waves = createWaves();
        graveyard=lawnChallenge!=null?lawnChallenge.isNight() && !pool?Graveyard.conveyor(encounterSeeds.nextLong()):null:
                isNight() && getBossBattle()==null?new Graveyard(level,graveLayoutSeed):null;
        craterUntil = null;
        random = new Random(42);
        state = GameState.READY;
        sunshine = isConveyor()?0:GameConfig.INITIAL_SUN;
        defeated = 0;
        elapsed = 0;
        for (PlantType type : PLANT_TYPES) { plantCooldowns.put(type, 0.0); }
        effects.clear();
        mowers.clear();
        for (int row = 0; row < getBoardRows(); row++) { if (isRowActive(row) && level.hasMowers()) { mowers.add(new LawnMower(row)); } }
        victoryTime = 0;victoryAmbientTime = 0;rewardCollected = false;awardPending = false;rewardX = 600;rewardRow = 2;
        introTime = 0;lostTime = 0;pausedFrom = GameState.RUNNING;
        preparePreview();
        groanCooldown = 0;
        sunTimer = 4;
        message = "点击“开始游戏”，选择顶部卡槽中的植物，再点击草坪种植。";
        if(vaseChallenge!=null){
            vaseChallenge=new VaseChallenge(encounterSeeds.nextLong(),vaseChallenge.version());graveyard=null;mowers.clear();previewZombies.clear();sunshine=0;
            seedDeck=new ArrayList<>(vaseChallenge.vases().stream().map(VaseChallenge.Vase::plant).filter(java.util.Objects::nonNull).distinct().toList());
        }
        if(iZombie!=null){iZombie=new IZombieChallenge(encounterSeeds.nextLong(),iZombie.version());graveyard=null;mowers.clear();previewZombies.clear();seedDeck=new ArrayList<>();sunshine=iZombie.initialSun();iZombie.populate(plants);}
    }
    private void preparePreview(){
        previewZombies.clear();
        if(getBossBattle()!=null){return;}
        if(lawnChallenge!=null){
            if(lawnChallenge.isStormNight()){
                previewZombies.add(new NormalZombie(0,GameConfig.LAWN_WIDTH+130));
                previewZombies.add(new ConeheadZombie(1,GameConfig.LAWN_WIDTH+150));
                previewZombies.add(new BalloonZombie(2,GameConfig.LAWN_WIDTH+155));
                previewZombies.add(new JackInTheBoxZombie(4,GameConfig.LAWN_WIDTH+145));
                previewZombies.add(new DiggerZombie(5,GameConfig.LAWN_WIDTH+140));
                previewZombies.add(new PogoZombie(0,GameConfig.LAWN_WIDTH+190));
                previewZombies.add(new BucketheadZombie(3,GameConfig.LAWN_WIDTH+145));return;
            }
            if(lawnChallenge.isPool()){
                previewZombies.add(new NormalZombie(0,GameConfig.LAWN_WIDTH+130));
                previewZombies.add(new ConeheadZombie(1,GameConfig.LAWN_WIDTH+150));
                previewZombies.add(new SnorkelZombie(2,GameConfig.LAWN_WIDTH+150));
                previewZombies.add(new DolphinRiderZombie(3,GameConfig.LAWN_WIDTH+155));
                previewZombies.add(new Zomboni(4,GameConfig.LAWN_WIDTH+145));
                previewZombies.add(new BucketheadZombie(5,GameConfig.LAWN_WIDTH+140));
                return;
            }
            if(lawnChallenge.isNight()){
                previewZombies.add(new NormalZombie(0,GameConfig.LAWN_WIDTH+130));
                previewZombies.add(new ConeheadZombie(1,GameConfig.LAWN_WIDTH+150));
                previewZombies.add(new ScreenDoorZombie(2,GameConfig.LAWN_WIDTH+155));
                previewZombies.add(new FootballZombie(3,GameConfig.LAWN_WIDTH+140));
                previewZombies.add(new DancingZombie(4,GameConfig.LAWN_WIDTH+160));
                previewZombies.add(new FlagZombie(0,GameConfig.LAWN_WIDTH+200));return;
            }
            previewZombies.add(new NormalZombie(0,GameConfig.LAWN_WIDTH+130));
            previewZombies.add(new ConeheadZombie(1,GameConfig.LAWN_WIDTH+150));
            previewZombies.add(new PoleVaultingZombie(2,GameConfig.LAWN_WIDTH+155));
            previewZombies.add(new BucketheadZombie(3,GameConfig.LAWN_WIDTH+140));
            previewZombies.add(new FlagZombie(4,GameConfig.LAWN_WIDTH+160));return;
        }
        if(columnChallenge!=null){
            if(columnChallenge.isAdvanced()){previewZombies.addAll(AdvancedColumnRules.preview());return;}
            if(columnChallenge.isRoofDefense()){previewZombies.addAll(RoofConveyorRules.preview());return;}
            previewZombies.add(new NormalZombie(0,948));
            previewZombies.add(new ConeheadZombie(1,985));
            previewZombies.add(new BucketheadZombie(2,955));
            previewZombies.add(new FootballZombie(3,978));
            previewZombies.add(new LadderZombie(4,944));
            previewZombies.add(new JackInTheBoxZombie(2,1050));
            previewZombies.add(new GargantuarZombie(3,1102));
            return;
        }
        if(survival){
            Random random=new Random(encounterSeeds.nextLong());int index=0;
            for(SurvivalRoster.Kind kind:SurvivalRoster.unlocked(survivalRound,pool)){
                int row=index%getBoardRows();double x=GameConfig.LAWN_WIDTH+128+index/getBoardRows()*32+random.nextDouble()*8;
                if(kind==SurvivalRoster.Kind.GARGANTUAR){row=1;x=GameConfig.LAWN_WIDTH+128;}
                if(kind==SurvivalRoster.Kind.RED_GARGANTUAR){row=3;x=GameConfig.LAWN_WIDTH+138;}
                if(kind==SurvivalRoster.Kind.WALL_NUT){row=2;x=GameConfig.LAWN_WIDTH+145;}
                if(kind==SurvivalRoster.Kind.BOBSLED){row=3;x=GameConfig.LAWN_WIDTH+5;}
                if(SurvivalRoster.waterOnly(kind)){row=2+random.nextInt(2);}
                if(isWaterRow(row) && !SurvivalRoster.canSwim(kind)){row=SurvivalRoster.landLane(random);}
                previewZombies.add(SurvivalRoster.create(kind,row,x,random));index++;
            }if(survivalRound>=2){previewZombies.add(new FlagZombie(pool?3:4,GameConfig.LAWN_WIDTH+130));}return;
        }
        Random previewRandom=new Random(encounterSeeds.nextLong());
        int[] previewRows=new int[level.getRowCount()],previewColumns=new int[GameConfig.ROWS];
        for(int i=0;i<previewRows.length;i++){previewRows[i]=level.getFirstRow()+i;}
        for (int i = 0; i < (level == LevelConfig.FIRST ? 3 : level.hasAdvancedZombies()?9:7); i++) {
            if(i%previewRows.length==0){for(int j=previewRows.length-1;j>0;j--){int other=previewRandom.nextInt(j+1),swap=previewRows[j];previewRows[j]=previewRows[other];previewRows[other]=swap;}}
            int row=previewRows[i%previewRows.length];
            double x=GameConfig.LAWN_WIDTH+125+previewColumns[row]++*45+previewRandom.nextDouble()*20;
            previewZombies.add(level.hasFootballZombies() && i==1?new FootballZombie(row,x):level.hasNewspaperZombies() && i==6?new NewspaperZombie(row,x):level.hasScreenDoors() && i==5?new ScreenDoorZombie(row,x):level.hasBucketheads() && i==4?new BucketheadZombie(row,x):level.hasPoleVaulters() && i == 2 ? new PoleVaultingZombie(row, x)
                    : level.hasConeheads() && i % 3 == 1 ? new ConeheadZombie(row, x)
                    : level.hasHugeWaves() && i == 0 ? new FlagZombie(row, x) : new NormalZombie(row, x));
        }
    }

    public GameState getState() { return state; }
    public int getSunshine() { return sunshine; }
    public int getDefeated() { return defeated; }
    public double getElapsed() { return elapsed; }
    public double getPlantCooldown() { return getPlantCooldown(PlantType.PEASHOOTER); }
    public double getPlantCooldown(PlantType type) { double remaining=plantCooldowns.getOrDefault(type,0.0);return type==PlantType.SPIKEROCK?Math.min(remaining,Spikeweed.COOLDOWN):remaining; }
    public List<VisualEffect> getEffects() { return Collections.unmodifiableList(effects); }
    public void addPlantSun(Plant plant) { suns.add(Sun.fromPlant(plant,23,random,false)); }
    void addPlantSun(Plant plant,double xOffset){suns.add(Sun.fromPlant(plant,xOffset,random,false));}
    public void addShroomSun(SunShroom plant,int value){suns.add(Sun.fromShroom(plant,value));}
    public String getMessage() { return message; }
    public WaveManager getWaves() { return waves; }
    public Plant getPlant(int row, int col) {
        Plant plant=plants[row][col];
        return plant==null && col>0 && plants[row][col-1] instanceof CobCannon?plants[row][col-1]:plant;
    }
    public Pumpkin getPumpkin(int row,int col){
        return pumpkins==null?null:pumpkins[row][col];
    }
    public LilyPad getLilyPad(int row,int col){
        return lilyPads==null?null:lilyPads[row][col];
    }
    public FlowerPot getFlowerPot(int row,int col){
        return flowerPots==null || row<0 || row>=flowerPots.length || col<0 || col>=GameConfig.COLS
                ?null:flowerPots[row][col];
    }
    private Plant outerPlant(int row,int col){
        Pumpkin shell=getPumpkin(row,col);
        if(shell!=null && shell.isAlive() && !shell.isOffGround()){return shell;}
        Plant base=plants[row][col];
        if(base!=null && !base.isOffGround()){return base;}
        // 炮的右格和左格共享碰撞，右格的莲叶不能抢在炮前成为啃食目标。
        FlowerPot pot=getFlowerPot(row,col);
        if(pot!=null && !pot.isOffGround()){return pot;}
        return col>0 && plants[row][col-1] instanceof CobCannon?null:getLilyPad(row,col);
    }
    public List<CobProjectile> getCobProjectiles(){return cobProjectiles==null?List.of():Collections.unmodifiableList(cobProjectiles);}
    public void addCobProjectile(CobProjectile projectile){if(cobProjectiles==null){cobProjectiles=new ArrayList<>();}cobProjectiles.add(projectile);}
    public boolean fireCobCannon(CobCannon cannon,double x,double y){
        if(state!=GameState.RUNNING || cannon==null || getPlant(cannon.getRow(),cannon.getCol())!=cannon || !cannon.aim(x,y,getBoardHeight())){return false;}
        message="玉米加农炮已瞄准，炮弹即将落下。";return true;
    }
    public List<Zombie> getZombies() { return Collections.unmodifiableList(zombies); }
    public double getFogClearSeconds(){return fogClearSeconds;}
    void blowAwayBalloons(){
        fogClearSeconds=Blover.CLEAR_FOG_SECONDS;
        for(Zombie zombie:zombies){if(zombie.isEnemy() && zombie instanceof BalloonZombie balloon && balloon.hasBalloon()){zombie.beginBlowAway();}}
        invalidateZombieLanes();recordEvent(GameEvent.BLOVER);
    }
    void hypnotize(Zombie zombie){
        if(!zombie.isEnemy()){return;}
        zombie.becomeHypnotized();
        defeated++;
        if(hypnotizedZombies==null){hypnotizedZombies=new ArrayList<>();}hypnotizedZombies.add(zombie);
        invalidateZombieLanes();recordEvent(GameEvent.HYPNOTIZE);
    }
    /** 无友军时立即退出；有友军时只检查本行、对立阵营的近身对象。 */
    boolean tryZombieCombat(Zombie source,double seconds,boolean advanceCold){
        if(!source.isAlive() || source.isAirborne() || source.isUnderground() || source.isBlownAway()
                || source instanceof Zomboni || source instanceof CatapultZombie
                || source instanceof GargantuarZombie giant && giant.getGargantuarState()!=GargantuarZombie.State.WALKING){return false;}
        if(!source.isHypnotized() && (hypnotizedZombies==null || hypnotizedZombies.isEmpty())){return false;}
        Iterable<Zombie> targets=source.isHypnotized()?zombiesInRow(source.getRow()):hypnotizedZombies;
        Zombie closest=null;double best=Double.POSITIVE_INFINITY;
        for(Zombie target:targets){
            if(target.getRow()!=source.getRow() || !target.isAlive() || target.hasLeftField() || target.isBlownAway()
                    || target.isAirborne() || target.isUnderground() || target.isHypnotized()==source.isHypnotized()){continue;}
            double distance=(target.getX()-source.getX())*(source.isWalkingRight()?1:-1);
            if(distance>=-24 && distance<=source.getAttackReach()+target.getProjectileRadius() && distance<best){best=distance;closest=target;}
        }
        if(closest==null){return false;}
        // Zombie.advanceWalkingAndBiting已经扣过寒冷，避免魅惑友军被二次减速。
        source.fightZombie(advanceCold?source.advanceChill(seconds):seconds,closest,this);return true;
    }
    int liveZombiesUpTo(int limit){
        int alive=0;
        for(Zombie zombie:zombies){
            if(zombie.isEnemy() && ++alive==limit){break;}
        }
        return alive;
    }
    public List<Projectile> getProjectiles() { return Collections.unmodifiableList(projectiles); }
    public List<LobbedProjectile> getLobbedProjectiles(){return lobbedProjectiles==null?List.of():Collections.unmodifiableList(lobbedProjectiles);}
    public boolean rollButter(){if(pultRandom==null){pultRandom=new Random(encounterSeeds.nextLong());}return pultRandom.nextInt(4)==0;}
    public double getIceRemaining(int row){return iceRemaining==null?0:iceRemaining[row];}
    public double getIceStartX(int row){return iceMinX==null?GameConfig.LAWN_WIDTH:iceMinX[row];}
    public int chooseSledRow(Random rng){
        int[] rows=new int[getBoardRows()];int count=0;
        for(int row=0;row<getBoardRows();row++){if(isSledLane(row)){rows[count++]=row;}}
        return count==0?-1:rows[rng.nextInt(count)];
    }
    boolean hasSledLane(){
        for(int row=0;row<getBoardRows();row++){
            if(isSledLane(row)){return true;}
        }
        return false;
    }
    private boolean isSledLane(int row){
        return getIceRemaining(row)>0 && getIceStartX(row)<GameConfig.LAWN_WIDTH-40;
    }
    public void keepIceForSled(int row){if(getIceRemaining(row)>0){iceRemaining[row]=Math.max(5,iceRemaining[row]);}}
    public boolean isIced(int row,int col){return getIceRemaining(row)>0 && (col+1)*GameConfig.CELL_WIDTH>getIceStartX(row);}
    public void layIce(int row,double fromX){
        if(isWaterRow(row)){return;}
        if(fromX>=GameConfig.LAWN_WIDTH){return;}
        if(iceRemaining==null){iceRemaining=new double[getBoardRows()];iceMinX=new double[getBoardRows()];java.util.Arrays.fill(iceMinX,GameConfig.LAWN_WIDTH);}
        iceMinX[row]=Math.min(iceRemaining[row]>0?iceMinX[row]:GameConfig.LAWN_WIDTH,Math.max(0,fromX));iceRemaining[row]=30;
    }
    private void updateIce(double seconds){if(iceRemaining!=null){for(int row=0;row<getBoardRows();row++){iceRemaining[row]=Math.max(0,iceRemaining[row]-seconds);}}}
    public void crushPlants(Zombie car,double previousX){
        double front=VehicleGeometry.front(car,this),width=VehicleGeometry.width(car,this);
        double noseLeft=car.getX()+front,noseRight=previousX+front+width;
        // 车辆同样会碾过倒戈僵尸；保留车辆自身的移动和攻击行为。
        if(hypnotizedZombies!=null){for(Zombie ally:hypnotizedZombies){
            if(ally.isAlive() && ally.getRow()==car.getRow() && !ally.isAirborne() && !ally.isUnderground()
                    && Math.min(noseRight,ally.getX()+ally.getProjectileRadius())-Math.max(noseLeft,ally.getX()-ally.getProjectileRadius())>=20){ally.mowDown();}
        }}
        for(int col=GameConfig.COLS-1;col>=0;col--){
            int row=car.getRow();
            Plant plant=outerPlant(row,col);
            boolean spiky=plant instanceof Spikeweed && !plant.isTransforming();
            double contactLeft=spiky?car.getX()+VehicleGeometry.tire(car,this):noseLeft;
            double contactRight=spiky?previousX+VehicleGeometry.tire(car,this)+width:noseRight;
            double overlap=plant==null?0:Math.min(contactRight,plant.getContactX()+25)-Math.max(contactLeft,plant.getX()-25);
            if(plant!=null && plant.isAlive() && overlap>=20){
                if(plant instanceof Pumpkin shell){destroyPlant(shell,VisualEffect.Kind.CRUSHED_PLANT);recordEvent(GameEvent.CRUSH);}
                Plant base=plants[row][col];
                if(base!=null && base.isAlive()){
                    if(base instanceof Spikeweed && !base.isTransforming()){
                        if(base instanceof Spikerock rock){rock.absorbHeavyHit();}
                        else{destroyPlant(base,VisualEffect.Kind.CRUSHED_PLANT);}
                        car.popTires(car instanceof Zomboni && car.getX()<600 && random.nextInt(4)==0);recordEvent(GameEvent.TIRE_POP);
                        break;
                    }
                    if(!base.isTransforming() && base.onDriveOver(this)){if(!car.isAlive()){break;}continue;}
                    destroyPlant(base,VisualEffect.Kind.CRUSHED_PLANT);if(!(plant instanceof Pumpkin)){recordEvent(GameEvent.CRUSH);}
                }
                FlowerPot pot=getFlowerPot(row,col);
                if(pot!=null && pot.isAlive()){
                    destroyPlant(pot,VisualEffect.Kind.CRUSHED_PLANT);recordEvent(GameEvent.CRUSH);
                }
                break;
            }
        }
    }
    public List<Sun> getSuns() { return Collections.unmodifiableList(suns); }
    public List<Sun> getVictorySuns() { return Collections.unmodifiableList(victorySuns); }
    public List<LawnMower> getMowers() { return Collections.unmodifiableList(mowers); }

    /** 铲除不退阳光、不重置卡片冷却，也不播放被吃掉的死亡效果。 */
    public boolean shovel(int row, int col) {
        return shovel(row,col,true);
    }

    public boolean shovel(int row,int col,boolean selectShell){
        if (state != GameState.RUNNING || isSurvivalTransition() || !isInside(row, col)) { return false; }
        Plant target=getPlant(row,col);
        if(getPumpkin(row,col)!=null && (selectShell || target==null)){
            removeLadderAt(row,col);
            pumpkins[row][col]=null;recordEvent(GameEvent.SHOVEL);message="南瓜头已铲除。";return true;
        }
        if(target==null){
            if(getFlowerPot(row,col)!=null){
                flowerPots[row][col]=null;recordEvent(GameEvent.SHOVEL);message="花盆已铲除。";return true;
            }
            if(getLilyPad(row,col)==null){return false;}
            removeLadderAt(row,col);
            lilyPads[row][col]=null;recordEvent(GameEvent.SHOVEL);message="莲叶已铲除。";return true;
        }
        if(target instanceof GraveBuster && !target.isTransforming()){message="墓碑吞噬者正在清理墓碑。";return false;}
        if(target instanceof TangleKelp kelp){kelp.finishGrab();}
        removeLadderAt(row,col);
        plants[row][target.getCol()] = null;
        if(target instanceof Cattail && getPumpkin(row,col)!=null){lilyPads[row][col]=new LilyPad(row,col);}
        recordEvent(GameEvent.SHOVEL);
        message = "植物已铲除，这个格子可以重新种植。";
        return true;
    }

    public void start() {
        if (state == GameState.READY || state == GameState.INTRO) {
            if(choosingSeeds){return;}
            state = GameState.RUNNING;
            message = lawnChallenge!=null?"从传送带拿取植物，免费种植，守住"+lawnChallenge.flagCount()+"面旗帜！":getBossBattle()!=null?"等僵王博士低头后攻击。寒冰菇灭火球，火爆辣椒破同路冰球。"
                    :columnChallenge!=null?columnChallenge.isRoofDefense()?"从传送带取卡，种入花盆，守住屋顶三面旗帜！":"选择一张卡，给同一列的可用格种植。":isNight()?"夜间没有天空阳光，先种阳光菇建立阳光来源。":"先种豌豆射手，记得点击金色阳光补充资源。";
        }
    }

    /** 正式窗口及切关统一从预览开始；start用于独立规则演示或过场结束。 */
    public void startIntro() {
        if(state==GameState.READY){
            state=GameState.INTRO;introTime=0;seedSelectionPending=!isConveyor() && (survival || level.getPlants().size()>1);
            // 冒险不足十种时携带已解锁卡；生存第一轮从全部植物中选十张，旧阵容仍可在后续选卡时补足。
            seedChoices=new ArrayList<>(survival && survivalRound==1?List.of():getSeedDeck());
        }
    }

    public void togglePause() {
        if (state == GameState.RUNNING || state == GameState.INTRO) {
            pausedFrom = state;
            state = GameState.PAUSED;
            message = "游戏已暂停，点击“继续游戏”恢复。";
        } else if (state == GameState.PAUSED) {
            state = pausedFrom;
            message = "游戏继续。守住每一行！";
        }
    }

    public boolean plantPeashooter(int row, int col) { return plant(PlantType.PEASHOOTER, row, col); }
    public boolean plantSunflower(int row, int col) { return plant(PlantType.SUNFLOWER, row, col); }

    public boolean plant(PlantType type, int row, int col) {
        if(iZombie!=null){return false;}
        PlantType card=type;
        if (state != GameState.RUNNING || isSurvivalTransition()) { message = "请先开始或继续游戏。"; return false; }
        if(vaseChallenge!=null && (vaseChallenge.selected()==null || vaseChallenge.selected().type()!=type)){return false;}
        if(lawnChallenge!=null && (lawnChallenge.selected()==null || lawnChallenge.selected().type()!=type)){return false;}
        if (!isPlantAvailable(type)) { message = "本关尚未解锁这种植物。";return false; }
        type=effectivePlant(card);
        if(type==null){message="请先在选卡界面指定复制植物。";return false;}
        if (!isInside(row, col)) { message = "请点击草坪内的格子。"; return false; }
        if (hasCraterAt(row, col)) { message = "弹坑还没有恢复，暂时不能种植。"; return false; }
        if(type.isAquatic() && !isWaterRow(row)){message=type.getName()+"只能种在泳池水格。";return false;}
        if((type==PlantType.TANGLE_KELP || type==PlantType.SEA_SHROOM) && getLilyPad(row,col)!=null){message=type.getName()+"直接种在空水格，不能叠在莲叶上。";return false;}
        if(isWaterRow(row) && !type.isAquatic() && getLilyPad(row,col)==null && !(getPlant(row,col) instanceof Cattail && (type==PlantType.PUMPKIN || type==PlantType.CATTAIL))
                && !(getPlant(row,col) instanceof SeaShroom && type==PlantType.COFFEE_BEAN)){
            message="先在水格放一片莲叶。";return false;
        }
        if((type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK) && (isWaterRow(row) || getFlowerPot(row,col)!=null)){
            message="地刺只能种在裸露的陆地草坪上。";return false;
        }
        if(type==PlantType.TWIN_SUNFLOWER && !(getPlant(row,col) instanceof Sunflower) && !canReplant(getPlant(row,col),type)){
            message="先种一株向日葵，再用双子向日葵升级。";return false;
        }
        if(isWaterRow(row) && type==PlantType.POTATO_MINE){message="土豆地雷只能种在陆地上。";return false;}
        if(!canPlantAt(type,row,col)){message=type==PlantType.GRAVE_BUSTER?"墓碑吞噬者只能种在空着的墓碑上。":hasGraveAt(row,col)?"这里有墓碑，先用墓碑吞噬者清理。":type==PlantType.PUMPKIN?"南瓜头受伤后可以换新；玉米炮不能套壳。":type==PlantType.GATLING_PEA?"机枪豌豆需要双发射手底座，或替换受伤的同种植物。":type==PlantType.WINTER_MELON?"冰西瓜需要西瓜投手底座，或替换受伤的同种植物。":type==PlantType.COB_CANNON?"玉米加农炮需要相邻两株无外壳的玉米投手，也可补种受伤炮身的任意一格。":type==PlantType.GLOOM_SHROOM?"忧郁菇需要大喷菇底座，或替换受伤的同种植物。":type==PlantType.COFFEE_BEAN?"咖啡豆只能种在还没喝过咖啡的睡眠蘑菇上。":"这里已有植物或冰道；受伤植物只能用同种卡牌补种。";return false;}
        col=upgradeColumn(type,row,col);
        if (!isConveyor() && vaseChallenge==null && getPlantCooldown(card) > 0) { message = "这张植物卡片正在冷却，请稍等。"; return false; }
        if (!isConveyor() && vaseChallenge==null && sunshine < type.getCost()) { message = "阳光不足，需要 " + type.getCost() + " 阳光。"; return false; }
        // 僵尸不占植物格子：空格且资源充足就允许种植，重叠由啃食碰撞处理。
        Plant base=plants[row][col];
        boolean replanting=canReplant(base,type);
        // 活动海草被换掉时也要结束旧绑定，避免僵尸永远挂在已移除的海草上。
        if(replanting && base instanceof TangleKelp kelp){kelp.finishGrab();}
        Plant placed;
        if(type==PlantType.COFFEE_BEAN){
            base.addCoffee();
            placed=base.getCoffee();
        }else if(type==PlantType.LILY_PAD){
            placed=lilyPads[row][col]=new LilyPad(row,col);
        }else if(type==PlantType.FLOWER_POT){
            if(flowerPots==null){flowerPots=new FlowerPot[getBoardRows()][GameConfig.COLS];}
            placed=flowerPots[row][col]=new FlowerPot(row,col);
        }else if(type==PlantType.PUMPKIN){
            if(getPumpkin(row,col)!=null){removeLadderAt(row,col);}
            if(pumpkins==null){pumpkins=new Pumpkin[getBoardRows()][GameConfig.COLS];}
            placed=pumpkins[row][col]=new Pumpkin(row,col);
        }else{
            placed=type.create(row,col);
            if(base!=null){removeLadderAt(row,col);}
            if(type==PlantType.CATTAIL){lilyPads[row][col]=null;}
            if(type==PlantType.GLOOM_SHROOM || replanting && type.isMushroom()){placed.inheritCoffee(base);}
            plants[row][col]=placed;
            if(type.isMushroom() && card!=PlantType.IMITATER){placed.update(0,this);}
            if(type==PlantType.COB_CANNON){plants[row][col+1]=null;}
        }
        if(card==PlantType.IMITATER){placed.imitate();}
        // 原版DoPlantingEffects：成功落地才扬土/溅水；飞行的咖啡豆没有地面粒子。
        if(type!=PlantType.COFFEE_BEAN){effects.add(VisualEffect.planting(placed,this));}
        boolean waterPlanting=isWaterRow(row) && type!=PlantType.COFFEE_BEAN;
        if(type==PlantType.PLANTERN && card!=PlantType.IMITATER){recordEvent(GameEvent.PLANTERN);}
        if(lawnChallenge!=null){lawnChallenge.consume();recordEvent(waterPlanting?GameEvent.PLANT_WATER:GameEvent.PLANT);}
        else if(vaseChallenge!=null){vaseChallenge.consume();recordEvent(GameEvent.PLANT);}
        else if(columnChallenge==null){
            sunshine -= type.getCost();
            plantCooldowns.put(card, type.getCooldown());
            recordEvent(waterPlanting?GameEvent.PLANT_WATER:GameEvent.PLANT);
        }
        if (card!=PlantType.IMITATER && (type == PlantType.CHERRY_BOMB || type == PlantType.JALAPENO)) { recordEvent(GameEvent.BOMB_ARM); }
        if (card!=PlantType.IMITATER && type == PlantType.GRAVE_BUSTER) { recordEvent(GameEvent.GRAVE_CHOMP); }
        message = card==PlantType.IMITATER?"变身茄子正在变成"+type.getName()+"。":type==PlantType.COFFEE_BEAN?"咖啡豆正在唤醒这株蘑菇。":type.getName() + "种植成功。";
        return true;
    }
    /** 两格只保存左锚点，右格通过getPlant解析；更新、绘制、死亡不会执行两遍。 */
    public int upgradeColumn(PlantType type,int row,int col){
        if(type==PlantType.COB_CANNON && isInside(row,col) && getPlant(row,col) instanceof CobCannon cannon){return cannon.getCol();}
        if(type==PlantType.COB_CANNON && !kernelPair(row,col) && col>0 && kernelPair(row,col-1)){return col-1;}return col;
    }
    private static boolean canReplant(Plant existing,PlantType type){return existing!=null && existing.getType()==type && existing.canReplace();}
    private boolean kernelPair(int row,int col){return isInside(row,col) && col+1<GameConfig.COLS && plants[row][col] instanceof KernelPult && plants[row][col+1] instanceof KernelPult && !plants[row][col].isTransforming() && !plants[row][col+1].isTransforming() && !plants[row][col].isOffGround() && !plants[row][col+1].isOffGround()
            && (!isWaterRow(row) || hasLiveLily(row,col) && hasLiveLily(row,col+1))
            && getPumpkin(row,col)==null && getPumpkin(row,col+1)==null;}
    private boolean hasLiveLily(int row,int col){
        LilyPad pad=getLilyPad(row,col);
        return pad!=null && pad.isAlive() && !pad.isTransforming() && !pad.isOffGround();
    }
    public boolean canPlantAt(PlantType type,int row,int col){
        type=effectivePlant(type);if(type==null){return false;}
        if(!isInside(row,col)){return false;}int start=upgradeColumn(type,row,col);
        if(vaseChallenge!=null && vaseChallenge.at(row,col)!=null){return false;}
        if((type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK) && (isWaterRow(row) || getFlowerPot(row,col)!=null)){return false;}
        if(getBossBattle()!=null && start>=8){return false;}
        if(hasCraterAt(row,start) || isIced(row,start)
                || type==PlantType.COB_CANNON && (start+1>=GameConfig.COLS || isIced(row,start+1) || hasCraterAt(row,start+1))){return false;}
        Plant existing=getPlant(row,start);
        FlowerPot pot=getFlowerPot(row,start);
        if(type==PlantType.FLOWER_POT){return (columnChallenge!=null || survival) && !isWaterRow(row)
                && !hasGraveAt(row,start) && (pot!=null?canReplant(pot,type):existing==null && getPumpkin(row,start)==null);}
        if(pot!=null && pot.isTransforming()){return false;}
        if(isRoof() && (pot==null || !pot.isAlive())){return false;}
        // 已被蹦极吊起的植物仍保留对象以支持救回，但不能再给它升级或喂咖啡。
        if(existing!=null && existing.isCarried()){return false;}
        LilyPad pad=getLilyPad(row,start);
        if(type==PlantType.LILY_PAD){return isWaterRow(row) && (pad!=null?canReplant(pad,type):existing==null);}
        if(type==PlantType.TANGLE_KELP || type==PlantType.SEA_SHROOM){return isWaterRow(row) && pad==null && (existing==null || canReplant(existing,type)) && getPumpkin(row,start)==null;}
        if(type==PlantType.CATTAIL){return isWaterRow(row) && (canReplant(existing,type) || hasLiveLily(row,start) && existing==null);}
        if(isWaterRow(row) && (pad==null || !pad.isAlive() || pad.isTransforming() || pad.isOffGround() || type==PlantType.POTATO_MINE) && !(existing instanceof Cattail && type==PlantType.PUMPKIN)
                && !(existing instanceof SeaShroom && type==PlantType.COFFEE_BEAN)){return false;}
        boolean grave=hasGraveAt(row,start);
        if(type==PlantType.GRAVE_BUSTER){return grave && (existing==null || canReplant(existing,type));}
        if(grave){return false;}
        if(type==PlantType.PUMPKIN){
            Pumpkin shell=getPumpkin(row,start);
            return !(existing instanceof CobCannon) && (shell==null || !shell.isOffGround() && !shell.isTransforming() && shell.canReplace());
        }
        if(existing!=null && existing.getType()==type){
            if(type==PlantType.COB_CANNON){
                if(getPumpkin(row,start)!=null || getPumpkin(row,start+1)!=null){return false;}
                if(isWaterRow(row) && (!hasLiveLily(row,start) || !hasLiveLily(row,start+1))){return false;}
                FlowerPot rightPot=getFlowerPot(row,start+1);
                if(isRoof() && (rightPot==null || !rightPot.isAlive() || rightPot.isTransforming() || rightPot.isHeldByBungee())){return false;}
            }
            return canReplant(existing,type);
        }
        return switch(type){case SPIKEROCK->existing instanceof Spikeweed && !(existing instanceof Spikerock) && existing.isAlive() && !existing.isTransforming();case GATLING_PEA->existing instanceof Repeater && !existing.isTransforming();case WINTER_MELON->existing instanceof MelonPult && !existing.isTransforming();case COB_CANNON->kernelPair(row,start);case GLOOM_SHROOM->existing instanceof FumeShroom && !existing.isTransforming();case TWIN_SUNFLOWER->existing instanceof Sunflower && existing.isAlive() && !existing.isTransforming();case COFFEE_BEAN->existing!=null && !existing.isTransforming() && existing.getType().isMushroom() && existing.isAlive() && existing.sleepsIn(this) && existing.getCoffee()==null;default->existing==null;};
    }

    private boolean isInside(int row, int col) {
        return isRowActive(row) && col >= 0 && col < GameConfig.COLS;
    }

    public boolean collectSun(double x, double y) {
        if (state != GameState.RUNNING) { return false; }
        // 后生成的阳光画在上层，点击时也优先选中它。
        for (int i = suns.size() - 1; i >= 0; i--) {
            if (!suns.get(i).isExpired() && suns.get(i).contains(x, y)) {
                Sun collected = suns.remove(i);
                sunshine += collected.getValue();
                recordEvent(GameEvent.COLLECT);
                message = "收集阳光 +" + collected.getValue() + "。";
                return true;
            }
        }
        return false;
    }
    public List<SunPickup> getSunPickups(){return sunPickups==null?List.of():Collections.unmodifiableList(sunPickups);}
    /** 多株金盏花仍从同一列表移走阳光，不可能重复加钱；收集后显示短暂飞行。 */
    public boolean collectSunAutomatically(Marigold collector){
        if(state!=GameState.RUNNING || collector==null || !collector.isAlive()){return false;}
        for(int i=0;i<suns.size();i++){Sun sun=suns.get(i);if(!sun.canAutoCollect()){continue;}suns.remove(i);if(sunPickups==null){sunPickups=new ArrayList<>();}sunPickups.add(new SunPickup(sun,collector));return true;}return false;
    }
    private void updateSunPickups(double seconds){if(sunPickups!=null){for(Iterator<SunPickup> it=sunPickups.iterator();it.hasNext();){SunPickup pickup=it.next();pickup.update(seconds);if(pickup.isFinished()){if(pickup.getValue()>0){sunshine+=pickup.getValue();recordEvent(GameEvent.COLLECT);}it.remove();}}}}

    public boolean hasZombieAhead(int row, double x) {
        for (Zombie zombie : zombiesInRow(row)) {
            if (zombie.isEnemy() && !zombie.isUnderground() && zombie.canBeHitByStraightShot()
                    && !(zombie instanceof BalloonZombie b && b.isAirborne()) && zombie.getX() >= x) { return true; }
        }
        return false;
    }

    public void addProjectile(Projectile projectile) {
        if(projectile.isSplitPea() || projectile.getSourceType()==PlantType.SCAREDY_SHROOM){
            PlantType type=projectile.getSourceType();int row=projectile.getRow(),col=(int)(projectile.getSourceX()/GameConfig.CELL_WIDTH);
            var mouth=SurvivalPlantGeometry.muzzle(type,projectile.getDirection()<0,projectile.isSplitBurst(),projectile.getPoseTime(),projectile.getActionAge());
            double x=plantVisualX(type,row,col)+mouth.x()*(isRoof()?GameConfig.CELL_WIDTH/(double)PlantPlacement.ROOF_CELL_WIDTH:actorWidthScale());
            double y=isRoof()?PlantPlacement.roofPottedPlantY(type,row,col)+mouth.y():(row+.5)*GameConfig.CELL_HEIGHT+plantVisualOffset(type,row,col)+mouth.y();
            projectile.setVisualLaunch(x,y);
        }
        if(projectile.isCactus()){
            int col=Math.max(0,Math.min(8,(int)(projectile.getSourceX()/GameConfig.CELL_WIDTH)));
            var mouth=ActorGeometry.cactusLaunch(projectile.isHighSpike());
            double x=plantVisualX(PlantType.CACTUS,projectile.getRow(),col)+mouth.x()*(isRoof()?GameConfig.CELL_WIDTH/(double)PlantPlacement.ROOF_CELL_WIDTH:actorWidthScale());
            double y=isRoof()?PlantPlacement.roofPottedPlantY(PlantType.CACTUS,projectile.getRow(),col)+mouth.y()
                    :(projectile.getRow()+.5)*GameConfig.CELL_HEIGHT+plantVisualOffset(PlantType.CACTUS,projectile.getRow(),col)+mouth.y();
            projectile.setVisualLaunch(x,y);
        }
        if(projectile.isFromPlant() || projectile.isPuff() && projectile.getSourceType()!=PlantType.SCAREDY_SHROOM){
            int col=(int)(projectile.getSourceX()/GameConfig.CELL_WIDTH);
            projectile.setPlantVisualOffset(plantVisualOffset(projectile.getSourceType(),projectile.getRow(),col));
            double muzzle=projectile.isPuff()?ActorGeometry.sporeLaunch(projectile.getSourceType()).x():ActorGeometry.plantX(projectile.getSourceType(),26);
            projectile.setLaunchDrawOffsetX(plantVisualX(projectile.getSourceType(),projectile.getRow(), col) - projectile.getSourceX()+muzzle*(actorWidthScale()-1));
        }
        projectiles.add(projectile);
        if(isRoof()){
            int col=Math.max(0,Math.min(8,(int)((projectile.isFromPlant() || projectile.isPuff() || projectile.isCactus()?projectile.getSourceX():projectile.getX())/GameConfig.CELL_WIDTH)));
            double y=PlantPlacement.roofPottedPlantY(projectile.getSourceType(),projectile.getRow(),col)-14;
            y=projectile.visualLaunchY(y);projectile.setRoofY(y);
        }
        recordEvent(projectile.isPuff()?GameEvent.PUFF_SHOOT:projectile.isIce()?GameEvent.ICE_SHOOT:GameEvent.SHOOT);
    }
    public Zombie findLobTarget(int row,double x){
        Zombie nearest=null;for(Zombie z:zombiesInRow(row)){if(lobCanHit(z) && z.getX()>=x-20
                && (!isRoof() || ColumnChallenge.hasEnteredRoof(z))
                && (nearest==null || z.getX()<nearest.getX())){nearest=z;}}
        BossBattle boss=getBossBattle();
        if(boss!=null && boss.target()!=null && BossBattle.HEAD_X>=x-20 && (nearest==null || nearest.getX()>BossBattle.HEAD_X)){
            return boss.target();
        }
        return nearest;
    }
    private static boolean lobCanHit(Zombie zombie){
        return zombie.isEnemy() && (!zombie.isAirborne() || zombie instanceof PogoZombie);
    }
    public void addLobbedProjectile(LobbedProjectile shot){
        if(lobbedProjectiles==null){lobbedProjectiles=new ArrayList<>();}lobbedProjectiles.add(shot);recordEvent(GameEvent.LOB_THROW);
        if(shot.getKind()==LobbedProjectile.Kind.WINTER_MELON){recordEvent(GameEvent.WINTER_THROW);}
    }
    void addPogoDrop(PogoZombie zombie){effects.add(VisualEffect.pogoDrop(zombie));}
    public void addZombie(Zombie zombie) {
        if(zombie instanceof BungeeZombie bungee){bungee.initializeTarget(this);}
        zombies.add(zombie);lanesDirty=true;
        if(zombie instanceof BobsledZombie sled && sled.getSeat()==0){zombies.addAll(sled.getRiders());}
    }
    /** 保留每行的插入顺序。位置变化直接读实体，只有名单变化才重建索引。 */
    List<Zombie> zombiesInRow(int row){
        if(row<0 || row>=getBoardRows()){return List.of();}
        return currentZombieLanes().get(row);
    }
    void invalidateZombieLanes(){lanesDirty=true;}

    void redirectAfterGarlic(Zombie zombie){
        int row=zombie.getRow(), above=row-1, below=row+1;
        boolean water=isWaterRow(row);
        boolean canGoAbove=isRowActive(above) && isWaterRow(above)==water;
        boolean canGoBelow=isRowActive(below) && isWaterRow(below)==water;
        if(!canGoAbove && !canGoBelow){return;}
        if(specialRandom==null){specialRandom=new Random(encounterSeeds.nextLong());}
        zombie.beginGarlicShift(canGoAbove && (!canGoBelow || specialRandom.nextBoolean())?above:below);
    }
    private ArrayList<ArrayList<Zombie>> currentZombieLanes(){
        if(zombieLanes==null){
            zombieLanes=new ArrayList<>(getBoardRows());
            for(int i=0;i<getBoardRows();i++){zombieLanes.add(new ArrayList<>());}
            lanesDirty=true;
        }
        if(lanesDirty){
            for(var lane:zombieLanes){lane.clear();}
            for(Zombie zombie:zombies){if(!zombie.isHypnotized() && !zombie.isBlownAway() && !zombie.hasLeftField()){zombieLanes.get(zombie.getRow()).add(zombie);}}
            lanesDirty=false;
        }
        return zombieLanes;
    }
    /** 按前后距离选一只近处目标；吞噬不受帽子/铁门护甲影响。 */
    public Zombie findChomperTarget(Chomper plant){
        Zombie nearest=null;
        for(Zombie zombie:zombiesInRow(plant.getRow())){
            double distance=zombie.getX()-plant.getX();
            if(zombie.isAlive() && !zombie.isAirborne() && zombie.canBeHitByStraightShot()
                    && distance>=-Zombie.RADIUS && distance<=GameConfig.CELL_WIDTH+Zombie.RADIUS
                    && (nearest==null || zombie.getX()<nearest.getX())){nearest=zombie;}
        }return nearest;
    }

    /** 海草只锁定已入水的同行近身敌人；可抓潜水目标，不抓飞行或已被另一株锁定的目标。 */
    public Zombie findKelpTarget(TangleKelp plant){
        Zombie nearest=null;double best=Double.POSITIVE_INFINITY;
        for(Zombie zombie:zombiesInRow(plant.getRow())){
            double distance=Math.abs(zombie.getX()-plant.getX());
            if(zombie.isEnemy() && !zombie.isEntangled() && !zombie.isAirborne() && !zombie.isUnderground()
                    && !(zombie instanceof Zomboni) && !(zombie instanceof CatapultZombie)
                    && isSwimming(zombie) && distance<=GameConfig.CELL_WIDTH/2+zombie.getProjectileRadius() && distance<best){nearest=zombie;best=distance;}
        }
        return nearest;
    }
    public void kelpSplash(TangleKelp plant){
        effects.add(new VisualEffect(VisualEffect.Kind.KELP_SPLASH,plant.getX(),plant.getRow(),plant.getType()));recordEvent(GameEvent.KELP_SPLASH);
    }

    /** 只有正常出怪请求声音；概率与间隔限制避免大波时叠成一片。 */
    public void spawnZombie(Zombie zombie) {
        addZombie(zombie);
        if(zombie instanceof BungeeZombie){return;}
        if(zombie instanceof DolphinRiderZombie){recordEvent(GameEvent.DOLPHIN_APPEAR);return;}
        if(zombie instanceof Zomboni){recordEvent(GameEvent.ZAMBONI);}
        if (elapsed >= groanCooldown && voiceRandom.nextDouble() < .48) {
            recordEvent(GameEvent.GROAN);
            groanCooldown = elapsed + 4;
        }
    }

    public void recordEvent(GameEvent event) {
        if(event==GameEvent.BOSS_ENTRY_STEP || event==GameEvent.VASE_BREAK || event==GameEvent.TIRE_POP || event==GameEvent.PLANTERN){events.add(event);return;}
        if (event == GameEvent.COLLECT || event == GameEvent.BRAIN_BITE || event==GameEvent.PLANT || event==GameEvent.PLANT_WATER || event==GameEvent.POLE_VAULT || event==GameEvent.LADDER_PLACE || event==GameEvent.BUNGEE_SCREAM || event==GameEvent.SQUASH_HMM || event==GameEvent.SQUASH_THUMP || event==GameEvent.BUNGEE_BOUNCE || event==GameEvent.DOLPHIN_APPEAR || event==GameEvent.DOLPHIN_JUMP || event==GameEvent.VAULT_BLOCK || event==GameEvent.COB_LOAD || event==GameEvent.COB_LAUNCH || event==GameEvent.COB_EXPLOSION || event==GameEvent.JALAPENO_FIRE || coalesced.add(event)) { events.add(event); }
    }

    public List<GameEvent> drainEvents() {
        List<GameEvent> result = List.copyOf(events);
        events.clear();
        coalesced.clear();
        return result;
    }

    public Plant findBlockingPlant(Zombie zombie, double nextX) {
        if(zombie.isHypnotized() || zombie.isBlownAway()){return null;}
        // 泳池最右格的啃咬范围会伸到岸上。先入水并放好泳圈，再找同一水路上的植物。
        if (isWaterRow(zombie.getRow()) && (!isSwimming(zombie) || zombie.isEnteringWater())) { return null; }
        if(zombie.isWalkingRight()){
            for(int col=0;col<GameConfig.COLS;col++){
                Plant plant=outerPlant(zombie.getRow(),col);
                if(plant!=null && plant.isAlive() && plant.blocksZombies() && zombie.getX()<=plant.getContactX()+47 && nextX>=plant.getX()-zombie.getAttackReach()){return plant;}
            }return null;
        }
        // 从右向左找，僵尸会先遇到最靠右的植物，不能隔着它啃左边的植物。
        for (int col = GameConfig.COLS - 1; col >= 0; col--) {
            Plant plant = outerPlant(zombie.getRow(),col);
            if (plant != null && plant.isAlive()
                    && (plant.blocksZombies() || plant instanceof Spikeweed && zombie instanceof GargantuarZombie)
                    && zombie.getX() >= plant.getX() - 47
                    && nextX <= plant.getContactX() + zombie.getAttackReach()) {
                return plant;
            }
        }
        return null;
    }

    public void update(double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0 || seconds > 0.1) {
            throw new IllegalArgumentException("每次更新必须在 (0, 0.1] 秒内");
        }
        if(daveDialogue!=null && daveDialogue.blocks(this)){return;}
        if(lawnChallenge!=null && lawnChallenge.storm()!=null && state!=GameState.READY && state!=GameState.INTRO && state!=GameState.WON){
            lawnChallenge.storm().update(seconds,state==GameState.PAUSED,state!=GameState.LOST,this);
        }
        if(state==GameState.RUNNING){fogClearSeconds=Math.max(0,fogClearSeconds-seconds);}
        // 胜利停止出怪和战斗规则，但植物动作、碎屑与已经启动的车仍然继续。
        if (state == GameState.WON || state==GameState.RUNNING && isSurvivalTransition()) {
            if(puzzleReward!=null && puzzleReward.update(seconds)){recordEvent(GameEvent.PUZZLE_LIGHT);}
            if(vaseChallenge!=null){vaseChallenge.update(seconds,this);}
            for(Zombie zombie:zombies){if(zombie.isBlownAway()){zombie.updateBlowAway(seconds);}else if(zombie.isHypnotized() && zombie.isAlive()){
                zombie.advanceWalkingAndBiting(zombie.advanceChill(zombie.advanceButter(seconds)),this);
            }}
            updateSunPickups(seconds);
            updateBasketballs(seconds);
            victoryAmbientTime += seconds;
            animatePlantLayers(seconds);
            for (Plant[] row : plants) { for (Plant plant : row) {
                if (plant != null && plant.isAlive() && !plant.isCarried() && !plant.updateImitation(seconds,this)) { plant.advanceAnimation(seconds);plant.updateAmbient(seconds, this); }
            } }
            for (LawnMower mower : mowers) { mower.update(seconds); }
            if(graveyard!=null){graveyard.update(this);}
        updateProjectiles(seconds);
            updateLobbedProjectiles(seconds);updateCobProjectiles(seconds);updateIce(seconds);
            updateEffects(seconds);
            removeDead();
            if(isSurvivalTransition()){
                survivalTransitionRemaining=Math.max(0,survivalTransitionRemaining-seconds);
                if(survivalTransitionRemaining==0 && survivalRound<getSurvivalRounds()){continueSurvival();}
                return;
            }
            if (rewardCollected) {
                double before=victoryTime;victoryTime += seconds;
                if(hasEndlessCertification() && before<GameConfig.AWARD_REVEAL_AT && victoryTime>=GameConfig.AWARD_REVEAL_AT){recordEvent(GameEvent.HUGE_WAVE);}
            }
            if (awardPending && isResultRevealed()) {
                awardPending = false;unlocked.addAll(getAwardPlants());recordEvent(GameEvent.UNLOCK);
            }
            return;
        }
        if (state == GameState.INTRO) {
            animateFlowerPots(seconds);
            previewTime+=seconds;
            if(choosingSeeds){return;}
            double previous = introTime;introTime += seconds;
            if(getBossBattle()!=null){BossBattle.updateEntrance(previous,introTime,this);}
            if(seedSelectionPending && introTime>=3.5){introTime=3.5;choosingSeeds=true;return;}
            if (previous < 6 && introTime >= 6) { recordEvent(GameEvent.READY); }
            if (introTime >= INTRO_SECONDS) { start(); }
            return;
        }
        if (state == GameState.LOST) {
            double previous = lostTime;lostTime += seconds;
            for (double biteAt : new double[]{5.1, 5.6}) {
                if (previous < biteAt && lostTime >= biteAt) { recordEvent(GameEvent.BRAIN_BITE); }
            }
            if (previous < 6 && lostTime >= 6) { recordEvent(GameEvent.LOSE); }
            return;
        }
        // 暂停与结束都不更新任何游戏时间，因此冷却、出怪、阳光也会一起停止。
        if (state != GameState.RUNNING) { return; }
        elapsed += seconds;
        updateSunPickups(seconds);
        updateIce(seconds);
        for (PlantType type : PLANT_TYPES) {
            double remaining=getPlantCooldown(type);
            if(remaining>0){plantCooldowns.put(type, Math.max(0, remaining-seconds));}
        }
        updateEffects(seconds);
        if(iZombie!=null){updateSuns(seconds);}
        else if(vaseChallenge!=null){vaseChallenge.update(seconds,this);}
        else if(lawnChallenge!=null){lawnChallenge.update(seconds,this);}
        else if(columnChallenge==null){waves.update(seconds,this);updateSuns(seconds);}
        else{columnChallenge.update(seconds,this);}
        animatePlantLayers(seconds);
        for (Plant[] row : plants) {
            for (Plant plant : row) {
                if (plant != null && plant.isAlive() && !plant.isCarried() && !plant.updateImitation(seconds,this)) { if(iZombie==null){plant.advanceAnimation(seconds);}plant.updateCoffee(seconds,this);if(iZombie==null || !(plant instanceof Sunflower)){plant.update(seconds, this);} }
            }
        }
        if(graveyard!=null){graveyard.update(this);}
        updateProjectiles(seconds);
        updateLobbedProjectiles(seconds);
        updateCobProjectiles(seconds);
        updateBasketballs(seconds);
        for (Zombie zombie : zombies) {
            if(zombie.isBlownAway()){zombie.updateBlowAway(seconds);continue;}
            if(zombie instanceof WallNutZombie nut && nut.isAlive() && nut.consumeNutBreak()){
                effects.add(VisualEffect.nutDrop(nut));recordEvent(GameEvent.NUT_BREAK);
            }
            if(zombie instanceof FootballZombie football && zombie.isAlive() && football.consumeHelmetDrop()){
                effects.add(new VisualEffect(VisualEffect.Kind.FOOTBALL_HELMET,zombie.getX(),zombie.getRow(),null).withActor(zombie).withBlackFootball(zombie instanceof BlackFootballZombie));recordEvent(GameEvent.ARMOR_BREAK);
            }
            if(zombie instanceof ScreenDoorZombie door && zombie.isAlive() && door.consumeDoorDrop()){
                effects.add(VisualEffect.doorDrop(zombie,elapsed));recordEvent(GameEvent.METAL_HIT);
            }
            if(zombie instanceof BucketheadZombie bucket && zombie.isAlive() && bucket.consumeBucketDrop()){
                effects.add(VisualEffect.bucketDrop(zombie,elapsed));recordEvent(GameEvent.METAL_HIT);
            }
            if (zombie instanceof ConeheadZombie cone && !zombie.isBurned() && zombie.getDeathCause()==Zombie.DeathCause.NORMAL) {
                if (cone.consumeConeDrop()) {
                    effects.add(VisualEffect.coneDrop(zombie, elapsed));
                    recordEvent(GameEvent.ARMOR_BREAK);
                }
            }
            if (zombie.isAlive()) {
                zombie.rememberDrawPosition();
                if(zombie.isEntangled()){zombie.stopEating();continue;}
                if (!(zombie instanceof PoleVaultingZombie) && zombie.consumeArmDrop()) {
                    effects.add(VisualEffect.armDrop(zombie, elapsed));
                }
                boolean frozen=zombie.isFrozen();
                double acting=zombie.advanceButter(seconds);
                if(frozen && !zombie.isFrozen()){
                    effects.add(new VisualEffect(VisualEffect.Kind.ICE_RELEASE,zombie.getX(),zombie.getRow(),null));
                }
                if(acting>0 && !zombie.advanceGraveRise(acting)){
                    if(iZombie!=null && iZombie.eatBrain(zombie,acting,this)){continue;}
                    double before=zombie.getX();
                    if(zombie instanceof GargantuarZombie && tryZombieCombat(zombie,acting,true)){
                        // 双方相遇时停步互相攻击，不能穿过友军继续啃植物。
                    }else if(!zombie.advanceGarlicShift(acting,this) && !zombie.advanceLadderClimb(acting,this)){zombie.update(acting, this);}
                    if(isWaterRow(zombie.getRow()) && !(zombie instanceof BalloonZombie) && !(zombie instanceof BungeeZombie) && !(zombie instanceof DolphinRiderZombie) && !zombie.isFrozen()){
                        boolean wasSwimming=isPoolWaterAt(zombie.getRow(),before), swimming=isSwimming(zombie);
                        zombie.advanceWaterTransition(acting*(zombie.isChilled()?.5:1),wasSwimming,swimming);
                        if(swimming && !wasSwimming){recordEvent(GameEvent.ZOMBIE_SPLASH);}
                    }
                }
            }
        }
        // 小推车先处理接触与清扫，再判失败，同一帧到左端也能被车救下。
        if(pendingZombies!=null && !pendingZombies.isEmpty()){zombies.addAll(pendingZombies);pendingZombies.clear();lanesDirty=true;}
        updateMowers(seconds);
        if(iZombie!=null){iZombie.releaseSun(this);removeDead();iZombie.finishTick(this);return;}
        Zombie breached = zombies.stream().filter(z -> z.isEnemy() && z.getX() <= GameConfig.HOUSE_ENTRY_X)
                .findFirst().orElse(null);
        removeDead();
        // 同一帧既有突破也有死亡时，先清理死亡实体，避免尸体残留在战斗列表。
        if (breached!=null) {
            if(columnChallenge!=null){columnChallenge.recordBreach(breached);}else if(roof){roofBreachingZombie=breached;}
            state = GameState.LOST;
            lostTime = 0;recordEvent(GameEvent.DEFEAT);
            message = "僵尸进入了房子！点击“重新开始”再试一次。";
            return;
        }
        // 必须同时满足“已全部生成”和“场上为空”，开局无僵尸不代表胜利。
        if ((lawnChallenge!=null?lawnChallenge.finished():vaseChallenge!=null?vaseChallenge.finished():columnChallenge==null?waves.isFinished():columnChallenge.finished()) && (graveyard==null || !graveyard.pending()) && liveZombiesUpTo(1)==0
                && effects.stream().noneMatch(effect -> effect.isZombieDeath() || effect.getKind() == VisualEffect.Kind.EXPLOSION)) {
            if(survival && !survivalClearAnnounced){
                survivalClearAnnounced=true;
                survivalTransitionRemaining=SURVIVAL_TRANSITION_SECONDS;
                recordEvent(GameEvent.HUGE_WAVE);message="更多的僵尸要来了！";return;
            }
            state = GameState.WON;
            if(lawnChallenge!=null){
                puzzleReward=new PuzzleReward(PuzzleReward.Kind.TROPHY,false);
                recordEvent(GameEvent.WIN);message=lawnChallenge.name()+"终战胜利！点击领取奖杯。";return;
            }
            if(vaseChallenge!=null){puzzleReward=new PuzzleReward(PuzzleReward.Kind.TROPHY,true);recordEvent(GameEvent.WIN);message="全部罐子已砸开，僵尸已消灭！";return;}
            if(columnChallenge!=null){
                // 白天屋顶对应5-9的警告纸条；既有僵王战及排山倒海仍为奖杯。
                puzzleReward=new PuzzleReward(columnChallenge.isRoofDefense()?PuzzleReward.Kind.NOTE_ROOF:PuzzleReward.Kind.TROPHY,false);
                recordEvent(GameEvent.WIN);message=columnChallenge.isRoofDefense()?"守住了屋顶！点击查看僵王博士留下的纸条。":"守住了屋顶！";return;
            }
            victoryTime = 0;
            // 胜利只结算一次：天空和向日葵的现有阳光一起收集，画面继续显示飞回卡槽的过程。
            int collected = 0;
            for (Sun sun : suns) {
                if (!sun.isExpired()) { collected += sun.getValue();victorySuns.add(sun); }
            }
            sunshine += collected;suns.clear();
            if (collected > 0) { recordEvent(GameEvent.COLLECT); }
            awardPending = !unlocked.containsAll(getAwardPlants());
            message = survival?"守住了全部"+getSurvivalRounds()+"天！点击奖杯完成挑战。":"第" + level.getNumber() + "关胜利！点击草坪上的奖励继续。";
        }
    }

    private void updateMowers(double seconds) {
        for (LawnMower mower : mowers) {
            if(mower.getState()==LawnMower.State.SPENT){continue;}
            List<Zombie> lane=zombiesInRow(mower.getRow());
            if(mower.isReady()){
                for(Zombie zombie:lane){
                    if(zombie.isEnemy() && zombie.canBeMowed() && zombie.getX()<=18 && zombie.getX()>=LawnMower.START_X-LawnMower.RADIUS){
                        mower.activate();recordEvent(isWaterRow(mower.getRow())?GameEvent.POOL_CLEANER:GameEvent.MOWER);break;
                    }
                }
            }
            if(!mower.isMoving()){continue;}
            double previousX = mower.getX();
            mower.update(seconds);
            for (Zombie zombie : lane) {
                // 覆盖完整移动区间，车快也不能跳过僵尸；只影响本行，穿过植物不伤害它。
                if (zombie.isEnemy() && zombie.canBeMowed()
                        && zombie.getX() + zombie.getProjectileRadius() >= previousX - LawnMower.RADIUS
                        && zombie.getX() - Zombie.RADIUS <= mower.getX() + LawnMower.RADIUS) {
                    zombie.mowDown();
                }
            }
        }
    }

    private void updateSuns(double seconds) {
        if(isNight()){for(Sun sun:suns){sun.update(seconds);}suns.removeIf(Sun::isExpired);return;}
        sunTimer -= seconds;
        if (sunTimer <= 0) {
            suns.add(new Sun(35 + random.nextInt(GameConfig.LAWN_WIDTH - 70),
                    level.getFirstRow() * GameConfig.CELL_HEIGHT + 18
                            + random.nextInt((pool?getBoardRows():level.getRowCount()) * GameConfig.CELL_HEIGHT - 36)));
            sunTimer += GameConfig.SUN_INTERVAL;
        }
        for (Sun sun : suns) { sun.update(seconds); }
        suns.removeIf(Sun::isExpired);
    }

    private void updateProjectiles(double seconds) {
        if(stars!=null){for(StarProjectile star:stars){star.update(seconds,this);}stars.removeIf(StarProjectile::isFinished);}
        updateSpikes(seconds);
        if(projectiles.isEmpty()){return;}
        var lanes=currentZombieLanes();
        Iterator<Projectile> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();
            double previousX = projectile.getX();
            projectile.move(seconds);
            if(isRoof() && projectile.hasRoofLine() && projectile.getRoofY()>=PlantPlacement.roofGroundY(projectile.getRow(),PlantPlacement.roofX(projectile.getX()))-9){iterator.remove();continue;}
            Zombie nearest = null;
            ArrayList<Zombie> lane=lanes.get(projectile.getRow());
            if(projectile.isCactus()){
                // 穿透只针对沿途不同目标。同一只僵尸停留在尖刺碰撞范围内时，不能逐帧重复扣血。
                for(Zombie target:lane){
                    boolean targetable=projectile.isHighSpike()?target instanceof BalloonZombie balloon && balloon.hasBalloon():
                            !target.isAirborne() && target.canBeHitByStraightShot();
                    if(!target.isAlive() || !targetable || projectile.hasPierced(target)
                            || target.getX()+target.getProjectileRadius()<previousX
                            || target.getX()-target.getProjectileRadius()>projectile.getX()){continue;}
                    projectile.rememberPierced(target);
                    if(projectile.isHighSpike() && target instanceof BalloonZombie balloon){balloon.pop(this);}
                    else{applyProjectileHit(projectile,target,lane);}
                }
                if(projectile.isExpired() || projectile.getX()>GameConfig.LAWN_WIDTH+100){iterator.remove();}
                continue;
            }
            for(int index=0;index<lane.size();index++){
                Zombie zombie=lane.get(index);
                // 按行检查整个移动区间；与列表插入顺序无关，左侧第一只活僵尸替后方挡弹。
                // 子弹命中即移除，路障护甲也由同一只僵尸先承受，不会穿透给后排。
                boolean targetable=projectile.isHighSpike()?zombie instanceof BalloonZombie balloon && balloon.hasBalloon():
                        !zombie.isAirborne() && zombie.canBeHitByStraightShot();
                if (zombie.isAlive() && targetable
                        && zombie.getX() + zombie.getProjectileRadius() >= Math.min(previousX,projectile.getX())
                        && zombie.getX() - zombie.getProjectileRadius() <= Math.max(previousX,projectile.getX())
                        && (nearest == null || (projectile.getDirection()>0?zombie.getX()<nearest.getX():zombie.getX()>nearest.getX()))) {
                    nearest = zombie;
                }
            }
            // 先确定最先命中的僵尸，再按从左到右的树桩处理子弹路径；僵尸身后的树桩不能点燃已命中的弹。
            double endX=nearest==null?projectile.getX():projectile.getDirection()>0?Math.min(projectile.getX(),Math.max(previousX,nearest.getX()-nearest.getProjectileRadius())):Math.max(projectile.getX(),Math.min(previousX,nearest.getX()+nearest.getProjectileRadius()));
            for(int i=0;i<GameConfig.COLS;i++){
                Plant plant=plants[projectile.getRow()][projectile.getDirection()>0?i:GameConfig.COLS-1-i];
                if(plant instanceof Torchwood && plant.isAlive() && !plant.isOffGround() && !plant.isTransforming() && plant.getX()>=Math.min(previousX,endX) && plant.getX()<=Math.max(previousX,endX)){
                    if(projectile.passTorch(plant.getCol()) && projectile.isFire()){recordEvent(GameEvent.IGNITE);}
                }
            }
            if (nearest != null) {
                if(projectile.isHighSpike() && nearest instanceof BalloonZombie balloon){balloon.pop(this);iterator.remove();continue;}
                applyProjectileHit(projectile,nearest,lane);
                iterator.remove();
            } else if (projectile.isExpired() || projectile.getX() > GameConfig.LAWN_WIDTH + 100 || projectile.getX() < -100) {
                iterator.remove();
            }
        }
    }

    /** 普通子弹与穿透尖刺共用护甲、命中声音与伤害处理，穿透不会绕过护甲。 */
    private void applyProjectileHit(Projectile projectile,Zombie nearest,ArrayList<Zombie> lane){
        boolean metal=nearest instanceof LadderZombie ladder && ladder.hasLadder() || nearest instanceof DiggerZombie miner && miner.getArmor()>0 || nearest instanceof BucketheadZombie bucket && bucket.getArmor()>0
                || nearest instanceof ScreenDoorZombie door && door.getShield()>0;
        boolean plastic=nearest instanceof ConeheadZombie cone && cone.getArmor()>0
                || nearest instanceof FootballZombie football && football.getArmor()>0;
        boolean paperHit=nearest instanceof NewspaperZombie paper && paper.getPaper()>0;
        boolean burningImpact=projectile.isFire() && !nearest.isFireResistant();
        if(burningImpact){
            // 火球主目标40；同行前方约一格内的小范围溅射为13，合计最多40。
            ArrayList<Zombie> splash=new ArrayList<>();
            for(Zombie z:lane){if(z!=nearest && z.isAlive() && !z.isAirborne() && z.canBeHitByStraightShot() && !z.isFireResistant()
                    && z.getX()>=nearest.getX() && z.getX()-nearest.getX()<=100){splash.add(z);}}
            double damage=splash.size()*13>40?Math.max(1,40.0/splash.size()):13;
            for(Zombie z:splash){z.hitByFireball(damage);}
        }
        if(projectile.isFire()){nearest.hitByFireball(projectile.getDamage());}
        else if(nearest.hitByProjectile(projectile.getDamage(),projectile.isIce())){recordEvent(GameEvent.CHILL);}
        if(projectile.isIce()){effects.add(VisualEffect.iceHit(nearest));}
        if(!(nearest instanceof Zomboni) && !(nearest instanceof CatapultZombie)){
            if(burningImpact){recordEvent(GameEvent.FIRE_HIT);}
            else if(metal){recordEvent(GameEvent.METAL_HIT);}
            else if(paperHit){recordEvent(GameEvent.PAPER_HIT);}
            else{if(plastic){recordEvent(GameEvent.PLASTIC_HIT);}recordEvent(GameEvent.HIT);}
        }
    }

    private void updateLobbedProjectiles(double seconds){
        if(lobbedProjectiles==null){return;}
        var iterator=lobbedProjectiles.iterator();
        while(iterator.hasNext()){
            LobbedProjectile shot=iterator.next();shot.update(seconds);if(!shot.hasLanded()){continue;}
            Zombie target=null;
            for(Zombie z:zombiesInRow(shot.getRow())){if(lobCanHit(z)
                    && (!isRoof() || ColumnChallenge.hasEnteredRoof(z))
                    && Math.abs(z.getX()-shot.getEndX())<=z.getProjectileRadius()+35
                    && (target==null || Math.abs(z.getX()-shot.getEndX())<Math.abs(target.getX()-shot.getEndX()))){target=z;}}
            BossBattle boss=getBossBattle();
            if(shot.isBossTarget() && boss!=null && boss.headExposed()){
                boss.hit(switch(shot.getKind()){
                    case CABBAGE -> CabbagePult.DAMAGE;
                    case BUTTER -> 40;
                    case KERNEL -> 20;
                    case MELON,WINTER_MELON -> 80;
                },this);
                // 弹种落地的声音与机甲装甲受击声各自播放。
                recordEvent(switch(shot.getKind()){
                    case CABBAGE -> GameEvent.HIT;
                    case KERNEL -> GameEvent.KERNEL_HIT;
                    case BUTTER -> GameEvent.BUTTER_HIT;
                    case MELON,WINTER_MELON -> GameEvent.MELON_HIT;
                });
                iterator.remove();continue;
            }
            if(shot.getKind()==LobbedProjectile.Kind.MELON || shot.getKind()==LobbedProjectile.Kind.WINTER_MELON){
                boolean ice=shot.getKind()==LobbedProjectile.Kind.WINTER_MELON;
                double center=target==null?shot.getEndX():target.getX();ArrayList<Zombie> others=new ArrayList<>();
                for(Zombie z:zombies){if(z!=target && lobCanHit(z) && Math.abs(z.getRow()-shot.getRow())<=1
                        && (!isRoof() || ColumnChallenge.hasEnteredRoof(z))
                        && Math.abs(z.getX()-center)<=GameConfig.CELL_WIDTH+z.getProjectileRadius()){others.add(z);}}
                double splash=others.size()*26>182?Math.max(1,Math.floor(182.0/others.size())):26;
                if(target!=null){target.hitByLobbed(80,true);if(ice && target.chillFromAbove()){recordEvent(GameEvent.CHILL);}}
                for(Zombie z:others){z.hitByLobbed(splash,true);if(ice && z.chillFromAbove()){recordEvent(GameEvent.CHILL);}}
                effects.add(new VisualEffect(VisualEffect.Kind.MELON_HIT,center,shot.getRow(),ice?PlantType.WINTER_MELON:PlantType.MELON_PULT));recordEvent(GameEvent.MELON_HIT);
            }else if(shot.getKind()==LobbedProjectile.Kind.CABBAGE){
                if(target!=null){target.hitByLobbed(CabbagePult.DAMAGE,false);recordEvent(GameEvent.HIT);}
            }else{
                boolean butter=shot.getKind()==LobbedProjectile.Kind.BUTTER;
                if(target!=null){target.hitByLobbed(butter?40:20,false);if(butter){target.applyButter();}}
                // 目标提前死亡时仍然有落地声音，不能把整次抛投的命中反馈吞掉。
                recordEvent(butter?GameEvent.BUTTER_HIT:GameEvent.KERNEL_HIT);
            }
            iterator.remove();
        }
    }

    public void addFumeCloud(FumePlant plant){
        VisualEffect cloud=new VisualEffect(plant.isRadial()?VisualEffect.Kind.GLOOM_CLOUD:VisualEffect.Kind.FUME_CLOUD,
                plantVisualX(plant.getType(),plant.getRow(),plant.getCol()),plant.getRow(),plant.getType()).atY((plant.getRow()+.5)*GameConfig.CELL_HEIGHT
                        +plantVisualOffset(plant.getType(),plant.getRow(),plant.getCol()));
        if(!plant.isRadial()){
            // 喷射起点落在两次更新之间时，补齐这一小段时间，和嘴部动作保持同步。
            cloud.update(Math.max(0,plant.getActionAge()-FumePlant.FORWARD_CLOUD_START));
        }
        effects.add(cloud);
    }

    private void updateCobProjectiles(double seconds){
        if(cobProjectiles==null){return;}var iterator=cobProjectiles.iterator();
        while(iterator.hasNext()){
            CobProjectile shot=iterator.next();shot.update(seconds);if(!shot.hasLanded()){continue;}
            clearLaddersInBlast(shot.getTargetX(),shot.getTargetY(),115+Zombie.RADIUS,GameConfig.CELL_HEIGHT*1.5);
            int row=Math.max(0,Math.min(getBoardRows()-1,(int)(shot.getTargetY()/GameConfig.CELL_HEIGHT)));
            for(Zombie zombie:zombies){
                if(zombie.isEnemy() && !zombie.isUnderground() && Math.abs(zombie.getRow()-row)<=1 && Math.abs((zombie.getRow()+.5)*GameConfig.CELL_HEIGHT-shot.getTargetY())<=GameConfig.CELL_HEIGHT*1.5
                        && Math.abs(zombie.getX()-shot.getTargetX())<=115+zombie.getProjectileRadius()){zombie.burn(CobProjectile.DAMAGE);}
            }
            effects.add(new VisualEffect(VisualEffect.Kind.COB_EXPLOSION,shot.getTargetX(),row,PlantType.COB_CANNON).atY(shot.getTargetY()));
            effects.add(new VisualEffect(VisualEffect.Kind.BLAST_MARK,shot.getTargetX(),row,PlantType.COB_CANNON).atY(shot.getTargetY()));recordEvent(GameEvent.COB_EXPLOSION);iterator.remove();
        }
    }

    private void removeDead() {
        for (Zombie zombie : zombies) {
            if(zombie.hasLeftField()){continue;}
            if(!zombie.isAlive() && zombie.getDeathCause()==Zombie.DeathCause.DROWN){effects.add(VisualEffect.vanished(zombie));continue;}
            if(zombie instanceof CatapultZombie car && car.consumeImpact()){recordEvent(GameEvent.VEHICLE_HIT);}
            if(zombie instanceof LadderZombie ladder && !zombie.isBurned() && zombie.getDeathCause()!=Zombie.DeathCause.EATEN && ladder.consumeLadderDrop()){effects.add(VisualEffect.ladderDrop(ladder));recordEvent(GameEvent.METAL_HIT);}
            if(zombie instanceof Zomboni car && car.consumeImpact()){recordEvent(GameEvent.VEHICLE_HIT);}
            if (!zombie.isAlive()) {
                if(zombie instanceof BungeeZombie bungee){bungee.releaseCargo(this,false);if(bungee.hasEscaped() || !bungee.isBurned()){effects.add(VisualEffect.vanished(zombie));continue;}}
                if(zombie instanceof DolphinRiderZombie dolphin && (dolphin.hasDolphin() || dolphin.isBurned() && isSwimming(dolphin))){effects.add(VisualEffect.vanished(zombie));continue;}
                if(zombie.getDeathCause()==Zombie.DeathCause.SQUASH){effects.add(VisualEffect.vanished(zombie));continue;}
                if(zombie instanceof GargantuarZombie && !zombie.isBurned() && zombie.getDeathCause()==Zombie.DeathCause.NORMAL){recordEvent(GameEvent.GARG_DEATH);}
                if((zombie instanceof Zomboni || zombie instanceof CatapultZombie) && !zombie.isTirePopped()){recordEvent(GameEvent.VEHICLE_EXPLOSION);}
                if(zombie instanceof BobsledZombie sled && sled.isSledDestroyed() && sled.getSeat()!=0){continue;}
                effects.add(zombie.isTirePopped()?VisualEffect.vehicleTireDeath(zombie):zombie instanceof Zomboni?new VisualEffect(VisualEffect.Kind.ZAMBONI_DEATH,zombie.getX(),zombie.getRow(),null).withActor(zombie):zombie.getDeathCause()==Zombie.DeathCause.EATEN?new VisualEffect(VisualEffect.Kind.SWALLOWED,zombie.getX(),zombie.getRow(),null):zombie.isBurned() ? VisualEffect.charred(zombie)
                        : VisualEffect.zombieDeath(zombie, elapsed));
            }
        }
        int before=0;for(Zombie zombie:zombies){if(!zombie.isHypnotized() && (!zombie.isAlive() || zombie.hasLeftField())){before++;}}
        if(zombies.removeIf(zombie -> !zombie.isAlive() || zombie.hasLeftField())){lanesDirty=true;}
        if(hypnotizedZombies!=null){hypnotizedZombies.removeIf(zombie -> !zombie.isAlive() || zombie.hasLeftField());}
        defeated += before;
        for (int row = 0; row < getBoardRows(); row++) {
            for (int col = 0; col < GameConfig.COLS; col++) {
                LilyPad pad=getLilyPad(row,col);
                if(pad!=null && !pad.isAlive()){lilyPads[row][col]=null;}
                FlowerPot pot=getFlowerPot(row,col);
                if(pot!=null && !pot.isAlive()){flowerPots[row][col]=null;}
                Pumpkin shell=getPumpkin(row,col);
                if(shell!=null && !shell.isAlive()){
                    removeLadderAt(row,col);
                    pumpkins[row][col]=null;
                }
                if (plants[row][col] != null && !plants[row][col].isAlive()) {
                    Plant dead = plants[row][col];
                    if(dead instanceof TangleKelp kelp){kelp.finishGrab();}
                    removeLadderAt(row,col);
                    if (!(dead instanceof CherryBomb cherry && cherry.hasExploded())
                            && !(dead instanceof Jalapeno pepper && pepper.getFuse() >= Jalapeno.FUSE_SECONDS)
                            && !(dead instanceof IceShroom ice && ice.hasBurst())
                            && !(dead instanceof PotatoMine mine && mine.hasExploded())
                            && !(dead instanceof HypnoShroom hypno && hypno.wasConsumed()) && !(dead instanceof Blover blover && blover.getAge()>=Blover.LIFETIME)
                            && !(dead instanceof TangleKelp kelp && kelp.hasFinished())
                            && !(dead instanceof GraveBuster buster && buster.hasFinished()) && !(dead instanceof Squash squash && squash.hasLanded())) { effects.add(VisualEffect.plantDeath(dead, dead.getAnimationTime())); }
                    plants[row][col] = null;
                    if(dead instanceof Cattail && getPumpkin(row,col)!=null){lilyPads[row][col]=new LilyPad(row,col);}
                }
            }
        }
    }

    void freezeLawn(IceShroom source){
        BossBattle boss=getBossBattle();
        if(boss!=null){boss.iceShroom(this);}
        if(specialRandom==null){specialRandom=new Random(encounterSeeds.nextLong());}
        for(Zombie zombie:zombies){if(zombie.isEnemy()){zombie.hitByIceShroom(specialRandom.nextDouble(),isSwimming(zombie));}}
        effects.add(new VisualEffect(VisualEffect.Kind.ICE_BURST,source.getX(),source.getRow(),source.getType()));
        recordEvent(GameEvent.ICE_BURST);
    }

    public void throwImp(GargantuarZombie source){
        if(specialRandom==null){specialRandom=new Random(encounterSeeds.nextLong());}if(pendingZombies==null){pendingZombies=new ArrayList<>();}
        pendingZombies.add(ImpZombie.thrown(source,260+specialRandom.nextDouble()*90));recordEvent(GameEvent.GARG_SWING);recordEvent(GameEvent.IMP_THROW);
    }
    public boolean canDanceGroupMove(DancingZombie leader){
        if(leader.isImmobilized() || findBlockingPlant(leader,leader.getX()-1)!=null){return false;}
        for(int i=0;i<4;i++){BackupDancerZombie follower=leader.getFollower(i);if(follower!=null && follower.isAlive() && (follower.isImmobilized() || follower.isRising() || findBlockingPlant(follower,follower.getX()-1)!=null)){return false;}}return true;
    }
    public void summonBackupDancers(DancingZombie source){
        if(pendingZombies==null){pendingZombies=new ArrayList<>();}boolean added=false;
        for(int i=0;i<4;i++){BackupDancerZombie old=source.getFollower(i);int row=source.getRow()+(i==0?-1:i==1?1:0);if(!isRowActive(row) || isWaterRow(row) || old!=null && old.isAlive()){continue;}
            double x=source.getX()+(i==2?-GameConfig.CELL_WIDTH:i==3?GameConfig.CELL_WIDTH:0);BackupDancerZombie dancer=new BackupDancerZombie(row,x,source);source.setFollower(i,dancer);
            if(source.isHypnotized()){dancer.becomeHypnotized();if(hypnotizedZombies==null){hypnotizedZombies=new ArrayList<>();}hypnotizedZombies.add(dancer);}
            pendingZombies.add(dancer);added=true;
        }if(added){if(source.consumeSummonVoice() && zombies.size()<=15){recordEvent(GameEvent.DANCER_SUMMON);}recordEvent(GameEvent.DANCER_RISE);}
    }
    public void smashPlant(GargantuarZombie source){
        Plant target=findBlockingPlant(source,source.getX()-1);if(target==null || !target.isAlive()){return;}
        if(target.protectsFuse(this)){return;}
        if(target instanceof Spikerock rock && !target.isTransforming()){rock.absorbHeavyHit();return;}
        if(isRoof()){
            int row=target.getRow(),col=target.getCol();
            crushRoofArea(row,row,col,col);
            return;
        }
        int row=target.getRow(),col=target.getCol();
        if(target instanceof Pumpkin){
            Plant base=getPlant(row,col);
            if(base!=null && base.protectsFuse(this)){
                destroyPlant(target,VisualEffect.Kind.CRUSHED_PLANT);
                return;
            }
            if(base!=null){destroyPlant(base,VisualEffect.Kind.CRUSHED_PLANT);}
        }
        LilyPad pad=getLilyPad(row,col);
        if(pad!=null && pad!=target){destroyPlant(pad,VisualEffect.Kind.CRUSHED_PLANT);}
        FlowerPot pot=getFlowerPot(row,col);
        if(pot!=null && pot!=target){destroyPlant(pot,VisualEffect.Kind.CRUSHED_PLANT);}
        destroyPlant(target,VisualEffect.Kind.CRUSHED_PLANT);
    }
    void crushRoofArea(int firstRow,int lastRow,int firstCol,int lastCol){
        for(int row=firstRow;row<=lastRow;row++){
            for(int col=firstCol;col<=lastCol;col++){
                Plant plant=getPlant(row,col);
                // 点火中的植株继续引爆，保留托住它的花盆。
                if(plant==null || !plant.protectsFuse(this)){
                    squashRoofPlant(getFlowerPot(row,col));
                    squashRoofPlant(plant);
                }
                squashRoofPlant(getPumpkin(row,col));
            }
        }
    }
    private void squashRoofPlant(Plant plant){
        if(plant==null || !plant.isAlive() || plant.isOffGround()){return;}
        if(plant instanceof PotatoMine mine && mine.onDriveOver(this)){return;}
        if(plant instanceof Squash squash && squash.getSquashState()!=Squash.State.IDLE){return;}
        destroyPlant(plant,VisualEffect.Kind.CRUSHED_PLANT);
        recordEvent(GameEvent.BITE);
    }
    public void explodeJack(JackInTheBoxZombie source){
        if(vaseChallenge!=null){vaseChallenge.blastNear(source);}
        if(source.isHypnotized()){
            for(Zombie target:zombies){if(target.isEnemy() && Math.abs(target.getRow()-source.getRow())<=1 && Math.abs(target.getX()-source.getX())<=115+target.getProjectileRadius()){target.burn(1800);}}
            effects.add(new VisualEffect(VisualEffect.Kind.JACK_EXPLOSION,source.getX(),source.getRow(),null));recordEvent(GameEvent.JACK_EXPLOSION);return;
        }
        if(hypnotizedZombies!=null){for(Zombie ally:hypnotizedZombies){
            if(ally.isAlive() && Math.abs(ally.getRow()-source.getRow())<=1 && Math.abs(ally.getX()-source.getX())<=115+ally.getProjectileRadius()){ally.burn(1800);}
        }}
        for(int row=Math.max(0,source.getRow()-1);row<=Math.min(getBoardRows()-1,source.getRow()+1);row++){for(int col=0;col<GameConfig.COLS;col++){
            Plant plant=outerPlant(row,col);if(plant==null){continue;}double nearest=Math.max(plant.getX()-25,Math.min(source.getX(),plant.getContactX()+25));
            if(Math.abs(nearest-source.getX())<=115){
                if(plant instanceof Pumpkin && plants[row][col]!=null){destroyPlant(plants[row][col],VisualEffect.Kind.BLASTED_PLANT);}
                LilyPad pad=getLilyPad(row,col);
                if(pad!=null && pad!=plant){destroyPlant(pad,VisualEffect.Kind.BLASTED_PLANT);}
                FlowerPot pot=getFlowerPot(row,col);
                if(pot!=null && pot!=plant){destroyPlant(pot,VisualEffect.Kind.BLASTED_PLANT);}
                destroyPlant(plant,VisualEffect.Kind.BLASTED_PLANT);
            }
        }}effects.add(new VisualEffect(VisualEffect.Kind.JACK_EXPLOSION,source.getX(),source.getRow(),null));recordEvent(GameEvent.JACK_EXPLOSION);
    }
    private void destroyPlant(Plant plant,VisualEffect.Kind effect){
        removeLadderAt(plant.getRow(),plant.getCol());
        effects.add(new VisualEffect(effect,plant.getX(),plant.getRow(),plant.getType()));
        plant.takeDamage(plant.getHealth());
        if(plant instanceof Pumpkin){pumpkins[plant.getRow()][plant.getCol()]=null;}
        else if(plant instanceof LilyPad){lilyPads[plant.getRow()][plant.getCol()]=null;}
        else if(plant instanceof FlowerPot){flowerPots[plant.getRow()][plant.getCol()]=null;}
        else{plants[plant.getRow()][plant.getCol()]=null;}
    }
    private void animatePlantLayers(double seconds){
        animateFlowerPots(seconds);
        if(lilyPads!=null){for(LilyPad[] row:lilyPads){for(LilyPad pad:row){if(pad!=null && pad.isAlive() && !pad.isCarried() && !pad.updateImitation(seconds,this)){pad.advanceAnimation(seconds);}}}}
        if(pumpkins==null){return;}
        for(Pumpkin[] row:pumpkins){for(Pumpkin shell:row){if(shell!=null && shell.isAlive() && !shell.isCarried() && !shell.updateImitation(seconds,this)){shell.advanceAnimation(seconds);}}}
    }
    private void animateFlowerPots(double seconds){
        if(flowerPots==null){return;}
        for(int row=0;row<flowerPots.length;row++){
            for(int col=0;col<flowerPots[row].length;col++){
                FlowerPot pot=flowerPots[row][col];
                if(pot!=null && pot.isAlive() && !pot.isHeldByBungee() && pot.isTransforming()){
                    if(state==GameState.RUNNING || state==GameState.WON){pot.updateImitation(seconds,this);}continue;
                }
                if(pot!=null && pot.isAlive() && getPlant(row,col)==null && getPumpkin(row,col)==null){
                    pot.advanceAnimation(seconds);
                }
            }
        }
    }

    private void updateEffects(double seconds) {
        VisualEffect last = null;
        for (VisualEffect effect : effects) {
            double previous=effect.getVehicleExplosionAge();
            effect.update(seconds);
            if(effect.wasTirePopped() && previous<0 && effect.getVehicleExplosionAge()>=0){recordEvent(GameEvent.VEHICLE_EXPLOSION);}
            if (effect.isFinished() && effect.isZombieDeath()
                    && (last == null || effect.getAge() - effect.getDuration() < last.getAge() - last.getDuration())) { last = effect; }
        }
        // 最后一段死亡动画结束的位置，可能属于更早被烧焦、但倒地更慢的那只僵尸。
        if (last != null) { rewardX = last.getX();rewardRow = last.getRow(); }
        effects.removeIf(VisualEffect::isFinished);
    }

    /** 爆炸是范围伤害，绕过前排挡弹，但仍通过僵尸的多态扣血方法处理护甲。 */
    public void explode(CherryBomb bomb) {
        clearLaddersInBlast(bomb.getX(),(bomb.getRow()+.5)*GameConfig.CELL_HEIGHT,GameConfig.CELL_WIDTH*1.5+Zombie.RADIUS,GameConfig.CELL_HEIGHT*1.5);
        for (Zombie zombie : zombies) {
            if (zombie.isEnemy() && !zombie.isUnderground() && Math.abs(zombie.getRow() - bomb.getRow()) <= 1
                    && Math.abs(zombie.getX() - bomb.getX()) <= GameConfig.CELL_WIDTH * 1.5 + Zombie.RADIUS) {
                zombie.burn(CherryBomb.DAMAGE);
            }
        }
        effects.add(new VisualEffect(VisualEffect.Kind.EXPLOSION, bomb.getX(), bomb.getRow(), PlantType.CHERRY_BOMB));
        recordEvent(GameEvent.EXPLOSION);
    }

    /** 火焰跨越整行，烧掉梯子、融化冰道，并解除受击者身上的冰冻。 */
    void burnLane(Jalapeno pepper) {
        int row = pepper.getRow();
        BossBattle boss=getBossBattle();
        if(boss!=null){boss.jalapeno(row,Jalapeno.DAMAGE,this);}
        if (iceRemaining != null) {
            // 原版冰道立即进入消失阶段，避免产生看不见的占格。
            iceRemaining[row] = 0;
            iceMinX[row] = GameConfig.LAWN_WIDTH;
        }
        if (ladders != null) { ladders.removeIf(ladder -> ladder.getRow() == row); }
        for (Zombie zombie : zombiesInRow(row)) {
            if (!zombie.isEnemy() || (columnChallenge==null
                    ?zombie.getX()-zombie.getProjectileRadius()>GameConfig.LAWN_WIDTH:!ColumnChallenge.hasEnteredRoof(zombie))
                    || zombie instanceof BungeeZombie bungee && bungee.isAirborne()) { continue; }
            zombie.removeChill();
            applyAshDamage(zombie,Jalapeno.DAMAGE);
        }
        effects.add(new VisualEffect(VisualEffect.Kind.EXPLOSION,pepper.getX(),row,PlantType.JALAPENO));
        recordEvent(GameEvent.JALAPENO_FIRE);
    }

    private void applyAshDamage(Zombie zombie, int damage) {
        // 普通本体直接烧成灰。高血量本体按传入伤害扣血，仍走僵尸自己的伤害逻辑。
        zombie.burn(zombie.getHealth() >= damage ? damage : Double.MAX_VALUE);
    }

    /** 以原版圆形范围判断爆炸，爆心格的各层植物一起移除。 */
    public void explode(DoomShroom doom) {
        int row = doom.getRow(), col = doom.getCol();
        double x = doom.getX();
        double y = (row + .5) * GameConfig.CELL_HEIGHT;
        // 原版半径 250，按原格宽 80、陆地行距 100 / 泳池行距 85 比例还原。
        for (Zombie zombie : zombies) {
            int rows = Math.abs(zombie.getRow() - row);
            if (!zombie.isEnemy() || zombie.isUnderground() || rows > 3) { continue; }
            double dx = Math.max(0, Math.abs(zombie.getX() - x) - zombie.getProjectileRadius()) * 80 / GameConfig.CELL_WIDTH;
            double dy = Math.max(0, rows * (pool ? 85 : 100) - 40);
            if (dx * dx + dy * dy <= 250 * 250) {
                applyAshDamage(zombie,DoomShroom.DAMAGE);
            }
        }
        clearLaddersInBlast(x, y, 3 * GameConfig.CELL_WIDTH, 3 * GameConfig.CELL_HEIGHT);
        removePlantsAt(row, col);
        if (craterUntil == null) { craterUntil = new double[getBoardRows()][GameConfig.COLS]; }
        craterUntil[row][col] = elapsed + DoomShroom.CRATER_SECONDS;
        effects.add(new VisualEffect(VisualEffect.Kind.EXPLOSION, x, row, PlantType.DOOM_SHROOM));
        recordEvent(GameEvent.DOOM_EXPLOSION);
    }

    /** 地雷只炸同一行、附近地面目标，不产生樱桃炸弹的烧焦状态。 */
    public void explode(PotatoMine mine) {
        for (Zombie zombie : zombies) {
            if (zombie.isEnemy() && !(zombie instanceof PogoZombie pogo && pogo.hasPogo())
                    && (!zombie.isAirborne() || zombie.isUnderground()) && zombie.getRow() == mine.getRow()
                    && Math.abs(zombie.getX() - mine.getX()) <= PotatoMine.BLAST_RADIUS + Zombie.RADIUS) {
                zombie.hitByMine(PotatoMine.DAMAGE);
            }
        }
        effects.add(new VisualEffect(VisualEffect.Kind.EXPLOSION, mine.getX(), mine.getRow(), PlantType.POTATO_MINE));
        recordEvent(GameEvent.MINE_EXPLOSION);
    }
}

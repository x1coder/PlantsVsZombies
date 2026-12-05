package pvz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 昼夜草坪与泳池终战共用传送带、批次和旗帜时序；角色规则交给GameModel。 */
public final class LawnChallenge implements Serializable {
    private static final long serialVersionUID=1L;
    public static final int WAVES=20, CAPACITY=10;
    public static final int BELT_LEFT=100, BELT_RIGHT=601, CARD_WIDTH=50, CARD_HEIGHT=70, CARD_Y=8;
    private static final int SPACING=CARD_WIDTH, ENTRY_X=BELT_RIGHT+15;
    private static final double BELT_SPEED=32;
    public static final List<PlantType> PLANTS=List.of(PlantType.PEASHOOTER,PlantType.CHERRY_BOMB,
            PlantType.WALL_NUT,PlantType.REPEATER,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.POTATO_MINE);
    private static final int[] WEIGHTS={20,20,15,20,10,5,10};
    public static final List<PlantType> NIGHT_PLANTS=List.of(PlantType.GRAVE_BUSTER,PlantType.ICE_SHROOM,
            PlantType.DOOM_SHROOM,PlantType.HYPNO_SHROOM,PlantType.SCAREDY_SHROOM,PlantType.FUME_SHROOM,PlantType.PUFF_SHROOM);
    private static final int[] NIGHT_WEIGHTS={20,15,15,10,15,15,10};
    public static final List<PlantType> POOL_PLANTS=List.of(PlantType.LILY_PAD,PlantType.SQUASH,
            PlantType.THREEPEATER,PlantType.TANGLE_KELP,PlantType.JALAPENO,PlantType.SPIKEWEED,PlantType.TORCHWOOD,PlantType.TALL_NUT);
    private static final int[] POOL_WEIGHTS={25,5,25,5,10,10,10,10};
    public static final List<PlantType> STORM_PLANTS=List.of(PlantType.LILY_PAD,PlantType.SEA_SHROOM,
            PlantType.MAGNET_SHROOM,PlantType.BLOVER,PlantType.CACTUS,PlantType.STARFRUIT,PlantType.SPLIT_PEA,PlantType.PUMPKIN);
    private static final int[] STORM_WEIGHTS={25,10,5,5,15,25,5,10};
    private final boolean night;
    private final boolean pool;
    public boolean isNight(){return night;}
    public boolean isPool(){return pool;}
    public boolean isStormNight(){return night && pool;}
    public String name(){return isStormNight()?"黑夜泳池":pool?"泳池":night?"黑夜草坪":"草坪";}
    public List<PlantType> plants(){return isStormNight()?STORM_PLANTS:pool?POOL_PLANTS:night?NIGHT_PLANTS:PLANTS;}
    public int waveCount(){return pool && !night?30:WAVES;}
    private StormWeather storm;
    public StormWeather storm(){return storm;}
    public int flagCount(){return waveCount()/10;}
    public int ambushSpawned(){return ambushSpawned;}

    public static final class Packet implements Serializable {
        private static final long serialVersionUID=1L;
        private final PlantType type;
        private double x;
        Packet(PlantType type,double x){this.type=type;this.x=x;}
        public PlantType type(){return type;}
        public double x(){return x;}
    }
    private enum Enemy {
        NORMAL(1,4000),CONE(2,4000),POLE(2,2000),BUCKET(4,3000),DOOR(4,3500),FOOTBALL(7,2000),DANCER(5,1000),
        SNORKEL(3,2000),ZOMBONI(7,2000),SLED(3,2000),DOLPHIN(3,1500),
        JACK(3,1000),BALLOON(2,2000),DIGGER(4,1000),POGO(4,1000);
        final int cost,weight;
        Enemy(int cost,int weight){this.cost=cost;this.weight=weight;}
        Zombie create(int row,double x){return switch(this){
            case NORMAL->new NormalZombie(row,x);case CONE->new ConeheadZombie(row,x);
            case POLE->new PoleVaultingZombie(row,x);case BUCKET->new BucketheadZombie(row,x);
            case DOOR->new ScreenDoorZombie(row,x);case FOOTBALL->new FootballZombie(row,x);case DANCER->new DancingZombie(row,x);
            case SNORKEL->new SnorkelZombie(row,x);case ZOMBONI->new Zomboni(row,x);case SLED->new BobsledZombie(row,x);
            case DOLPHIN->new DolphinRiderZombie(row,x);
            case JACK->new JackInTheBoxZombie(row,x);case BALLOON->new BalloonZombie(row,x);
            case DIGGER->new DiggerZombie(row,x);case POGO->new PogoZombie(row,x);
        };}
    }
    private final Random cards,spawns;
    private final ArrayList<Packet> packets=new ArrayList<>();
    private final ArrayList<Zombie> lastBatch=new ArrayList<>();
    private final int[] laneBag;
    private int laneIndex,wave,announcedFlags,ambushSpawned;
    private double cardClock,waveClock=6,elapsedInWave,advanceHealth,warning,finalBanner;
    private double ambushClock=-1;
    private PlantType lastCard;
    private Packet selected;
    private boolean claimed;

    public LawnChallenge(long seed){this(seed,false);}
    public LawnChallenge(long seed,boolean night){this(seed,night,false);}
    public LawnChallenge(long seed,boolean night,boolean pool){
        this.night=night;this.pool=pool;cards=new Random(seed);spawns=new Random(~seed);
        if(isStormNight()){storm=new StormWeather(seed^0x53544f524dL);}
        laneBag=pool?new int[]{0,1,2,3,4,5}:new int[]{0,1,2,3,4};laneIndex=laneBag.length;
    }
    public List<Packet> packets(){return Collections.unmodifiableList(packets);}
    public Packet selected(){return selected;}
    public int wave(){return wave;}
    public int announcedFlags(){return announcedFlags;}
    public boolean warning(){return warning>0;}
    public boolean finalWarning(){return finalBanner>0;}
    public boolean finished(){return wave==waveCount() && (!pool || ambushClock<0);}
    public boolean claimed(){return claimed;}
    public double progress(){return Math.min(1,wave/(double)waveCount());}
    public void cancel(){selected=null;}
    public boolean claim(GameModel game){
        return !claimed && game.collectPuzzleReward();
    }
    void markClaimed(){claimed=true;}
    /** 允许拿起正在移动的任意卡，满带暂停补卡；卡片不会凭空过期。 */
    public boolean pick(double x,double y){
        if(x<BELT_LEFT || x>=BELT_RIGHT || y<CARD_Y || y>=CARD_Y+CARD_HEIGHT){return false;}
        for(int i=packets.size()-1;i>=0;i--){Packet p=packets.get(i);
            if(x>=p.x && x<p.x+CARD_WIDTH){selected=p;return true;}}
        return false;
    }
    void consume(){packets.remove(selected);selected=null;}
    void update(double seconds,GameModel game){
        for(int i=0;i<packets.size();i++){
            Packet p=packets.get(i);p.x=Math.max(BELT_LEFT+1+i*SPACING,p.x-BELT_SPEED*seconds);
        }
        cardClock=Math.max(0,cardClock-seconds);
        if(cardClock==0 && packets.size()<CAPACITY){
            double x=packets.isEmpty()?ENTRY_X:Math.max(ENTRY_X,packets.get(packets.size()-1).x+SPACING);
            PlantType type=drawCard(game);packets.add(new Packet(type,x));lastCard=type;
            int count=packets.size();cardClock=count>8?10:count>6?5:count>4?4.25:4;
        }
        finalBanner=Math.max(0,finalBanner-seconds);
        if(pool && ambushClock>=0){
            ambushClock-=seconds;if(ambushClock<=0){spawnAmbush(game);ambushClock=-1;}
        }
        if(wave==waveCount()){return;}
        elapsedInWave+=seconds;
        if(warning>0){warning=Math.max(0,warning-seconds);if(warning==0){spawnWave(game);}return;}
        // 当前批被消灭到约一半时可提前出下一批，大波前仍保留明确的预警。
        if(wave>0 && waveClock>2 && elapsedInWave>4 && batchHealth()<=advanceHealth){waveClock=2;}
        waveClock-=seconds;
        if(waveClock>0){return;}
        if((wave+1)%10==0){announcedFlags++;warning=7.5;game.recordEvent(GameEvent.HUGE_WAVE);}
        else{spawnWave(game);}
    }
    private PlantType drawCard(GameModel game){
        List<PlantType> plants=plants();int[] weights=(isStormNight()?STORM_WEIGHTS:pool?POOL_WEIGHTS:night?NIGHT_WEIGHTS:WEIGHTS).clone();int total=0;
        for(int i=0;i<weights.length;i++){
            PlantType type=plants.get(i);long count=packets.stream().filter(p->p.type==type).count();
            if(type==PlantType.GRAVE_BUSTER){
                long clearing=game.getGraves().stream().filter(grave->game.getPlant(grave.row(),grave.col()) instanceof GraveBuster).count();
                if(game.getGraves().size()<=count+clearing){weights[i]=0;continue;}
            }
            if(type==PlantType.LILY_PAD){
                // 与原版相同，水面逐渐铺满后少给莲叶，避免后半场被底座卡堵满。
                int planted=0;for(int row=2;row<=3;row++){for(int col=0;col<GameConfig.COLS;col++){
                    if(game.getLilyPad(row,col)!=null){planted++;}
                }}
                weights[i]=Math.max(1,(int)Math.round(weights[i]+(1-weights[i])*Math.min(18,planted+count)/18.0));
            }
            weights[i]=count>=4?1:count>=3?5:type==lastCard?weights[i]/2:weights[i];total+=weights[i];
        }
        int ticket=cards.nextInt(total);
        for(int i=0;i<weights.length;i++){ticket-=weights[i];if(ticket<0){return plants.get(i);}}
        throw new IllegalStateException("草坪传送带没有可用植物");
    }
    private void spawnWave(GameModel game){
        int index=wave++,points=index/3+1;lastBatch.clear();
        Enemy[] enemies=isStormNight()?new Enemy[]{Enemy.NORMAL,Enemy.CONE,Enemy.BUCKET,Enemy.JACK,Enemy.BALLOON,Enemy.DIGGER,Enemy.POGO}:
                pool?new Enemy[]{Enemy.NORMAL,Enemy.CONE,Enemy.BUCKET,Enemy.SNORKEL,Enemy.ZOMBONI,Enemy.SLED,Enemy.DOLPHIN}:
                night?new Enemy[]{Enemy.NORMAL,Enemy.CONE,Enemy.DOOR,Enemy.FOOTBALL,Enemy.DANCER}:
                new Enemy[]{Enemy.NORMAL,Enemy.CONE,Enemy.POLE,Enemy.BUCKET};
        if(wave%10==0){
            add(game,new FlagZombie(nextLane(),entryX()));
            int plain=Math.min(points,8);for(int i=0;i<plain;i++){add(game,new NormalZombie(nextLane(),entryX()));}
            points=(int)(points*2.5)-plain-1;
        }
        // 原传送带终战使用三倍常规点数，末批补齐当前场景允许的敌人。
        points*=3;
        if(wave==waveCount()){
            for(Enemy enemy:enemies){spawnEnemy(game,enemy);points-=enemy.cost;}
            if(night && !pool){game.scheduleGraveRise(true);}
            if(pool){ambushClock=2.1;}
            finalBanner=2.8;game.recordEvent(GameEvent.FINAL_WAVE);
        }
        while(points>0){
            int total=0;for(Enemy e:enemies){if(allowed(e,points)){total+=e.weight;}}
            int ticket=spawns.nextInt(total);
            for(Enemy e:enemies){if(!allowed(e,points)){continue;}ticket-=e.weight;
                if(ticket<0){spawnEnemy(game,e);points-=e.cost;break;}}
        }
        elapsedInWave=0;advanceHealth=batchHealth()*(.5+spawns.nextDouble()*.15);
        waveClock=(wave+1)%10==0?45:25+spawns.nextDouble()*6;
    }
    private boolean allowed(Enemy enemy,int points){
        return enemy.cost<=points && (!pool || wave>=10 || enemy==Enemy.NORMAL || enemy==Enemy.CONE || enemy==Enemy.BUCKET);
    }
    private void spawnEnemy(GameModel game,Enemy enemy){
        if(!pool){add(game,enemy.create(nextLane(),entryX()));return;}
        double x=entryX();int row=nextLane();
        if(pool){
            if(wave<5){while(game.isWaterRow(row)){row=nextLane();}}
            if(enemy==Enemy.SLED){
                row=game.chooseSledRow(spawns);
                if(row<0){
                    // 原版没有可用冰道时，改出四只普通僵尸，不让雪橇在草地上凭空滑行。
                    for(int i=0;i<4;i++){add(game,new NormalZombie(nextLane(),entryX()));}return;
                }
            }else if(enemy==Enemy.SNORKEL || enemy==Enemy.DOLPHIN){
                while(!game.isWaterRow(row)){row=nextLane();}
            }else if(enemy==Enemy.ZOMBONI || enemy==Enemy.JACK || enemy==Enemy.DIGGER || enemy==Enemy.POGO){
                while(game.isWaterRow(row)){row=nextLane();}
            }
        }
        add(game,enemy.create(row,x));
    }
    private void spawnAmbush(GameModel game){
        // 原3-10末波发出2.1秒后，三只泳圈僵尸从水池右侧四列的不同格中浮出。
        int[] cells={0,1,2,3,4,5,6,7};
        for(int i=0;i<3;i++){
            int j=i+spawns.nextInt(cells.length-i),cell=cells[j];cells[j]=cells[i];cells[i]=cell;
            int row=2+cell/4,col=5+cell%4;double x=(col+.5)*GameConfig.CELL_WIDTH;
            int type=spawns.nextInt(11000);Zombie zombie=type<4000?new NormalZombie(row,x):type<8000?new ConeheadZombie(row,x):new BucketheadZombie(row,x);
            zombie.startGraveRise();add(game,zombie);game.addPoolRiseSplash(zombie);ambushSpawned++;
        }
        game.recordEvent(GameEvent.ZOMBIE_SPLASH);
    }
    private double entryX(){return GameConfig.LAWN_WIDTH+25+spawns.nextDouble()*40;}
    private int nextLane(){
        if(laneIndex==laneBag.length){
            for(int i=laneBag.length-1;i>0;i--){int j=spawns.nextInt(i+1),old=laneBag[i];laneBag[i]=laneBag[j];laneBag[j]=old;}laneIndex=0;
        }
        return laneBag[laneIndex++];
    }
    private void add(GameModel game,Zombie zombie){
        game.spawnZombie(zombie);lastBatch.add(zombie);
        if(zombie instanceof BobsledZombie sled){lastBatch.addAll(sled.getRiders());}
    }
    private double batchHealth(){
        double sum=0;for(Zombie z:lastBatch){if(!z.isEnemy()){continue;}sum+=z.getHealth();
            if(z instanceof ConeheadZombie cone){sum+=cone.getArmor();}
            else if(z instanceof BucketheadZombie bucket){sum+=bucket.getArmor();}}
        return sum;
    }
}

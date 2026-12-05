package pvz.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 屋顶传送带玩法共用时钟与交互，角色放置、伤害和啃食交给GameModel。 */
public final class ColumnChallenge implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public static final int WAVES=30;
    public static final int CARD_WIDTH=BowlingModel.PACKET_WIDTH-1,CARD_HEIGHT=BowlingModel.PACKET_HEIGHT,CARD_Y=8;
    private static final int CARD_SPACING=CARD_WIDTH+1,CARD_FEED_SPACING=CARD_WIDTH+9;
    private static final int CARD_ENTRY_X=BowlingModel.BELT_RIGHT+15;
    private static final double BELT_SPEED=32;
    static final List<PlantType> OPENING=List.of(PlantType.POTATO_MINE,PlantType.TALL_NUT,PlantType.MELON_PULT,
            PlantType.MAGNET_SHROOM,PlantType.COFFEE_BEAN,PlantType.MELON_PULT);
    private static final List<PlantType> BOSS_OPENING=List.of(PlantType.CABBAGE_PULT,PlantType.JALAPENO,
            PlantType.CABBAGE_PULT,PlantType.ICE_SHROOM);
    private static final List<PlantType> BOSS_CARDS=List.of(PlantType.FLOWER_POT,PlantType.MELON_PULT,
            PlantType.JALAPENO,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,PlantType.ICE_SHROOM);
    private static final PlantType[] DRAW={PlantType.FLOWER_POT,PlantType.MELON_PULT,PlantType.CHOMPER,
            PlantType.PUMPKIN,PlantType.JALAPENO,PlantType.SQUASH};
    private static final int[] COST={1,2,4,7}, WEIGHT={4000,4000,3000,2000};
    static final List<PlantType> PLANTS=List.of(PlantType.POTATO_MINE,PlantType.TALL_NUT,PlantType.MELON_PULT,
            PlantType.MAGNET_SHROOM,PlantType.COFFEE_BEAN,PlantType.FLOWER_POT,PlantType.CHOMPER,
            PlantType.PUMPKIN,PlantType.JALAPENO,PlantType.SQUASH);
    public static final class Packet implements java.io.Serializable {
        private static final long serialVersionUID=1L;
        private final PlantType type;
        private double x;
        Packet(PlantType type,double x){this.type=type;this.x=x;}
        public PlantType type(){return type;}
        public double x(){return x;}
    }

    private final Random spawns,cards;
    private final BossBattle boss;
    private final RoofConveyorRules roofDefense;
    private final AdvancedColumnRules advancedRules;
    public boolean isAdvanced(){return advancedRules!=null;}
    public boolean isRoofDefense(){return roofDefense!=null;}
    public boolean singlePlant(){return boss!=null || isRoofDefense();}
    public String name(){return isRoofDefense()?"屋顶":boss!=null?"僵王博士":isAdvanced()?"排山倒海2.0":"排山倒海";}
    private final ArrayList<Packet> packets=new ArrayList<>();
    private final ArrayList<Zombie> lastBatch=new ArrayList<>();
    private Packet selected;
    private PlantType lastBossCard;
    private Zombie breachingZombie;
    // 初代代码从第 10 批开始，前九批不出场。
    private int wave=9;
    private double waveClock=24,cardClock=7.5,elapsedInWave,healthToAdvance,warning,finalBanner,progress;

    ColumnChallenge(long seed){this(seed,false);}
    ColumnChallenge(long seed,boolean bossMode){this(seed,bossMode,false);}
    ColumnChallenge(long seed,boolean bossMode,boolean roofMode){this(seed,bossMode,roofMode,false);}
    ColumnChallenge(long seed,boolean bossMode,boolean roofMode,boolean advanced){
        if((bossMode?1:0)+(roofMode?1:0)+(advanced?1:0)>1){throw new IllegalArgumentException("屋顶挑战版本不能同时启用");}
        spawns=new Random(seed);cards=new Random(~seed);
        boss=bossMode?new BossBattle(spawns):null;
        roofDefense=roofMode?new RoofConveyorRules(seed):null;advancedRules=advanced?new AdvancedColumnRules(seed):null;
        List<PlantType> opening=advanced?AdvancedColumnRules.OPENING:roofMode?RoofConveyorRules.OPENING:bossMode?BOSS_OPENING:OPENING;
        if(roofMode){wave=0;waveClock=6;cardClock=4;}
        if(advanced){wave=0;waveClock=34;cardClock=5;}
        if(bossMode){cardClock=10;}
        for(int i=0;i<opening.size();i++){packets.add(new Packet(opening.get(i),CARD_ENTRY_X+i*CARD_FEED_SPACING));}
    }

    public BossBattle boss(){return boss;}
    List<PlantType> plants(){return isAdvanced()?AdvancedColumnRules.PLANTS:isRoofDefense()?RoofConveyorRules.PLANTS:boss==null?PLANTS:BOSS_CARDS;}
    public List<Packet> packets(){return Collections.unmodifiableList(packets);}
    public Packet selected(){return selected;}
    public Zombie getBreachingZombie(){return breachingZombie;}
    void recordBreach(Zombie zombie){breachingZombie=zombie;}
    static boolean hasEnteredRoof(Zombie zombie){
        // 原版按受击框左边缘判断入场，不按已经露头的图像判断。
        double hitboxInset=zombie instanceof GargantuarZombie?67:24;
        return PlantPlacement.roofX(zombie.getX())-hitboxInset<=800;
    }
    public int wave(){return wave;}
    public boolean warning(){return warning>0;}
    public boolean finalWarning(){return finalBanner>0;}
    public double progress(){return progress/150;}
    public int flagLift(int number){
        return wave<number?0:wave>number?14:(int)Math.min(14,elapsedInWave*14);
    }
    public boolean finished(){return boss==null?wave==WAVES:boss.finished();}
    public void cancel(){selected=null;}

    public boolean pick(double x,double y){
        if(x<BowlingModel.BELT_LEFT || x>=BowlingModel.BELT_RIGHT || y<CARD_Y || y>=CARD_Y+CARD_HEIGHT){return false;}
        for(int i=packets.size()-1;i>=0;i--){
            Packet packet=packets.get(i);
            if(x>=packet.x && x<packet.x+CARD_WIDTH){selected=packet;return true;}
        }
        return false;
    }

    public boolean plant(GameModel game,int row,int col){
        if(selected==null || game.getState()!=GameState.RUNNING || !game.canPlantAt(selected.type,row,col)){return false;}
        PlantType type=selected.type;
        if(singlePlant()){
            if(!game.plant(type,row,col)){return false;}
        }else{
            for(int lane=0;lane<GameConfig.ROWS;lane++){
                if(game.canPlantAt(type,lane,col)){game.plant(type,lane,col);}
            }
        }
        game.recordEvent(GameEvent.PLANT);
        packets.remove(selected);selected=null;
        // 库存变少时立即缩短等待，不沿用快满时的长间隔。
        if(boss==null){cardClock=Math.min(cardClock,isRoofDefense() || isAdvanced()?roofFeedInterval(packets.size()):feedInterval(packets.size()));}
        return true;
    }

    private static double feedInterval(int count){
        return count>8?18:count>6?12:count>4?9:7.5;
    }
    private static double roofFeedInterval(int count){return count>8?10:count>6?5:count>4?4.25:4;}

    void update(double seconds,GameModel game){
        for(int i=0;i<packets.size();i++){
            Packet packet=packets.get(i);
            packet.x=Math.max(BowlingModel.BELT_LEFT+1+i*CARD_SPACING,packet.x-BELT_SPEED*seconds);
        }
        cardClock=Math.max(0,cardClock-seconds);
        int count=packets.size();
        if(cardClock==0 && count<BowlingModel.CAPACITY){
            double x=count==0?CARD_ENTRY_X:Math.max(CARD_ENTRY_X,packets.get(count-1).x+CARD_FEED_SPACING);
            packets.add(new Packet(isAdvanced()?advancedRules.draw(game,packets):isRoofDefense()?roofDefense.draw(game,packets):boss==null?draw(game):drawBossCard(game),x));
            cardClock=isRoofDefense() || isAdvanced()?roofFeedInterval(packets.size()):boss==null?feedInterval(packets.size()):.875*(count>8?10:count>6?5:count>4?4.25:4);
        }
        if(boss!=null){boss.update(seconds,game);return;}
        if(finalBanner>0){
            double before=finalBanner;finalBanner=Math.max(0,finalBanner-seconds);
            if(before>2.2 && finalBanner<=2.2){game.recordEvent(GameEvent.FINAL_WAVE);}
        }
        elapsedInWave+=seconds;
        double length=wave==WAVES?150:(wave-1+Math.min(1,elapsedInWave/(elapsedInWave+Math.max(1,waveClock))))*114/29+wave/10*12;
        if(isRoofDefense() || isAdvanced()){length=wave==WAVES?150:Math.max(0,wave-1+Math.min(1,elapsedInWave/(elapsedInWave+Math.max(1,waveClock))))*150/WAVES;}
        if(length>progress){progress=Math.min(length,progress+seconds*(length-progress>4?20:5));}
        if(finished()){return;}
        if(warning>0){
            warning=Math.max(0,warning-seconds);
            if(warning==0){spawnNext(game);}
            return;
        }
        waveClock-=seconds;
        // 与初代一样，大波前给足准备时间。前一批清完后可提前进入预警。
        if(wave>(isRoofDefense() || isAdvanced()?0:9) && waveClock>2 && elapsedInWave>(isAdvanced()?9:4) && health()<=healthToAdvance){waveClock=2;}
        if(waveClock<=0){
            if(wave%10==9){warning=7.5;game.recordEvent(GameEvent.HUGE_WAVE);}
            else{spawnNext(game);}
        }
    }

    private void spawnNext(GameModel game){
        if(!isRoofDefense() && wave%10==9){game.recordEvent(GameEvent.COLUMN_SIREN);}
        if(wave==29){finalBanner=2.8;}
        lastBatch.clear();if(isAdvanced()){advancedRules.spawn(wave+1,zombie->addZombie(game,zombie));}else if(isRoofDefense()){roofDefense.spawn(wave+1,zombie->addZombie(game,zombie));}else{spawn(game);}wave++;
        boolean beforeFlag=wave%10==9;
        waveClock=beforeFlag?45:isAdvanced()?14+spawns.nextDouble()*3:isRoofDefense()?25+spawns.nextDouble()*6:7.5;elapsedInWave=0;
        healthToAdvance=beforeFlag?0:health()*(.50+.15*spawns.nextDouble());
    }

    private PlantType draw(GameModel game){
        int pots=0;
        for(int row=0;row<GameConfig.ROWS;row++){
            for(int col=0;col<GameConfig.COLS;col++){if(game.getFlowerPot(row,col)!=null){pots++;}}
        }
        for(Packet packet:packets){if(packet.type==PlantType.FLOWER_POT){pots++;}}
        int potWeight=155-154*Math.min(45,pots)/45;
        int n=cards.nextInt(potWeight+45);
        if(n<potWeight){return DRAW[0];}
        n-=potWeight;
        return DRAW[n<5?1:n<10?2:n<25?3:n<35?4:5];
    }

    private PlantType drawBossCard(GameModel game){
        int pots=0,emptyPots=0;
        for(int row=0;row<GameConfig.ROWS;row++){
            for(int col=0;col<8;col++){
                if(game.getFlowerPot(row,col)==null){continue;}
                pots++;
                if(game.getPlant(row,col)==null){emptyPots++;}
            }
        }
        int[] onBelt=new int[BOSS_CARDS.size()];
        for(Packet packet:packets){
            onBelt[BOSS_CARDS.indexOf(packet.type)]++;
            if(packet.type==PlantType.FLOWER_POT){pots++;}
        }
        int adjustment=emptyPots<=2?5:emptyPots<=5?3:1;
        int[] weights={boss.phase()==BossBattle.Phase.RV?500:55-54*Math.min(35,pots)/35,
                10/adjustment,12,10/adjustment,5/adjustment,8};
        int total=0;
        for(int i=0;i<weights.length;i++){
            weights[i]=onBelt[i]>=4?1:onBelt[i]>=3?5:BOSS_CARDS.get(i)==lastBossCard?weights[i]/2:weights[i];
            total+=weights[i];
        }
        int draw=cards.nextInt(total);
        for(int i=0;i<weights.length;i++){
            draw-=weights[i];
            if(draw<0){lastBossCard=BOSS_CARDS.get(i);return lastBossCard;}
        }
        throw new IllegalStateException("僵王博士传送带权重为空");
    }
    private void spawn(GameModel game){
        int points=wave/3+1, count=0, offset=spawns.nextInt(5);
        if(wave%10==9){
            addZombie(game,new FlagZombie(offset,PlantPlacement.roofWorldX(860)));
            for(int i=0;i<Math.min(points,8);i++){add(game,0,offset,count++);}
            points=((int)(points*2.5)-Math.min(points,8)-1)*6;
        }else{points*=6;}
        int special=wave%10==5?4:wave%10==8?5:wave%10==9 && wave>=19?6:-1;
        if(special>=0){
            int number=special==6?(wave==19?3:5):10;
            for(int i=0;i<number;i++){add(game,special,offset,count++);}
        }
        while(points>0 && count<49){
            int total=0;
            for(int i=0;i<COST.length;i++){if(COST[i]<=points){total+=WEIGHT[i];}}
            int pick=spawns.nextInt(total);
            int kind=0;
            while(COST[kind]>points || (pick-=WEIGHT[kind])>=0){kind++;}
            add(game,kind,offset,count++);points-=COST[kind];
        }
    }

    private void add(GameModel game,int type,int offset,int index){
        int row=(index+offset)%5;
        // 初代普通僵尸在屏幕 x=780~819 起步，大波向右偏 40 像素。
        // 原坐标在骨骼左侧，这里换算到现有图集的脚底锚点。
        double screenX=type==6?895+spawns.nextInt(10):840+spawns.nextInt(40)+(wave%10==9?40:0);
        double x=PlantPlacement.roofWorldX(screenX);
        Zombie zombie=switch(type){
            case 1 -> new ConeheadZombie(row,x);
            case 2 -> new BucketheadZombie(row,x);
            case 3 -> new FootballZombie(row,x);
            case 4 -> new LadderZombie(row,x);
            case 5 -> new JackInTheBoxZombie(row,x,5+spawns.nextDouble()*18);
            case 6 -> new GargantuarZombie(row,x);
            default -> new NormalZombie(row,x);
        };
        addZombie(game,zombie);
    }

    private void addZombie(GameModel game,Zombie zombie){
        if(isRoofDefense() || isAdvanced()){game.spawnZombie(zombie);}else{game.addZombie(zombie);}lastBatch.add(zombie);
    }

    private double health(){
        double sum=0;
        for(Zombie zombie:lastBatch){
            if(!zombie.isAlive()){continue;}
            sum+=zombie.getHealth();
            if(zombie instanceof ConeheadZombie cone){sum+=cone.getArmor();}
            else if(zombie instanceof BucketheadZombie bucket){sum+=bucket.getArmor();}
            else if(zombie instanceof FootballZombie football){sum+=football.getArmor();}
            else if(zombie instanceof LadderZombie ladder){sum+=ladder.getShield()*.2;}
        }
        return sum;
    }
}

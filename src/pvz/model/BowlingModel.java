package pvz.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** 坚果保龄球独立使用传送带和滚动碰撞，复用现有僵尸及护甲规则。坐标为原版 800×600。 */
public final class BowlingModel {
    public static final int ROWS=5, WAVES=20, CAPACITY=10, START_X=40, START_Y=80, LINE_X=280;
    public static final int CELL_WIDTH=80, CELL_HEIGHT=100, PACKET_WIDTH=50, PACKET_HEIGHT=70;
    public static final int BELT_LEFT=100, BELT_RIGHT=601;
    private static final int PACKET_ENTRY_X=BELT_RIGHT+15;
    public static final double STEP=.02;

    public enum Nut { WALL_NUT, EXPLODE_O_NUT }
    public enum Event { PICK, ROLL, IMPACT, EXPLODE, VAULT, PAPER_RIP, PAPER_RAGE,
        MOWER, COIN_DROP, COIN_PICK, HUGE, FINAL, LOST, WON, REWARD_LIGHT }
    public enum MowerState { READY, MOVING, SPENT }

    public static final class Packet {
        private final Nut nut;
        private double x;
        Packet(Nut nut,double x){this.nut=nut;this.x=x;}
        public Nut nut(){return nut;}
        public double x(){return x;}
    }

    public static final class Ball {
        private final Nut nut;
        private final double speed;
        private final Set<Zombie> hits=Collections.newSetFromMap(new IdentityHashMap<>());
        private double x,y,rotation;
        private int lane,direction;

        Ball(Nut nut,int lane,int col,double speed){
            this.nut=nut;this.lane=lane;this.speed=speed;
            x=START_X+(col+.5)*CELL_WIDTH;y=laneY(lane);
        }
        public Nut nut(){return nut;}
        public double x(){return x;}
        public double y(){return y;}
        public double rotation(){return rotation;}
    }

    public static final class Mower {
        private double x=15;
        private MowerState state=MowerState.READY;
        public double x(){return x;}
        public MowerState state(){return state;}
    }

    public static final class Coin {
        private final double x,y;
        private final boolean gold;
        private double age;
        Coin(double x,double y,boolean gold){this.x=x;this.y=y;this.gold=gold;}
        public double x(){return x;}
        public double y(){return y-Math.max(0,125*age-160*age*age);}
        public boolean gold(){return gold;}
        public double age(){return age;}
    }

    public record Burst(double x,double y,double start) { }
    public record Death(Zombie zombie,double start) { }

    private enum Enemy {
        NORMAL(1,4000,1), CONE(2,4000,1), BUCKET(4,3000,1), POLE(2,2000,5), PAPER(2,1000,1);
        final int points,weight,firstWave;
        Enemy(int points,int weight,int firstWave){this.points=points;this.weight=weight;this.firstWave=firstWave;}
        Zombie spawn(int row,double x){return switch(this){
            case NORMAL->new NormalZombie(row,x);
            case CONE->new ConeheadZombie(row,x);
            case BUCKET->new BucketheadZombie(row,x);
            case POLE->new PoleVaultingZombie(row,x);
            case PAPER->new NewspaperZombie(row,x);
        };}
    }
    private static final Enemy[] ENEMIES=Enemy.values();
    private final Random random;
    private final List<Packet> packets=new ArrayList<>();
    private final List<Ball> balls=new ArrayList<>();
    private final List<Zombie> zombies=new ArrayList<>();
    private final List<Death> deaths=new ArrayList<>();
    private final List<Burst> bursts=new ArrayList<>();
    private final List<Coin> coins=new ArrayList<>();
    private final List<Event> events=new ArrayList<>();
    private final List<Mower> mowers=new ArrayList<>(ROWS);
    private final List<Zombie> waveZombies=new ArrayList<>();
    private final int[] laneSpawned=new int[ROWS],mowedAt={-100,-100,-100,-100,-100};
    private Packet selected;
    private GameState state=GameState.RUNNING;
    private double elapsed, waveClock=2, waveStarted, conveyorClock=4,waveHealth,warningUntil,finalUntil;
    private int wave,coinsCollected;
    private boolean warned;
    private PuzzleReward reward;
    private double rewardX=400,rewardY=290;
    public PuzzleReward reward(){return reward;}
    public double rewardX(){return rewardX;}
    public double rewardY(){return rewardY;}

    public BowlingModel(){this(new Random().nextLong());}
    public BowlingModel(long seed){
        random=new Random(seed);
        packets.add(new Packet(Nut.WALL_NUT,PACKET_ENTRY_X));
        for(int row=0;row<ROWS;row++){mowers.add(new Mower());}
    }

    public GameState state(){return state;}
    public double elapsed(){return elapsed;}
    public int wave(){return wave;}
    public int flags(){return wave/10;}
    public boolean warning(){return elapsed<warningUntil;}
    public boolean finalWarning(){return elapsed<finalUntil;}
    public int coinsCollected(){return coinsCollected;}
    public Packet selected(){return selected;}
    public List<Packet> packets(){return Collections.unmodifiableList(packets);}
    public List<Ball> balls(){return Collections.unmodifiableList(balls);}
    public List<Zombie> zombies(){return Collections.unmodifiableList(zombies);}
    public List<Mower> mowers(){return Collections.unmodifiableList(mowers);}
    public List<Coin> coins(){return Collections.unmodifiableList(coins);}
    public List<Death> deaths(){return Collections.unmodifiableList(deaths);}
    public List<Burst> bursts(){return Collections.unmodifiableList(bursts);}
    public List<Event> drainEvents(){var result=List.copyOf(events);events.clear();return result;}

    public static double laneY(int row){return START_Y+(row+.5)*CELL_HEIGHT;}
    public static boolean launchArea(double x,double y){
        return x>=START_X && x<LINE_X && y>=START_Y && y<START_Y+ROWS*CELL_HEIGHT;
    }

    public boolean select(double x,double y){
        if(state!=GameState.RUNNING || x<BELT_LEFT || x>=BELT_RIGHT || y<8 || y>=8+PACKET_HEIGHT){return false;}
        for(Packet packet:packets){
            if(x>=packet.x && x<packet.x+PACKET_WIDTH){
                selected=packet;
                events.add(Event.PICK);
                return true;
            }
        }
        return false;
    }
    public void cancelSelection(){selected=null;}

    public boolean launch(double x,double y){
        if(state!=GameState.RUNNING || selected==null || !launchArea(x,y)){return false;}
        int lane=(int)((y-START_Y)/CELL_HEIGHT),col=(int)((x-START_X)/CELL_WIDTH);
        balls.add(new Ball(selected.nut,lane,col,225+random.nextDouble()*112));
        packets.remove(selected);
        selected=null;
        events.add(Event.ROLL);
        return true;
    }

    public boolean collect(double x,double y){
        if(state!=GameState.RUNNING){return false;}
        for(int i=coins.size()-1;i>=0;i--){
            Coin coin=coins.get(i);
            if(Math.abs(coin.x()-x)<16 && Math.abs(coin.y()-y)<18){
                coins.remove(i);coinsCollected+=coin.gold?50:10;events.add(Event.COIN_PICK);
                return true;
            }
        }
        return false;
    }

    public void togglePause(){
        if(state==GameState.RUNNING){state=GameState.PAUSED;}
        else if(state==GameState.PAUSED){state=GameState.RUNNING;}
    }

    public void update(){
        if(state==GameState.WON && reward!=null){if(reward.update(STEP)){events.add(Event.REWARD_LIGHT);}return;}
        if(state!=GameState.RUNNING){return;}
        elapsed+=STEP;
        updateConveyor();
        updateWaves();
        for(Zombie zombie:zombies){
            if(!zombie.isAlive()){continue;}
            if(zombie instanceof PoleVaultingZombie pole){
                Ball threat=null;
                for(Ball ball:balls){
                    double distance=zombie.getX()-ball.x;
                    if(Math.abs(ball.y-laneY(zombie.getRow()))<26 && distance>=18 && distance<200
                            && (threat==null || ball.x>threat.x)){threat=ball;}
                }
                if(threat!=null && pole.beginBowlingVault()){events.add(Event.VAULT);}
                pole.advanceBowling(STEP);
            }else if(zombie instanceof NewspaperZombie paper){
                if(!paper.updateRage(STEP,()->events.add(Event.PAPER_RIP),()->events.add(Event.PAPER_RAGE))){
                    zombie.walkWithoutBiting(STEP);
                }
            }else{zombie.walkWithoutBiting(STEP);}
        }
        for(var iterator=balls.iterator();iterator.hasNext();){
            Ball ball=iterator.next();
            if(!roll(ball)){iterator.remove();}
        }
        updateMowers();
        boolean breached=zombies.stream().anyMatch(z->z.isAlive() && z.getX()<=-45);
        zombies.removeIf(z->{
            if(z.isAlive()){return false;}
            deaths.add(new Death(z,elapsed));rewardX=Math.max(90,Math.min(730,z.getX()));rewardY=laneY(z.getRow());return true;
        });
        deaths.removeIf(death->elapsed-death.start()>1.65);
        bursts.removeIf(burst->elapsed-burst.start()>.7);
        coins.removeIf(coin->{coin.age+=STEP;return coin.age>10;});
        if(breached){state=GameState.LOST;events.add(Event.LOST);}
        else if(wave==WAVES && zombies.isEmpty() && deaths.isEmpty()){
            state=GameState.WON;reward=new PuzzleReward(PuzzleReward.Kind.TROPHY,false);events.add(Event.WON);
        }
    }

    private void updateConveyor(){
        for(int i=0;i<packets.size();i++){
            Packet packet=packets.get(i);
            packet.x=Math.max(BELT_LEFT+1+i*(PACKET_WIDTH+1),packet.x-25*STEP);
        }
        conveyorClock-=STEP;
        if(conveyorClock>0){return;}
        int count=packets.size();
        conveyorClock=count>8?10:count>6?5:count>4?4.25:4;
        if(count<CAPACITY){
            double x=count==0?PACKET_ENTRY_X:Math.max(PACKET_ENTRY_X,packets.get(count-1).x+PACKET_WIDTH+1);
            packets.add(new Packet(random.nextInt(100)<85?Nut.WALL_NUT:Nut.EXPLODE_O_NUT,x));
        }
    }

    private void updateWaves(){
        if(wave>=WAVES){return;}
        waveClock-=STEP;
        if(wave>0 && elapsed-waveStarted>4 && waveHealth>0 && waveClock>2 && !warned
                && waveZombies.stream().mapToDouble(BowlingModel::strength).sum()<=waveHealth){
            // 清掉上一批的大部分生命值后提前来怪，空场不会一直等固定倒计时。
            waveClock=2;
        }
        boolean flag=(wave+1)%10==0;
        if(flag && !warned && waveClock<=.001){
            waveClock=7.5;
            warningUntil=elapsed+waveClock;
            warned=true;events.add(Event.HUGE);
            return;
        }
        if(waveClock>0){return;}
        if(wave==WAVES-1){
            warningUntil=elapsed;
            finalUntil=elapsed+2.8;
            events.add(Event.FINAL);
        }
        waveZombies.clear();
        int points=wave/3+1;
        if(flag){
            spawn(null);
            for(int i=0;i<points;i++){spawn(Enemy.NORMAL);}
            points=(int)(points*2.5)-points-1;
        }
        points*=4;
        while(points>0){
            Enemy enemy=pickEnemy(points);
            spawn(enemy);
            points-=enemy.points;
        }
        waveHealth=waveZombies.stream().mapToDouble(BowlingModel::strength).sum()*(.50+random.nextDouble()*.15);
        wave++;
        waveStarted=elapsed;
        warned=false;
        waveClock=25+random.nextDouble()*6;
    }

    private Enemy pickEnemy(int points){
        int weight=0;
        for(Enemy enemy:ENEMIES){if(enemy.points<=points && enemy.firstWave<=wave+1){weight+=enemy.weight;}}
        int draw=random.nextInt(weight);
        for(Enemy enemy:ENEMIES){if(enemy.points<=points && enemy.firstWave<=wave+1 && (draw-=enemy.weight)<0){return enemy;}}
        throw new IllegalStateException("保龄球出怪预算错误");
    }

    private void spawn(Enemy enemy){
        double total=0;
        double[] weights=new double[ROWS];
        int min=java.util.Arrays.stream(laneSpawned).min().orElse(0);
        for(int lane=0;lane<ROWS;lane++){
            int afterMower=wave-mowedAt[lane];
            double protection=afterMower<=1?.01:afterMower==2?.5:1;
            weights[lane]=protection/(1+laneSpawned[lane]-min);
            total+=weights[lane];
        }
        double draw=random.nextDouble()*total;
        int row=0;
        while(row<ROWS-1 && (draw-=weights[row])>=0){row++;}
        laneSpawned[row]++;
        double x=805+random.nextDouble()*55+waveZombies.size()*2;
        Zombie zombie=enemy==null?new FlagZombie(row,795):enemy.spawn(row,x);
        zombies.add(zombie);waveZombies.add(zombie);
    }

    private static double strength(Zombie zombie){
        if(!zombie.isAlive()){return 0;}
        double armor=zombie instanceof BucketheadZombie bucket?bucket.getArmor()
                :zombie instanceof ConeheadZombie cone?cone.getArmor()
                :zombie instanceof NewspaperZombie paper?paper.getPaper():0;
        return zombie.getHealth()+armor;
    }

    private boolean roll(Ball ball){
        ball.x+=ball.speed*STEP;
        ball.rotation+=ball.speed*STEP*Math.PI*2/224.6;
        ball.y+=ball.direction*200*STEP;
        if(ball.x>855){return false;}
        double laneY=laneY(ball.lane);
        if(ball.direction!=0 && (laneY-ball.y)*ball.direction>0){return true;}
        ball.y=laneY;
        Zombie target=null;
        for(Zombie zombie:zombies){
            if(zombie.getRow()==ball.lane && zombie.isAlive() && !zombie.isAirborne()
                    && !(zombie instanceof PoleVaultingZombie pole && pole.isJumping())
                    && Math.abs(zombie.getX()-ball.x)<=37 && !ball.hits.contains(zombie)
                    && (target==null || zombie.getX()<target.getX())){target=zombie;}
        }
        if(target!=null){
            if(ball.nut==Nut.EXPLODE_O_NUT){
                events.add(Event.EXPLODE);bursts.add(new Burst(ball.x,ball.y,elapsed));
                for(Zombie zombie:zombies){
                    if(zombie.isAlive() && Math.abs(zombie.getRow()-ball.lane)<=1
                            && Math.abs(zombie.getX()-ball.x)<=90){zombie.burn(CherryBomb.DAMAGE);}
                }
                return false;
            }
            ball.hits.add(target);
            target.hitByBowlingNut();
            events.add(Event.IMPACT);
            dropComboCoins(ball);
            ball.direction=ball.direction==0?(random.nextBoolean()?1:-1):-ball.direction;
        }
        if(ball.direction!=0){
            if(ball.lane==0){ball.direction=1;}
            else if(ball.lane==ROWS-1){ball.direction=-1;}
            ball.lane+=ball.direction;
        }
        return true;
    }

    private void dropComboCoins(Ball ball){
        int hits=ball.hits.size();
        if(hits<2){return;}
        boolean gold=hits>=5;
        int count=gold?1:hits-1;
        for(int i=0;i<count;i++){coins.add(new Coin(ball.x+(i-(count-1)*.5)*24,ball.y,gold));}
        events.add(Event.COIN_DROP);
    }

    private void updateMowers(){
        for(int row=0;row<ROWS;row++){
            Mower mower=mowers.get(row);
            for(Zombie zombie:zombies){
                if(zombie.getRow()!=row || !zombie.isAlive()){continue;}
                if(mower.state==MowerState.READY && zombie.getX()<=28){
                    mower.state=MowerState.MOVING;mowedAt[row]=wave;events.add(Event.MOWER);
                }
                if(mower.state==MowerState.MOVING && Math.abs(zombie.getX()-mower.x)<=35){zombie.mowDown();}
            }
            if(mower.state==MowerState.MOVING){
                mower.x+=310*STEP;
                if(mower.x>875){mower.state=MowerState.SPENT;}
            }
        }
    }
}

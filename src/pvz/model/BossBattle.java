package pvz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Random;

/** 博士和普通僵尸分别更新。状态决定动作、出怪和头部是否可受伤。 */
public final class BossBattle implements Serializable {
    private static final long serialVersionUID=1L;
    public static final int MAX_HEALTH=60_000;
    private static final double ENTRY_START=3.5,ENTRY_SECONDS=3.3;
    public static final double HEAD_RISE_SECONDS=3.7;
    static final double HEAD_X=PlantPlacement.roofWorldX(650);
    public enum Phase { IDLE, SUMMON, STOMP, BUNGEE_IN, BUNGEE_HOLD, BUNGEE_OUT, RV,
        HEAD_DOWN, VULNERABLE, SPIT, RECOVER, HEAD_UP, DEFEATED }
    public enum Ball { FIRE, ICE }
    public static final double BALL_FORM_SECONDS=1;

    private final Random random;
    private final Zombie headTarget=new NormalZombie(2,HEAD_X);
    private final ArrayList<BungeeZombie> bungees=new ArrayList<>();
    private Phase phase=Phase.IDLE;
    private Ball nextBall,ball,burst;
    private double health=MAX_HEALTH,age,phaseAge,summonIn=5,headIn=50,specialIn=45,stompIn=6,freeze;
    private double ballX,ballAge,burstAge,burstX,chill;
    private int row,ballRow,burstRow,rvCol,stage;
    private boolean contact;

    BossBattle(Random random){this.random=random;}
    public Phase phase(){return phase;}
    public double health(){return health;}
    public double phaseAge(){return phaseAge;}
    public int row(){return row;}
    public int specialColumn(){return rvCol;}
    public int ballRow(){return ballRow;}
    public Ball nextBall(){return nextBall;}
    public Ball ball(){return ball;}
    public double ballX(){return ballX;}
    public double ballAge(){return ballAge;}
    public Ball burst(){return burst;}
    public double burstAge(){return burstAge;}
    public double burstX(){return burstX;}
    public int burstRow(){return burstRow;}
    public int damageStage(){return health<=MAX_HEALTH/3.0?2:health<=MAX_HEALTH*2/3.0?1:0;}
    public boolean frozen(){return freeze>0;}
    public boolean chilled(){return chill>0;}
    public boolean headExposed(){return phase==Phase.VULNERABLE || phase==Phase.SPIT || phase==Phase.RECOVER;}
    public boolean finished(){return phase==Phase.DEFEATED && phaseAge>=6;}
    Zombie target(){return headExposed() && health>0?headTarget:null;}
    boolean isHeadTarget(Zombie target){return target==headTarget;}

    public static double entryProgress(double introTime){return (introTime-ENTRY_START)/ENTRY_SECONDS;}

    static void updateEntrance(double previous,double current,GameModel game){
        double before=entryProgress(previous), after=entryProgress(current);
        // 机甲入场动画中，前后两次着地分别在 24% 和 79%。
        if(crossed(before,after,.24)){game.recordEvent(GameEvent.BOSS_ENTRY_STEP);}
        if(crossed(before,after,.79)){game.recordEvent(GameEvent.BOSS_ENTRY_STEP);}
    }

    void hit(double damage,GameModel game){
        if(!headExposed() || health<=0){return;}
        health=Math.max(0,health-damage);
        game.recordEvent(GameEvent.VEHICLE_HIT);
    }
    void iceShroom(GameModel game){
        if(ball==Ball.FIRE){breakBall();}
        if(headExposed() && health>0){
            boolean alreadyCold=chill>0;
            chill=20;
            hit(20,game);
            freeze=alreadyCold?3+random.nextDouble():4+random.nextDouble()*2;
        }
    }
    void jalapeno(int lane,int damage,GameModel game){
        if(ball==Ball.ICE && ballRow==lane){breakBall();}
        if(headExposed()){chill=0;freeze=0;}
        hit(damage,game);
    }
    private void breakBall(){
        burst=ball;burstAge=0;burstX=ballX;burstRow=ballRow;ball=null;
    }

    void update(double seconds,GameModel game){
        age+=seconds;
        if(health<=0 && phase!=Phase.DEFEATED){
            ball=null;
            game.recordEvent(GameEvent.BOSS_DEATH);
            for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}
            enter(Phase.DEFEATED);
        }
        updateBall(seconds,game);
        chill=Math.max(0,chill-seconds);
        if(freeze>0 && phase!=Phase.DEFEATED){
            double held=Math.min(seconds,freeze);
            freeze-=held;
            seconds-=held;
            if(seconds<=0){return;}
        }
        double previousPhaseAge=phaseAge;
        phaseAge+=seconds;summonIn-=seconds;headIn-=seconds;specialIn-=seconds;stompIn-=seconds;
        switch(phase){
            case IDLE -> chooseAction(game);
            case SUMMON -> {
                if(atImpact(1.05)){summon(game);}
                if(phaseAge>=1.75){enter(Phase.IDLE);}
            }
            case STOMP -> {
                if(atImpact(row<2?1.28:1.34)){
                    game.crushRoofArea(row,row+1,5,7);
                    game.recordEvent(GameEvent.GARG_THUMP);
                }
                if(phaseAge>=2.5){enter(Phase.IDLE);}
            }
            case BUNGEE_IN -> {
                if(atImpact(.8)){sendBungees(game);}
                if(phaseAge>=2){enter(Phase.BUNGEE_HOLD);}
            }
            case BUNGEE_HOLD -> {
                if(bungees.stream().noneMatch(Zombie::isAlive)){bungees.clear();enter(Phase.BUNGEE_OUT);}
            }
            case BUNGEE_OUT -> {if(phaseAge>=1.5){enter(Phase.IDLE);}}
            case RV -> {
                if(atImpact(2.05)){
                    game.crushRoofArea(row,row+1,rvCol,rvCol+2);
                    game.recordEvent(GameEvent.BOSS_RV);
                }
                if(phaseAge>=3.15){enter(Phase.IDLE);}
            }
            case HEAD_DOWN -> {if(phaseAge>=4.7){enter(Phase.VULNERABLE);}}
            case VULNERABLE -> {
                if(phaseAge>=5){
                    ballRow=random.nextInt(GameConfig.ROWS);
                    nextBall=random.nextBoolean()?Ball.FIRE:Ball.ICE;
                    enter(Phase.SPIT);
                }
            }
            case SPIT -> {
                if(atImpact(1.4)){
                    ball=nextBall;ballX=530;ballAge=0;
                    game.recordEvent(GameEvent.BOSS_BALL);
                }
                if(phaseAge>=3.3){enter(Phase.RECOVER);}
            }
            case RECOVER -> {if(phaseAge>=3){enter(Phase.HEAD_UP);}}
            case HEAD_UP -> {
                if(crossed(previousPhaseAge,phaseAge,.23*HEAD_RISE_SECONDS)){chill=0;}
                if(crossed(previousPhaseAge,phaseAge,.48*HEAD_RISE_SECONDS)
                        || crossed(previousPhaseAge,phaseAge,.80*HEAD_RISE_SECONDS)){
                    game.recordEvent(GameEvent.GARG_THUMP);
                }
                if(phaseAge>=HEAD_RISE_SECONDS){enter(Phase.IDLE);}
            }
            case DEFEATED -> { }
        }
    }

    private void chooseAction(GameModel game){
        if(damageStage()!=stage){
            stage=damageStage();
            special(stage==2,game);
        }else if(stompIn<=0 && chooseStompRow(game)){
            stompIn=55+random.nextDouble()*10;
            game.recordEvent(GameEvent.BOSS_HYDRAULIC);enter(Phase.STOMP);
        }else if(specialIn<=0){
            special(random.nextBoolean(),game);
        }else if(headIn<=0){
            headIn=40+random.nextDouble()*10;
            game.recordEvent(GameEvent.BOSS_HYDRAULIC);enter(Phase.HEAD_DOWN);
        }else if(summonIn<=0){
            summonIn=(stage==0?4.5:stage==1?3.5:1.5)+random.nextDouble();
            row=random.nextInt(GameConfig.ROWS);
            game.recordEvent(GameEvent.BOSS_HYDRAULIC);enter(Phase.SUMMON);
        }
    }
    private boolean chooseStompRow(GameModel game){
        int start=random.nextInt(4);
        for(int i=0;i<4;i++){
            int lane=(start+i)%4;
            for(int r=lane;r<=lane+1;r++){
                for(int col=5;col<8;col++){
                    if(game.getFlowerPot(r,col)!=null){row=lane;return true;}
                }
            }
        }
        stompIn=1;
        return false;
    }
    private void special(boolean rv,GameModel game){
        specialIn=40+random.nextDouble()*10;
        game.recordEvent(GameEvent.BOSS_HYDRAULIC);
        if(rv){
            row=random.nextInt(4);rvCol=random.nextInt(3);
            enter(Phase.RV);
        }else{
            rvCol=random.nextInt(3);
            enter(Phase.BUNGEE_IN);
        }
    }
    private void sendBungees(GameModel game){
        for(int i=0;i<3;i++){
            int col=rvCol+i;
            // 三根绳索对应相邻列。遇到已有植物的格子优先抓取，行由每根绳索单独抽取。
            int lane=random.nextInt(GameConfig.ROWS), total=0;
            for(int row=0;row<GameConfig.ROWS;row++){
                Plant target=game.findBungeePlant(row,col);
                int weight=target==null?1:target instanceof FlowerPot?100:10_000;
                total+=weight;
                if(random.nextInt(total)<weight){lane=row;}
            }
            BungeeZombie bungee=BungeeZombie.targeted(lane,col);
            bungees.add(bungee);game.spawnZombie(bungee);
        }
        game.recordEvent(GameEvent.BUNGEE_SCREAM);
    }
    private void summon(GameModel game){
        double x=PlantPlacement.roofWorldX(660);
        Zombie zombie;
        if(age<35){zombie=new NormalZombie(row,x);}
        else if(age<80){zombie=new ConeheadZombie(row,x);}
        else if(age<125){zombie=new BucketheadZombie(row,x);}
        else{
            zombie=switch(random.nextInt(row==0?11:12)){
                case 0 -> new ConeheadZombie(row,x);
                case 1 -> new BucketheadZombie(row,x);
                case 2 -> new FootballZombie(row,x);
                case 3 -> new PoleVaultingZombie(row,x);
                case 4 -> new JackInTheBoxZombie(row,x,5+random.nextDouble()*18);
                case 5 -> new LadderZombie(row,x);
                case 6 -> new Zomboni(row,x);
                case 7 -> new CatapultZombie(row,x);
                case 8 -> new PogoZombie(row,x,random.nextDouble()*.8);
                case 9 -> new NewspaperZombie(row,x);
                case 10 -> new ScreenDoorZombie(row,x);
                default -> new GargantuarZombie(row,x);
            };
        }
        game.spawnZombie(zombie);
    }
    private void updateBall(double seconds,GameModel game){
        if(burst!=null && (burstAge+=seconds)>=(burst==Ball.ICE?.4:.5)){burst=null;}
        if(ball==null){return;}
        double rollingBefore=Math.max(0,ballAge-BALL_FORM_SECONDS);
        ballAge+=seconds;
        double rolling=Math.max(0,ballAge-BALL_FORM_SECONDS)-rollingBefore;
        // 原骨骼的 _ground 每帧分别前进约 18.5 / 17.9 像素，滚动动画为 2 帧每秒。
        ballX-=(ball==Ball.FIRE?37:35.8)*rolling;
        int col=(int)Math.floor((ballX-PlantPlacement.ROOF_LEFT)/PlantPlacement.ROOF_CELL_WIDTH);
        if(col>=0 && col<8){game.crushRoofArea(ballRow,ballRow,col,col);}
        if(ballX<=15){game.getMowers().get(ballRow).destroy();}
        if(ballX<-105){ball=null;}
    }
    private boolean atImpact(double time){
        if(contact || phaseAge<time){return false;}
        contact=true;
        return true;
    }
    private static boolean crossed(double previous,double current,double impact){
        return previous<impact && current>=impact;
    }
    private void enter(Phase next){
        phase=next;phaseAge=0;contact=false;
        if(next==Phase.SUMMON || next==Phase.STOMP || next==Phase.BUNGEE_IN || next==Phase.RV
                || next==Phase.DEFEATED){chill=0;freeze=0;}
    }
}

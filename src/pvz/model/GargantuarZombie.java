package pvz.model;
/** 伽刚特尔：3000生命，砸扁植物；半血且尚未靠近房子时只投掷一次背后的小鬼。 */
public class GargantuarZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=3000,SMASH_SECONDS=33.0/16,THROW_SECONDS=34.0/24;
    public enum State { WALKING, SMASHING, THROWING }
    private State state=State.WALKING;
    private double actionAge;
    private boolean impThrown,impactDone;
    private Zombie duelTarget;
    @Override void fightZombie(double seconds,Zombie target,GameModel game){
        if(state==State.WALKING){duelTarget=target;state=State.SMASHING;actionAge=0;impactDone=false;game.recordEvent(GameEvent.GARG_LIFT);}
        // 开始砸击后，主更新继续推进同一段动作，不重置蓄力。
    }
    public GargantuarZombie(int row,double x){this(row,x,HEALTH);}
    protected GargantuarZombie(int row,double x,double health){super(row,x,health,14,0);}
    @Override public String getName(){return "伽刚特尔僵尸";}
    @Override protected String movementProfile(){return "garg";}
    @Override public boolean canBeDevoured(){return false;}
    @Override public boolean isArmLost(){return false;}
    @Override public double getProjectileRadius(){return 36;}
    @Override public double getAttackReach(){return 63;}
    public boolean carriesImp(){return !impThrown;}
    public State getGargantuarState(){return state;}
    public double getActionAge(){return actionAge;}
    public double getActionProgress(){return Math.min(.999999,actionAge/(state==State.THROWING?THROW_SECONDS:SMASH_SECONDS));}
    public int getDamageStage(){return getHealth()<=getMaxHealth()/3?2:getHealth()<=getMaxHealth()*2/3?1:0;}
    @Override public void update(double seconds,GameModel game){
        double acting=advanceChill(seconds);
        if(state!=State.WALKING){
            actionAge+=acting;
            if(state==State.SMASHING && !impactDone && actionAge>=SMASH_SECONDS*.64){impactDone=true;if(duelTarget!=null){if(duelTarget.isAlive()){duelTarget.hitByLobbed(1800,false);}}else{game.smashPlant(this);}game.recordEvent(GameEvent.GARG_THUMP);}
            if(state==State.THROWING && !impThrown && actionAge>=THROW_SECONDS*.74){impThrown=true;game.throwImp(this);}
            if(actionAge>=(state==State.THROWING?THROW_SECONDS:SMASH_SECONDS)){state=State.WALKING;actionAge=0;duelTarget=null;}return;
        }
        if(!impThrown && getHealth()<getMaxHealth()/2 && getX()>400){state=State.THROWING;actionAge=0;return;}
        Plant target=game.findBlockingPlant(this,getX()-getSpeed()*acting);
        if(target!=null){state=State.SMASHING;actionAge=0;impactDone=false;game.recordEvent(GameEvent.GARG_LIFT);return;}
        walkWithoutBiting(acting);
    }
}

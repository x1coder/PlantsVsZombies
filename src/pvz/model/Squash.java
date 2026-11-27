package pvz.model;
/** 一次性近战：观察0.8秒、起跳蓄力0.3秒、跃起0.5秒、落下0.1秒；命中范围内每只2700伤害。 */
public final class Squash extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=50;
    public static final double COOLDOWN=30,HEALTH=300,DAMAGE=2700;
    public enum State { IDLE, LOOKING, WINDUP, RISING, FALLING, LANDED }
    private State state=State.IDLE;
    private double age,targetX;
    private Zombie target;
    private boolean hit;
    public Squash(int row,int col){super(row,col,HEALTH);targetX=getX();}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.SQUASH;}
    public State getSquashState(){return state;}
    public double getStateAge(){return age;}
    public boolean hasLanded(){return state==State.LANDED;}
    public Zombie getLockedTarget(){return target;}
    @Override public boolean blocksZombies(){return isTransforming() && super.blocksZombies();}
    @Override public boolean onDriveOver(GameModel game){return true;}
    @Override public boolean isOffGround(){return super.isOffGround() || state==State.RISING || state==State.FALLING || state==State.LANDED;}
    public double getDrawX(){if(state==State.RISING){double t=Math.min(1,age/.3);t=t*t*(3-2*t);return getX()+(targetX-getX())*t;}return state==State.FALLING || state==State.LANDED?targetX:getX();}
    public double getAltitude(){if(state==State.RISING){double t=Math.min(1,age/.3);return 98*t*t*(3-2*t);}return state==State.FALLING?98*(1-Math.min(1,age/.1)):0;}
    public String getPoseAction(){return switch(state){case IDLE->"idle";case LOOKING->targetX<getX()?"lookleft":"lookright";case WINDUP,RISING->"jumpup";case FALLING,LANDED->"jumpdown";};}
    public double getPosePhase(){return switch(state){case IDLE->getAnimationTime()/2;case LOOKING->Math.min(.999999,age/.8);case WINDUP->Math.min(.999999,age/.3);case RISING->.999999;case FALLING->Math.min(.999999,age/.1);case LANDED->.999999;};}
    @Override public void update(double seconds,GameModel game){advance(seconds,game,true);}
    @Override public void updateAmbient(double seconds,GameModel game){advance(seconds,game,false);}
    private void advance(double seconds,GameModel game,boolean seek){
        if(state==State.IDLE){if(seek){target=game.findSquashTarget(this);if(target!=null){targetX=target.getX();state=State.LOOKING;age=0;game.recordEvent(GameEvent.SQUASH_HMM);}}return;}
        age+=seconds;
        if(state==State.LOOKING && age>=.8){state=State.WINDUP;age-=.8;}
        else if(state==State.WINDUP && age>=.3){
            // 起跳前最后校准一次目标；飞起来之后固定落点，所以目标可能逃开。
            target=game.findSquashTarget(this);
            if(target!=null){targetX=target.getX()+(target.isWalkingRight()?1:-1)*target.getMovementSpeed()*.3;}
            state=State.RISING;
            age-=.3;
        }
        else if(state==State.RISING && age>=.5){state=State.FALLING;age-=.5;}
        else if(state==State.FALLING){
            // 一次落地只结算一次，不能每帧重复造成整次压击伤害。
            if(!hit && age>=.05){hit=true;game.squashImpact(this,targetX);}
            if(age>=.1){state=State.LANDED;age-=.1;game.recordEvent(game.isWaterRow(getRow())?GameEvent.PLANT_WATER:GameEvent.SQUASH_THUMP);}
        }else if(state==State.LANDED && age>=(game.isWaterRow(getRow())?.05:1)){takeDamage(getHealth());}
    }
}

package pvz.model;
/** 两格植物：装填后由玩家瞄准，不能像投手一样自动射击。 */
public final class CobCannon extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=500;
    public static final double COOLDOWN=50,FIRST_LOAD=5,RELOAD=30,CHARGE_SECONDS=15.0/12,FIRE_SECONDS=42.0/12,RELEASE_AT=2.06;
    public enum State { ARMING, LOADING, READY, FIRING }
    private State state=State.ARMING;
    private double age,wait=FIRST_LOAD,targetX,targetY;
    private boolean launched,launchSound,loadSound;
    public CobCannon(int row,int col){super(row,col,300);}
    @Override public String getName(){return "玉米加农炮";}
    @Override public PlantType getType(){return PlantType.COB_CANNON;}
    @Override public int getColumnSpan(){return 2;}
    public State getCannonState(){return state;}
    public double getActionAge(){return age;}
    public boolean isReady(){return isAlive() && state==State.READY;}
    public double getReloadProgress(){return state==State.READY?1:state==State.LOADING?.96+.04*Math.min(1,age/CHARGE_SECONDS):state==State.ARMING?.96*Math.min(1,age/wait):0;}
    public boolean aim(double x,double y){
        return aim(x,y,GameConfig.LAWN_HEIGHT);
    }
    boolean aim(double x,double y,int boardHeight){
        if(!isReady() || !Double.isFinite(x) || !Double.isFinite(y) || x<0 || x>=GameConfig.LAWN_WIDTH || y<0 || y>=boardHeight){return false;}
        targetX=x;targetY=y;age=0;state=State.FIRING;launched=false;launchSound=false;return true;
    }
    @Override public void update(double seconds,GameModel game){advance(seconds,game,true);}
    @Override public void updateAmbient(double seconds,GameModel game){advance(seconds,game,false);}
    private void advance(double seconds,GameModel game,boolean battle){
        age+=seconds;
        switch(state){
            case ARMING->{if(age>=wait){age-=wait;state=State.LOADING;loadSound=false;}}
            case LOADING->{
                if(!loadSound && age>=CHARGE_SECONDS*.5){loadSound=true;if(battle){game.recordEvent(GameEvent.COB_LOAD);}}
                if(age>=CHARGE_SECONDS){age=0;state=State.READY;}
            }
            case FIRING->{
                if(!launchSound && age>=FIRE_SECONDS*.48){launchSound=true;if(battle){game.recordEvent(GameEvent.COB_LAUNCH);}}
                if(!launched && age>=RELEASE_AT){
                    launched=true;
                    if(battle){game.addCobProjectile(new CobProjectile(this,targetX,targetY,
                            game.plantVisualX(getType(),getRow(),getCol()),game.plantVisualOffset(getType(),getRow(),getCol()),game.actorWidthScale(),game.isRoof()));}
                }
                if(age>=FIRE_SECONDS){age=0;wait=RELOAD;state=State.ARMING;}
            }
            case READY->{ }
        }
    }
}

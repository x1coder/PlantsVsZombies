package pvz.model;

/** 飞行时越过植物；气球被尾刺扎破后落地，水上失去气球会沉没。 */
public final class BalloonZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public enum State { FLYING, FALLING, WALKING }
    public static final double HEALTH=270, FLY_SPEED=32, FALL_SECONDS=28.0/24;
    private State state=State.FLYING;
    private double age;
    public BalloonZombie(int row,double x){super(row,x,HEALTH,NormalZombie.SPEED,NormalZombie.BITE_DAMAGE);}
    @Override public String getName(){return "气球僵尸";}
    @Override protected String movementProfile(){return "balloon";}
    public State getBalloonState(){return state;}
    public boolean hasBalloon(){return state==State.FLYING;}
    public String getPoseAction(){return switch(state){case FLYING->"idle";case FALLING->"pop";case WALKING->isEating()?"eat":"walk";};}
    public double getPosePhase(){return hasBalloon()?age/1.4:state==State.FALLING?Math.min(.999999,getFallProgress()):getAnimationPhase();}
    public double getFallProgress(){return Math.min(1,age/FALL_SECONDS);}
    public double getAltitude(){return state==State.FLYING?25:state==State.FALLING?25*(1-getFallProgress()):0;}
    @Override public boolean isAirborne(){return state!=State.WALKING || super.isAirborne();}
    @Override public boolean canBeButtered(){return !isAirborne();}
    @Override public boolean canBeDevoured(){return !isAirborne();}
    @Override public boolean canBeMowed(){return true;}
    @Override public boolean isArmLost(){return getHealth()<=180;}
    @Override public double getSpeed(){return hasBalloon()?FLY_SPEED:NormalZombie.SPEED;}
    @Override public boolean hitByProjectile(double damage,boolean ice){return !isAirborne() && super.hitByProjectile(damage,ice);}
    public void pop(GameModel game){
        if(!hasBalloon() || !isAlive()){return;}
        state=State.FALLING;age=0;game.recordEvent(GameEvent.BALLOON_POP);
        // 原版按泳池的整条水路判定，不能在右岸破球后走着穿过水面。
        if(game.isWaterRow(getRow())){game.recordEvent(GameEvent.ZOMBIE_SPLASH);devour();}
    }
    @Override public void update(double seconds,GameModel game){
        if(state==State.WALKING){super.update(seconds,game);return;}
        seconds=advanceChill(seconds);stopEating();age+=seconds;
        if(hasBalloon()){setX(getX()-FLY_SPEED*seconds);}
        else if(age>=FALL_SECONDS){state=State.WALKING;age=0;}
    }
}

package pvz.model;
/** 伴舞从地面钻出；活着的舞王控制走舞节拍，舞王死后独立行动，不会自行召唤。 */
public final class BackupDancerZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=270,RISE_SECONDS=1.5;
    private DancingZombie leader;
    private double riseAge,orphanClock;
    public BackupDancerZombie(int row,double x,DancingZombie leader){super(row,x,HEALTH,20,NormalZombie.BITE_DAMAGE);this.leader=leader;}
    @Override public String getName(){return "伴舞僵尸";}
    @Override protected String movementProfile(){return "backup";}
    @Override public boolean isArmLost(){return getHealth()<=HEALTH*2/3;}
    public boolean isRising(){return riseAge<RISE_SECONDS;}
    public double getRiseProgress(){return Math.min(1,riseAge/RISE_SECONDS);}
    public DancingZombie getLeader(){return leader!=null && leader.isAlive() && leader.isHypnotized()==isHypnotized()?leader:null;}
    @Override protected void onHypnotized(){leader=null;}
    public double getDanceClock(){return getLeader()==null?orphanClock:leader.getDanceClock();}
    public boolean isRaisingArms(){return !isRising() && (getLeader()!=null?leader.isRaisingArms():orphanClock%DancingZombie.CYCLE_SECONDS>=2.4);}
    @Override public boolean isAirborne(){return isRising();}
    @Override public void update(double seconds,GameModel game){
        double acting=advanceChill(seconds);if(isRising()){riseAge+=acting;return;}
        if(leader!=null && !leader.isAlive()){orphanClock=leader.getDanceClock();leader=null;}
        if(leader==null){orphanClock+=acting;}
        boolean touching=game.findBlockingPlant(this,getX()-getSpeed()*acting)!=null;
        if(touching){advanceWalkingAndBiting(acting,game);return;}stopEating();
        if(!isRaisingArms() && (leader==null || leader.getDanceState()==DancingZombie.State.DANCING && game.canDanceGroupMove(leader))){advanceWalkingAndBiting(acting,game);}
    }
}

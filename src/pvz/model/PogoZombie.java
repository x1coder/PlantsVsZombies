package pvz.model;

/** 跳跳僵尸越过普通植物，高坚果会挡下跳杆。 */
public final class PogoZombie extends Zombie {
    private static final long serialVersionUID=1L;
    private static final double PERIOD=.8;
    private static final double POGO_WALK_SPEED=18;
    private enum Hop { TRAVEL, PREPARE, VAULT }
    private boolean pogo=true;
    private Hop hop=Hop.TRAVEL;
    private double hopTime,vaultSpeed,fallAltitude;
    private int vaultColumn=-1;
    public PogoZombie(int row,double x){this(row,x,0);}
    PogoZombie(int row,double x,double hopTime){
        super(row,x,500,26,NormalZombie.BITE_DAMAGE);
        this.hopTime=hopTime;
    }
    @Override public String getName(){return "跳跳僵尸";}
    public boolean hasPogo(){return pogo;}
    public double getHopTime(){return hopTime;}
    public double getAltitude(){
        if(!pogo){return fallAltitude;}
        double fromApex=Math.abs(2*hopTime/PERIOD-1);
        return (hop==Hop.VAULT?90:hop==Hop.PREPARE?50:40)*(1-fromApex*fromApex);
    }
    public double getSpringPose(){return Math.min(1,((hopTime+.07)%PERIOD)*4);}
    @Override public boolean isAirborne(){return getAltitude()>10;}
    @Override public boolean canBeButtered(){return !pogo;}
    @Override public boolean canClimbLadders(){return !pogo;}
    @Override public double getSpeed(){return pogo?super.getSpeed():POGO_WALK_SPEED;}
    void losePogo(){fallAltitude=getAltitude();pogo=false;}
    @Override public void update(double seconds,GameModel game){
        if(!pogo){
            fallAltitude=Math.max(0,fallAltitude-230*seconds);
            if(fallAltitude==0){super.update(seconds,game);}else{advanceChill(seconds);}
            return;
        }
        double acting=advanceChill(seconds);
        double previous=hopTime;
        hopTime+=acting;
        if(hop==Hop.TRAVEL){setX(getX()-getSpeed()*acting);}
        if(hop==Hop.VAULT){
            if(previous<.1 && hopTime>=.1 && game.isVaultBlocked(getRow(),vaultColumn)){
                game.addPogoDrop(this);
                losePogo();game.recordEvent(GameEvent.VAULT_BLOCK);return;
            }
            setX(getX()-vaultSpeed*acting);
        }
        if(previous<.75 && hopTime>=.75 && getX()<GameConfig.LAWN_WIDTH){game.recordEvent(GameEvent.POGO_BOUNCE);}
        if(hopTime<PERIOD){return;}
        hopTime-=PERIOD;
        Plant obstacle=game.findBlockingPlant(this,getX());
        if(obstacle==null){hop=Hop.TRAVEL;}
        else if(hop==Hop.PREPARE){
            hop=Hop.VAULT;
            vaultColumn=obstacle.getCol();
            vaultSpeed=(getX()-obstacle.getX()+55)/PERIOD;
        }else{hop=Hop.PREPARE;}
    }
}

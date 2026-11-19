package pvz.model;

/** 水底行进，接触水上植物时先浮起，然后复用普通僵尸的咬食。 */
public final class SnorkelZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final int HEALTH=270;
    public static final double SPEED=18, SURFACE_SECONDS=.36;
    private double surfacing;
    private boolean diving;
    private boolean risingToBite;

    public SnorkelZombie(int row,double x){super(row,x,HEALTH,SPEED,NormalZombie.BITE_DAMAGE);}
    @Override public String getName(){return "潜水僵尸";}
    @Override public boolean canClimbLadders(){return false;}
    public boolean isSubmerged(){return diving && surfacing<SURFACE_SECONDS;}
    public double getSurfaceProgress(){return surfacing/SURFACE_SECONDS;}
    public boolean isRisingToBite(){return risingToBite;}

    @Override public void update(double seconds,GameModel game){
        double acting=advanceChill(seconds);
        diving=game.isSwimming(this) && !isEnteringWater();
        risingToBite=diving && game.findBlockingPlant(this,probeWalkingX(acting))!=null;
        if(!risingToBite){
            surfacing=Math.max(0,surfacing-acting*1.5);
            advanceWalkingAndBiting(acting,game);
        }else if(surfacing<SURFACE_SECONDS){
            stopEating();
            surfacing=Math.min(SURFACE_SECONDS,surfacing+acting);
        }else{
            advanceWalkingAndBiting(acting,game);
        }
    }

    @Override protected boolean isReadyToBite(){return !isSubmerged();}
    @Override public boolean canBeHitByStraightShot(){return !isSubmerged();}
}

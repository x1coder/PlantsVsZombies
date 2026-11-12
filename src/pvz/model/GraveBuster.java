package pvz.model;

/** 只在墓碑上使用。落下后啃食四秒，完成时与墓碑一起移除。 */
public final class GraveBuster extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=75;
    public static final double COOLDOWN=7.5, LAND_SECONDS=.5, EAT_SECONDS=4;
    private boolean finished;

    public GraveBuster(int row,int col){super(row,col,300);}
    @Override public PlantType getType(){return PlantType.GRAVE_BUSTER;}
    @Override public String getName(){return getType().getName();}
    public boolean hasFinished(){return finished;}
    public double getEatingProgress(){
        return Math.max(0,Math.min(1,(getAnimationTime()-LAND_SECONDS)/EAT_SECONDS));
    }
    @Override public void update(double seconds,GameModel game){
        if(!finished && getAnimationTime()>=LAND_SECONDS+EAT_SECONDS){
            finished=game.clearGrave(getRow(),getCol());
            takeDamage(getHealth());
        }
    }
}

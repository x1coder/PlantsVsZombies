package pvz.model;

/** 一次性水生植物：抓住一只水中目标，半秒后拖下水，一秒后双方消失。 */
public final class TangleKelp extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=25;
    public static final double COOLDOWN=30,GRAB_SECONDS=1,DRAG_AT=.5,SPLASH_AT=.8;
    private Zombie target;
    private double grabAge=-1;
    private boolean splashed,finished;
    public TangleKelp(int row,int col){super(row,col,300);}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.TANGLE_KELP;}
    public Zombie getTarget(){return target;}
    public boolean isGrabbing(){return grabAge>=0;}
    public double getGrabAge(){return grabAge;}
    public boolean hasFinished(){return finished;}
    @Override public boolean blocksZombies(){return isTransforming() && super.blocksZombies();}
    @Override public void update(double seconds,GameModel game){
        if(!isGrabbing()){
            target=game.findKelpTarget(this);
            if(target!=null){grabAge=0;target.entangle(this);game.recordEvent(GameEvent.KELP_GRAB);}
            return;
        }
        grabAge+=seconds;
        if(!splashed && grabAge>=SPLASH_AT){splashed=true;game.kelpSplash(this);}
        if(grabAge>=GRAB_SECONDS){finishGrab();}
    }
    // 铲掉正在抓取的海草也要结束绑定，不能留下被永久定住的僵尸。
    void finishGrab(){if(!isGrabbing()){return;}finished=true;if(target!=null && target.isAlive()){target.drown();}takeDamage(getHealth());}
    @Override public void updateAmbient(double seconds,GameModel game){if(isGrabbing()){update(seconds,game);}}
}

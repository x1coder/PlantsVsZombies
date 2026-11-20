package pvz.model;
/** 投手的共同蓄力/发射流程。玉米与西瓜只重写弹种，避免复制两套计时。 */
public abstract class PultPlant extends Plant {
    private static final long serialVersionUID=1L;
    public static final double INTERVAL=3.0, WINDUP=8.0/24, ACTION_SECONDS=1.0;
    private double timer,actionAge=-1;
    private boolean fired,butter;
    private LobbedProjectile.Kind queuedKind;
    private double idleTime;
    public double getIdleTime(){return idleTime;}
    protected PultPlant(int row,int col){super(row,col,300);}
    public boolean isThrowing(){return actionAge>=0;}
    public double getActionAge(){return actionAge;}
    public boolean isButterPose(){return butter;}
    protected abstract LobbedProjectile.Kind chooseShot(GameModel game);
    @Override public void update(double seconds,GameModel game){
        if(actionAge<0){idleTime+=seconds;}
        timer=Math.max(0,timer-seconds);
        if(actionAge>=0){actionAge+=seconds;
            if(!fired && actionAge>=WINDUP){
                Zombie target=game.findLobTarget(getRow(),getX());
                if(target!=null){
                    var kind=queuedKind!=null?queuedKind:this instanceof MelonPult?LobbedProjectile.Kind.MELON:butter?LobbedProjectile.Kind.BUTTER:LobbedProjectile.Kind.KERNEL;
                    double depth=game.isWaterRow(target.getRow())?target.getWaterDepth(game.isSwimming(target)):0;
                    BossBattle boss=game.getBossBattle();
                    game.addLobbedProjectile(new LobbedProjectile(this,target,kind,
                            game.plantVisualX(getType(),getRow(),getCol()),game.plantVisualOffset(getType(),getRow(),getCol()),
                            (ActorGeometry.SWIM_DEPTH*depth-target.getLadderAltitude())*ActorGeometry.ZOMBIE_SCALE*ActorGeometry.zombieSize(target)
                                    +game.zombieVisualBaseline(target.getRow())-((target.getRow()+.5)*GameConfig.CELL_HEIGHT+40),
                            boss!=null && boss.isHeadTarget(target),game.actorWidthScale()));
                }
                fired=true;
            }if(actionAge>=ACTION_SECONDS){actionAge=-1;idleTime=0;}
        }
        if(actionAge<0 && timer<=0 && game.findLobTarget(getRow(),getX())!=null){
            queuedKind=chooseShot(game);butter=queuedKind==LobbedProjectile.Kind.BUTTER;actionAge=0;fired=false;timer=INTERVAL;
        }
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0){actionAge+=seconds;if(actionAge>=ACTION_SECONDS){actionAge=-1;idleTime=0;}}else{idleTime+=seconds;}}
}

package pvz.model;

/** 尾刺有独立的二维位置与速度，保存目标引用，跨行和反向追踪也不瞬移。 */
public final class HomingSpike implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private Zombie target;
    private double x,y,vx=100,vy=-160,age;
    private boolean finished;
    HomingSpike(Cattail plant,Zombie target,GameModel game){
        this.target=target;
        ActorGeometry.Offset tip=ActorGeometry.cattailLaunch();
        x=plant.getX()+tip.x()*ActorGeometry.PLANT_SCALE*ActorGeometry.plantSize(PlantType.CATTAIL);
        y=(plant.getRow()+.5)*GameConfig.CELL_HEIGHT+game.plantVisualOffset(PlantType.CATTAIL,plant.getRow(),plant.getCol())+35+tip.y()*ActorGeometry.PLANT_SCALE*ActorGeometry.plantSize(PlantType.CATTAIL);
    }
    public double getX(){return x;}
    public double getY(){return y;}
    public double getAngle(){return Math.atan2(vy,vx);}
    public Zombie getTarget(){return target;}
    public boolean isFinished(){return finished;}
    void update(double seconds,GameModel game){
        age+=seconds;if(age>4){finished=true;return;}
        if(target==null || !target.isAlive() || target.isUnderground()){target=game.findSpikeTarget(x,y);}
        if(target!=null){
            ActorGeometry.Offset head=ActorGeometry.head(target);
            double tx=target.getX()+head.x()*ActorGeometry.ZOMBIE_SCALE;
            double depth=target.getWaterDepth(game.isSwimming(target));
            double ty=(target.getRow()+.5)*GameConfig.CELL_HEIGHT+40+(head.y()+(ActorGeometry.SWIM_DEPTH*depth-target.getLadderAltitude())*ActorGeometry.zombieSize(target))*ActorGeometry.ZOMBIE_SCALE;
            double dx=tx-x,dy=ty-y,distance=Math.hypot(dx,dy),speed=Math.min(560,180+age*420);
            if(distance<Math.max(14,speed*seconds)){
                if(target instanceof BalloonZombie balloon && balloon.hasBalloon()){balloon.pop(game);}
                else if(!target.isAirborne()){
                    boolean metal=target instanceof LadderZombie ladder && ladder.hasLadder() || target instanceof DiggerZombie miner && miner.getArmor()>0 || target instanceof BucketheadZombie bucket && bucket.getArmor()>0 || target instanceof ScreenDoorZombie door && door.getShield()>0;
                    boolean plastic=target instanceof ConeheadZombie cone && cone.getArmor()>0 || target instanceof FootballZombie football && football.getArmor()>0;
                    boolean paper=target instanceof NewspaperZombie newspaper && newspaper.getPaper()>0;
                    target.hitByProjectile(20,false);
                    if(!(target instanceof Zomboni)){game.recordEvent(metal?GameEvent.METAL_HIT:plastic?GameEvent.PLASTIC_HIT:paper?GameEvent.PAPER_HIT:GameEvent.HIT);}
                }
                finished=true;return;
            }
            double turn=Math.min(1,seconds*9);vx+=(dx/distance*speed-vx)*turn;vy+=(dy/distance*speed-vy)*turn;
        }
        x+=vx*seconds;y+=vy*seconds;
    }
}

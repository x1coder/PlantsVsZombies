package pvz.model;

/** 尾刺有独立的二维位置与速度，保存目标引用，跨行和反向追踪也不瞬移。 */
public final class HomingSpike implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private Zombie target;
    private double x,y,vx=100,vy=-160,age;
    private double launchDrawOffsetX, launchDrawOffsetY;
    private boolean finished;
    HomingSpike(Cattail plant,Zombie target,GameModel game){
        this.target=target;
        ActorGeometry.Offset tip=ActorGeometry.cattailLaunch();
        int row = plant.getRow(), col = plant.getCol();
        double scale = ActorGeometry.PLANT_SCALE * ActorGeometry.plantSize(PlantType.CATTAIL);
        // 追踪速度和命中沿用原战斗坐标，尾刺离开动画时才用校准后的显示位置。
        int collisionOffsetY = -16 + (int)Math.round(1.5 * Math.sin(Math.PI
                * (game.getElapsed() + game.getVictoryAmbientTime() + row + col * .25)));
        x = plant.getX() + tip.x() * scale;
        y = (row + .5) * GameConfig.CELL_HEIGHT + collisionOffsetY + 35 + tip.y() * scale;
        launchDrawOffsetX = game.plantVisualX(PlantType.CATTAIL,row, col) - plant.getX()+tip.x()*scale*(game.actorWidthScale()-1);
        launchDrawOffsetY = game.plantVisualOffset(PlantType.CATTAIL, row, col) - collisionOffsetY;
    }
    public double getX(){return x;}
    public double getY(){return y;}
    public double getDrawX() { return x + launchDrawOffsetX * Math.max(0, 1 - age / .15); }
    public double getDrawY() { return y + launchDrawOffsetY * Math.max(0, 1 - age / .15); }
    public double getAngle(){return Math.atan2(vy,vx);}
    public Zombie getTarget(){return target;}
    public boolean isFinished(){return finished;}
    void update(double seconds,GameModel game){
        age+=seconds;if(age>4){finished=true;return;}
        if(target==null || !target.isEnemy() || target.isUnderground()){target=game.findSpikeTarget(x,y);}
        if(target!=null){
            ActorGeometry.Offset head=ActorGeometry.unscaledHead(target);
            double scale = ActorGeometry.aimScale(target) * ActorGeometry.ZOMBIE_SCALE;
            double tx=target.getX()+head.x()*scale*game.actorWidthScale();
            double depth=target.getWaterDepth(game.isSwimming(target));
            double ty=game.zombieVisualBaseline(target.getRow())+(head.y()+ActorGeometry.SWIM_DEPTH*depth-target.getLadderAltitude())*scale;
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

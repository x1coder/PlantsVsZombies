package pvz.model;

/** 小喷菇：零阳光的短射程蘑菇，夜间工作；一代没有二代的寿命限制。 */
public class PuffShroom extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=0;
    public static final double COOLDOWN=7.5,HEALTH=300,INTERVAL=1.5,RANGE=GameConfig.CELL_WIDTH*3;
    public static final double FIRE_AT=.29,ACTION_SECONDS=13.0/35;
    private double timer,actionAge=-1;
    private boolean fired;
    public PuffShroom(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.PUFF_SHROOM;}
    @Override public String getName(){return "小喷菇";}
    public double getActionAge(){return actionAge;}
    protected Projectile createProjectile(){return Projectile.fromPuff(this);}
    protected double actionSeconds(){return ACTION_SECONDS;}
    @Override public void update(double seconds,GameModel game){
        if(shouldSleep(game)){actionAge=-1;return;}
        timer=Math.max(0,timer-seconds);
        if(actionAge>=0){
            actionAge+=seconds;
            if(!fired && actionAge>=FIRE_AT){game.addProjectile(createProjectile());fired=true;}
            if(actionAge>=actionSeconds()){actionAge=-1;}
        }
        // 短射程必须在规则层限制，不能只把远处的孢子画透明却仍然造成伤害。
        if(actionAge<0 && timer<=0 && game.zombiesInRow(getRow()).stream().anyMatch(z->z.isAlive() && !z.isAirborne() && z.canBeHitByStraightShot() && z.getX()>=getX() && z.getX()-z.getProjectileRadius()<=getX()+RANGE)){
            actionAge=0;fired=false;timer=INTERVAL;
        }
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0){actionAge+=seconds;if(actionAge>=actionSeconds()){actionAge=-1;}}}
}

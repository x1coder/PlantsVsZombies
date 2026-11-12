package pvz.model;
/** 冰车：1350生命；直接碾压植物，身后铺冰，免疫寒冰减速与黄油。 */
public final class Zomboni extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=1350;
    private double driveTime;
    private boolean impact;
    @Override public void takeDamage(double damage){if(damage>0 && isAlive()){impact=true;}super.takeDamage(damage);}
    public boolean consumeImpact(){boolean result=impact;impact=false;return result;}
    public Zomboni(int row,double x){super(row,x,HEALTH,25,0);}
    @Override public String getName(){return "冰车僵尸";}
    @Override public double getSpeed(){return 10+15*Math.max(0,Math.min(1,(getX()-370)/340));}
    @Override public double getProjectileRadius(){return 68;}
    public double getDriveTime(){return driveTime;}
    public int getDamageStage(){return getHealth()<HEALTH/3?2:getHealth()<HEALTH*2/3?1:0;}
    @Override public boolean isArmLost(){return false;}
    @Override public boolean isFireResistant(){return true;}
    @Override public boolean canBeButtered(){return false;}
    @Override public boolean canBeDevoured(){return false;}
    @Override public boolean hitByProjectile(double damage,boolean ice){takeDamage(damage);return false;}
    @Override public void update(double seconds,GameModel game){
        driveTime+=seconds;double previous=getX();setX(previous-getSpeed()*seconds);
        game.crushPlants(this,previous);if(isAlive()){game.layIce(getRow(),getX()+55);}
    }
}

package pvz.model;

/** 海蘑菇复用小喷菇的短程攻击和醒睡规则，改用水生外形、独立冷却和嘴部连接点。 */
public final class SeaShroom extends PuffShroom {
    private static final long serialVersionUID=1L;
    public static final int COST=0;
    public static final double COOLDOWN=30,ACTION_SECONDS=14.0/35;
    public SeaShroom(int row,int col){super(row,col);}
    @Override public PlantType getType(){return PlantType.SEA_SHROOM;}
    @Override public String getName(){return getType().getName();}
    @Override protected Projectile createProjectile(){return Projectile.fromSeaShroom(this);}
    @Override protected double actionSeconds(){return ACTION_SECONDS;}
}

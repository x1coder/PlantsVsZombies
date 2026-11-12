package pvz.model;

/** 防御植物：本身不攻击，阻挡同行僵尸，受损后切换两阶段裂纹。 */
public final class WallNut extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 50;
    public static final double COOLDOWN = 30, HEALTH = 4000;

    public WallNut(int row, int col) { super(row, col, HEALTH); }
    @Override public String getName() { return "坚果"; }
    @Override public PlantType getType() { return PlantType.WALL_NUT; }

    /** 绘图只查询破损阶段，不能直接修改生命。 */
    public int getDamageStage() {
        return getHealth() > HEALTH * 2 / 3 ? 0 : getHealth() > HEALTH / 3 ? 1 : 2;
    }

    // 坚果不发射子弹；阻挡、受伤与被吃沿用Plant和GameModel的公共规则。
    @Override public void update(double seconds, GameModel game) { }
}

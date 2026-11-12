package pvz.model;

/** 高坚果的耐久是坚果的两倍；高度阻挡一次性跳跃，仍能被扶梯翻过。 */
public final class TallNut extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 125;
    public static final double COOLDOWN = 30, HEALTH = 8000;

    public TallNut(int row, int col) { super(row, col, HEALTH); }
    @Override public String getName() { return "高坚果"; }
    @Override public PlantType getType() { return PlantType.TALL_NUT; }
    public int getDamageStage() {
        return getHealth() > HEALTH * 2 / 3 ? 0 : getHealth() > HEALTH / 3 ? 1 : 2;
    }
    @Override public void update(double seconds, GameModel game) { }
}

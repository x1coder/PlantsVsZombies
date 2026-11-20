package pvz.model;

/** 与格内植物分开保存的外壳。受伤时两次更换破损外观。 */
public final class Pumpkin extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 125, HEALTH = 4000;
    public static final double COOLDOWN = 30;

    public Pumpkin(int row, int col) { super(row, col, HEALTH); }

    @Override public PlantType getType() { return PlantType.PUMPKIN; }
    @Override public String getName() { return getType().getName(); }
    @Override public void update(double seconds, GameModel game) { }

    public int getDamageStage() {
        return getHealth() < getMaxHealth() / 3.0 ? 2 : canReplace() ? 1 : 0;
    }

    public boolean canReplace() { return !isTransforming() && getHealth() < getMaxHealth() * (2.0 / 3); }
}

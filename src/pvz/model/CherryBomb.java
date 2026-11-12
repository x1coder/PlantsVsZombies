package pvz.model;

/** 一次性植物：短暂膨胀后对周围三行、三格宽的区域爆炸，不会持续射击。 */
public final class CherryBomb extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 150;
    public static final double COOLDOWN = 50;
    public static final double FUSE_SECONDS = 1.0;
    public static final double DAMAGE = 1800;
    private double age;
    public CherryBomb(int row, int col) { super(row, col, 300); }
    @Override public String getName() { return "樱桃炸弹"; }
    @Override public PlantType getType() { return PlantType.CHERRY_BOMB; }
    public double getAge() { return age; }
    public boolean hasExploded() { return age >= FUSE_SECONDS; }
    @Override public boolean onDriveOver(GameModel game){return true;}
    @Override public void updateAmbient(double seconds, GameModel game) { update(seconds, game); }
    @Override public void update(double seconds, GameModel game) {
        age += seconds;
        if (hasExploded()) {
            game.explode(this);
            takeDamage(getHealth());
        }
    }
}

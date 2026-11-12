package pvz.model;

/** 醒着时蓄力一秒，随后冰冻全场，自身消失。白天的睡眠由植物基类处理。 */
public final class IceShroom extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 75;
    public static final double COOLDOWN = 50, FUSE_SECONDS = 1;
    private double fuse;

    public IceShroom(int row, int col) { super(row, col, 300); }

    @Override public String getName() { return "寒冰菇"; }
    @Override public PlantType getType() { return PlantType.ICE_SHROOM; }
    public double getFuse() { return fuse; }
    public boolean hasBurst() { return fuse >= FUSE_SECONDS; }

    @Override public boolean onDriveOver(GameModel game) { return !shouldSleep(game); }

    @Override public void update(double seconds, GameModel game) {
        if (!shouldSleep(game) && !hasBurst()) {
            fuse += seconds;
            if (hasBurst()) { burst(game); }
        }
    }

    private void burst(GameModel game) {
        fuse = FUSE_SECONDS;
        game.freezeLawn(this);
        takeDamage(getHealth());
    }
}

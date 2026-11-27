package pvz.model;

/** 夜间自行蓄力，白天由咖啡豆唤醒。爆炸与弹坑交给战场统一处理。 */
public final class DoomShroom extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 125, DAMAGE = 2700;
    public static final double COOLDOWN = 50, FUSE_SECONDS = 1, CRATER_SECONDS = 180;
    private double fuse;

    public DoomShroom(int row, int col) { super(row, col, 300); }
    @Override public String getName() { return getType().getName(); }
    @Override public PlantType getType() { return PlantType.DOOM_SHROOM; }
    public double getFuse() { return fuse; }
    @Override public boolean onDriveOver(GameModel game) { return !shouldSleep(game); }

    @Override public void update(double seconds, GameModel game) {
        if (shouldSleep(game) || fuse >= FUSE_SECONDS || !isAlive()) { return; }
        fuse = Math.min(FUSE_SECONDS, fuse + seconds);
        if (fuse >= FUSE_SECONDS) { game.explode(this); }
    }
}

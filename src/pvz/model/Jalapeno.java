package pvz.model;

/** 火爆辣椒蓄力一秒，随后烧过所在行。 */
public final class Jalapeno extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 125;
    public static final int DAMAGE = 1800;
    public static final double COOLDOWN = 50, FUSE_SECONDS = 1.0;
    private double fuse;

    public Jalapeno(int row, int col) { super(row,col,300); }
    @Override public PlantType getType() { return PlantType.JALAPENO; }
    @Override public String getName() { return getType().getName(); }
    public double getFuse() { return fuse; }
    @Override public boolean onDriveOver(GameModel game) { return true; }
    @Override public void updateAmbient(double seconds, GameModel game) { update(seconds,game); }

    @Override public void update(double seconds, GameModel game) {
        if (!isAlive()) { return; }
        fuse = Math.min(FUSE_SECONDS,fuse + seconds);
        if (fuse >= FUSE_SECONDS) {
            game.burnLane(this);
            takeDamage(getHealth());
        }
    }
}

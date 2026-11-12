package pvz.model;

/** 红眼巨人复用普通巨人的砸击和投掷动作，生命值为普通巨人的四倍。 */
public final class RedEyeGargantuarZombie extends GargantuarZombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = GargantuarZombie.HEALTH * 4;

    public RedEyeGargantuarZombie(int row, double x) {
        super(row, x, HEALTH);
    }

    @Override public String getName() { return "红眼伽刚特尔僵尸"; }
}

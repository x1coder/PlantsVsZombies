package pvz.model;

/** 只在最终大波的第一位生成，先行两秒，引领后续密集出怪。 */
public final class FlagZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = 120;
    public FlagZombie(int row, double x) {
        super(row, x, HEALTH, NormalZombie.SPEED, NormalZombie.BITE_DAMAGE);
    }
    @Override public String getName() { return isArmLost() ? "断臂旗帜僵尸" : "旗帜僵尸"; }
}

package pvz.model;

/** 红眼巨人复用普通巨人的砸击和投掷动作，生命值为普通巨人的四倍。 */
public class RedEyeGargantuarZombie extends GargantuarZombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = GargantuarZombie.HEALTH * 4;

    public RedEyeGargantuarZombie(int row, double x) {
        this(row,x,HEALTH);
    }
    protected RedEyeGargantuarZombie(int row,double x,double health){super(row,x,health);}

    @Override public String getName() { return "红眼伽刚特尔僵尸"; }
}

package pvz.model;

/** 红眼告示牌巨人：沿用红眼巨人的行为和头部，独立15000生命。 */
public final class RedEyeSignGargantuarZombie extends RedEyeGargantuarZombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=15000;
    public RedEyeSignGargantuarZombie(int row,double x){super(row,x,HEALTH);}
    @Override public String getName(){return "告示牌红眼伽刚特尔僵尸";}
}

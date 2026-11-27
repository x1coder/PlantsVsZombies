package pvz.model;

/** 告示牌巨人：复用巨人的砸击与投小鬼行为，独立生命5000，武器使用原版告示牌。 */
public final class SignGargantuarZombie extends GargantuarZombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=5000;
    public SignGargantuarZombie(int row,double x){super(row,x,HEALTH);}
    @Override public String getName(){return "告示牌伽刚特尔僵尸";}
}

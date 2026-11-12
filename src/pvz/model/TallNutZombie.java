package pvz.model;

/** 高坚果护甲与高坚果植物一样厚；继承坚果头的溢出伤害、掉壳和普通身体。 */
public final class TallNutZombie extends WallNutZombie {
    private static final long serialVersionUID=1L;
    public static final double ARMOR=TallNut.HEALTH;
    public TallNutZombie(int row,double x){super(row,x,ARMOR);}
    @Override public String getName(){return "高坚果僵尸";}
    @Override protected double maximumArmor(){return ARMOR;}
}

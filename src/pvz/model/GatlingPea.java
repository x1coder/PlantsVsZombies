package pvz.model;

/** 紫色升级卡：只替换双发射手，四颗独立豌豆按原版约0.17秒节拍发射。 */
public final class GatlingPea extends Peashooter {
    private static final long serialVersionUID=1L;
    public static final int COST=250;
    public static final double COOLDOWN=50, HEALTH=300;
    public GatlingPea(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "机枪豌豆";}
    @Override public PlantType getType(){return PlantType.GATLING_PEA;}
    @Override protected double shootInterval(){return 1.5;}
    @Override protected int shotsPerBurst(){return 4;}
    @Override protected double shotGap(){return .17;}
}

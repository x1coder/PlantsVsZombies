package pvz.model;

/** 树桩不主动发弹；GameModel在子弹穿过它时统一转换，避免同帧重复点燃。 */
public final class Torchwood extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=175;
    public static final double COOLDOWN=7.5, HEALTH=300;
    public Torchwood(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "火炬树桩";}
    @Override public PlantType getType(){return PlantType.TORCHWOOD;}
    @Override public void update(double seconds,GameModel game){ }
}

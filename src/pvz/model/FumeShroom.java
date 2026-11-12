package pvz.model;

/** 向前喷穿透烟雾，同一路内的每只目标都受伤。 */
public final class FumeShroom extends FumePlant {
    private static final long serialVersionUID=1L;
    public static final int COST=75;
    public static final double COOLDOWN=7.5;
    public FumeShroom(int row,int col){super(row,col,false);}
    @Override public PlantType getType(){return PlantType.FUME_SHROOM;}
    @Override public String getName(){return getType().getName();}
}

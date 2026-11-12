package pvz.model;

/** 大喷菇的紫卡升级：覆盖自身及周围八格，每轮喷四次。 */
public final class GloomShroom extends FumePlant {
    private static final long serialVersionUID=1L;
    public static final int COST=150;
    public static final double COOLDOWN=50;
    public GloomShroom(int row,int col){super(row,col,true);}
    @Override public PlantType getType(){return PlantType.GLOOM_SHROOM;}
    @Override public String getName(){return getType().getName();}
}

package pvz.model;

/** 变身阶段独立保存：变身前300生命，变身后由真正的目标子类处理行为。 */
public final class Imitater extends Plant {
    private static final long serialVersionUID=1L;
    public static final double TRANSFORM_SECONDS=3.2;
    private final PlantType target;
    public Imitater(int row,int col,PlantType target){super(row,col,300);this.target=target;}
    public PlantType getTarget(){return target;}
    @Override public String getName(){return "变身茄子";}
    @Override public PlantType getType(){return PlantType.IMITATER;}
    @Override public void update(double seconds,GameModel game){advanceAnimation(seconds);}
}

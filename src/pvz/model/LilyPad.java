package pvz.model;

/** 水格上的底座。空着时会被啃食，上面有植物时先攻击上层。 */
public final class LilyPad extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 25, HEALTH = 300;
    public static final double COOLDOWN = 7.5;

    public LilyPad(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.LILY_PAD;}
    @Override public void update(double seconds,GameModel game){ }
}

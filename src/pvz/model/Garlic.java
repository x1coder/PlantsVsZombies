package pvz.model;

/** 僵尸咬到蒜瓣才触发换道，耐久随啃咬消耗。 */
public final class Garlic extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=50, HEALTH=400;
    public static final double COOLDOWN=7.5;

    public Garlic(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "大蒜";}
    @Override public PlantType getType(){return PlantType.GARLIC;}
    @Override public void update(double seconds,GameModel game){ }
}

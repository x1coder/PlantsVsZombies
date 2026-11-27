package pvz.model;

/** 原版路灯花不攻击：按原雾格范围照明，在无雾地图仍保持原发光姿态。 */
public final class Plantern extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=25;
    public static final double COOLDOWN=30,HEALTH=300;
    public Plantern(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.PLANTERN;}
    @Override public String getName(){return "路灯花";}
    public boolean illuminates(int row,int col){int dx=Math.abs(col-getCol()),dy=Math.abs(row-getRow());return isAlive() && !isTransforming() && !isOffGround() && dx<=3 && dy<=2 && dx+dy<5;}
    @Override public void update(double seconds,GameModel game){ }
}

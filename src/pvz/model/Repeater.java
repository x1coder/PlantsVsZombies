package pvz.model;

/** 每轮两颗独立豌豆，相隔0.25秒；每颗仍为20伤害，不用一颗40伤害代替。 */
public final class Repeater extends Peashooter {
    private static final long serialVersionUID = 1L;
    public static final int COST=200;
    public static final double COOLDOWN=7.5, HEALTH=300;
    public Repeater(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "双发射手";}
    @Override public PlantType getType(){return PlantType.REPEATER;}
    @Override protected double shootInterval(){return 1.5;}
    @Override protected int shotsPerBurst(){return 2;}
}

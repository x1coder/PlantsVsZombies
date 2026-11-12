package pvz.model;

/** 寒冰射手复用射手的蓄力/吐出流程，价格、生命、射速及子弹类型不同。 */
public final class SnowPea extends Peashooter {
    private static final long serialVersionUID = 1L;
    public static final int COST = 175;
    public static final double COOLDOWN = 7.5, HEALTH = 300;
    public SnowPea(int row, int col) { super(row, col, HEALTH); }
    @Override public String getName() { return "寒冰射手"; }
    @Override public PlantType getType() { return PlantType.SNOW_PEA; }
    @Override protected double shootInterval() { return 1.5; }
}

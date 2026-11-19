package pvz.model;

/** 可收集的原版星芒阳光；保留原有下落、停留和最后两秒淡出。 */
public final class Sun implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final double LIFETIME = 8;
    public static final double FADE_SECONDS = 2;
    private final double x, targetY;
    private double y = -26;
    private double age;
    private int value = GameConfig.SUN_VALUE;
    private boolean plantProduced;
    private double scale=1;
    public Sun(double x, double targetY) { this.x = x;this.targetY = targetY; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getValue() { return value; }
    public boolean canAutoCollect(){return age>=.8 && !isExpired();}
    public boolean isPlantProduced() { return plantProduced; }
    public double getScale() { return scale<=0?1:scale; }
    public static Sun fromPlant(Plant plant) {
        return fromPlant(plant,23);
    }
    static Sun fromPlant(Plant plant,double xOffset) {
        double y = (plant.getRow() + .5) * GameConfig.CELL_HEIGHT;
        double x=Math.max(17,Math.min(GameConfig.LAWN_WIDTH-17,plant.getX()+xOffset));
        Sun sun = new Sun(x, y + 10);sun.y = y - 22;
        sun.value = 25;sun.plantProduced = true;return sun;
    }
    public static Sun fromShroom(SunShroom plant,int value){Sun sun=fromPlant(plant);sun.value=value;sun.scale=value==15?.68:1;return sun;}
    public boolean isExpired() { return age >= LIFETIME; }
    public float getOpacity() { return (float) Math.max(0, Math.min(1, (LIFETIME - age) / FADE_SECONDS)); }
    public void update(double seconds) { age += seconds;y = Math.min(targetY, y + 70 * seconds); }
    public boolean contains(double clickX, double clickY) { return Math.hypot(clickX - x, clickY - y) <= 29; }
}

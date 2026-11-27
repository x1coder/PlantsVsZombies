package pvz.model;

/** 可收集的原版星芒阳光；保留原有下落、停留和最后两秒淡出。 */
public final class Sun implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final double LIFETIME = 8;
    public static final double FADE_SECONDS = 2;
    private double x;
    private final double targetY;
    private double y = -26;
    private double age;
    private int value = GameConfig.SUN_VALUE;
    private boolean plantProduced;
    private double scale=1;
    private double velocityX,velocityY;
    private int motionVersion;
    public Sun(double x, double targetY) { this.x = x;this.targetY = targetY; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getValue() { return value; }
    public boolean canAutoCollect(){return age>=.8 && !isExpired();}
    public boolean isPlantProduced() { return plantProduced; }
    public double getScale() { double size=scale<=0?1:scale;return size*(motionVersion>0?Math.min(1,.4+age*2):1); }
    public double getAnimationTime(){return age;}
    public static Sun fromPlant(Plant plant) {
        return fromPlant(plant,23);
    }
    static Sun fromPlant(Plant plant,double xOffset) {
        return fromPlant(plant,xOffset,null,false);
    }
    static Sun fromPlant(Plant plant,double xOffset,java.util.Random random,boolean bitten) {
        double y = (plant.getRow() + .5) * GameConfig.CELL_HEIGHT;
        double x=Math.max(17,Math.min(GameConfig.LAWN_WIDTH-17,plant.getX()+xOffset));
        double variation=random==null?.5:random.nextDouble();
        Sun sun = new Sun(x, y + 10+variation*12);sun.y = y - 22;
        // 原 Coin.cpp：从植物产生时先向上抛出，再在重力作用下落地；出生时由小变大。
        sun.motionVersion=1;sun.velocityX=((random==null?.5:random.nextDouble())-.5)*(bitten?75:38);
        sun.velocityY=-(150+variation*145);
        sun.value = 25;sun.plantProduced = true;return sun;
    }
    public static Sun fromShroom(SunShroom plant,int value){Sun sun=fromPlant(plant);sun.value=value;sun.scale=value==15?.68:1;return sun;}
    public boolean isExpired() { return age >= LIFETIME; }
    public float getOpacity() { return (float) Math.max(0, Math.min(1, (LIFETIME - age) / FADE_SECONDS)); }
    public void update(double seconds) {
        age += seconds;
        if(motionVersion>0 && y<targetY){
            double step=Math.min(seconds,(-velocityY+Math.sqrt(velocityY*velocityY+1800*(targetY-y)))/900);
            x=Math.max(17,Math.min(GameConfig.LAWN_WIDTH-17,x+velocityX*step));
            y=step<seconds?targetY:Math.min(targetY,y+velocityY*step+450*step*step);velocityY+=900*step;
        }else{y=Math.min(targetY,y+67*seconds);}
    }
    public boolean contains(double clickX, double clickY) { return Math.hypot(clickX - x, clickY - y) <= Math.max(22,38*getScale()); }
}

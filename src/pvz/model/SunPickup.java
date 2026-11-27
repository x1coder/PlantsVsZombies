package pvz.model;
/** 金盏花把阳光吸向自身，到达时才结算一次；兼容旧存档已入账的卡槽飞行动画。 */
public final class SunPickup implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private final double x,y;
    private int destinationVersion;
    private double targetX,targetY;
    private int value;
    private double age;
    private double animationStart,initialScale;
    public SunPickup(Sun sun){x=sun.getX();y=sun.getY();animationStart=sun.getAnimationTime();initialScale=sun.getScale();}
    public double getAnimationTime(){return animationStart+age;}
    public double getInitialScale(){return initialScale>0?initialScale:1;}
    public SunPickup(Sun sun,Marigold collector){this(sun);destinationVersion=1;targetX=collector.getX();targetY=(collector.getRow()+.5)*GameConfig.CELL_HEIGHT-17;value=sun.getValue();}
    public double getX(){return x;}
    public double getY(){return y;}
    public boolean isPlantTarget(){return destinationVersion>=1;}
    public double getTargetX(){return targetX;}
    public double getTargetY(){return targetY;}
    public int getValue(){return value;}
    public double getProgress(){return Math.min(1,age/.55);}
    public void update(double seconds){age+=seconds;}
    public boolean isFinished(){return age>=.55;}
}

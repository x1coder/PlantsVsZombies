package pvz.model;

/** 一颗豌豆。命中哪个僵尸由 GameModel 统一判断。 */
public final class Projectile implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final double SPEED = 300;
    public static final double DAMAGE = 20;
    private final int row;
    private double x;
    private transient double previousDrawX;
    private transient boolean drawPositionKnown;
    private double maximumX;
    public boolean isPuff(){return sourceType==PlantType.PUFF_SHROOM;}
    public boolean isExpired(){return maximumX>0 && x>=maximumX;}
    public static Projectile fromPuff(PuffShroom plant){Projectile p=new Projectile(plant.getRow(),plant.getX()+ActorGeometry.puffLaunch().x());p.sourceType=PlantType.PUFF_SHROOM;p.sourceX=plant.getX();p.maximumX=plant.getX()+PuffShroom.RANGE;return p;}
    private boolean fromPlant;
    private boolean ice;
    private boolean fire;
    // 保存最后经过的树桩列。一棵树不能把冰弹在同一帧先融化、再点燃。
    private int lastTorchColumn=-1;
    private PlantType sourceType;
    public PlantType getSourceType(){return sourceType!=null?sourceType:ice?PlantType.SNOW_PEA:PlantType.PEASHOOTER;}
    public boolean isIce() { return ice; }
    public boolean isFire(){return fire;}
    public double getDamage(){return fire?40:DAMAGE;}
    public boolean passTorch(int col){
        if(isPuff() || lastTorchColumn==col || fire){return false;}
        lastTorchColumn=col;
        if(ice){ice=false;}else{fire=true;}
        return true;
    }
    private double sourceX, poseTime, actionAge;
    private int plantVisualOffset;
    private boolean hasPlantVisualOffset;
    private double launchDrawOffsetX;
    void setPlantVisualOffset(int offset) { plantVisualOffset=offset; hasPlantVisualOffset=true; }
    public int getPlantVisualOffset(int fallback) { return hasPlantVisualOffset?plantVisualOffset:fallback; }
    void setLaunchDrawOffsetX(double offset) { launchDrawOffsetX = offset; }
    public boolean isFromPlant() { return fromPlant; }
    public double getSourceX() { return sourceX; }
    public double getPoseTime() { return poseTime; }
    public double getActionAge() { return actionAge; }
    /** 保存发射瞬间的姿态时间，子弹离开后仍然沿自己的水平轨迹前进。 */
    public static Projectile fromPeashooter(Peashooter pea) {
        Projectile shot=new Projectile(pea.getRow(),pea.getX()+ActorGeometry.plantX(pea.getType(),26));
        shot.ice=pea instanceof SnowPea;
        shot.sourceType=pea.getType();
        shot.fromPlant=true;shot.sourceX=pea.getX();shot.poseTime=pea.getAnimationTime();shot.actionAge=pea.getActionAge();return shot;
    }

    public Projectile(int row, double x) {
        this.row = row;
        this.x = x;
    }

    public int getRow() { return row; }
    public double getX() { return x; }
    public double drawX(double fraction) {
        double draw = drawPositionKnown ? previousDrawX + (x - previousDrawX) * fraction : x;
        if (launchDrawOffsetX == 0) { return draw; }
        double muzzle = isPuff() ? ActorGeometry.puffLaunch().x() : ActorGeometry.plantX(getSourceType(), 26);
        // 刚离开嘴部时使用美术坐标，随后平滑接回原来的碰撞轨迹。
        double progress = Math.max(0, Math.min(1, (draw - sourceX - muzzle) / 60));
        return draw + launchDrawOffsetX * (1 - progress);
    }

    public void move(double seconds) {
        previousDrawX=x;drawPositionKnown=true;
        x += SPEED * seconds;if(maximumX>0){x=Math.min(x,maximumX);}
    }
}

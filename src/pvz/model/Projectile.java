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
    private int direction=1;
    public int getDirection(){return direction<0?-1:1;}
    public boolean isSplitPea(){return sourceType==PlantType.SPLIT_PEA;}
    public static Projectile fromScaredy(ScaredyShroom plant){Projectile p=new Projectile(plant.getRow(),plant.getX());p.sourceType=PlantType.SCAREDY_SHROOM;p.sourceX=plant.getX();p.poseTime=plant.getAnimationTime();p.actionAge=plant.getActionAge();return p;}
    public static Projectile fromSplit(SplitPea plant,boolean rear){Projectile p=new Projectile(plant.getRow(),plant.getX());p.direction=rear?-1:1;p.sourceType=PlantType.SPLIT_PEA;p.sourceX=plant.getX();p.poseTime=plant.getAnimationTime();p.actionAge=rear?plant.getRearAge():plant.getFrontAge();p.splitBurst=rear && plant.isRearBurst();return p;}
    private boolean splitBurst;
    boolean isSplitBurst(){return splitBurst;}
    private boolean roofLine;
    private double roofY;
    void setRoofY(double y){roofLine=true;roofY=y;}
    public boolean hasRoofLine(){return roofLine;}
    public double getRoofY(){return roofY;}
    public boolean isPuff(){return sourceType==PlantType.PUFF_SHROOM || sourceType==PlantType.SEA_SHROOM || sourceType==PlantType.SCAREDY_SHROOM;}
    public boolean isExpired(){return maximumX>0 && x>=maximumX;}
    public static Projectile fromPuff(PuffShroom plant){Projectile p=new Projectile(plant.getRow(),plant.getX()+ActorGeometry.puffLaunch().x());p.sourceType=PlantType.PUFF_SHROOM;p.sourceX=plant.getX();p.maximumX=plant.getX()+PuffShroom.RANGE;return p;}
    public static Projectile fromSeaShroom(SeaShroom plant){Projectile p=new Projectile(plant.getRow(),plant.getX()+ActorGeometry.sporeLaunch(PlantType.SEA_SHROOM).x());p.sourceType=PlantType.SEA_SHROOM;p.sourceX=plant.getX();p.maximumX=plant.getX()+PuffShroom.RANGE;return p;}
    private boolean fromPlant;
    private boolean ice;
    private boolean fire;
    private boolean highSpike;
    // 穿透尖刺要记住已命中的实体；存档一起保存，读档后也不能重复扎同一只。
    private java.util.HashSet<Zombie> piercedTargets;
    boolean hasPierced(Zombie zombie){return piercedTargets!=null && piercedTargets.contains(zombie);}
    void rememberPierced(Zombie zombie){if(piercedTargets==null){piercedTargets=new java.util.HashSet<>();}piercedTargets.add(zombie);}
    private double threeStartY,threeEndY,threeOriginX;
    public boolean isThreepeater(){return sourceType==PlantType.THREEPEATER;}
    public double threepeaterY(){
        // 原版侧弹速度每次更新乘0.97，指数衰减后逐渐进入相邻路线。
        double seconds=Math.max(0,(x-threeOriginX)/SPEED);
        return threeEndY+(threeStartY-threeEndY)*Math.pow(.97,seconds*100);
    }
    public static Projectile fromThreepeater(Threepeater plant,int targetRow,GameModel game){
        ActorGeometry.Offset mouth=ThreepeaterGeometry.muzzle(targetRow-plant.getRow(),plant.getAnimationTime(),plant.getActionAge());
        Projectile shot=new Projectile(targetRow,game.plantVisualX(plant.getType(),plant.getRow(),plant.getCol())+mouth.x()*game.actorWidthScale());
        shot.sourceType=PlantType.THREEPEATER;shot.threeOriginX=shot.x;
        shot.threeStartY=(plant.getRow()+.5)*GameConfig.CELL_HEIGHT+game.plantVisualOffset(plant.getType(),plant.getRow(),plant.getCol())+mouth.y();
        shot.threeEndY=(targetRow+.5)*GameConfig.CELL_HEIGHT+game.plantVisualOffset(PlantType.PEASHOOTER,targetRow,plant.getCol())-8;
        return shot;
    }
    public boolean isCactus(){return sourceType==PlantType.CACTUS;}
    public boolean isHighSpike(){return highSpike;}
    public static Projectile fromCactus(Cactus plant,boolean high){
        Projectile shot=new Projectile(plant.getRow(),plant.getX()+ActorGeometry.cactusLaunch(high).x());
        shot.sourceType=PlantType.CACTUS;shot.highSpike=high;shot.sourceX=plant.getX();return shot;
    }
    private boolean visualLaunchKnown;
    private double visualLaunchY;
    void setVisualLaunch(double x,double y){this.x=x;visualLaunchY=y;visualLaunchKnown=true;}
    public double visualLaunchY(double fallback){return visualLaunchKnown?visualLaunchY:fallback;}
    // 保存最后经过的树桩列。一棵树不能把冰弹在同一帧先融化、再点燃。
    private int lastTorchColumn=-1;
    private PlantType sourceType;
    public PlantType getSourceType(){return sourceType!=null?sourceType:ice?PlantType.SNOW_PEA:PlantType.PEASHOOTER;}
    public boolean isIce() { return ice; }
    public boolean isFire(){return fire;}
    public double getDamage(){return isCactus()?Cactus.DAMAGE:fire?40:DAMAGE;}
    public boolean passTorch(int col){
        if(isCactus() || isPuff() || lastTorchColumn==col || fire){return false;}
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
        double muzzle = isPuff() ? ActorGeometry.sporeLaunch(getSourceType()).x() : ActorGeometry.plantX(getSourceType(), 26);
        // 刚离开嘴部时使用美术坐标，随后平滑接回原来的碰撞轨迹。
        double progress = Math.max(0, Math.min(1, (draw - sourceX - muzzle) / 60));
        return draw + launchDrawOffsetX * (1 - progress);
    }

    public void move(double seconds) {
        previousDrawX=x;drawPositionKnown=true;
        x += getDirection()*SPEED * seconds;if(maximumX>0){x=Math.min(x,maximumX);}
    }
}

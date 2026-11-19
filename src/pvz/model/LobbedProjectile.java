package pvz.model;
/** 发射时计算落点；飞行不追踪目标，目标离开时可打空，存档保留完整飞行进度。 */
public final class LobbedProjectile implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public enum Kind { KERNEL, BUTTER, MELON, WINTER_MELON, CABBAGE }
    private final Kind kind;
    private final int row;
    private final double startX,endX,duration,height;
    private double startHeight,endHeight,startAngle,launchDrawOffsetX;
    private int geometryVersion;
    private final boolean bossTarget;
    private double age;
    public LobbedProjectile(PultPlant plant,Zombie target,Kind kind){
        this(plant,target,kind,plant.getX(),0,0,false);
    }
    LobbedProjectile(PultPlant plant,Zombie target,Kind kind,double sourceX,int plantOffset,double targetOffset,boolean bossTarget){
        this(plant,target,kind,sourceX,plantOffset,targetOffset,bossTarget,1);
    }
    LobbedProjectile(PultPlant plant,Zombie target,Kind kind,double sourceX,int plantOffset,double targetOffset,boolean bossTarget,double widthScale){
        this.kind=kind;row=plant.getRow();ActorGeometry.Offset muzzle=ActorGeometry.launch(kind),head=ActorGeometry.unscaledHead(target);
        this.bossTarget=bossTarget;
        startX=plant.getX()+muzzle.x();startHeight=-muzzle.y()-plantOffset;
        launchDrawOffsetX=sourceX-plant.getX()+muzzle.x()*(widthScale-1);
        endHeight=-(40+head.y()*ActorGeometry.zombieSize(target)*ActorGeometry.ZOMBIE_SCALE+targetOffset);startAngle=ActorGeometry.launchAngle(kind);geometryVersion=1;
        duration=Math.max(.7,Math.min(1.45,(target.getX()-startX)/480));
        endX=Math.max(startX+12,target.getX()+head.x()*ActorGeometry.aimScale(target)*ActorGeometry.ZOMBIE_SCALE-target.getMovementSpeed()*duration);height=Math.min(145,65+(endX-startX)*.12);
    }
    public Kind getKind(){return kind;}
    public int getRow(){return row;}
    public boolean isBossTarget(){return bossTarget;}
    public double getAge(){return age;}
    public double getX(){return startX+(endX-startX)*getProgress();}
    public double getDrawX(){return getX()+launchDrawOffsetX*(1-getProgress());}
    public double getEndX(){return endX;}
    public double getProgress(){return Math.min(1,age/duration);}
    public double getHeight(){double p=getProgress();return (geometryVersion==0?32:startHeight)*(1-p)+4*height*p*(1-p)+(geometryVersion==0?10:endHeight)*p;}
    public double getRotation(){return kind==Kind.KERNEL?0:startAngle-age*3.2;}
    public int getWidth(){return kind==Kind.MELON || kind==Kind.WINTER_MELON?48:kind==Kind.BUTTER?40:kind==Kind.CABBAGE?32:18;}
    public int getSpriteHeight(){return kind==Kind.MELON || kind==Kind.WINTER_MELON?43:kind==Kind.BUTTER?40:kind==Kind.CABBAGE?30:18;}
    public boolean hasLanded(){return age>=duration;}
    public void update(double seconds){age+=seconds;}
}

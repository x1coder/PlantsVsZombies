package pvz.model;
/** 发射时计算落点；飞行不追踪目标，目标离开时可打空，存档保留完整飞行进度。 */
public final class LobbedProjectile implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public enum Kind { KERNEL, BUTTER, MELON, WINTER_MELON }
    private final Kind kind;
    private final int row;
    private final double startX,endX,duration,height;
    private double startHeight,endHeight,startAngle;
    private int geometryVersion;
    private double age;
    public LobbedProjectile(PultPlant plant,Zombie target,Kind kind){
        this(plant,target,kind,0,0);
    }
    LobbedProjectile(PultPlant plant,Zombie target,Kind kind,int plantOffset,double targetOffset){
        this.kind=kind;row=plant.getRow();ActorGeometry.Offset muzzle=ActorGeometry.launch(kind),head=ActorGeometry.head(target);
        startX=plant.getX()+muzzle.x();startHeight=-muzzle.y()-plantOffset;
        endHeight=-(40+head.y()*ActorGeometry.ZOMBIE_SCALE+targetOffset);startAngle=ActorGeometry.launchAngle(kind);geometryVersion=1;
        duration=Math.max(.7,Math.min(1.45,(target.getX()-startX)/480));
        endX=Math.max(startX+12,target.getX()+head.x()*ActorGeometry.ZOMBIE_SCALE-target.getMovementSpeed()*duration);height=Math.min(145,65+(endX-startX)*.12);
    }
    public Kind getKind(){return kind;}
    public int getRow(){return row;}
    public double getAge(){return age;}
    public double getX(){return startX+(endX-startX)*getProgress();}
    public double getEndX(){return endX;}
    public double getProgress(){return Math.min(1,age/duration);}
    public double getHeight(){double p=getProgress();return (geometryVersion==0?32:startHeight)*(1-p)+4*height*p*(1-p)+(geometryVersion==0?10:endHeight)*p;}
    public double getRotation(){return kind==Kind.KERNEL?0:startAngle-age*3.2;}
    public int getWidth(){return kind==Kind.MELON || kind==Kind.WINTER_MELON?48:kind==Kind.BUTTER?40:18;}
    public int getSpriteHeight(){return kind==Kind.MELON || kind==Kind.WINTER_MELON?43:kind==Kind.BUTTER?40:18;}
    public boolean hasLanded(){return age>=duration;}
    public void update(double seconds){age+=seconds;}
}

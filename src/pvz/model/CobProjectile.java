package pvz.model;
/** 玉米炮弹先升出画面，再从目标上方落下；飞行状态可随中途存档保存。 */
public final class CobProjectile implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public static final double FLIGHT_SECONDS=2.0;
    public static final double DAMAGE=2700;
    private final double startX,startY,targetX,targetY;
    private int geometryVersion;
    private double width,height,launchAngle;
    private double age;
    public CobProjectile(CobCannon source,double x,double y){this(source,x,y,source.getX(),0);}
    CobProjectile(CobCannon source,double x,double y,double sourceX,int plantVisualOffset){
        this(source,x,y,sourceX,plantVisualOffset,1);
    }
    CobProjectile(CobCannon source,double x,double y,double sourceX,int plantVisualOffset,double widthScale){
        this(source,x,y,sourceX,plantVisualOffset,widthScale,false);
    }
    CobProjectile(CobCannon source,double x,double y,double sourceX,int plantVisualOffset,double widthScale,boolean roof){
        ActorGeometry.Offset muzzle=ActorGeometry.cobLaunch();
        startX=sourceX+GameConfig.CELL_WIDTH*.5+muzzle.x()*(roof?GameConfig.CELL_WIDTH/(double)PlantPlacement.ROOF_CELL_WIDTH:widthScale);
        startY=roof?PlantPlacement.roofWorldY(startX,PlantPlacement.roofPottedPlantY(PlantType.COB_CANNON,source.getRow(),source.getCol())+muzzle.y())
                :(source.getRow()+.5)*GameConfig.CELL_HEIGHT+muzzle.y()+plantVisualOffset;
        targetX=x;targetY=y;width=ActorGeometry.cobWidth();height=ActorGeometry.cobHeight();launchAngle=ActorGeometry.cobAngle();geometryVersion=1;
    }
    public boolean usesLegacyGeometry(){return geometryVersion==0;}
    public double getAge(){return age;}
    public double getTargetX(){return targetX;}
    public double getTargetY(){return targetY;}
    public boolean isVisible(){return age<.45 || age>=1.30;}
    private double riseAge(){return geometryVersion==0?age:Math.max(0,age-.02);}
    public double getX(){return age<.45?startX+(geometryVersion==0?0:Math.cos(launchAngle)*1100*riseAge()):targetX;}
    public double getY(){return age<.45?startY+(geometryVersion==0?-1100:Math.sin(launchAngle)*1100)*riseAge():-300+(targetY+300)*Math.min(1,(age-1.30)/.70);}
    public double getWidth(){return geometryVersion==0?124:width;}
    public double getHeight(){return geometryVersion==0?54:height;}
    public double getAngle(){return isRising()?(geometryVersion==0?-Math.PI/2:launchAngle):Math.PI/2;}
    public boolean isRising(){return age<.45;}
    public boolean hasLanded(){return age>=FLIGHT_SECONDS;}
    public void update(double seconds){age+=seconds;}
}

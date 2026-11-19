package pvz.model;
/** 篮球朝发射时的植物格抛物线飞行；可被伞挡开，目标被铲后不会追着其他格走。 */
public final class BasketballProjectile implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    public static final double DAMAGE=75,FLIGHT_SECONDS=1.2;
    private final int row,col;
    private final double startX,startY,endX,endY;
    private double age,reflectedAge;
    private boolean reflected,finished;
    public BasketballProjectile(CatapultZombie source,Plant target,GameModel game){
        row=source.getRow();col=target==null?Math.max(0,(int)((source.getX()-300)/GameConfig.CELL_WIDTH)):target.getCol();
        var muzzle=ActorGeometry.catapultLaunch();
        boolean roof=game.getColumnChallenge()!=null;
        double scale=(roof?ActorGeometry.ROOF_ZOMBIE_SCALE:ActorGeometry.ZOMBIE_SCALE)*ActorGeometry.zombieSize(source);
        PlantType targetType=target==null?PlantType.PEASHOOTER:target.getType();
        endX=game.plantVisualX(targetType,col)+(targetType==PlantType.COB_CANNON?GameConfig.CELL_WIDTH/2.0:0);
        double rowCenter=(row+.5)*GameConfig.CELL_HEIGHT;
        if(roof){
            // 发射点按投篮车骨骼定位，落点贴着目标花盆，两端分别取各自的屋面高度。
            double sourceX=PlantPlacement.roofX(source.getX());
            startX=PlantPlacement.roofWorldX(sourceX+muzzle.x()*scale);
            startY=PlantPlacement.roofGroundY(row,sourceX)+muzzle.y()*scale;
            endY=PlantPlacement.roofPottedPlantY(targetType,row,col)-4;
        }else{
            startX=source.getX()+muzzle.x()*scale*game.actorWidthScale();
            startY=game.zombieVisualBaseline(row)+muzzle.y()*scale;
            endY=rowCenter+game.plantVisualOffset(targetType,row,col)-4;
        }
    }
    public int getRow(){return row;}public int getCol(){return col;}
    public double getAge(){return age;}
    public double getRotation(){return (age+reflectedAge)*7;}
    public boolean isReflected(){return reflected;}
    public boolean isFinished(){return finished;}
    private double progress(){return Math.min(1,age/FLIGHT_SECONDS);}
    public double getX(){double p=progress();return startX+(endX-startX)*p+(reflected?reflectedAge*210:0);}
    public double getY(){double p=progress();return startY+(endY-startY)*p-4*155*p*(1-p)+(reflected?-260*reflectedAge+110*reflectedAge*reflectedAge:0);}
    public void update(double seconds,GameModel game){
        if(reflected){reflectedAge+=seconds;if(reflectedAge>=.7){finished=true;}return;}
        age+=seconds;
        // 接近落点时先让保护伞拦截；篮球已被挡开就不再造成伤害。
        if(progress()>=.86){UmbrellaLeaf leaf=game.findUmbrella(row,col);if(leaf!=null){leaf.reflect(game);reflected=true;return;}}
        if(age>=FLIGHT_SECONDS){
            Plant target=game.catapultPlantAt(row,col);
            if(target!=null && game.getState()==GameState.RUNNING){target.takeDamage(DAMAGE);}
            game.recordEvent(GameEvent.BASKETBALL_HIT);
            finished=true;
        }
    }
}

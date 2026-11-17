package pvz.model;

/** 卷心菜从空中越过前排掩护，落点对单个目标造成伤害。 */
public final class CabbagePult extends PultPlant {
    private static final long serialVersionUID=1L;
    public static final int COST=100,DAMAGE=40;
    public static final double COOLDOWN=7.5;
    public CabbagePult(int row,int col){super(row,col);}
    @Override public PlantType getType(){return PlantType.CABBAGE_PULT;}
    @Override public String getName(){return getType().getName();}
    @Override protected LobbedProjectile.Kind chooseShot(GameModel game){return LobbedProjectile.Kind.CABBAGE;}
}

package pvz.model;
/** 西瓜80直接伤害、邻近三行26溅射；抛物线可以越过铁门。 */
public final class MelonPult extends PultPlant {
    private static final long serialVersionUID=1L;
    public static final int COST=300;
    public static final double COOLDOWN=7.5;
    public MelonPult(int row,int col){super(row,col);}
    @Override public String getName(){return "西瓜投手";}
    @Override public PlantType getType(){return PlantType.MELON_PULT;}
    @Override protected LobbedProjectile.Kind chooseShot(GameModel game){return LobbedProjectile.Kind.MELON;}
}

package pvz.model;
/** 西瓜投手的紫卡升级：保持80/26伤害，直击与溅射均使可受寒的本体减速。 */
public final class WinterMelon extends PultPlant {
    private static final long serialVersionUID=1L;
    public static final int COST=200;
    public static final double COOLDOWN=50;
    public WinterMelon(int row,int col){super(row,col);}
    @Override public String getName(){return "冰西瓜";}
    @Override public PlantType getType(){return PlantType.WINTER_MELON;}
    @Override protected LobbedProjectile.Kind chooseShot(GameModel game){return LobbedProjectile.Kind.WINTER_MELON;}
}

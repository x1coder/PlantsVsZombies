package pvz.model;
/** 玉米粒20伤害，1/4概率为40伤害的黄油；黄油效果由命中目标决定。 */
public final class KernelPult extends PultPlant {
    private static final long serialVersionUID=1L;
    public static final int COST=100;
    public static final double COOLDOWN=7.5;
    public KernelPult(int row,int col){super(row,col);}
    @Override public String getName(){return "玉米投手";}
    @Override public PlantType getType(){return PlantType.KERNEL_PULT;}
    @Override protected LobbedProjectile.Kind chooseShot(GameModel game){return game.rollButter()?LobbedProjectile.Kind.BUTTER:LobbedProjectile.Kind.KERNEL;}
}

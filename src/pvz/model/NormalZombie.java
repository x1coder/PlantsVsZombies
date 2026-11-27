package pvz.model;

/** 普通僵尸：100生命，平均13像素/秒；半血进入原版断左臂状态。 */
public final class NormalZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = 100;
    public static final double SPEED = 13;
    public static final int BITE_DAMAGE = 30;

    public NormalZombie(int row, double x) {
        this(row,x,HEALTH);
    }
    /** 纸板解谜采用原版270生命；其他关卡继续使用既有简化生命。 */
    NormalZombie(int row,double x,double health){super(row,x,health,SPEED,BITE_DAMAGE);}

    @Override
    public String getName() { return isArmLost() ? "断臂僵尸" : "普通僵尸"; }
}

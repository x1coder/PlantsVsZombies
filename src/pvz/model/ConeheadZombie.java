package pvz.model;

/** 独立的140护甲先承伤，破甲后按完整的普通僵尸本体继续行动。 */
public final class ConeheadZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = NormalZombie.HEALTH;
    public static final double ARMOR = 140;
    public static final double SPEED = NormalZombie.SPEED;
    private double armor = ARMOR;
    private boolean coneDropShown;

    public ConeheadZombie(int row, double x) { super(row, x, HEALTH, SPEED, NormalZombie.BITE_DAMAGE); }
    @Override public String getName() { return hasCone() ? "路障僵尸" : isArmLost() ? "断臂僵尸" : "普通僵尸"; }
    public boolean hasCone() { return armor > 0; }
    public double getArmor() { return armor; }
    /** 0完整、1受损折弯、2重度破损、3脱落；直接切换原版三张路障图。 */
    public int getConeStage() {
        if (armor <= 0) { return 3; }
        return armor > ARMOR * 2 / 3 ? 0 : armor > ARMOR / 3 ? 1 : 2;
    }

    @Override public void takeDamage(double damage) {
        if (damage < 0) { throw new IllegalArgumentException("伤害不能为负数"); }
        double absorbed = Math.min(armor, damage);
        armor -= absorbed;
        super.takeDamage(damage - absorbed); // 一次伤害超过剩余护甲时，余量才伤及本体。
    }

    public boolean consumeConeDrop() {
        if (!hasCone() && !coneDropShown) { coneDropShown = true; return true; }
        return false;
    }
    @Override void hitByBowlingNut(){
        if(hasCone()){armor=Math.max(0,armor-900);}
        else{super.hitByBowlingNut();}
    }
}

package pvz.model;

/** 铁桶先承受1100伤害，再扣270本体；护甲破损不减少本体生命。 */
public final class BucketheadZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double ARMOR = 1100, HEALTH = 270;
    private double armor = ARMOR;
    private boolean bucketDropped;

    public BucketheadZombie(int row, double x) {
        super(row, x, HEALTH, NormalZombie.SPEED, NormalZombie.BITE_DAMAGE);
    }
    @Override public String getName() { return armor > 0 ? "铁桶僵尸" : "普通僵尸"; }
    public double getArmor() { return armor; }
    void stripBucket() { armor=0;bucketDropped=true; }

    /** 累计承受350、700伤害换受损图；1100伤害后铁桶脱落。 */
    public int getBucketStage() { return armor <= 0 ? 3 : armor > 750 ? 0 : armor > 400 ? 1 : 2; }
    @Override public boolean isArmLost() { return getHealth() <= 180; }

    public boolean consumeBucketDrop() {
        if (armor <= 0 && !bucketDropped) { bucketDropped = true;return true; }
        return false;
    }
    @Override void hitByBowlingNut(){
        if(armor>0){armor=Math.max(0,armor-900);}
        else{super.hitByBowlingNut();}
    }

    /** 多态：调用者只调用takeDamage，不用自行区分铁桶和普通僵尸。 */
    @Override public void takeDamage(double damage) {
        if (damage < 0) { throw new IllegalArgumentException("伤害不能为负数"); }
        double absorbed = Math.min(armor, damage);
        armor -= absorbed;
        // 打破桶的这一击若有剩余伤害，立即扣到身体，不丢失伤害。
        super.takeDamage(damage - absorbed);
    }
}

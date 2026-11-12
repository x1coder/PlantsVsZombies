package pvz.model;

/** 铁门挡正面豌豆，也隔绝冰豌豆减速；门毁掉后恢复普通僵尸行动。 */
public final class ScreenDoorZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double SHIELD = 1100, HEALTH = 270;
    private double shield = SHIELD;
    private boolean dropped;
    public ScreenDoorZombie(int row, double x) { super(row,x,HEALTH,NormalZombie.SPEED,NormalZombie.BITE_DAMAGE); }
    @Override public String getName() { return shield > 0 ? "铁门僵尸" : "普通僵尸"; }
    public double getShield() { return shield; }
    @Override public void hitByFumes(double damage){super.takeDamage(damage);}
    @Override public void hitByLobbed(double damage,boolean splash){if(splash){shield=Math.max(0,shield-damage);}super.takeDamage(damage);}
    @Override public boolean isFireResistant(){return shield>0;}
    @Override public void hitByFireball(double damage){
        boolean blocked=shield>0;takeDamage(damage);if(!blocked){removeChill();}
    }
    public int getDoorStage() { return shield<=0 ? 3 : shield<SHIELD/3 ? 2 : shield<SHIELD*2/3 ? 1 : 0; }
    @Override public boolean isArmLost() { return getHealth()<=180; }
    @Override public void takeDamage(double damage) {
        if(damage<0){throw new IllegalArgumentException("伤害不能为负数");}
        double absorbed=Math.min(shield,damage);shield-=absorbed;super.takeDamage(damage-absorbed);
    }
    @Override public boolean hitByProjectile(double damage, boolean ice) {
        // 最后一击若只打碎门，不减速；有溢出伤害实际打到身体才施加寒冷。
        boolean bodyHit = damage > shield;
        takeDamage(damage);
        return ice && bodyHit && isAlive() && applyChill();
    }
    public boolean consumeDoorDrop() {
        if(shield<=0 && !dropped){dropped=true;return true;}return false;
    }
}

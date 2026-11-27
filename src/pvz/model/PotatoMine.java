package pvz.model;

/** 埋伏→冒出→待命→接触爆炸；没准备好时仍然会被吃掉。 */
public final class PotatoMine extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST = 25;
    public static final double COOLDOWN = 30, HEALTH = 100, ARM_SECONDS = 14, RISE_SECONDS = 1;
    public static final double DAMAGE = 2700, BLAST_RADIUS = 60;
    private double age;
    private boolean exploded, rising;
    private double blinkInterval = 1;
    private double lampTime;
    public boolean isLampLit() { return isArmed() && lampTime < .12; }
    public PotatoMine(int row, int col) { super(row, col, HEALTH); }
    @Override public String getName() { return "土豆地雷"; }
    @Override public PlantType getType() { return PlantType.POTATO_MINE; }
    public double getAge() { return age; }
    public boolean isArmed() { return age >= ARM_SECONDS; }
    public boolean hasExploded() { return exploded; }
    @Override public boolean onDriveOver(GameModel game){
        if(!isArmed()){return false;}
        if(!exploded){exploded=true;game.explode(this);takeDamage(getHealth());}return true;
    }
    public double getRiseProgress() { return Math.max(0, Math.min(1, (age - ARM_SECONDS + RISE_SECONDS) / RISE_SECONDS)); }
    @Override public void updateAmbient(double seconds, GameModel game) { update(seconds, game); }
    @Override public void update(double seconds, GameModel game) {
        age += seconds;
        if (!rising && age >= ARM_SECONDS - RISE_SECONDS) { rising = true;game.recordEvent(GameEvent.MINE_ARM); }
        if (!isArmed() || exploded) { return; }
        double nearest=game.getZombies().stream().filter(z->z.isAlive() && z.getRow()==getRow())
                .mapToDouble(z->Math.abs(z.getX()-getX())).min().orElse(200);
        blinkInterval=.3+.7*Math.max(0,Math.min(1,(nearest-50)/150));
        lampTime=(lampTime+seconds)%blinkInterval;
        for (Zombie zombie : game.getZombies()) {
            // 仍持杆的僵尸会先起跳；已经在空中的僵尸不能踩响地雷。
            if (zombie.isAlive() && zombie.getRow() == getRow() && !zombie.isAirborne()
                    && !(zombie instanceof PoleVaultingZombie pole && (pole.hasPole() || pole.isJumping()))
                    && Math.abs(zombie.getX() - getX()) <= 50) {
                exploded = true;game.explode(this);takeDamage(getHealth());break;
            }
        }
    }
}

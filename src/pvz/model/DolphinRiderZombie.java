package pvz.model;

/** 抱海豚入场、跃入泳池、快速骑行；只越过一株植物，遇高坚果撞回。 */
public final class DolphinRiderZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = 500, CARRY_SPEED = 45, RIDE_SPEED = 65, SWIM_SPEED = 15;
    public static final double ENTRY_SECONDS = 1.6, JUMP_SECONDS = 1.4;
    public enum State { CARRYING, ENTERING, RIDING, JUMPING, SWIMMING, WALKING }
    private State state = State.CARRYING;
    private double age, jumpStartX, jumpEndX;
    private int jumpCol = -1;
    private boolean blocked, splash;

    public DolphinRiderZombie(int row, double x) { super(row, x, HEALTH, CARRY_SPEED, NormalZombie.BITE_DAMAGE); }
    @Override public String getName() { return "海豚骑士僵尸"; }
    public State getDolphinState() { return state; }
    public double getStateAge() { return age; }
    public boolean hasDolphin() { return state != State.SWIMMING && state != State.WALKING; }
    public boolean wasBlocked() { return blocked; }
    @Override public boolean isArmLost() { return !hasDolphin() && getHealth() <= 180; }
    @Override public boolean canClimbLadders() { return !hasDolphin(); }
    @Override public boolean isAirborne() {
        return state == State.ENTERING && age / ENTRY_SECONDS > .18 && age / ENTRY_SECONDS < .6
                || state == State.JUMPING && age / JUMP_SECONDS > .06 && age / JUMP_SECONDS < .76;
    }
    @Override public double getSpeed() {
        return state == State.RIDING ? RIDE_SPEED : state == State.SWIMMING ? SWIM_SPEED : CARRY_SPEED;
    }
    public String getPoseAction() {
        return switch (state) {
            case CARRYING -> "walkdolphin";
            case ENTERING -> "jumpinpool";
            case RIDING -> "ride";
            case JUMPING -> "dolphinjump";
            case SWIMMING -> isEating() ? "eat" : "swim";
            case WALKING -> isEating() ? "eat" : "walk";
        };
    }
    public double getPosePhase() {
        return state == State.ENTERING ? Math.min(.999999, age / ENTRY_SECONDS)
                : state == State.JUMPING ? Math.min(.999999, age / JUMP_SECONDS)
                : state == State.RIDING ? age / 1.5
                : state == State.SWIMMING && !isEating() ? getSwimPhase() : getAnimationPhase();
    }
    @Override public void update(double seconds, GameModel game) {
        if (state == State.CARRYING) {
            if (game.isWaterRow(getRow()) && getX() >= GameConfig.POOL_EXIT_X && getX() <= GameConfig.POOL_ENTRY_X + 22) {
                stopEating(); state = State.ENTERING; age = 0; splash = false;
            } else { walkWithoutBiting(advanceChill(seconds)); }
            return;
        }
        if (state == State.SWIMMING || state == State.WALKING) {
            if (state == State.SWIMMING && getX() < GameConfig.POOL_EXIT_X) { state = State.WALKING; }
            super.update(seconds, game);
            return;
        }
        seconds = advanceChill(seconds);
        age += seconds;
        if (state == State.ENTERING) {
            if (!splash && age >= ENTRY_SECONDS * .56) { splash = true; game.recordEvent(GameEvent.ZOMBIE_SPLASH); }
            if (age >= ENTRY_SECONDS) { state = State.RIDING; age = 0; }
        } else if (state == State.RIDING) {
            if (getX() <= GameConfig.POOL_EXIT_X) { state = State.CARRYING; return; }
            Plant target = game.findBlockingPlant(this, getX() - RIDE_SPEED * seconds);
            if (target != null) {
                stopEating(); state = State.JUMPING; age = 0; splash = false; blocked = false;
                jumpCol = target.getCol(); jumpStartX = getX(); jumpEndX = target.getContactX() - 56;
                if(game.isVaultBlocked(getRow(),jumpCol)){jumpEndX=jumpStartX;}
                game.recordEvent(GameEvent.DOLPHIN_JUMP);
                game.recordEvent(GameEvent.PLANT_WATER);
            } else { setX(getX() - RIDE_SPEED * seconds); }
        } else if (state == State.JUMPING) {
            double progress = age / JUMP_SECONDS;
            // 起跳后仍检查高坚果，临时补种也能挡住；海豚不能带着僵尸穿过它。
            if (!blocked && progress >= .3 && game.isVaultBlocked(getRow(), jumpCol)) {
                blocked = true; jumpEndX = Math.min(jumpStartX, (jumpCol + .5) * GameConfig.CELL_WIDTH + getAttackReach());
                game.recordEvent(GameEvent.VAULT_BLOCK);
            }
            double travel = Math.min(1, progress / .76);
            setX(jumpStartX + (jumpEndX - jumpStartX) * travel);
            if (!splash && progress >= .76) { splash = true; game.recordEvent(GameEvent.ZOMBIE_SPLASH); }
            if (progress >= 1) { state = State.SWIMMING; age = 0; }
        }
    }
}

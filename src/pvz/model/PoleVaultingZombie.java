package pvz.model;

/** 只越过第一株植物一次。跳跃期间不啃食，落地丢杆后以普通速度行走。 */
public final class PoleVaultingZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double HEALTH = 500, RUN_SPEED = 26, WALK_SPEED = 13, JUMP_SECONDS = 1.25;
    private boolean pole = true, jumping;
    private double jumpTime, jumpStartX, jumpEndX;
    private int jumpCol = -1;
    private boolean blocked;
    public PoleVaultingZombie(int row, double x) { super(row, x, HEALTH, RUN_SPEED, NormalZombie.BITE_DAMAGE); }
    @Override public String getName() { return "撑杆跳僵尸"; }
    public boolean hasPole() { return pole; }
    public boolean isJumping() { return jumping; }
    public double getJumpProgress() { return Math.min(1, jumpTime / JUMP_SECONDS); }
    @Override public boolean isAirborne() { return jumping && getJumpProgress() > .16 && getJumpProgress() < .88; }
    @Override public double getSpeed() { return pole ? RUN_SPEED : WALK_SPEED; }
    boolean beginBowlingVault(){
        if(!pole || jumping){return false;}
        // 保龄球在滚动，撑杆跳在原处腾空让它从脚下通过。
        beginVault(getX(),-1);
        return true;
    }
    void advanceBowling(double seconds){
        if(jumping){jumpTime+=seconds;moveVault();}
        else{walkWithoutBiting(seconds);}
    }
    private void beginVault(double end,int col){
        jumping=true;pole=false;jumpTime=0;jumpStartX=getX();jumpEndX=end;jumpCol=col;blocked=false;
    }
    private void moveVault(){
        double progress=getJumpProgress();
        setX(jumpStartX+(jumpEndX-jumpStartX)*progress);
        if(progress>=1){jumping=false;}
    }
    @Override public void update(double seconds, GameModel game) {
        if(!jumping && game.tryZombieCombat(this,seconds,true)){return;}
        if (jumping) {
            seconds = advanceChill(seconds);
            jumpTime += seconds;
            double progress = getJumpProgress();
            if(!blocked && progress>=.3 && game.isVaultBlocked(getRow(),jumpCol)){
                blocked=true;
                jumpEndX=Math.min(jumpStartX,(jumpCol+.5)*GameConfig.CELL_WIDTH+getAttackReach());
                game.recordEvent(GameEvent.VAULT_BLOCK);
            }
            // 横向运动只由模型决定，画面使用同一进度，不能把角色一帧传送到植物背后。
            moveVault();
            return;
        }
        if (pole) {
            Plant target = game.findBlockingPlant(this, getX() - getSpeed() * seconds);
            if (target != null) {
                beginVault(target.getContactX()-53,target.getCol());
                if(game.isVaultBlocked(getRow(),jumpCol)){jumpEndX=jumpStartX;}
                game.recordEvent(GameEvent.POLE_VAULT);return;
            }
        }
        super.update(seconds, game);
    }
}

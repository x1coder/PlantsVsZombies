package pvz.model;

/** 梯子既是正面盾牌又是一次性工具；使用后减速，给后来者留下可翻越的通道。 */
public final class LadderZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=500,SHIELD=500,CARRY_SPEED=38,WALK_SPEED=13;
    // 原骨骼摆梯段时长，和离线导出的24fps动作同步。
    public static final double PLACE_SECONDS=.5;
    private double shield=SHIELD,placementAge;
    private Plant placementTarget;
    private boolean used,dropShown;
    public LadderZombie(int row,double x){super(row,x,HEALTH,CARRY_SPEED,NormalZombie.BITE_DAMAGE);}
    @Override public String getName(){return "扶梯僵尸";}
    public double getShield(){return shield;}
    public boolean hasLadder(){return shield>0 && !used;}
    void stripLadder(){shield=0;dropShown=true;placementTarget=null;}
    public boolean isPlacingLadder(){return placementTarget!=null;}
    @Override public boolean canClimbLadders(){return !isPlacingLadder() && super.canClimbLadders();}
    public double getPlacementProgress(){return Math.min(1,placementAge/PLACE_SECONDS);}
    public int getLadderStage(){return shield<=0?3:shield<SHIELD/3?2:shield<SHIELD*2/3?1:0;}
    public String getPoseAction(){return isPlacingLadder() && hasLadder()?"placeladder":hasLadder()?isEating()?"laddereat":"ladderwalk":isEating()?"eat":"walk";}
    public double getPosePhase(){return isPlacingLadder()?Math.min(.999999,getPlacementProgress()):getAnimationPhase();}
    @Override public double getSpeed(){return hasLadder()?CARRY_SPEED:WALK_SPEED;}
    @Override protected String movementProfile(){return hasLadder()?"ladder-carry":"ladder-walk";}
    @Override public boolean isArmLost(){return getHealth()<HEALTH*2/3;}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负数");}
        double blocked=Math.min(shield,damage);shield-=blocked;super.takeDamage(damage-blocked);
    }
    @Override public boolean hitByProjectile(double damage,boolean ice){boolean body=damage>shield;takeDamage(damage);return ice && body && isAlive() && applyChill();}
    @Override public void hitByFumes(double damage){super.takeDamage(damage);}
    @Override public void hitByLobbed(double damage,boolean splash){if(splash){shield=Math.max(0,shield-damage);}super.takeDamage(damage);}
    @Override public boolean isFireResistant(){return hasLadder();}
    @Override public void hitByFireball(double damage){boolean blocked=hasLadder();takeDamage(damage);if(!blocked){removeChill();}}
    public boolean consumeLadderDrop(){if(!used && !dropShown && (shield<=0 || !isAlive())){dropShown=true;return true;}return false;}
    @Override public void update(double seconds,GameModel game){
        if(placementTarget!=null){
            seconds=advanceChill(seconds);stopEating();
            if(!hasLadder() || !placementTarget.isAlive() || !game.isLadderSupport(placementTarget) || game.getLadderAt(getRow(),placementTarget.getCol())!=null){placementTarget=null;placementAge=0;return;}
            placementAge+=seconds;
            if(placementAge>=PLACE_SECONDS){
                if(game.placeLadder(placementTarget)){shield=0;used=true;}
                placementTarget=null;placementAge=0;
            }return;
        }
        if(hasLadder()){
            Plant target=game.findBlockingPlant(this,probeWalkingX(seconds));
            if(target!=null && (target instanceof WallNut || target instanceof TallNut || target instanceof Pumpkin) && game.getLadderAt(getRow(),target.getCol())==null){placementTarget=target;placementAge=0;stopEating();return;}
        }
        super.update(seconds,game);
    }
}

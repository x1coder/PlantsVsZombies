package pvz.model;

import java.util.List;

/** 四人雪橇队共用领队的雪橇状态；下车后每名成员独立移动、受伤和啃食。 */
public final class BobsledZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=270,SLED_HEALTH=300,PUSH_SECONDS=5,BOARD_SECONDS=24.0/20,CRASH_SECONDS=1.5;
    public enum State { PUSHING,BOARDING,RIDING,CRASHING,WALKING }
    private BobsledZombie leader;
    private BobsledZombie[] riders;
    private final int seat;
    private State sledState=State.PUSHING;
    private double sledHealth=SLED_HEALTH,sledAge,crashX;
    private boolean destroyed;
    private boolean destroyedSeated;
    public boolean wasDestroyedSeated(){return getLeader().destroyedSeated;}
    public BobsledZombie(int row,double x){
        super(row,x,HEALTH,13,NormalZombie.BITE_DAMAGE);seat=0;setWalkingPhase(Math.abs(x)*.013%1);
        riders=new BobsledZombie[]{new BobsledZombie(row,x+46,this,1),new BobsledZombie(row,x+92,this,2),new BobsledZombie(row,x+138,this,3)};
    }
    private BobsledZombie(int row,double x,BobsledZombie leader,int seat){super(row,x,HEALTH,13,NormalZombie.BITE_DAMAGE);this.leader=leader;this.seat=seat;setWalkingPhase((Math.abs(x)*.013+seat*.237)%1);}
    @Override public String getName(){return "雪橇车僵尸";}
    @Override protected String movementProfile(){return "bobsled";}
    public int getSeat(){return seat;}
    public BobsledZombie getLeader(){return leader==null?this:leader;}
    public List<BobsledZombie> getRiders(){return seat==0?List.of(riders):List.of();}
    public State getSledState(){return getLeader().sledState;}
    public double getSledHealth(){return getLeader().sledHealth;}
    public double getSledAge(){return getLeader().sledAge;}
    public double getCrashX(){return getLeader().crashX;}
    public boolean hasSled(){return getSledState()!=State.WALKING && getSledState()!=State.CRASHING;}
    public boolean isSledDestroyed(){return getLeader().destroyed;}
    public int getSledDamageStage(){double hp=getSledHealth();return hp>SLED_HEALTH*2/3?0:hp>SLED_HEALTH/3?1:2;}
    @Override public double getSpeed(){return hasSled()?60:13;}
    @Override public boolean isArmLost(){return !hasSled() && getHealth()<=180;}
    @Override public boolean canBeButtered(){return !hasSled();}
    @Override public boolean canBeDevoured(){return !hasSled();}
    @Override public double getProjectileRadius(){return seat==0 && hasSled()?48:Zombie.RADIUS;}
    @Override public boolean hitByProjectile(double damage,boolean ice){
        boolean blocked=hasSled();takeDamage(damage);return !blocked && ice && isAlive() && applyChill();
    }
    @Override public boolean chillFromAbove(){return !hasSled() && super.chillFromAbove();}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负");}
        BobsledZombie root=getLeader();
        if(hasSled()){
            double absorbed=Math.min(root.sledHealth,damage);root.sledHealth-=absorbed;damage-=absorbed;
            if(root.sledHealth<=0){root.crash();}
        }
        super.takeDamage(damage);
    }
    /** 爆炸、碾压是整辆车的效果：同一队不会留下三只悬浮的乘员。 */
    private void destroyTeam(int cause){
        BobsledZombie root=getLeader();root.destroyedSeated=root.sledState==State.BOARDING || root.sledState==State.RIDING;root.destroyed=true;root.sledHealth=0;
        root.sledState=State.WALKING;root.sledAge=0;root.finishBody(cause);for(BobsledZombie z:root.riders){z.finishBody(cause);}
    }
    private void finishBody(int cause){if(cause==0){super.burn(Double.MAX_VALUE);}else if(cause==1){super.mowDown();}else{super.hitByMine(Double.MAX_VALUE);}}
    @Override public void burn(double damage){if(hasSled() && damage>=SLED_HEALTH+HEALTH){destroyTeam(0);}else{super.burn(damage);}}
    @Override public void mowDown(){if(hasSled()){destroyTeam(1);}else{super.mowDown();}}
    @Override public void hitByMine(double damage){if(hasSled() && damage>=SLED_HEALTH+HEALTH){destroyTeam(2);}else{super.hitByMine(damage);}}
    private void crash(){
        BobsledZombie root=getLeader();if(root.sledState==State.CRASHING || root.sledState==State.WALKING){return;}
        root.crashX=root.getX();root.sledState=State.CRASHING;root.sledAge=0;root.sledHealth=0;
    }
    @Override public void update(double seconds,GameModel game){
        BobsledZombie root=getLeader();
        if(seat!=0){
            if(!root.isAlive() && root.sledState==State.CRASHING && root.getRiders().stream().filter(Zombie::isAlive).findFirst().orElse(null)==this){root.sledAge+=seconds;if(root.sledAge>=CRASH_SECONDS){root.sledState=State.WALKING;}}
            if(getSledState()==State.WALKING){super.update(seconds,game);}else{setX(root.getX()+seat*46);}return;
        }
        if(sledState==State.WALKING){super.update(seconds,game);return;}
        stopEating();sledAge+=seconds;
        if(sledState==State.CRASHING){if(sledAge>=CRASH_SECONDS){sledState=State.WALKING;sledAge=0;}return;}
        // 冰面保持至少5秒；雪橇不会铺出新的冰道。冰面末端逐渐损坏雪橇。
        game.keepIceForSled(getRow());
        if(game.getIceRemaining(getRow())<=0 || getX()+10<game.getIceStartX(getRow())){
            takeDamage(600*seconds);if(!hasSled()){return;}
        }
        if(sledState==State.PUSHING && sledAge>=PUSH_SECONDS){sledState=State.BOARDING;sledAge=0;}
        else if(sledState==State.BOARDING && sledAge>=BOARD_SECONDS){sledState=State.RIDING;sledAge=0;}
        setX(getX()-60*seconds);
    }
}

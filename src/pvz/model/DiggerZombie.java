package pvz.model;

/** 地下潜行到左侧，出土、眩晕后转身向右，攻击阵地的背面。 */
public final class DiggerZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public enum State { TUNNELING, RISING, DIZZY, WALKING }
    public static final double HEALTH=270, ARMOR=100, DIG_SPEED=32, WALK_SPEED=6, DIZZY_SECONDS=3.5;
    private State state=State.TUNNELING;
    private double age,armor=ARMOR;
    public DiggerZombie(int row,double x){super(row,x,HEALTH,WALK_SPEED,NormalZombie.BITE_DAMAGE);}
    @Override public String getName(){return "矿工僵尸";}
    @Override protected String movementProfile(){return "digger";}
    public State getDiggerState(){return state;}
    public double getStateAge(){return age;}
    public String getPoseAction(){return switch(state){case TUNNELING->"dig";case RISING->age<1?"drill":"landing";case DIZZY->"dizzy";case WALKING->isEating()?"eat":"walk";};}
    public double getPosePhase(){return switch(state){case TUNNELING->age/.75;case RISING->Math.min(.999999,age<1?age:(age-1)/.3);case DIZZY->age/1.75;case WALKING->getAnimationPhase();};}
    public double getArmor(){return armor;}
    public int getHelmetStage(){return armor<=0?3:armor<=ARMOR/3?2:armor<=ARMOR*2/3?1:0;}
    @Override public boolean isUnderground(){return state==State.TUNNELING;}
    @Override public boolean isAirborne(){return isUnderground() || state==State.RISING || super.isAirborne();}
    @Override public boolean isWalkingRight(){return isHypnotized() || state==State.WALKING;}
    /** 原版出土时就面向房子外侧；眩晕是停步，不能等开始走路才转身。 */
    @Override public boolean isFacingRight(){return state!=State.TUNNELING;}
    @Override public boolean canBeMowed(){return !isAirborne();}
    @Override public boolean canBeButtered(){return !isAirborne();}
    @Override public boolean canBeDevoured(){return !isAirborne();}
    @Override public boolean isArmLost(){return getHealth()<=180;}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负数");}
        double absorbed=Math.min(armor,damage);armor-=absorbed;super.takeDamage(damage-absorbed);
    }
    @Override public void update(double seconds,GameModel game){
        if(state==State.WALKING){super.update(seconds,game);if(getX()>GameConfig.LAWN_WIDTH+110){devour();}return;}
        seconds=advanceChill(seconds);stopEating();age+=seconds;
        if(state==State.TUNNELING){
            double next=Math.max(30,getX()-DIG_SPEED*seconds);
            // 地雷的地下引信仍能命中矿工，普通直射子弹和樱桃爆炸不能打到地下。
            for(int col=0;col<GameConfig.COLS;col++){
                Plant plant=game.getPlant(getRow(),col);
                if(plant instanceof PotatoMine mine && Math.abs(mine.getX()-next)<40){
                    if(mine.isArmed()){mine.onDriveOver(game);if(!isAlive()){return;}}
                    else{mine.takeDamage(NormalZombie.BITE_DAMAGE*seconds);next=getX();}
                }
            }
            setX(next);
            if(next<=30){state=State.RISING;age=0;game.recordEvent(GameEvent.DIGGER_RISE);}
        }else if(state==State.RISING && age>=1.3){state=State.DIZZY;age=0;}
        else if(state==State.DIZZY && age>=DIZZY_SECONDS){state=State.WALKING;age=0;}
    }
}

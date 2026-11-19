package pvz.model;
/** 投石车：850生命、20颗篮球；停在右侧打最左植物，用完弹药继续碾压前进，不留冰。 */
public final class CatapultZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=850,SPEED=18,STOP_X=GameConfig.CELL_WIDTH*7.5,SHOT_SECONDS=1.25,RELOAD_SECONDS=3;
    public enum State { DRIVING, SHOOTING, RELOADING }
    private State state=State.DRIVING;
    private int balls=20;
    private double age,driveTime;
    private boolean fired,impact;
    public CatapultZombie(int row,double x){super(row,x,HEALTH,SPEED,0);}
    @Override public String getName(){return "投石车僵尸";}
    public State getCatapultState(){return state;}
    public int getBalls(){return balls;}
    public double getActionAge(){return age;}
    public int getDamageStage(){return getHealth()<=HEALTH/3?2:getHealth()<=HEALTH*2/3?1:0;}
    public boolean consumeImpact(){boolean result=impact;impact=false;return result;}
    @Override public void takeDamage(double damage){if(damage>0 && isAlive()){impact=true;}super.takeDamage(damage);}
    @Override public boolean isArmLost(){return false;}
    @Override public boolean canBeDevoured(){return false;}
    @Override public boolean canClimbLadders(){return false;}
    @Override public boolean isFireResistant(){return true;}
    @Override public double getProjectileRadius(){return 65;}
    @Override public double getAttackReach(){return 60;}
    public String getPoseAction(){return state==State.DRIVING?"walk":state==State.SHOOTING?"shoot":"idle";}
    public static double stopX(GameModel game){
        // 屋顶仍用屋面坐标；平地按原版650处停车，加车身锚点80后映射到当前背景。
        return game.getColumnChallenge()!=null?STOP_X:PlantPlacement.projectX(game.isPool(),0,730-40);
    }
    public double getPosePhase(){return state==State.DRIVING?driveTime/2:state==State.SHOOTING?Math.min(.999999,age/SHOT_SECONDS):age/2;}
    @Override public void update(double seconds,GameModel game){
        seconds=advanceChill(seconds);age+=seconds;
        if(state==State.DRIVING){
            if(getX()<=stopX(game) && balls>0 && game.findCatapultTarget(this)!=null){state=State.SHOOTING;age=0;fired=false;return;}
            double previous=getX();setX(previous-SPEED*seconds);driveTime+=seconds;game.crushPlants(this,previous);
        }else if(state==State.SHOOTING){
            // 只在原投掷动作的释放帧生成篮球；动画继续播放也不重复扣弹药。
            if(!fired && age>=SHOT_SECONDS*.545){
                fired=true;
                Plant target=game.findCatapultTarget(this);
                game.launchBasketball(this,target);
                balls--;
            }
            if(age>=SHOT_SECONDS){state=balls>0?State.RELOADING:State.DRIVING;age=0;}
        }else if(age>=RELOAD_SECONDS-SHOT_SECONDS){state=game.findCatapultTarget(this)==null?State.DRIVING:State.SHOOTING;age=0;fired=false;}
    }
}

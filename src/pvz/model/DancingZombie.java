package pvz.model;
/** 舞王：滑步入场、指挥召唤十字四人、同步走舞；缺员时再召唤，死亡后不再补员。 */
public final class DancingZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=500,ENTRY_SECONDS=3.0,POINT_SECONDS=10.0/24,HOLD_SECONDS=2.0,CYCLE_SECONDS=4.6;
    public enum State { ENTERING, POINTING, HOLDING, DANCING }
    private State state=State.ENTERING;
    private double age,danceClock,refill;
    private boolean summonVoicePlayed;
    private BackupDancerZombie[] followers=new BackupDancerZombie[4];
    public DancingZombie(int row,double x){super(row,x,HEALTH,20,NormalZombie.BITE_DAMAGE);}
    @Override public String getName(){return "舞王僵尸";}
    @Override protected String movementProfile(){return "dancer";}
    @Override public boolean isArmLost(){return getHealth()<=HEALTH*2/3;}
    public State getDanceState(){return state;}
    public double getActionAge(){return age;}
    public double getDanceClock(){return danceClock;}
    public boolean isRaisingArms(){return state==State.DANCING && danceClock%CYCLE_SECONDS>=2.4;}
    public double getPoseProgress(){return state==State.POINTING?Math.min(.999999,age/POINT_SECONDS):state==State.HOLDING?.999999:isRaisingArms()?((danceClock%CYCLE_SECONDS-2.4)/.6)%1:getAnimationPhase();}
    public BackupDancerZombie getFollower(int slot){return followers[slot];}
    public void setFollower(int slot,BackupDancerZombie follower){followers[slot]=follower;}
    public boolean consumeSummonVoice(){if(summonVoicePlayed){return false;}summonVoicePlayed=true;return true;}
    @Override protected void onHypnotized(){followers=new BackupDancerZombie[4];state=State.DANCING;danceClock=0;}
    private boolean needsFollowers(GameModel game){for(int i=0;i<4;i++){int row=getRow()+(i==0?-1:i==1?1:0);if(game.isRowActive(row) && !game.isWaterRow(row) && (followers[i]==null || !followers[i].isAlive())){return true;}}return false;}
    @Override public void update(double seconds,GameModel game){
        double acting=advanceChill(seconds);
        if(game.tryZombieCombat(this,acting,false)){return;}
        boolean touching=game.findBlockingPlant(this,getX()-getSpeed()*acting)!=null;
        // 啃食时暂停指挥动作，吃掉植物后从刚才的动作继续，不重播入场。
        if(touching){advanceWalkingAndBiting(acting,game);return;}stopEating();age+=acting;
        if(state==State.ENTERING){setX(getX()-50*acting);if(age>=ENTRY_SECONDS){state=State.POINTING;age=0;}return;}
        if(state==State.POINTING){if(age>=POINT_SECONDS){game.summonBackupDancers(this);state=State.HOLDING;age=0;}return;}
        if(state==State.HOLDING){if(age>=HOLD_SECONDS){state=State.DANCING;age=0;danceClock=0;}return;}
        danceClock+=acting;
        // 全队共用节拍，仅走步阶段且没有同伴被阻挡时前进。
        if(!isRaisingArms() && game.canDanceGroupMove(this)){advanceWalkingAndBiting(acting,game);}
        // 等抬臂节拍再指挥，召唤方法只补空位，不会每次再生四人。
        if(needsFollowers(game) && getX()<GameConfig.LAWN_WIDTH-110){refill+=acting;if(refill>=1 && isRaisingArms()){state=State.POINTING;age=0;refill=0;}}
        else{refill=0;}
    }
}

package pvz.model;

/** 报纸是盾牌，挡住正面寒冰。报纸破后先惊讶，再进入快速愤怒状态。 */
public class NewspaperZombie extends Zombie {
    private static final long serialVersionUID = 1L;
    public static final double PAPER=150,HEALTH=270,RAGE_SECONDS=13.0/8,MAD_SPEED=42;
    private double paper=PAPER,rageRemaining;
    private boolean ripped;
    public NewspaperZombie(int row,double x){super(row,x,HEALTH,NormalZombie.SPEED,NormalZombie.BITE_DAMAGE);}
    protected NewspaperZombie(int row,double x,double bodyHealth,double paperHealth){super(row,x,bodyHealth,NormalZombie.SPEED,NormalZombie.BITE_DAMAGE);paper=paperHealth;}
    public double getMaxPaper(){return PAPER;}
    @Override public String getName(){return "读报僵尸";}
    @Override protected String movementProfile(){return isMad()?"paper-mad":"paper";}
    public double getPaper(){return paper;}
    @Override public void hitByFumes(double damage){super.takeDamage(damage);}
    @Override public void hitByLobbed(double damage,boolean splash){if(splash){paper=Math.max(0,paper-damage);}super.takeDamage(damage);}
    @Override public void hitByFireball(double damage){
        // 原版火球溅射同时伤及报纸和本体；报纸不具备铁门的耐火特性。
        paper=Math.max(0,paper-damage);super.takeDamage(damage);removeChill();
    }
    public int getPaperStage(){return paper<=0?3:paper<getMaxPaper()/3?2:paper<getMaxPaper()*2/3?1:0;}
    public boolean isRaging(){return ripped && rageRemaining>0;}
    public boolean isMad(){return ripped && rageRemaining<=0;}
    public double getRageProgress(){return Math.min(1,1-rageRemaining/RAGE_SECONDS);}
    @Override public double getSpeed(){return isMad()?MAD_SPEED:NormalZombie.SPEED;}
    @Override public boolean isArmLost(){return getHealth()<=getMaxHealth()*2/3;}
    @Override public void takeDamage(double damage){
        if(damage<0){throw new IllegalArgumentException("伤害不能为负数");}
        double absorbed=Math.min(paper,damage);paper-=absorbed;super.takeDamage(damage-absorbed);
    }
    @Override public boolean hitByProjectile(double damage,boolean ice){
        boolean bodyHit=damage>paper;takeDamage(damage);return ice && bodyHit && isAlive() && applyChill();
    }
    @Override void hitByBowlingNut(){
        if(paper>0){paper=Math.max(0,paper-400);}
        else{super.hitByBowlingNut();}
    }
    boolean updateRage(double seconds,Runnable tearing,Runnable angry){
        if(paper<=0 && !ripped){ripped=true;rageRemaining=RAGE_SECONDS;tearing.run();}
        if(isRaging()){
            stopEating();rageRemaining=Math.max(0,rageRemaining-advanceChill(seconds));
            if(rageRemaining==0){angry.run();}
            return true;
        }
        return false;
    }
    @Override public void update(double seconds,GameModel game){
        if(!updateRage(seconds,()->game.recordEvent(GameEvent.PAPER_RIP),()->game.recordEvent(GameEvent.PAPER_RAGE))){
            super.update(seconds,game);
        }
    }
}

package pvz.model;

/** 近距离吞掉一只僵尸，咀嚼时仍可被吃；每株有自己的攻击与消化计时。 */
public final class Chomper extends Plant {
    private static final long serialVersionUID = 1L;
    public static final int COST=150;
    public static final double COOLDOWN=7.5, HEALTH=300, DIGEST_SECONDS=40, BITE_AT=.7, BITE_SECONDS=25.0/24,SWALLOW_SECONDS=28.0/12;
    public enum State { READY, BITING, DIGESTING, SWALLOWING }
    private State state=State.READY;
    private double age,digestRemaining;
    private boolean resolved,gotOne;
    public Chomper(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "大嘴花";}
    @Override public PlantType getType(){return PlantType.CHOMPER;}
    public State getState(){return state;}
    public double getActionAge(){return age;}
    public double getDigestRemaining(){return digestRemaining;}
    @Override public void update(double seconds,GameModel game){advance(seconds,game,true);}
    @Override public void updateAmbient(double seconds,GameModel game){advance(seconds,game,false);}
    private void advance(double seconds,GameModel game,boolean seek){
        if(state==State.READY){
            if(seek && game.findChomperTarget(this)!=null){state=State.BITING;age=0;resolved=false;gotOne=false;}
            return;
        }
        age+=seconds;
        if(state==State.BITING){
            if(!resolved && age>=BITE_AT){
                resolved=true;game.recordEvent(GameEvent.BIG_CHOMP);
                Zombie target=game.findChomperTarget(this);
                if(target!=null && !(target instanceof PoleVaultingZombie pole && (pole.hasPole() || pole.isJumping()))){
                    if(target.canBeDevoured()){target.devour();gotOne=true;}else{target.takeDamage(40);}
                }
            }
            if(age>=BITE_SECONDS){state=gotOne?State.DIGESTING:State.READY;age=0;digestRemaining=gotOne?DIGEST_SECONDS:0;}
        }else if(state==State.DIGESTING){
            digestRemaining=Math.max(0,digestRemaining-seconds);
            if(digestRemaining==0){state=State.SWALLOWING;age=0;game.recordEvent(GameEvent.PLANT_EATEN);}
        }else if(age>=SWALLOW_SECONDS){state=State.READY;age=0;}
    }
}

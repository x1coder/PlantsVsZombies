package pvz.model;
/** 先标记落点再从绳索下降；底部停留后抓取。上升时被杀，植物会落回原格。 */
public final class BungeeZombie extends Zombie {
    private static final long serialVersionUID=1L;
    public static final double HEALTH=450;
    public enum State { WARNING, DESCENDING, HOVERING, GRABBING, RISING }
    private State state=State.WARNING;
    private int targetCol=-1;
    private double age,altitude=520;
    private Plant cargo;
    private boolean escaped,reflected;
    public BungeeZombie(int row,double x){super(row,x,HEALTH,0,0);}
    @Override public String getName(){return "蹦极僵尸";}
    public State getBungeeState(){return state;}
    public double getActionAge(){return age;}
    public int getTargetCol(){return targetCol;}
    public double getAltitude(){return altitude;}
    public Plant getCargo(){return cargo;}
    public boolean hasEscaped(){return escaped;}
    public boolean wasReflected(){return reflected;}
    @Override public boolean isArmLost(){return false;}
    @Override public boolean canBeMowed(){return false;}
    @Override public boolean canBeDevoured(){return false;}
    @Override public boolean canClimbLadders(){return false;}
    @Override public boolean canBeButtered(){return !isAirborne();}
    @Override public boolean isAirborne(){return altitude>40 || state==State.WARNING || state==State.RISING;}
    public String getPoseAction(){return switch(state){case WARNING,DESCENDING->"drop";case HOVERING->"idle";case GRABBING->"grab";case RISING->"raise";};}
    public double getPosePhase(){return state==State.GRABBING?Math.min(.999999,age/.8):state==State.RISING?Math.min(.999999,age/.8):age/1.4;}
    public void initializeTarget(GameModel game){if(targetCol<0){targetCol=game.chooseBungeeColumn(getRow());setX((targetCol+.5)*GameConfig.CELL_WIDTH);}}
    public void releaseCargo(GameModel game,boolean stolen){if(cargo!=null){game.releaseBungeePlant(cargo,stolen);cargo=null;}}
    @Override public void update(double seconds,GameModel game){
        initializeTarget(game);seconds=advanceChill(seconds);age+=seconds;
        if(state==State.WARNING && age>=1){state=State.DESCENDING;age-=1;game.recordEvent(GameEvent.BUNGEE_SCREAM);}
        else if(state==State.DESCENDING){
            altitude=Math.max(0,520*(1-age/1.5));
            if(altitude<=40){UmbrellaLeaf leaf=game.findUmbrella(getRow(),targetCol);if(leaf!=null){leaf.reflect(game);reflected=true;state=State.RISING;age=0;game.recordEvent(GameEvent.BUNGEE_BOUNCE);return;}}
            if(altitude==0){state=State.HOVERING;age=0;}
        }else if(state==State.HOVERING && age>=3){
            // 锁定对象而不只记录格子，防止抓取途中换种后把新植物也带走。
            cargo=game.findBungeePlant(getRow(),targetCol);
            state=State.GRABBING;
            age=0;
        }
        else if(state==State.GRABBING && age>=.8){
            if(cargo!=null && cargo.isAlive() && game.findBungeePlant(getRow(),targetCol)==cargo){
                cargo.setCarried(true);
                game.recordEvent(GameEvent.BUNGEE_GRAB);
            }else{cargo=null;}
            state=State.RISING;age=0;
        }
        else if(state==State.RISING){altitude+=500*seconds;if(altitude>=650){releaseCargo(game,true);escaped=true;devour();}}
    }
}

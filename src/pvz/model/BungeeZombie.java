package pvz.model;
/** 先标记落点再从绳索下降；底部停留后抓取。上升时被杀，植物会落回原格。 */
public final class BungeeZombie extends Zombie {
    private static final long serialVersionUID=1L;
    private static final double BOSS_WARNING_SECONDS=.62;
    public static final double DESCENT_SECONDS=1.9,RISE_SPEED=380;
    public static final double HEALTH=450;
    public enum State { WARNING, DESCENDING, HOVERING, GRABBING, RISING }
    private State state=State.WARNING;
    private int targetCol=-1;
    private double age,altitude=520;
    private double roofDropHeight;
    private boolean bossDrop;
    private Plant cargo;
    private boolean escaped,reflected;
    public BungeeZombie(int row,double x){super(row,x,HEALTH,0,0);}
    static BungeeZombie targeted(int row,int col){
        BungeeZombie zombie=new BungeeZombie(row,(col+.5)*GameConfig.CELL_WIDTH);
        zombie.targetCol=col;
        zombie.bossDrop=true;
        return zombie;
    }
    @Override public String getName(){return "蹦极僵尸";}
    public State getBungeeState(){return state;}
    public double getActionAge(){return age;}
    public int getTargetCol(){return targetCol;}
    public double getAltitude(){return altitude;}
    public boolean isBossDrop(){return bossDrop;}
    public Plant getCargo(){return cargo;}
    public Plant getHeldPlant(){return cargo!=null && cargo.isAlive() && cargo.isHeldByBungee()?cargo:null;}
    public boolean hangsBehindPlants(){return state==State.DESCENDING || state==State.HOVERING;}
    public boolean hasEscaped(){return escaped;}
    public boolean wasReflected(){return reflected;}
    @Override public boolean isArmLost(){return false;}
    @Override public boolean canBeMowed(){return false;}
    @Override public boolean canBeDevoured(){return false;}
    @Override public boolean canClimbLadders(){return false;}
    @Override public boolean canBeButtered(){return !isAirborne();}
    @Override public boolean isAirborne(){return altitude>40 || state==State.WARNING || state==State.RISING;}
    public String getPoseAction(){return switch(state){case WARNING,DESCENDING->"drop";case HOVERING->"idle";case GRABBING->"grab";case RISING->"raise";};}
    public double getPosePhase(){
        if(state==State.DESCENDING){return Math.min(.999999,age/(bossDrop?Math.max(.02,roofDropHeight/600):DESCENT_SECONDS));}
        return state==State.GRABBING || state==State.RISING?Math.min(.999999,age/.8):age/1.4;
    }
    public void initializeTarget(GameModel game){
        if(targetCol<0){targetCol=game.chooseBungeeColumn(getRow());setX((targetCol+.5)*GameConfig.CELL_WIDTH);}
        if(bossDrop && roofDropHeight==0){
            // 以盆里的植株为悬停基准。从画面上沿下降，斜屋面每列各用自己的高度。
            double scale=ActorGeometry.zombieSize(this)*ActorGeometry.ROOF_ZOMBIE_SCALE;
            roofDropHeight=(PlantPlacement.roofBungeeY(getRow(),targetCol)-30)/scale;
            altitude=roofDropHeight;
        }
    }
    public void releaseCargo(GameModel game,boolean stolen){if(cargo!=null){game.releaseBungeePlant(cargo,stolen);cargo=null;}}
    @Override public void update(double seconds,GameModel game){
        initializeTarget(game);seconds=advanceChill(seconds);age+=seconds;
        double warning=bossDrop?BOSS_WARNING_SECONDS:1;
        if(state==State.WARNING && age>=warning){
            state=State.DESCENDING;age-=warning;
            if(!bossDrop){game.recordEvent(GameEvent.BUNGEE_SCREAM);}
        }
        else if(state==State.DESCENDING){
            altitude=Math.max(0,bossDrop?roofDropHeight-600*age:520*(1-age/DESCENT_SECONDS));
            if(altitude<=40){UmbrellaLeaf leaf=game.findUmbrella(getRow(),targetCol);if(leaf!=null){leaf.reflect(game);reflected=true;state=State.RISING;age=0;game.recordEvent(GameEvent.BUNGEE_BOUNCE);return;}}
            if(altitude==0){state=State.HOVERING;age=0;}
        }else if(state==State.HOVERING && age>=3){
            // 锁定对象而不只记录格子，防止抓取途中换种后把新植物也带走。
            cargo=game.findBungeePlant(getRow(),targetCol);
            if(cargo!=null && cargo.isHeldByBungee()){cargo=null;}
            if(cargo!=null){cargo.setGrabbedByBungee(true);}
            state=State.GRABBING;
            age=0;
        }
        else if(state==State.GRABBING){
            if(cargo!=null && game.findBungeePlant(getRow(),targetCol)!=cargo){releaseCargo(game,false);}
            if(age<.8){return;}
            if(cargo!=null){
                cargo.setCarried(true);
                game.recordEvent(GameEvent.BUNGEE_GRAB);
            }
            state=State.RISING;age=0;
        }
        else if(state==State.RISING){altitude+=RISE_SPEED*seconds;if(altitude>=650){releaseCargo(game,true);escaped=true;devour();}}
    }
}

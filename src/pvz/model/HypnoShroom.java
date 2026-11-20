package pvz.model;

/** 醒着时被咬一口即消耗，使食用它的僵尸永久倒戈；白天需咖啡豆唤醒。 */
public final class HypnoShroom extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=75;
    public static final double COOLDOWN=30;
    private boolean consumed;
    public boolean wasConsumed(){return consumed;}
    public HypnoShroom(int row,int col){super(row,col,300);}
    @Override public String getName(){return "魅惑菇";}
    @Override public PlantType getType(){return PlantType.HYPNO_SHROOM;}
    @Override public void update(double seconds,GameModel game){shouldSleep(game);}
    boolean eatenBy(Zombie zombie,GameModel game){
        if(isTransforming() || shouldSleep(game) || !isAlive() || zombie.isHypnotized()){return false;}
        consumed=true;takeDamage(getHealth());game.hypnotize(zombie);return true;
    }
}

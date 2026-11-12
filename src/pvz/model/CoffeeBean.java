package pvz.model;

/** 咖啡豆附着在睡着的蘑菇上，不抢占格子，消耗后唤醒这一株。 */
public final class CoffeeBean extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=75;
    public static final double COOLDOWN=7.5, WAKE_AT=2.0;
    public CoffeeBean(int row,int col){super(row,col,300);}
    @Override public PlantType getType(){return PlantType.COFFEE_BEAN;}
    @Override public String getName(){return getType().getName();}
    @Override public void update(double seconds,GameModel game){
        double previous=getAnimationTime();advanceAnimation(seconds);
        if(previous<1 && getAnimationTime()>=1){game.recordEvent(GameEvent.COFFEE_USE);}
        if(previous<1.4 && getAnimationTime()>=1.4){game.recordEvent(GameEvent.COFFEE_WAKE);}
    }
}

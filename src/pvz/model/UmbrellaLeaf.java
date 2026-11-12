package pvz.model;
/** 保护自身及周围八格，只拦篮球和蹦极，不是普通子弹护盾。 */
public final class UmbrellaLeaf extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=100;
    public static final double COOLDOWN=7.5, HEALTH=300, BLOCK_SECONDS=1;
    private double blockAge=-1;
    public UmbrellaLeaf(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.UMBRELLA_LEAF;}
    public double getBlockAge(){return blockAge;}
    public boolean covers(int row,int col){
        // 行差、列差各不超过1，正好覆盖自身与周围八格。
        return isAlive() && !isTransforming() && !isCarried()
                && Math.abs(row-getRow())<=1 && Math.abs(col-getCol())<=1;
    }
    public void reflect(GameModel game){
        // 同时到达的球仍全部被挡开，只合并开伞动作，避免叶子一直卡在第一帧。
        if(blockAge<0 || blockAge>.24){
            blockAge=0;
            game.recordEvent(GameEvent.UMBRELLA_OPEN);
        }
    }
    @Override public void update(double seconds,GameModel game){updateAmbient(seconds,game);}
    @Override public void updateAmbient(double seconds,GameModel game){if(blockAge>=0){blockAge+=seconds;if(blockAge>=BLOCK_SECONDS){blockAge=-1;}}}
}

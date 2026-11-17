package pvz.model;

/** 屋顶植物的底座。上层植物被吃掉后，僵尸才能啃到花盆。 */
public final class FlowerPot extends Plant {
    private static final long serialVersionUID=1L;

    FlowerPot(int row,int col){super(row,col,300);}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.FLOWER_POT;}
    @Override public void update(double seconds,GameModel game){}
}

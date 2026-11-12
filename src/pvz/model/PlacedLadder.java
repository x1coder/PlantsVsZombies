package pvz.model;

/** 已架好的梯子属于草坪格子；保留支撑植物引用，避免铲掉后凭空挂在新植物上。 */
public final class PlacedLadder implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private final Plant support;
    PlacedLadder(Plant support){this.support=support;}
    public int getRow(){return support.getRow();}
    public int getCol(){return support.getCol();}
    public Plant getSupport(){return support;}
    public double getX(){return support.getX();}
}

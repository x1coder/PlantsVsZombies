package pvz.model;

/** 每行一辆、只能使用一次的最后防线；模型只保存状态，不依赖图片。 */
public final class LawnMower implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public enum State { READY, MOVING, SPENT }
    public static final double START_X = -28;
    public static final double SPEED = 330;
    public static final double RADIUS = 32;
    private final int row;
    private double x = START_X;
    private State state = State.READY;

    public LawnMower(int row) { this.row = row; }
    public int getRow() { return row; }
    public double getX() { return x; }
    public State getState() { return state; }
    public boolean isReady() { return state == State.READY; }
    public boolean isMoving() { return state == State.MOVING; }
    public void activate() { if (isReady()) { state = State.MOVING; } }
    void destroy() { state=State.SPENT; }
    public void update(double seconds) {
        if (!isMoving()) { return; }
        x += SPEED * seconds;
        if (x > GameConfig.LAWN_WIDTH + 95) { state = State.SPENT; }
    }
}

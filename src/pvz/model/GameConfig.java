package pvz.model;

/** 集中存放规则常量，调整难度时先从这里入手。单位为像素、秒。 */
public final class GameConfig {
    public static final int ROWS = 5;
    public static final int POOL_ROWS = 6;
    public static final int COLS = 9;
    public static final int CELL_WIDTH = 94;
    public static final int CELL_HEIGHT = 82;
    public static final int LAWN_WIDTH = COLS * CELL_WIDTH;
    // 水面右沿略过逻辑草坪的右边。入水从池沿开始，留出最右格的正常啃咬距离。
    public static final int POOL_ENTRY_X = LAWN_WIDTH + 8;
    public static final int POOL_EXIT_X = 18;
    public static final int LAWN_HEIGHT = ROWS * CELL_HEIGHT;
    public static final int INITIAL_SUN = 300;
    public static final int SUN_VALUE = 50;
    public static final double SUN_INTERVAL = 5.0;
    public static final double TICK_SECONDS = 0.02;
    // 草坪左边是通往房屋的过道，越过草坪本身还不算失败。
    public static final double HOUSE_ENTRY_X = -150;
    public static final double VICTORY_FADE_START = 3.8;
    public static final double REWARD_TRAVEL_SECONDS = 3.5;
    public static final double VICTORY_WHITE_AT = 5.8;
    public static final double AWARD_REVEAL_AT = 6.0;
    public static final double AWARD_FADE_SECONDS = .8;

    private GameConfig() { }
}

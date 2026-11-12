package pvz.model;

/** 枚举比用 0、1、2 代表游戏状态更容易阅读，也更不容易写错。 */
public enum GameState {
    READY, INTRO, RUNNING, PAUSED, WON, LOST
}

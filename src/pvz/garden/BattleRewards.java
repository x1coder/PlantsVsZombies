package pvz.garden;

import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.LevelConfig;
import static pvz.garden.Garden.Challenge;

/** 只读取已有玩法的进度，不修改关卡的模型、奖励、事件队列或随机数。 */
public final class BattleRewards {
    private BattleRewards() { }

    public static boolean record(Garden garden, GameModel game) {
        if (game == null) { return false; }
        boolean won = game.getState() == GameState.WON;
        if (game.isSurvival()) {
            Garden.Map map = game.isRoof() ? Garden.Map.ROOF : game.isPool() ? Garden.Map.POOL : Garden.Map.LAWN;
            int completed = game.getSurvivalRound() - (won || game.isSurvivalTransition() ? 0 : 1);
            return garden.survive(map, completed);
        }
        Challenge challenge = challenge(game);
        if (challenge != null) { return won && garden.clearPuzzle(challenge); }
        // 冒险首次按顺序通关，解锁自由选关后重玩前几关也保留全通纪录。
        int completed = game.isCampaignCompleted() ? LevelConfig.values().length :
                game.getLevel().getNumber() - (won ? 0 : 1);
        return garden.adventureThrough(completed);
    }

    static Challenge challenge(GameModel game) {
        if (game.getVaseChallenge() != null) {
            return switch (game.getVaseChallenge().version()) {
                case 2 -> Challenge.VASE_2;
                case 3 -> Challenge.VASE_3;
                default -> Challenge.VASE;
            };
        }
        if (game.getIZombieChallenge() != null) {
            return switch (game.getIZombieChallenge().version()) {
                case 2 -> Challenge.ATTACK_2;
                case 3 -> Challenge.ATTACK_3;
                default -> Challenge.ATTACK;
            };
        }
        var lawn = game.getLawnChallenge();
        if (lawn != null) {
            if (lawn.isPool()) { return lawn.isNight() ? Challenge.STORM : Challenge.POOL; }
            return lawn.isNight() ? Challenge.NIGHT : Challenge.LAWN;
        }
        var column = game.getColumnChallenge();
        if (column != null) {
            if (game.getBossBattle() != null) { return Challenge.BOSS; }
            if (column.isRoofDefense()) { return Challenge.ROOF; }
            return column.isAdvanced() ? Challenge.COLUMN_PLUS : Challenge.COLUMN;
        }
        return null;
    }
}

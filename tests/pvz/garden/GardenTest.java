package pvz.garden;

import java.util.EnumSet;
import java.util.List;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.LevelConfig;
import static pvz.garden.Garden.*;

public final class GardenTest {
    private GardenTest() { }

    public static void main(String[] args) throws Exception {
        planting();
        commerce();
        rewards();
        System.out.println("PASS: garden seasons, rain, harvest, adjacent crops, shop, tools, badges and unique battle milestones");
    }

    private static void planting() {
        Garden g = new Garden();
        check(g.balance() == 30 && g.water() == 3 && g.potCount() == 4, "初始状态");
        check(g.proceeds(0) == 11 && g.proceeds(1) == 0, "春天初花");
        g.tend(1);
        check(g.plot(1).ripe() && g.proceeds(0) == 15 && g.proceeds(1) == 23, "异种相邻两盆成熟");
        g.tend(0);
        check(g.balance() == 45 && g.plot(0).empty() && g.proceeds(1) == 19, "采后只奖励一侧");
        check(g.availableBadges() == 1, "初次采收");
        g.claim(Badge.FIRST);
        g.claim(Badge.FIRST);
        check(g.balance() == 53 && g.claimed(Badge.FIRST), "重复领取无效");
        g.tend(1);
        g.tend(1);
        g.tend(1);
        check(g.plot(1).growth() == 0 && g.watered(1) && g.water() == 2, "同一盆不能补种后重复浇水");
        for (int i : new int[]{0, 2, 3}) { g.tend(i); g.tend(i); }
        check(g.water() == 0 && g.thirsty() == 1 && g.plot(3).growth() == 0, "水量约束");
        g.nextDay();
        check(g.water() == 3 && g.thirsty() == 4, "新的一天补水");
        g.nextDay();
        check(g.rainTomorrow(), "预报");
        g.nextDay();
        check(g.rain() && g.water() == 3 && g.plot(0).ripe() && g.plot(3).growth() == 1, "阵雨不耗水");
        g.tend(3);
        check(g.plot(3).growth() == 1 && g.water() == 3 && g.thirsty() == 0, "雨后不能继续浇同一盆");
        for (int day = 5; day <= 29; day++) {
            g.nextDay();
            check(g.season() == Season.values()[((day - 1) / 7) % 4], "四季轮转");
            check(g.plot(0).ripe(), "已成熟的花不会因时间流逝而失去");
        }
        Garden wrapped = new Garden();
        wrapped.select(Crop.BELL);
        wrapped.tend(2); wrapped.tend(2);
        wrapped.select(Crop.DAISY);
        wrapped.tend(3); wrapped.tend(3);
        for (int d = 0; d < 2; d++) {
            wrapped.nextDay();
            wrapped.tend(2);
            if (d == 0) { wrapped.tend(3); }
        }
        check(wrapped.neighborBonus(2) == 0 && wrapped.neighborBonus(3) == 0, "换行不相邻");
        wrapped.tend(1);
        check(wrapped.neighborBonus(2) == 0, "同种不触发加成");
    }

    private static void commerce() {
        Garden g = new Garden();
        long n = g.revision();
        g.tend(-1); g.tend(5); g.select(Crop.ICE_MELON); g.buy(Crop.ICE_MELON); g.buy(Tool.CAN);
        g.claim(Badge.BOUQUET); g.sprinkle(); g.chooseStage(4);
        check(g.revision() == n, "非法、余额不足或尚未解锁的操作不能改变状态");
        g.buy(Crop.CABBAGE);
        g.buy(Crop.CABBAGE);
        check(g.balance() == 0 && g.selected() == Crop.CABBAGE, "购买自动选择且不能重复购买");
        g.tend(2); g.tend(2);
        check(g.plot(2).crop() == Crop.CABBAGE, "免费播种");
        for (int i = 0; i < 12; i++) {
            for (int p = 0; p < 3; p++) {
                if (g.plot(p).ripe()) { g.tend(p); }
                if (g.plot(p).empty()) { g.tend(p); }
                if (!g.watered(p)) { g.tend(p); }
            }
            g.nextDay();
        }
        check(g.balance() >= 140 && g.harvested(Crop.CABBAGE) >= 7, "余额为零可继续经营");
        g.tend(3); g.tend(3);
        int before = g.balance();
        g.buy(Tool.RACK); g.buy(Tool.CAN); g.buy(Tool.CAN);
        check(g.balance() == before - 140 && g.potCount() == 6 && g.water() == 5, "扩建和水量升级保留当天用量");
        check(g.claimable(Badge.WORKSHOP), "园艺师");
        g.tend(5);
        check(!g.plot(5).empty(), "新增花盆可用");
    }

    private static void rewards() throws Exception {
        Garden g = new Garden();
        var puzzles = List.of(GameModel.columnChallenge(1), GameModel.columnChallenge(1, true),
                GameModel.bossChallenge(1), GameModel.roofConveyor(1),
                GameModel.vasebreaker(1), GameModel.vasebreaker(1, 2), GameModel.vasebreaker(1, 3),
                GameModel.iZombie(1), GameModel.iZombie(1, 2), GameModel.iZombie(1, 3),
                GameModel.lawnChallenge(1), GameModel.lawnChallenge(1, true),
                GameModel.poolChallenge(1), GameModel.stormChallenge(1));
        EnumSet<Challenge> types = EnumSet.of(Challenge.BOWLING);
        check(g.clearPuzzle(Challenge.BOWLING) && !g.clearPuzzle(Challenge.BOWLING), "保龄球只奖励一次");
        var state = GameModel.class.getDeclaredField("state");
        state.setAccessible(true);
        for (GameModel game : puzzles) {
            check(!BattleRewards.record(g, game), "进入解谜不发奖励");
            check(types.add(BattleRewards.challenge(game)), "不同玩法不可合并计数");
            state.set(game, GameState.WON);
            check(BattleRewards.record(g, game) && !BattleRewards.record(g, game), "通关重复上报幂等");
        }
        check(types.equals(EnumSet.allOf(Challenge.class)) && g.puzzles() == 15 && g.adventure() == 0,
                "15 个解谜入口各自独立");
        GameModel game = new GameModel(LevelConfig.FIFTH, 19);
        check(BattleRewards.record(g, game) && g.adventure() == 4, "读取冒险已有存档");
        state.set(game, GameState.WON);
        check(BattleRewards.record(g, game) && g.adventure() == 5, "完成第 5 关");
        check(!BattleRewards.record(g, new GameModel()), "重新冒险不会重发");
        var round = GameModel.class.getDeclaredField("survivalRound");
        var transition = GameModel.class.getDeclaredField("survivalTransitionRemaining");
        round.setAccessible(true); transition.setAccessible(true);
        for (GameModel survival : List.of(GameModel.survival(1), GameModel.poolSurvival(1), GameModel.roofSurvival(1))) {
            check(!BattleRewards.record(g, survival), "第一天开始前");
            round.setInt(survival, 5);
            check(BattleRewards.record(g, survival), "载入生存第 5 天表示已守住 4 天");
            transition.setDouble(survival, 1);
            check(BattleRewards.record(g, survival), "新纪录立即入账");
            round.setInt(survival, 6);
            transition.setDouble(survival, 0);
            check(!BattleRewards.record(g, survival), "进入选择页不重复奖励");
        }
        for (Map map : Map.values()) { check(g.bestDay(map) == 5, "三张地图分别结算"); }
        int reward = 15 * PUZZLE_REWARD + 5 * ADVENTURE_REWARD + 15 * DAY_REWARD;
        check(g.balance() == 30 + reward && g.acknowledgeBonus() == reward && g.acknowledgeBonus() == 0,
                "各模式里程碑汇总");
    }

    private static void check(boolean ok, String message) { if (!ok) { throw new AssertionError(message); } }
}

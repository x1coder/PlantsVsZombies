package pvz.model;

import java.util.EnumSet;
import java.util.Random;
import pvz.model.SurvivalRoster.Kind;

/** 固定种子比较解锁及加权抽取顺序，基准来自优化前的 d10b6b1。 */
public final class SurvivalRosterTest {
    private SurvivalRosterTest() { }

    public static void main(String[] args) {
        long main = scheduled();
        long reserve = reinforcements();
        check(main == 0x2539b5bd62a0244eL, "每日阵容或随机数消耗发生变化", main);
        check(reserve == 0x26028209ac400a3cL, "水陆援兵或满表重抽顺序发生变化", reserve);
        System.out.println("PASS: original weighted rosters and RNG sequence, 227730 selections and 1728 reinforcements");
    }

    private static long scheduled() {
        Random random = new Random(2147483647);
        var used = EnumSet.noneOf(Kind.class);
        long hash = 0;
        for (int rows = 5; rows <= 6; rows++) {
            boolean pool = rows == 6;
            int days = pool ? GameModel.POOL_SURVIVAL_ROUNDS : GameModel.SURVIVAL_ROUNDS;
            for (int day = 1; day <= days; day++) {
                int wave = 0;
                for (int count : GameModel.survivalWaveCounts(day)) {
                    for (int index = 0; index < count; index++) {
                        if (index % 15 == 0) { used.clear(); }
                        int row = (day + index) % rows;
                        boolean water = pool && (row == 2 || row == 3);
                        boolean ice = day >= 13 && index % 7 != 0;
                        Zombie next = SurvivalRoster.spawn(day, wave, index, row, 860 + index,
                                random, water, pool, ice, used);
                        hash = append(hash, next);
                    }
                    wave++;
                }
            }
        }
        return hash * 31 + random.nextLong();
    }

    private static long reinforcements() {
        Random random = new Random(17);
        var used = EnumSet.noneOf(Kind.class);
        long hash = 0;
        for (int rows = 5; rows <= 6; rows++) {
            for (int day = 1; day < WaveManager.CONTINUOUS_HORDE_DAY; day++) {
                used.clear();
                for (int i = 0; i < 36; i++) {
                    int row = i % rows;
                    boolean water = rows == 6 && (row == 2 || row == 3);
                    Zombie next = SurvivalRoster.reinforcement(day, row, 900, random, water, rows == 6, used);
                    check(next.getRow() == row, "援兵不应改道", row);
                    hash = append(hash, next);
                }
            }
        }
        return hash * 31 + random.nextLong();
    }

    private static long append(long hash, Zombie zombie) {
        return 31 * hash + zombie.getClass().getName().hashCode() + zombie.getRow() * 5003
                + Double.doubleToLongBits(zombie.getX());
    }

    private static void check(boolean ok, String message, long value) {
        if (!ok) { throw new AssertionError(message + " " + Long.toHexString(value)); }
    }
}

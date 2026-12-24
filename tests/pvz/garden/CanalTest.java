package pvz.garden;

import static pvz.garden.Canal.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Random;

public final class CanalTest {
    private CanalTest() { }

    public static void main(String[] args) throws Exception {
        Garden g = new Garden();
        long first = g.revision();
        g.turn(-1, false); g.turn(999, true); g.chooseStage(1);
        check(g.revision() == first, "非法旋转与未开放关卡");
        int initial = g.balance();
        int moves = 0;
        for (int stage = 0; stage < count(); stage++) {
            g.chooseStage(stage);
            Canal c = g.canal();
            check(c == g.canal(stage) && !c.solved() && c.par() > 0, "进入下一关");
            // 从管口约束独立求解。只通过公开的左、右旋操作完成每关。
            int[] solution = new int[c.size()];
            check(solve(c, solution, 0, 0), "无法在参考步数内接通 " + c.name());
            int firstTile = 0;
            while (!c.movable(firstTile)) { firstTile++; }
            int before = c.ports(firstTile);
            g.turn(firstTile, false); g.turn(firstTile, true);
            check(c.ports(firstTile) == before && c.moves() == 2, "左右旋互逆");
            g.restartCanal();
            check(!c.helped() && c.moves() == 0, "复原");
            for (int i = 0; i < c.par() && !c.solved(); i++) { g.hint(); }
            check(c.solved() && c.stars() == 1 && c.helped(), "辅助完成");
            check(!c.movable(firstTile) && c.bestStars() == 1, "通关后锁定管道");
            int balance = g.balance();
            g.restartCanal();
            for (int i = 0; i < c.par() && !c.solved(); i++) { g.hint(); }
            check(g.balance() == balance, "相同星级不可重复领钱");
            g.restartCanal();
            rotate(g, solution);
            check(c.solved() && c.bestStars() == 3 && c.stars() == 3 && !c.helped(), "独立解 " + c.name());
            check(c.leaks() == 0 && c.fed() == c.outlets() && c.wetCount() == c.pipeCount(), "全部连通");
            moves += c.moves();
            check(c.bestMoves() == c.moves() && g.balance() == balance + Garden.STAR_REWARD * 2, "补差奖励");
            if (stage == 2) {
                check(g.sprinkler(), "接通三关解锁一键浇水");
                g.tend(2); g.tend(3); g.sprinkle();
                check(g.thirsty() == 0 && g.water() == 0 && g.plot(1).ripe(), "自动浇水遵守水量及成熟条件");
            }
        }
        check(g.stars() == 24 && g.balance() == initial + 24 * Garden.STAR_REWARD, "24 星仅结算一次");
        check(g.claimable(Garden.Badge.STARS), "全星成就");
        long prev = g.revision();
        check(g.sprinkle().contains("喝饱") && g.revision() == prev, "没有缺水的幼苗时不消耗水和进度");
        g.nextDay(); g.tend(0); g.tend(1); g.tend(0); g.tend(1);
        check(g.sprinkle().contains("1 盆缺水") && g.thirsty() == 1 && g.water() == 0 && !g.watered(3),
                "水量不足时优先浇前面的花盆并提示余量");
        Random random = new Random(18);
        for (int i = 0; i < 600; i++) {
            g.chooseStage(random.nextInt(count()));
            Canal c = g.canal();
            if (c.solved()) { g.restartCanal(); }
            g.turn(random.nextInt(c.size()), random.nextBoolean());
            if (i % 17 == 0) { g.hint(); }
            byte[] bytes = encode(g);
            g = Garden.read(new DataInputStream(new ByteArrayInputStream(bytes)));
            check(java.util.Arrays.equals(bytes, encode(g)) && g.stars() == 24, "切换及读档保持所有管件方向和纪录");
        }
        System.out.println("PASS: " + count() + " layouts, " + moves + " manual turns, hints, star upgrades, irrigation and 600 reloads");
    }

    private static byte[] encode(Garden g) throws Exception {
        var bytes = new ByteArrayOutputStream();
        g.write(new DataOutputStream(bytes));
        return bytes.toByteArray();
    }

    private static void rotate(Garden g, int[] solution) {
        Canal c = g.canal();
        for (int i = 0; i < solution.length; i++) {
            int p = c.ports(i);
            if (p == solution[i]) { continue; }
            boolean rightButton = ((p >> 1) | ((p & 1) << 3)) == solution[i];
            g.turn(i, rightButton);
            if (c.ports(i) != solution[i]) { g.turn(i, false); }
        }
    }

    private static boolean solve(Canal c, int[] board, int i, int used) {
        if (used > c.par()) { return false; }
        if (i == board.length) { return connected(c, board); }
        int x = i % c.width(), y = i / c.width();
        boolean top = y > 0 && (board[i - c.width()] & SOUTH) != 0;
        boolean left = x > 0 ? (board[i - 1] & EAST) != 0 : y == c.inletRow();
        int p = c.ports(i);
        for (int turns = 0; turns < 4; turns++) {
            if (((p & NORTH) != 0) == top && ((p & WEST) != 0) == left
                    && (x != c.width() - 1 || ((p & EAST) != 0) == c.outlet(y))
                    && (y != c.height() - 1 || (p & SOUTH) == 0)) {
                board[i] = p;
                if (solve(c, board, i + 1, used + Math.min(turns, 4 - turns))) { return true; }
            }
            p = ((p << 1) & 15) | (p >> 3);
            if (p == c.ports(i)) { break; }
        }
        return false;
    }

    private static boolean connected(Canal c, int[] board) {
        boolean[] seen = new boolean[board.length];
        seen[c.inletRow() * c.width()] = true;
        for (int round = 0; round < board.length; round++) {
            for (int i = 0; i < board.length; i++) {
                if (!seen[i]) { continue; }
                if ((board[i] & NORTH) != 0) { seen[i - c.width()] = true; }
                if ((board[i] & SOUTH) != 0) { seen[i + c.width()] = true; }
                if ((board[i] & WEST) != 0 && i % c.width() != 0) { seen[i - 1] = true; }
                if ((board[i] & EAST) != 0 && i % c.width() != c.width() - 1) { seen[i + 1] = true; }
            }
        }
        for (int i = 0; i < board.length; i++) { if (board[i] != 0 && !seen[i]) { return false; } }
        return true;
    }

    private static void check(boolean ok, String detail) { if (!ok) { throw new AssertionError(detail); } }
}

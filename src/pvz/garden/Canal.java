package pvz.garden;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

/** 引水渠。四个低位顺时针表示管口，水流只经过相互接通的边。 */
public final class Canal {
    public static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
    private static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    private static final int MAX_MOVES = 999_999;

    // 路线从左侧入口出发。共同的边合并为一条管道，最后一格向右连接花田。
    // 这些路线用来构造管件和提供提示，通关依据是实际连通性。
    private static final Plan[] PLANS = {
        new Plan("石桥", 4, 3, 1, "SENEEN"),
        new Plan("双溪", 4, 3, 0, "ESEE", "ESSEE"),
        new Plan("苔阶", 5, 4, 1, "EENEE", "EESWSEEE", "EESEE"),
        new Plan("水车", 5, 4, 2, "ENNEEESS", "ENESSEE", "ENNEEE", "SEEENE"),
        new Plan("雨巷", 5, 5, 2, "NNEESESE", "SSEENEEN", "SSENEENNE", "NNEEEE"),
        new Plan("山谷", 6, 4, 0, "ESSSEENEEN", "EEESENE", "ESEEEES", "ESSEEEES"),
        new Plan("风廊", 6, 5, 2, "NEENEEES", "SEENEESE", "SSEENESEE", "NESEESENE"),
        new Plan("星瀑", 6, 5, 4, "ENNWNNEEESEEN", "ENNENEEE", "EEENWNEESE", "EEENEE", "ENNENESSEE")
    };

    private static final class Plan {
        final String name;
        final int width, height, inlet;
        final int[] solution;
        int outlets;

        Plan(String name, int width, int height, int row, String... routes) {
            this.name = name;
            this.width = width;
            this.height = height;
            inlet = row * width;
            solution = new int[width * height];
            solution[inlet] = WEST;
            for (String route : routes) {
                int from = inlet;
                for (int step = 0; step < route.length(); step++) {
                    int d = "NESW".indexOf(route.charAt(step));
                    int to = neighbor(from, d);
                    if (to < 0) { throw new IllegalArgumentException(name + " 路线越界"); }
                    solution[from] |= 1 << d;
                    solution[to] |= 1 << ((d + 2) % 4);
                    from = to;
                }
                if (from % width != width - 1) { throw new IllegalArgumentException(name + " 出水口位置无效"); }
                outlets |= 1 << (from / width);
                solution[from] |= EAST;
            }
        }

        int neighbor(int pos, int direction) {
            int x = pos % width + DX[direction], y = pos / width + DY[direction];
            return x < 0 || y < 0 || x >= width || y >= height ? -1 : y * width + x;
        }
    }

    private final Plan plan;
    private final int[] pipes, initial, queue;
    private final boolean[] wet;
    private final int par, pipeCount;
    private int wetCount, fed, leaks, moves, bestStars, bestMoves;
    private boolean helped;

    Canal(int index) {
        plan = PLANS[index];
        pipes = plan.solution.clone();
        wet = new boolean[pipes.length];
        queue = new int[pipes.length];
        Random random = new Random(314159L + 23L * index);
        int target = 0, tiles = 0;
        for (int i = 0; i < pipes.length; i++) {
            if (pipes[i] == 0) { continue; }
            tiles++;
            int turns = random.nextInt(4);
            for (int n = 0; n < turns; n++) { pipes[i] = clockwise(pipes[i]); }
            target += distance(pipes[i], plan.solution[i]);
        }
        initial = pipes.clone();
        par = target;
        pipeCount = tiles;
        updateFlow();
        if (solved()) { throw new IllegalStateException(plan.name + " 初始状态已连通"); }
    }

    public static int count() { return PLANS.length; }
    public String name() { return plan.name; }
    public int width() { return plan.width; }
    public int height() { return plan.height; }
    public int inletRow() { return plan.inlet / width(); }
    public boolean outlet(int row) { return (plan.outlets & (1 << row)) != 0; }
    public int outlets() { return Integer.bitCount(plan.outlets); }
    public int fed() { return fed; }
    public int leaks() { return leaks; }
    public int size() { return pipes.length; }
    public int ports(int index) { return pipes[index]; }
    public boolean wet(int index) { return wet[index]; }
    public int wetCount() { return wetCount; }
    public int pipeCount() { return pipeCount; }
    public int par() { return par; }
    public int moves() { return moves; }
    public int bestMoves() { return bestMoves; }
    public int bestStars() { return bestStars; }
    public boolean helped() { return helped; }
    public boolean solved() { return wetCount == pipeCount && fed == outlets() && leaks == 0; }
    public int stars() {
        if (!solved()) { return 0; }
        if (helped) { return 1; }
        if (moves <= par) { return 3; }
        return moves <= par + Math.max(2, par / 2) ? 2 : 1;
    }

    private static int clockwise(int p) { return (p >> 3) | ((p << 1) & 15); }
    private static int counter(int p) { return (p >> 1) | ((p & 1) << 3); }
    private static int distance(int a, int b) {
        if (a == b) { return 0; }
        return clockwise(a) == b || counter(a) == b ? 1 : 2;
    }

    public boolean movable(int index) {
        return !solved() && index >= 0 && index < pipes.length && pipes[index] != 0 && pipes[index] != 15;
    }

    boolean turn(int index, boolean reverse) {
        if (!movable(index)) { return false; }
        pipes[index] = reverse ? counter(pipes[index]) : clockwise(pipes[index]);
        moves = Math.min(MAX_MOVES, moves + 1);
        updateFlow();
        if (solved()) {
            bestStars = Math.max(bestStars, stars());
            if (bestMoves == 0 || moves < bestMoves) { bestMoves = moves; }
        }
        return true;
    }

    /** 每次只替玩家旋转一步，反复提示也一定能走到一个有效解。 */
    int hint() {
        for (int i = 0; i < pipes.length && !solved(); i++) {
            if (pipes[i] != plan.solution[i]) {
                helped = true;
                turn(i, counter(pipes[i]) == plan.solution[i]);
                return i;
            }
        }
        return -1;
    }

    void restart() {
        System.arraycopy(initial, 0, pipes, 0, pipes.length);
        moves = 0;
        helped = false;
        updateFlow();
    }

    // 只遍历相接的管口。没有漏口的独立闭环也必须接到水源。
    private void updateFlow() {
        Arrays.fill(wet, false);
        wetCount = fed = leaks = 0;
        if ((pipes[plan.inlet] & WEST) != 0) {
            wet[plan.inlet] = true;
            queue[wetCount++] = plan.inlet;
        }
        for (int cursor = 0; cursor < wetCount; cursor++) {
            int pos = queue[cursor];
            for (int d = 0; d < 4; d++) {
                int edge = 1 << d;
                if ((pipes[pos] & edge) == 0) { continue; }
                int to = plan.neighbor(pos, d);
                if (to < 0) {
                    if (edge == EAST && outlet(pos / width())) { fed++; }
                    else if (edge != WEST || pos != plan.inlet) { leaks++; }
                } else if ((pipes[to] & (1 << ((d + 2) % 4))) == 0) {
                    leaks++;
                } else if (!wet[to]) {
                    wet[to] = true;
                    queue[wetCount++] = to;
                }
            }
        }
    }

    void write(DataOutput out) throws IOException {
        for (int pipe : pipes) { out.writeByte(pipe); }
        out.writeInt(moves);
        out.writeBoolean(helped);
        out.writeByte(bestStars);
        out.writeInt(bestMoves);
    }

    void read(DataInput in) throws IOException {
        int minimum = 0;
        for (int i = 0; i < pipes.length; i++) {
            int value = in.readUnsignedByte(), shape = initial[i];
            if (value != shape && value != clockwise(shape) && value != counter(shape)
                    && value != clockwise(clockwise(shape))) {
                throw new IOException("管件类型无效");
            }
            pipes[i] = value;
            minimum += distance(shape, value);
        }
        moves = in.readInt();
        helped = in.readBoolean();
        bestStars = in.readUnsignedByte();
        bestMoves = in.readInt();
        updateFlow();
        if (moves < minimum || moves > MAX_MOVES || bestStars > 3 || bestMoves < 0 || bestMoves > MAX_MOVES
                || (bestMoves == 0) != (bestStars == 0) || bestStars < stars()
                || (helped && moves == 0) || (solved() && bestMoves > moves)) {
            throw new IOException("水渠记录无效");
        }
    }
}

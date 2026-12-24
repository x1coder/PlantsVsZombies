package pvz.garden;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * 回合制花房。只有“下一天”会推进日历，关闭程序或切换玩法不会消耗水或收成。
 * 金额、花盆和通关纪录随同一个快照提交。枚举顺序是第一版存档的一部分。
 */
public final class Garden {
    public static final int POTS = 6, DAYS_PER_SEASON = 7, SPRAY_UNLOCK = 3;
    public static final int ADVENTURE_REWARD = 6, PUZZLE_REWARD = 8, DAY_REWARD = 2, STAR_REWARD = 5;
    private static final int LIMIT = 9_999_999;
    public enum Season {
        SPRING("春"), SUMMER("夏"), AUTUMN("秋"), WINTER("冬");
        public final String label;
        Season(String label) { this.label = label; }
    }

    public enum Crop {
        DAISY("小白花", 2, 8, 0, Season.SPRING),
        BELL("金铃花", 3, 16, 0, Season.SPRING),
        CABBAGE("卷心菜", 3, 21, 30, Season.SUMMER),
        MELON("西瓜", 4, 32, 65, Season.SUMMER),
        CORN("甜玉米", 4, 40, 110, Season.AUTUMN),
        ICE_MELON("冰瓜", 5, 58, 175, Season.WINTER);

        public final String label;
        public final int steps, price, cost;
        public final Season season;
        Crop(String label, int steps, int price, int cost, Season season) {
            this.label = label;
            this.steps = steps;
            this.price = price;
            this.cost = cost;
            this.season = season;
        }
    }

    public enum Tool {
        RACK("扩建花架", 55, "增开 5、6 号花盆"),
        CAN("水壶扩容", 85, "每日水量从 3 增至 6");
        public final String label, description;
        public final int cost;
        Tool(String label, int cost, String description) {
            this.label = label;
            this.cost = cost;
            this.description = description;
        }
    }

    public enum Challenge {
        BOWLING, COLUMN, COLUMN_PLUS, BOSS, VASE, VASE_2, VASE_3, ATTACK, ATTACK_2, ATTACK_3,
        LAWN, NIGHT, POOL, STORM, ROOF
    }

    public enum Map { LAWN, POOL, ROOF }

    public enum Badge {
        FIRST("初次采收", "收获 1 盆作物", 1, 8),
        BOUQUET("满园丰收", "采齐 6 个品种", 6, 36),
        NEIGHBORS("花间来客", "获得 5 次邻种加成", 5, 18),
        WORKSHOP("园艺师", "购齐 2 件工具", 2, 20),
        STREAM("清泉入园", "接通 3 条水渠", SPRAY_UNLOCK, 15),
        STARS("繁星满池", "水渠集满 24 星", 24, 48),
        ADVENTURE("旅途来信", "完成 3 关冒险", 3, 18),
        PUZZLES("巧思妙手", "完成 5 项解谜", 5, 25),
        SURVIVAL("守园人", "单张生存地图守住 5 天", 5, 25);

        public final String label, description;
        public final int target, reward;
        Badge(String label, String description, int target, int reward) {
            this.label = label;
            this.description = description;
            this.target = target;
            this.reward = reward;
        }
    }

    public record Plot(Crop crop, int growth) {
        public boolean empty() { return crop == null; }
        public boolean ripe() { return !empty() && growth == crop.steps; }
    }
    private static final Plot EMPTY = new Plot(null, 0);

    private int day = 1, balance = 30, usedWater, watered, neighborHarvests, battleBonus;
    private Crop selected = Crop.DAISY;
    private final Plot[] plots = {new Plot(Crop.DAISY, 2), new Plot(Crop.BELL, 2), EMPTY, EMPTY, EMPTY, EMPTY};
    private final EnumSet<Crop> seeds = EnumSet.of(Crop.DAISY, Crop.BELL);
    private final EnumSet<Tool> tools = EnumSet.noneOf(Tool.class);
    private final EnumSet<Badge> claimed = EnumSet.noneOf(Badge.class);
    private final EnumSet<Challenge> cleared = EnumSet.noneOf(Challenge.class);
    private final int[] harvested = new int[Crop.values().length], bestDays = new int[Map.values().length];
    private int adventure;
    private final Canal[] canals = new Canal[Canal.count()];
    private int stage;
    private long revision;

    public Garden() {
        Arrays.setAll(canals, Canal::new);
    }

    public long revision() { return revision; }
    public int day() { return day; }
    public Season season() { return Season.values()[((day - 1) / DAYS_PER_SEASON) % 4]; }
    public int seasonDay() { return (day - 1) % DAYS_PER_SEASON + 1; }
    public boolean rain() { return day % 4 == 0; }
    public boolean rainTomorrow() { return (day + 1) % 4 == 0; }
    public int balance() { return balance; }
    public int waterCapacity() { return owns(Tool.CAN) ? 6 : 3; }
    public int water() { return waterCapacity() - usedWater; }
    public Crop selected() { return selected; }
    public boolean owns(Crop type) { return seeds.contains(type); }
    public boolean owns(Tool tool) { return tools.contains(tool); }
    public int potCount() { return owns(Tool.RACK) ? POTS : 4; }
    public Plot plot(int pot) { return plots[pot]; }
    public boolean watered(int pot) { return (watered & (1 << pot)) != 0; }
    public int harvested(Crop type) { return harvested[type.ordinal()]; }
    public int totalHarvested() { return Arrays.stream(harvested).sum(); }
    public int seasonBonus(Crop type) { return season() == type.season ? 3 : 0; }
    public int adventure() { return adventure; }
    public int puzzles() { return cleared.size(); }
    public boolean cleared(Challenge challenge) { return cleared.contains(challenge); }
    public int bestDay(Map map) { return bestDays[map.ordinal()]; }
    public int battleBonus() { return battleBonus; }

    public int acknowledgeBonus() {
        int amount = battleBonus;
        if (amount > 0) { battleBonus = 0; revision++; }
        return amount;
    }

    private void credit(int value) { balance = Math.min(LIMIT, balance + value); }

    private boolean awardBattle(int value) {
        if (value <= 0) { return false; }
        battleBonus = Math.min(LIMIT, battleBonus + value);
        credit(value);
        revision++;
        return true;
    }

    boolean adventureThrough(int level) {
        if (level <= adventure) { return false; }
        int gained = level - adventure;
        adventure = level;
        return awardBattle(gained * ADVENTURE_REWARD);
    }

    public boolean clearPuzzle(Challenge puzzle) {
        return cleared.add(puzzle) && awardBattle(PUZZLE_REWARD);
    }

    /** 保龄球捡起的硬币是实际增量，和首次通关奖励分开计算。 */
    public boolean collectBowlingCoins(int value) {
        return (value == 10 || value == 50) && awardBattle(value);
    }

    boolean survive(Map map, int completed) {
        int index = map.ordinal();
        if (completed <= bestDays[index]) { return false; }
        int gained = completed - bestDays[index];
        bestDays[index] = completed;
        return awardBattle(gained * DAY_REWARD);
    }

    public String select(Crop type) {
        if (!owns(type)) { return "在集市买下种袋，就能一直播种"; }
        if (selected != type) { selected = type; revision++; }
        return "已选" + type.label + "，点空花盆播种";
    }

    public String buy(Crop type) {
        if (owns(type)) { return "已拥有这个品种"; }
        if (balance < type.cost) { return shortage(type.cost); }
        balance -= type.cost;
        seeds.add(type);
        selected = type;
        revision++;
        return "已解锁" + type.label + "，回温室后点空盆播种";
    }

    public String buy(Tool tool) {
        if (owns(tool)) { return "已安装这件工具"; }
        if (balance < tool.cost) { return shortage(tool.cost); }
        balance -= tool.cost;
        tools.add(tool);
        revision++;
        return tool.label + "成功，" + tool.description;
    }

    private String shortage(int cost) { return "还差 " + (cost - balance) + " 金币，收获作物或接通水渠都能赚取"; }

    /** 横竖相邻的不同作物同时成熟时，先收的那一盆能获得一次额外收益。 */
    public int neighborBonus(int pot) {
        if (!plots[pot].ripe()) { return 0; }
        for (int other = 0; other < potCount(); other++) {
            if (plots[other].ripe() && plots[other].crop != plots[pot].crop
                    && Math.abs(pot % 3 - other % 3) + Math.abs(pot / 3 - other / 3) == 1) {
                return 4;
            }
        }
        return 0;
    }

    public int proceeds(int pot) {
        return plots[pot].ripe() ? plots[pot].crop.price + seasonBonus(plots[pot].crop) + neighborBonus(pot) : 0;
    }

    public String tend(int pot) {
        if (pot < 0 || pot >= potCount()) { return "在集市扩建花架后可使用这只花盆"; }
        Plot p = plots[pot];
        if (p.empty()) {
            plots[pot] = new Plot(selected, 0);
            revision++;
            return "已播种" + selected.label + (watered(pot) ? "，明天可以浇水" : "，再点一次浇水");
        }
        if (p.ripe()) {
            int bonus = neighborBonus(pot), earned = proceeds(pot);
            if (bonus > 0) { neighborHarvests = Math.min(LIMIT, neighborHarvests + 1); }
            int i = p.crop.ordinal();
            harvested[i] = Math.min(LIMIT, harvested[i] + 1);
            plots[pot] = EMPTY;
            credit(earned);
            revision++;
            return "采收" + p.crop.label + "  +" + earned + " 金币"
                    + (seasonBonus(p.crop) > 0 ? "    含当季 +3" : "")
                    + (bonus > 0 ? "    邻种 +4" : "");
        }
        if (watered(pot)) { return "这盆今天已浇过，下一天可继续"; }
        if (water() == 0) { return "水壶空了，进入下一天补满"; }
        grow(pot);
        usedWater++;
        revision++;
        return plots[pot].ripe() ? p.crop.label + "成熟了！点击花盆采收" :
                p.crop.label + "还需浇 " + (p.crop.steps - plots[pot].growth) + " 次水";
    }

    private void grow(int pot) {
        Plot p = plots[pot];
        plots[pot] = new Plot(p.crop, p.growth + 1);
        watered |= 1 << pot;
    }

    private boolean thirsty(int pot) {
        return !plots[pot].empty() && !plots[pot].ripe() && !watered(pot);
    }

    public int thirsty() {
        int count = 0;
        for (int i = 0; i < potCount(); i++) { if (thirsty(i)) { count++; } }
        return count;
    }

    public boolean sprinkler() { return canalsCleared() >= SPRAY_UNLOCK; }

    public String sprinkle() {
        if (!sprinkler()) { return "接通 3 条水渠后解锁一键浇水"; }
        int ready = 0, planted = 0;
        for (int i = 0; i < potCount(); i++) {
            if (!plots[i].empty()) { planted++; }
            if (plots[i].ripe()) { ready++; }
        }
        if (planted == 0) { return "选好种子后，点空花盆播种"; }
        if (planted == ready) { return "作物都成熟了，点花盆采收"; }
        if (thirsty() == 0) { return "所有幼苗今天都已喝饱"; }
        if (water() == 0) { return "水壶空了，进入下一天补满"; }
        int count = 0;
        for (int i = 0; i < potCount() && water() > 0; i++) {
            if (thirsty(i)) { grow(i); count++; usedWater++; }
        }
        revision++;
        int remaining = thirsty();
        return "已按花盆顺序浇水 " + count + " 次"
                + (remaining > 0 ? "，还有 " + remaining + " 盆缺水，下一天补满水壶" : "");
    }

    public String nextDay() {
        if (day == LIMIT) { return "已达到日历上限"; }
        day++;
        watered = usedWater = 0;
        revision++;
        if (rain()) {
            int count = 0;
            for (int i = 0; i < potCount(); i++) {
                if (thirsty(i)) { grow(i); count++; }
            }
            return "清晨阵雨，" + count + " 盆幼苗喝到了雨水，水壶已补满";
        }
        return seasonDay() == 1 ? "入" + season().label + "了，每盆当季作物多卖 3 金币" :
                "第 " + day + " 天，水壶已补满" + (rainTomorrow() ? "，明晨有雨" : "");
    }

    public int stage() { return stage; }
    public Canal canal() { return canals[stage]; }
    public Canal canal(int index) { return canals[index]; }

    public int canalsCleared() {
        int count = 0;
        for (Canal c : canals) { if (c.bestStars() > 0) { count++; } }
        return count;
    }

    public int stars() {
        int total = 0;
        for (Canal c : canals) { total += c.bestStars(); }
        return total;
    }

    public boolean unlocked(int index) {
        return index >= 0 && index < canals.length && (index == 0 || canals[index - 1].bestStars() > 0);
    }

    public String chooseStage(int index) {
        if (!unlocked(index)) { return "先接通上一条水渠"; }
        if (stage != index) { stage = index; revision++; }
        return "第 " + (index + 1) + " 关  " + canal().name();
    }

    public String restartCanal() {
        if (canal().moves() > 0) { canal().restart(); revision++; }
        return "本关已复原，已获星星和纪录保留";
    }

    public String turn(int index, boolean reverse) {
        int previous = canal().bestStars();
        if (!canal().turn(index, reverse)) { return ""; }
        return finishTurn(previous, "");
    }

    public String hint() {
        int previous = canal().bestStars();
        if (canal().hint() < 0) { return ""; }
        return finishTurn(previous, "已帮你旋转一格，本次最多 1 星");
    }

    private String finishTurn(int previous, String message) {
        revision++;
        if (!canal().solved()) { return message; }
        int earned = (canal().bestStars() - previous) * STAR_REWARD;
        credit(earned);
        return "清水抵达花田！  " + canal().stars() + " 星"
                + (earned > 0 ? "   +" + earned + " 金币" : "   已领过该星级奖励")
                + (previous == 0 && canalsCleared() == SPRAY_UNLOCK ? "   已解锁一键浇水" : "");
    }

    public int progress(Badge badge) {
        return switch (badge) {
            case FIRST -> totalHarvested();
            case BOUQUET -> (int) Arrays.stream(harvested).filter(n -> n > 0).count();
            case NEIGHBORS -> neighborHarvests;
            case WORKSHOP -> tools.size();
            case STREAM -> canalsCleared();
            case STARS -> stars();
            case ADVENTURE -> adventure;
            case PUZZLES -> puzzles();
            case SURVIVAL -> Arrays.stream(bestDays).max().orElse(0);
        };
    }

    public boolean claimed(Badge badge) { return claimed.contains(badge); }
    public boolean claimable(Badge badge) { return !claimed(badge) && progress(badge) >= badge.target; }

    public int availableBadges() {
        int count = 0;
        for (Badge b : Badge.values()) { if (claimable(b)) { count++; } }
        return count;
    }

    public String claim(Badge badge) {
        if (!claimable(badge)) { return claimed(badge) ? "奖励已领取" : badge.description; }
        claimed.add(badge);
        credit(badge.reward);
        revision++;
        return badge.label + "   +" + badge.reward + " 金币";
    }

    private static int bits(Set<? extends Enum<?>> values) {
        int bits = 0;
        for (Enum<?> value : values) { bits |= 1 << value.ordinal(); }
        return bits;
    }

    private static <T extends Enum<T>> void unpack(int bits, T[] all, EnumSet<T> set) throws IOException {
        require((bits >>> all.length) == 0);
        set.clear();
        for (T item : all) { if ((bits & (1 << item.ordinal())) != 0) { set.add(item); } }
    }

    public void write(DataOutput out) throws IOException {
        out.writeInt(day);
        out.writeInt(balance);
        out.writeInt(battleBonus);
        out.writeInt(neighborHarvests);
        out.writeInt(usedWater);
        out.writeInt(watered);
        out.writeInt(selected.ordinal());
        out.writeInt(bits(seeds));
        out.writeInt(bits(tools));
        out.writeInt(bits(claimed));
        out.writeInt(bits(cleared));
        out.writeInt(adventure);
        for (int n : bestDays) { out.writeInt(n); }
        for (int n : harvested) { out.writeInt(n); }
        for (Plot plot : plots) {
            out.writeInt(plot.empty() ? -1 : plot.crop.ordinal());
            out.writeInt(plot.growth);
        }
        out.writeInt(stage);
        for (Canal canal : canals) { canal.write(out); }
    }

    public static Garden read(DataInput in) throws IOException {
        Garden g = new Garden();
        g.day = bounded(in, 1, LIMIT);
        g.balance = bounded(in, 0, LIMIT);
        g.battleBonus = bounded(in, 0, LIMIT);
        g.neighborHarvests = bounded(in, 0, LIMIT);
        g.usedWater = bounded(in, 0, POTS);
        g.watered = bounded(in, 0, (1 << POTS) - 1);
        Crop[] crops = Crop.values();
        g.selected = crops[bounded(in, 0, crops.length - 1)];
        unpack(in.readInt(), crops, g.seeds);
        unpack(in.readInt(), Tool.values(), g.tools);
        unpack(in.readInt(), Badge.values(), g.claimed);
        unpack(in.readInt(), Challenge.values(), g.cleared);
        require(g.owns(Crop.DAISY) && g.owns(Crop.BELL) && g.owns(g.selected));
        require(g.water() >= 0 && (g.watered >>> g.potCount()) == 0 && g.usedWater <= Integer.bitCount(g.watered));
        g.adventure = bounded(in, 0, 14);
        for (int i = 0; i < g.bestDays.length; i++) { g.bestDays[i] = bounded(in, 0, 100); }
        for (int i = 0; i < g.harvested.length; i++) {
            g.harvested[i] = bounded(in, 0, LIMIT);
            require(g.harvested[i] == 0 || g.owns(crops[i]));
        }
        for (int i = 0; i < POTS; i++) {
            int kind = bounded(in, -1, crops.length - 1);
            if (kind == -1) { require(in.readInt() == 0); g.plots[i] = EMPTY; }
            else {
                require(i < g.potCount() && g.owns(crops[kind]));
                g.plots[i] = new Plot(crops[kind], bounded(in, 0, crops[kind].steps));
            }
        }
        g.stage = bounded(in, 0, Canal.count() - 1);
        for (int i = 0; i < g.canals.length; i++) {
            g.canals[i].read(in);
            require(g.unlocked(i) || g.canals[i].moves() == 0 && g.canals[i].bestStars() == 0);
        }
        require(g.unlocked(g.stage));
        for (Badge badge : g.claimed) { require(g.progress(badge) >= badge.target); }
        return g;
    }

    private static int bounded(DataInput in, int min, int max) throws IOException {
        int n = in.readInt();
        require(n >= min && n <= max);
        return n;
    }

    private static void require(boolean valid) throws IOException {
        if (!valid) { throw new IOException("花房存档数值无效"); }
    }
}

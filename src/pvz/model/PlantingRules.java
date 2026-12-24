package pvz.model;

/** 只判断地块和植物层，不检查牌组、阳光或冷却。空字符串表示可以放置。 */
final class PlantingRules {
    private PlantingRules() { }

    static String problem(GameModel game, PlantType card, int row, int col) {
        PlantType type = game.effectivePlant(card);
        if (type == null) { return "请先指定要复制的植物"; }
        if (!game.isInside(row, col)) { return "请选择可用的格子"; }

        int start = game.upgradeColumn(type, row, col);
        int end = type == PlantType.COB_CANNON ? start + 1 : start;
        if (end >= GameConfig.COLS) { return "需要横向相邻的两株玉米投手"; }
        if (game.getBossBattle() != null && end >= 8) { return "最右侧一列不能种植"; }
        for (int x = start; x <= end; x++) {
            if (game.getVaseChallenge() != null && game.getVaseChallenge().at(row, x) != null) {
                return "请先打碎这里的罐子";
            }
            if (game.hasCraterAt(row, x)) { return "弹坑尚未恢复"; }
            if (game.isIced(row, x)) { return "冰道尚未融化"; }
        }

        Plant existing = game.getPlant(row, start);
        FlowerPot pot = game.getFlowerPot(row, start);
        Pumpkin shell = game.getPumpkin(row, start);
        boolean water = game.isWaterRow(row);
        if (type == PlantType.FLOWER_POT) {
            if (water || game.getColumnChallenge() == null && !game.isSurvival()) { return "花盆只能放在陆地或屋顶"; }
            if (game.hasGraveAt(row, start)) { return "请先清理墓碑"; }
            if (pot != null) { return replacement(pot, type); }
            return existing == null && shell == null ? "" : "花盆需要空地";
        }
        if ((type == PlantType.SPIKEWEED || type == PlantType.SPIKEROCK) && (water || pot != null)) {
            return "地刺只能种在没有花盆的陆地上";
        }
        if (type == PlantType.POTATO_MINE && water) { return "土豆地雷只能种在陆地上"; }
        if (type.isAquatic() && !water) { return "水生植物只能种在水中"; }
        if (type == PlantType.CATTAIL && !water) { return "猫尾草需要水中的莲叶"; }

        for (int x = start; x <= end; x++) {
            FlowerPot support = game.getFlowerPot(row, x);
            if (support != null && support.isTransforming()) { return "请等待花盆变身完成"; }
            if (game.isRoof() && !ready(support)) { return "请先放置花盆"; }
        }
        if (existing != null && existing.isHeldByBungee()) { return "植物正被抓取"; }
        if (water) {
            LilyPad pad = game.getLilyPad(row, start);
            if (type == PlantType.LILY_PAD) {
                if (pad != null) { return replacement(pad, type); }
                return existing == null ? "" : "莲叶需要空水格";
            }
            if (type == PlantType.TANGLE_KELP || type == PlantType.SEA_SHROOM) {
                if (pad != null || shell != null) { return "请直接种在空水格"; }
                return existing == null ? "" : replacement(existing, type);
            }
            if (type == PlantType.CATTAIL) {
                if (existing instanceof Cattail) { return replacement(existing, type); }
                return existing == null && ready(pad) ? "" : "需要一片空闲的莲叶";
            }
            boolean bareWater = existing instanceof Cattail && type == PlantType.PUMPKIN
                    || existing instanceof SeaShroom && type == PlantType.COFFEE_BEAN;
            if (!bareWater) {
                for (int x = start; x <= end; x++) {
                    if (!ready(game.getLilyPad(row, x))) { return "请先在水格放一片莲叶"; }
                }
            }
        }
        boolean grave = game.hasGraveAt(row, start);
        if (type == PlantType.GRAVE_BUSTER) {
            if (!grave) { return "请选择一座墓碑"; }
            return existing == null ? "" : replacement(existing, type);
        }
        if (grave) { return "请先用墓碑吞噬者清理墓碑"; }
        if (type == PlantType.PUMPKIN) {
            if (existing instanceof CobCannon) { return "玉米加农炮不能套南瓜头"; }
            return shell == null ? "" : replacement(shell, type);
        }
        if (type == PlantType.COB_CANNON && (shell != null || game.getPumpkin(row, end) != null)) {
            return "请先铲除两格上的南瓜头";
        }
        if (existing != null && existing.getType() == type) { return replacement(existing, type); }
        if (type == PlantType.COFFEE_BEAN) {
            return ready(existing) && existing.getType().isMushroom() && existing.sleepsIn(game)
                    && existing.getCoffee() == null ? "" : "请选择一株正在睡眠的蘑菇";
        }
        if (type == PlantType.COB_CANNON) {
            return kernelPair(game, row, start) ? "" : "需要横向相邻的两株玉米投手";
        }
        PlantType base = type.upgradeBase();
        if (base != null) {
            return ready(existing) && existing.getType() == base ? "" : "请先种植" + base.getName();
        }
        return existing == null ? "" : "这里已有植物";
    }

    static boolean kernelPair(GameModel game, int row, int col) {
        if (!game.isInside(row, col) || col + 1 >= GameConfig.COLS) { return false; }
        for (int x = col; x <= col + 1; x++) {
            Plant base = game.getPlant(row, x);
            if (!(base instanceof KernelPult) || !ready(base) || game.getPumpkin(row, x) != null
                    || game.isWaterRow(row) && !ready(game.getLilyPad(row, x))
                    || game.isRoof() && !ready(game.getFlowerPot(row, x))) { return false; }
        }
        return true;
    }

    private static boolean ready(Plant plant) {
        return plant != null && plant.isAlive() && !plant.isTransforming()
                && !plant.isOffGround() && !plant.isHeldByBungee();
    }

    private static String replacement(Plant plant, PlantType type) {
        if (plant.getType() != type) { return "这里已有其他植物"; }
        if (plant.canReplace()) { return ""; }
        return ready(plant) ? "植物生命已满，无需补种" : "此时不能补种";
    }
}

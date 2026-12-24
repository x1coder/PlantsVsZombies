package pvz.model;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** 落点预览不可修改战场。失败的尝试保留阳光、卡片和原来的植物。 */
public final class PlantingRulesTest {
    private PlantingRulesTest() { }

    public static void main(String[] args) throws Exception {
        GameModel pool = GameModel.poolSurvival(42);
        pool.start();
        equip(pool, PlantType.PEASHOOTER, PlantType.LILY_PAD, PlantType.SEA_SHROOM,
                PlantType.POTATO_MINE, PlantType.SPIKEWEED, PlantType.COFFEE_BEAN);
        reject(pool, PlantType.PEASHOOTER, 2, 1, "莲叶");
        reject(pool, PlantType.POTATO_MINE, 2, 1, "陆地");
        reject(pool, PlantType.SPIKEWEED, 2, 1, "陆地");
        reject(pool, PlantType.LILY_PAD, 4, 1, "水");
        check(pool.plant(PlantType.LILY_PAD, 2, 1), "先放莲叶");
        reject(pool, PlantType.SEA_SHROOM, 2, 1, "空水格");
        check(pool.plant(PlantType.PEASHOOTER, 2, 1), "有底座后种植");
        reject(pool, PlantType.COFFEE_BEAN, 2, 1, "睡");
        reject(pool, PlantType.PEASHOOTER, 2, 1, "满");
        check(pool.canPlantAt(PlantType.PEASHOOTER, 1, 1), "仅地块预览不检查冷却");
        check(!pool.plant(PlantType.PEASHOOTER, 1, 1) && pool.getMessage().contains("冷却"), "实际使用检查冷却");

        GameModel roof = GameModel.roofSurvival(7);
        roof.start();
        equip(roof, PlantType.COB_CANNON, PlantType.SUNFLOWER);
        reject(roof, PlantType.SUNFLOWER, 1, 8, "花盆");
        Plant[][] plants = (Plant[][]) field("plants").get(roof);
        FlowerPot[][] pots = (FlowerPot[][]) field("flowerPots").get(roof);
        plants[1][2] = new KernelPult(1, 2);
        plants[1][3] = new KernelPult(1, 3);
        FlowerPot right = pots[1][3];
        pots[1][3] = null;
        check(!roof.canPlantAt(PlantType.COB_CANNON, 1, 2), "双格升级必须核对右侧花盆");
        pots[1][3] = right;
        plants[1][3].setGrabbedByBungee(true);
        check(!roof.canPlantAt(PlantType.COB_CANNON, 1, 3), "不能用已被抓住的右侧底座升级");
        plants[1][3].setGrabbedByBungee(false);
        check(roof.plant(PlantType.COB_CANNON, 1, 3), "右格可以落下双格炮");
        check(roof.getPlant(1, 2) == roof.getPlant(1, 3), "双格共享一个锚点");
        reject(roof, PlantType.SUNFLOWER, 5, 9, "格");
        CobCannon cannon = (CobCannon) roof.getPlant(1, 2);
        for (int i = 0; i < 350; i++) { roof.update(.02); }
        check(roof.canAimCobCannon(cannon), "装填完成可以瞄准");
        field("survivalTransitionRemaining").setDouble(roof, 1.0);
        check(!roof.fireCobCannon(cannon, 200, 220) && cannon.isReady(), "换天提示期间不消耗炮弹");
        field("survivalTransitionRemaining").setDouble(roof, 0.0);
        check(roof.shovel(1, 3) && !roof.canAimCobCannon(cannon), "已铲除的炮不能继续瞄准");
        System.out.println("PASS: side-effect-free placement, failure feedback, both supports and right-cell anchoring");
    }

    private static void reject(GameModel game, PlantType card, int row, int col, String reason) {
        int sun = game.getSunshine();
        double remaining = game.getPlantCooldown(card);
        String message = game.getMessage();
        game.drainEvents();
        check(!game.canPlantAt(card, row, col) && game.getMessage().equals(message), "预览无副作用");
        check(!game.plant(card, row, col) && game.getMessage().contains(reason), card + " 提示不符 " + game.getMessage());
        check(sun == game.getSunshine() && game.getPlantCooldown(card) == remaining
                && game.drainEvents().isEmpty(), "非法落点无消耗和音效");
    }

    private static void equip(GameModel game, PlantType... types) throws Exception {
        field("seedDeck").set(game, new ArrayList<>(List.of(types)));
        field("sunshine").set(game, 10000);
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = GameModel.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void check(boolean ok, String message) {
        if (!ok) { throw new AssertionError(message); }
    }
}

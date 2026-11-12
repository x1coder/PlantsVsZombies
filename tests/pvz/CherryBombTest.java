package pvz;
import pvz.model.*;
/** 验证真实引爆，而不只是验证类可以创建。 */
public final class CherryBombTest {
    private CherryBombTest() { }
    public static void main(String[] args) {
        GameModel game = new GameModel(LevelConfig.THIRD,42L);game.start();
        check(game.plant(PlantType.CHERRY_BOMB, 2, 3) && game.getSunshine() == 150, "消耗150阳光");
        check(game.drainEvents().contains(GameEvent.BOMB_ARM), "种下播放蓄力声");
        CherryBomb bomb = (CherryBomb)game.getPlant(2, 3);double x = bomb.getX();
        Zombie center = new NormalZombie(2, x + 40), upper = new FlagZombie(1, x - 70);
        ConeheadZombie lower = new ConeheadZombie(3, x + 75);
        Zombie farRow = new NormalZombie(0, x), farColumn = new NormalZombie(2, x + 230);
        for (Zombie zombie : new Zombie[]{center, upper, lower, farRow, farColumn}) { game.addZombie(zombie); }
        for (int i = 0; i < 29; i++) { game.update(.02); }
        double age = bomb.getAge(), cd = game.getPlantCooldown(PlantType.CHERRY_BOMB);
        game.togglePause();for (int i = 0; i < 100; i++) { game.update(.02); }
        check(bomb.getAge() == age && game.getPlantCooldown(PlantType.CHERRY_BOMB) == cd, "暂停冻结引信和50秒冷却");
        game.togglePause();for (int i = 0; i < 20; i++) { game.update(.02); }
        check(center.isAlive() && game.getPlant(2, 3) == bomb, "0.98秒尚未爆炸");game.update(.02);
        check(game.getPlant(2, 3) == null && !center.isAlive() && !upper.isAlive() && !lower.isAlive(), "炸掉三行目标及护甲，自身移除");
        check(farRow.getHealth() == farRow.getMaxHealth() && farColumn.getHealth() == farColumn.getMaxHealth(), "不伤范围外目标");
        check(game.getEffects().stream().filter(e -> e.getKind() == VisualEffect.Kind.CHARRED).count() == 3, "显示烧焦死亡");
        check(game.getEffects().stream().noneMatch(e -> e.getKind() == VisualEffect.Kind.PLANT_DEATH), "自身引爆不显示被吃");
        check(game.getEffects().stream().noneMatch(e -> e.getKind() == VisualEffect.Kind.CONE_DROP), "爆炸烧焦不能再飞出普通死亡的路障帽子");
        check(game.drainEvents().stream().filter(e -> e == GameEvent.EXPLOSION).count() == 1, "只爆炸一次");
        check(!game.plant(PlantType.CHERRY_BOMB, 2, 3) && game.getPlantCooldown(PlantType.CHERRY_BOMB) > 48, "仍需冷却");
        game.update(.02);check(!game.drainEvents().contains(GameEvent.EXPLOSION), "下一帧不重复爆炸");
        System.out.println("PASS: cherry fuse/range/armor/charred, cost/cooldown, pause, one-shot sound");
    }
    private static void check(boolean value, String message) { if (!value) { throw new AssertionError(message); } }
}

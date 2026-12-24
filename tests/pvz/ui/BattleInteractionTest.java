package pvz.ui;

import java.awt.Component;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.PlantType;

/** 选牌、单格命中和按键的顺序须一致。预览不得消耗种子、阳光或改变模型。 */
public final class BattleInteractionTest {
    private BattleInteractionTest() { }

    public static void main(String[] args) throws Exception {
        GameModel game = GameModel.survival(91L);
        game.startIntro();
        for (int i = 0; i < 180; i++) { game.update(.02); }
        var panel = new GamePanel(game, new GameAssets(), () -> { });
        AtomicInteger commits = new AtomicInteger();
        panel.setSeedActions(() -> { }, commits::incrementAndGet);
        List<PlantType> deck = List.of(PlantType.WALL_NUT, PlantType.POTATO_MINE, PlantType.PEASHOOTER,
                PlantType.SUNFLOWER, PlantType.SNOW_PEA, PlantType.COFFEE_BEAN, PlantType.CHOMPER,
                PlantType.JALAPENO, PlantType.REPEATER, PlantType.CHERRY_BOMB);
        for (int i = 0; i < game.getSelectablePlants().size(); i++) {
            Rectangle r = SeedChooserArt.gridBounds(i);
            check(SeedChooserArt.cardAt(game, r.x, r.y) == game.getSelectablePlants().get(i), "卡片索引");
            check(SeedChooserArt.cardAt(game, r.x + r.width, r.y) == null, "卡片间隙不响应");
        }
        for (PlantType type : deck) {
            Rectangle r = SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));
            panel.seedClick(r.x + 8, r.y + 10);
        }
        check(game.getBankPlants().equals(deck), "自选顺序");
        check(!game.placeSeedInSlot(null, 0) && !game.placeSeedInSlot(PlantType.IMITATER, 0)
                && !game.placeSeedInSlot(PlantType.CACTUS, 10), "无效选项不挤掉已选卡");
        check(game.placeSeedInSlot(PlantType.CACTUS, 9) && game.getBankPlants().size() == 10
                && game.getBankPlants().get(9) == PlantType.CACTUS, "满槽直接换入新卡");
        check(game.placeSeedInSlot(PlantType.CHERRY_BOMB, 9), "还原末张");
        check(game.placeSeedInSlot(deck.get(0), 9) && game.getBankPlants().get(0) == deck.get(9)
                && game.getBankPlants().get(9) == deck.get(0), "携带中的卡片只调换位置");
        check(!game.placeSeedInSlot(deck.get(0), 9) && game.placeSeedInSlot(deck.get(0), 0)
                && game.getBankPlants().equals(deck), "按键重复不会再改顺序");
        panel.undoSeed();
        panel.confirmSeeds();
        check(game.isChoosingSeeds() && commits.get() == 0 && game.getBankPlants().equals(deck.subList(0, 9)), "撤销后不能误确认");
        game.toggleSeed(deck.get(9));
        panel.confirmSeeds();
        panel.confirmSeeds();
        for (int i = 0; i < 170; i++) { game.update(.02); }
        check(commits.get() == 1 && game.getState() == GameState.RUNNING, "只触发一次开场");
        check(!game.placeSeedInSlot(PlantType.CACTUS, 2) && game.getBankPlants().equals(deck),
                "开场后不再替换卡片");
        for (int i = 0; i < deck.size(); i++) {
            int x = GamePanel.CARD_X + i * GamePanel.CARD_SPACING;
            check(GamePanel.slotAt(x, GamePanel.CARD_Y) == i, "命中卡槽");
            check(GamePanel.slotAt(x + GamePanel.CARD_WIDTH, GamePanel.CARD_Y) == -1, "卡槽间隙不响应");
            check(BattleKeys.SLOTS.label(game, i).equals(String.valueOf((i + 1) % 10)), "标记与数字键一致");
            panel.selectBankSlot(BattleKeys.SLOTS.slot(game, i));
            check(panel.isPlantSelected() && panel.selectedPlant() == deck.get(i), "按携带顺序取卡");
        }
        check(BattleKeys.CLASSIC.slot(game, 0) == 2 && BattleKeys.CLASSIC.slot(game, 2) == BattleKeys.SHOVEL
                && BattleKeys.CLASSIC.label(game, 2).equals("1"), "旧键位与旧标签一致");
        check(BattleKeys.SLOTS.range(0).isEmpty() && BattleKeys.SLOTS.range(1).equals("1")
                && BattleKeys.SLOTS.range(5).equals("1–5") && BattleKeys.SLOTS.range(10).endsWith("0"),
                "底栏只提示当前可用的数字键");
        panel.selectShovel();
        check(!panel.isPlantSelected() && panel.isShovelSelected(), "工具切换清理拿卡状态");
        check(game.plant(PlantType.REPEATER, 2, 1), "进入冷却");
        check(BattleHud.cardStatus(game, PlantType.REPEATER).contains("冷却")
                && BattleHud.cardStatus(game, PlantType.CHERRY_BOMB).contains("还差 50"), "冷却时间和实际差额");
        panel.selectBankSlot(9);
        check(!panel.isPlantSelected() && game.getSunshine() == 100, "缺少阳光不拿卡也不扣款");
        panel.afterBattleStep(game.getSurvivalRound());
        check(panel.isShovelSelected(), "同一天内保持已有工具");
        panel.afterBattleStep(game.getSurvivalRound() - 1);
        check(!panel.isShovelSelected(), "跨天选卡前丢弃旧工具");
        panel.selectShovel();
        panel.setModel(GameModel.roofSurvival(25L));
        check(!panel.isPlantSelected() && !panel.isShovelSelected(), "切换地图丢弃旧工具");

        game.togglePause();
        var menu = new BattleMenu(BattleMenu.button("继续游戏", true), BattleMenu.button("声音不可用", false),
                BattleMenu.button("窗口 F11", false), () -> { }, () -> { }, () -> { });
        menu.update(game, "进度已保存");
        var prompt = new BattleMenu.RestartPrompt(game, ok -> check(!ok, "取消不可确认重开"));
        for (double scale : new double[]{.75, 1, 1.5, 2}) {
            render(menu, BattleMenu.WIDTH, BattleMenu.HEIGHT, scale, "battle-pause");
            render(prompt, 1160, 680, scale, "battle-restart");
        }
        prompt.cancel();
        System.out.println("PASS: slot order, undo, confirm, card feedback, classic controls and scalable menus");
    }

    private static void render(JPanel panel, int w, int h, double scale, String name) throws Exception {
        panel.setSize((int) (w * scale), (int) (h * scale));
        panel.doLayout();
        for (Component c : panel.getComponents()) {
            check(c.getWidth() > 0 && c.getHeight() > 0 && panel.getVisibleRect().contains(c.getBounds()), "按钮不应越界");
            for (Component other : panel.getComponents()) {
                check(c == other || !c.getBounds().intersects(other.getBounds()), "按钮不应重叠");
            }
        }
        if (panel instanceof BattleMenu.RestartPrompt) {
            Rectangle buttons = panel.getComponent(0).getBounds().union(panel.getComponent(1).getBounds());
            check(Math.abs(buttons.getCenterX() - panel.getWidth() / 2.0) <= 1.5, "确认框的操作应在屏幕中央");
        }
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        panel.paint(g);
        g.dispose();
        if (panel instanceof BattleMenu.RestartPrompt) {
            int center = panel.getWidth() / 2;
            int y = panel.getHeight() / 2 - (int) (30 * scale);
            check((image.getRGB(center - (int) (155 * scale), y) >>> 24) == 255
                    && (image.getRGB(center + (int) (155 * scale), y) >>> 24) == 255, "确认框两侧须有完整的不透明底板");
        }
        if (scale == 1) { ImageIO.write(image, "png", Path.of("out", name + ".png").toFile()); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}

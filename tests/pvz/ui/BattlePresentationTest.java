package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

/** 使用真实鼠标事件检查缩放、最边缘格子的种植/铲除，并输出动作时间线。 */
public final class BattlePresentationTest {
    private BattlePresentationTest() { }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                for (double scale : new double[]{1, .75}) { interactions(scale); }
                originalPeaAndClearance();
                timeline();
                BufferedImage parts = ImageIO.read(BattlePresentationTest.class.getResource("/graphics/Screen/FlagMeterParts.png"));
                BufferedImage zoom = new BufferedImage(parts.getWidth() * 8, parts.getHeight() * 8, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = zoom.createGraphics();g.drawImage(parts, 0, 0, zoom.getWidth(), zoom.getHeight(), null);g.dispose();
                ImageIO.write(zoom, "png", new File("out/flag-parts-inspection.png"));
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: scaled edge-cell placement, shovel preview/removal/cancel, pause guard, production/shooting timeline");
    }

    private static void interactions(double scale) throws java.io.IOException {
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);game.start();GamePanel panel = new GamePanel(game);
        panel.setSize((int) (1160 * scale), (int) (680 * scale));
        click(panel, GamePanel.CARD_X + 30, GamePanel.CARD_Y + 35, 1);
        click(panel, GamePanel.lawnViewX(8.5 * GameConfig.CELL_WIDTH), GamePanel.lawnViewY(41), 1);
        check(game.getPlant(0, 8) instanceof Peashooter, "右上角格子准确种植");
        click(panel, GamePanel.CARD_X + GamePanel.CARD_SPACING + 30, GamePanel.CARD_Y + 35, 1);
        click(panel, GamePanel.LAWN_X - 1, GamePanel.lawnViewY(205), 1);
        check(game.getPlant(2, 0) == null && game.getSunshine() == 200, "左侧一像素不能误种到首列");
        click(panel, GamePanel.lawnViewX(47), GamePanel.lawnViewY(4.5 * GameConfig.CELL_HEIGHT), 1);
        check(game.getPlant(4, 0) instanceof Sunflower && game.getSunshine() == 150, "左下角格子准确种植");
        click(panel, GamePanel.SHOVEL_X + 35, GamePanel.SHOVEL_Y + 35, 1);
        check(panel.isShovelSelected(), "铲子可以点击选择");
        Point hover = screen(panel, GamePanel.lawnViewX(47), GamePanel.lawnViewY(4.5 * GameConfig.CELL_HEIGHT));
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0, hover.x, hover.y, 0, false));
        if (scale == 1) { capture(panel, "battle-tools-review.png"); }
        game.togglePause();click(panel, GamePanel.lawnViewX(47), GamePanel.lawnViewY(369), 1);
        check(game.getPlant(4, 0) != null, "暂停点击不得铲除");game.togglePause();
        click(panel, GamePanel.lawnViewX(47), GamePanel.lawnViewY(369), 1);
        check(game.getPlant(4, 0) == null && game.getPlant(0, 8) != null && !panel.isShovelSelected(), "只铲目标并自动放回铲子");
        click(panel, GamePanel.SHOVEL_X + 35, GamePanel.SHOVEL_Y + 35, 1);
        click(panel, GamePanel.lawnViewX(799), GamePanel.lawnViewY(41), 3);
        check(!panel.isShovelSelected() && game.getPlant(0, 8) != null, "右键取消，植物不受伤");
    }

    private static void timeline() throws java.io.IOException {
        GameAssets assets = new GameAssets();
        check(assets.has(GameAssets.Key.PEASHOOTER), "只使用原来的射手GIF");
        BufferedImage strip = new BufferedImage(900, 290, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = strip.createGraphics();g.setColor(new Color(238, 240, 216));g.fillRect(0, 0, 900, 290);
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));g.setColor(new Color(32, 61, 35));
        g.drawString("同一株原GIF射手：摇摆 / 蓄力 / 吐出 / 恢复    ·    向日葵轻暖光与单颗阳光", 16, 23);
        double[] moments = {0, .14, .26, .42, .56, .68};
        for (int i = 0; i < moments.length; i++) {
            int x = i * 150 + 75;
            assets.drawPeashooter(g, x, 75, 0, moments[i] < Peashooter.ACTION_SECONDS ? moments[i] : -1);
            if (moments[i] >= Peashooter.WINDUP && moments[i] < .56) {
                assets.draw(GameAssets.Key.PEA, g, x + 30 + (int) ((moments[i] - .24) * 80), 64, 16, 16, 0);
            }
            g.setColor(new Color(40, 64, 34));g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
            g.drawString(String.format(java.util.Locale.ROOT, "%.2f秒", moments[i]), x - 23, 141);
        }
        GameModel garden = new GameModel(pvz.model.LevelConfig.THIRD,42L);garden.start();garden.plantSunflower(0, 0);
        Sunflower flower = (Sunflower) garden.getPlant(0, 0);
        double[] sunTimes = {4.9, 5.4, 5.8, 6.02, 6.2, 6.6};
        for (int i = 0; i < sunTimes.length; i++) {
            while (garden.getElapsed() + 1e-8 < sunTimes[i]) { garden.update(.02); }
            int x = i * 150 + 75;
            assets.drawPlantGlow(g, x, 196, garden.getElapsed(), flower.getGlow());
            Sun produced = garden.getSuns().stream().filter(s -> s.isPlantProduced()).findFirst().orElse(null);
            if (produced != null) {
                Graphics2D sun = (Graphics2D) g.create();
                sun.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, produced.getOpacity()));
                assets.draw(GameAssets.Key.SUN, sun, (int)(x + produced.getX() - flower.getX()) - 29, (int)(196 + produced.getY() - 41) - 29, 58, 58, garden.getElapsed());sun.dispose();
            }
            g.setColor(new Color(40, 64, 34));g.drawString(String.format(java.util.Locale.ROOT, "%.2f秒", garden.getElapsed()), x - 23, 263);
        }
        g.dispose();ImageIO.write(strip, "png", new File("out/plant-actions-review.png"));
    }

    private static void originalPeaAndClearance() {
        GameAssets assets = new GameAssets();
        BufferedImage idle = pea(assets, -1), begin = pea(assets, 0), attack = pea(assets, .3), end = pea(assets, .64);
        int headChanges = 0;
        for (int y = 0; y < idle.getHeight(); y++) {
            for (int x = 0; x < idle.getWidth(); x++) {
                check(idle.getRGB(x, y) == begin.getRGB(x, y), "攻击起点就是原待机画面，不换另一株植物");
                check(idle.getRGB(x, y) == end.getRGB(x, y), "攻击结束准确回到同一株待机状态");
                if (idle.getRGB(x, y) != attack.getRGB(x, y)) { headChanges++; }
                if (y >= 117) { check(idle.getRGB(x, y) == attack.getRGB(x, y), "吐豌豆不能再覆盖一套叶子和脚底"); }
            }
        }
        check(headChanges > 60, "头部实际发生吐豌豆形变");
        for (GameAssets.Key key : new GameAssets.Key[]{GameAssets.Key.ZOMBIE_WALK, GameAssets.Key.CONE_WALK, GameAssets.Key.FLAG_WALK}) {
            for (int step = 0; step < 12; step++) {
                BufferedImage image = new BufferedImage(260, 240, BufferedImage.TYPE_INT_ARGB);Graphics2D g = image.createGraphics();
                assets.drawZombiePose(key, g, 130, 200, step * .27, false, false, key == GameAssets.Key.CONE_WALK);g.dispose();
                int top = 240;
                for (int y = 0; y < 240; y++) { for (int x = 0; x < 260; x++) { if ((image.getRGB(x, y) >>> 24) > 32) { top = Math.min(top, y); } } }
                check(GamePanel.lawnViewY(top - 200 + 81) > GamePanel.BANK_HEIGHT + 4, "最上排完整角色和旗帜必须低于放大后卡槽底沿并保留间隙");
            }
        }
    }
    private static BufferedImage pea(GameAssets assets, double action) {
        BufferedImage image = new BufferedImage(160, 150, BufferedImage.TYPE_INT_ARGB);Graphics2D g = image.createGraphics();
        assets.drawPeashooter(g, 80, 80, .35, action);g.dispose();return image;
    }

    private static Point screen(GamePanel panel, int x, int y) { return new Point((int) (x * panel.getWidth() / 1160.0), (int) (y * panel.getHeight() / 680.0)); }
    private static void click(GamePanel panel, int x, int y, int button) {
        Point p = screen(panel, x, y);
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0, p.x, p.y, 1, false, button));
    }
    private static void capture(GamePanel panel, String name) throws java.io.IOException {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image, "png", new File("out", name));
    }
    private static void check(boolean ok, String message) { if (!ok) { throw new AssertionError(message); } }
}


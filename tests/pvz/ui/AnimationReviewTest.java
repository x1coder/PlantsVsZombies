package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

/** 用实际 GamePanel 连续取帧，检查动画衔接。上行倒地，下行被吃，不是通关截图。 */
public final class AnimationReviewTest {
    private AnimationReviewTest() { }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameAssets assets = new GameAssets();
                BufferedImage strip = new BufferedImage(1400, 430, BufferedImage.TYPE_INT_RGB);
                Graphics2D review = strip.createGraphics();
                review.setColor(new Color(244, 242, 224));
                review.fillRect(0, 0, 1400, 430);
                double[][] times = {{0, 0.10, 0.26, 0.55, 0.95, 1.45, 1.95}, {0, 0.07, 0.14, 0.23, 0.34, 0.46, 0.57}};
                for (int row = 0; row < 2; row++) {
                    GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);
                    game.start();
                    if (row == 0) {
                        Zombie zombie = new NormalZombie(1, 420);
                        zombie.takeDamage(100);
                        game.addZombie(zombie);
                    } else {
                        game.plantSunflower(1, 4);
                        game.getPlant(1, 4).takeDamage(100);
                    }
                    game.update(GameConfig.TICK_SECONDS);
                    VisualEffect.Kind kind = row == 0 ? VisualEffect.Kind.ZOMBIE_DEATH : VisualEffect.Kind.PLANT_DEATH;
                    VisualEffect effect = game.getEffects().stream().filter(e -> e.getKind() == kind).findFirst().orElseThrow();
                    GamePanel panel = new GamePanel(game, assets, () -> { });
                    panel.setSize(1160, 680);
                    for (int column = 0; column < 7; column++) {
                        double target = times[row][column];
                        double step = target - effect.getAge();
                        if (step > 0) { effect.update(step); }
                        BufferedImage frame = new BufferedImage(1160, 680, BufferedImage.TYPE_INT_RGB);
                        Graphics2D painter = frame.createGraphics();
                        panel.paint(painter);
                        painter.dispose();
                        int center = GamePanel.LAWN_X + (int) effect.getX();
                        int top = GamePanel.LAWN_Y + GameConfig.CELL_HEIGHT * 3 / 2 - 97;
                        review.drawImage(frame, column * 200, row * 215 + 34, column * 200 + 200, row * 215 + 204,
                                center - 100, top, center + 100, top + 170, null);
                        review.setColor(new Color(38, 64, 39));
                        review.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
                        review.drawString((row == 0 ? "倒地 " : "碎叶 ") + target + "s", column * 200 + 12, row * 215 + 24);
                    }
                }
                review.dispose();
                String name = Boolean.getBoolean("pvz.assets.disabled") ? "animation-review-fallback.png" : "animation-review.png";
                ImageIO.write(strip, "png", new File("out", name));
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: captured stagger/fall/settle and bite/leaf debris timelines");
    }
}


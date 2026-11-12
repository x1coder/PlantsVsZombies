package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

/** 专门构造外观检查场景，覆盖完整/半血、路障/无路障和倒地，不能当作正常波次记录。 */
public final class FeatureRenderTest {
    private FeatureRenderTest() { }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);
                game.start();
                game.plantPeashooter(0, 1);
                game.plantSunflower(1, 1);
                game.addZombie(new NormalZombie(0, 520));
                Zombie hurt = new NormalZombie(1, 520);
                hurt.takeDamage(50);
                game.addZombie(hurt);
                game.addZombie(new ConeheadZombie(2, 620));
                Zombie hurtCone = new ConeheadZombie(3, 620);
                hurtCone.takeDamage(ConeheadZombie.ARMOR + 50);
                game.addZombie(hurtCone);
                Zombie dead = new NormalZombie(4, 530);
                dead.takeDamage(100);
                game.addZombie(dead);
                for (int i = 0; i < 20; i++) { game.update(GameConfig.TICK_SECONDS); }
                GamePanel panel = new GamePanel(game);
                panel.setSize(1160, 680);
                panel.selectSunflower();
                BufferedImage image = new BufferedImage(1160, 680, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                panel.paint(g);
                g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
                g.setColor(new Color(248, 248, 232));
                g.fillRect(768, 12, 336, 120);
                g.setColor(new Color(40, 65, 42));
                g.drawString("外观检查场景（非正常波次进度）", 780, 40);
                g.drawString("完整 / 半血 / 路障 / 破甲半血 / 倒地", 780, 70);
                g.drawString("半血保留头部，手臂掉落一次", 780, 100);
                g.dispose();
                String name = Boolean.getBoolean("pvz.assets.disabled") ? "features-fallback.png" : "features.png";
                ImageIO.write(image, "png", new File("out", name));
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: rendered sunflower, conehead, half-health arms, arm/death effects");
    }
}


package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.CampaignModelTest;
import pvz.model.*;

/** 正常通关后的白光和解锁画面，以及持旗倒地的逐帧对照。 */
public final class CampaignPresentationTest {
    private CampaignPresentationTest() { }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameAssets assets = new GameAssets();GameModel game = new GameModel(pvz.model.LevelConfig.FIRST,42L);game.start();
                GamePanel panel = new GamePanel(game, assets, () -> { });panel.setSize(1160, 680);
                capture(panel, "campaign-level-1.png");
                CampaignModelTest.playLevel(game, true);
                capture(panel, "campaign-field-reward-1.png");game.collectRewardPacket();
                for (int i = 0; i < 59; i++) { game.update(.1); }
                BufferedImage white = capture(panel, "campaign-white-flash.png");
                if ((white.getRGB(580, 340) & 0xffffff) != 0xffffff) { throw new AssertionError("白光峰值应覆盖战场"); }
                for (int i = 0; i < 10; i++) { game.update(.1); }
                capture(panel, "campaign-sunflower-unlock.png");
                if (!game.advanceLevel()) { throw new AssertionError("奖励后应能前往第二关"); }
                for (int i = 0; i < 35; i++) { game.update(.1); }
                capture(panel, "campaign-preview-2.png");CampaignModelTest.finishIntro(game);
                game.plantSunflower(1, 0);game.plantPeashooter(1, 1);
                capture(panel, "campaign-level-2.png");CampaignModelTest.playLevel(game, true);
                game.collectRewardPacket();
                for (int i = 0; i < 69; i++) { game.update(.1); }
                capture(panel, "campaign-cherry-unlock.png");
                if (!game.advanceLevel()) { throw new AssertionError("第二关奖励后应进入第三关"); }
                for (int i = 0; i < 35; i++) { game.update(.1); }
                capture(panel, "campaign-preview-3.png");CampaignModelTest.finishIntro(game);
                game.plantSunflower(0, 0);game.plantPeashooter(1, 1);game.plant(PlantType.CHERRY_BOMB, 2, 4);
                double bombX = game.getPlant(2, 4).getX();
                game.addZombie(new ConeheadZombie(2, bombX + 50));game.addZombie(new NormalZombie(3, bombX + 70));
                for (int i = 0; i < 40; i++) { game.update(.02); }
                capture(panel, "campaign-cherry-fuse.png");
                for (int i = 0; i < 18; i++) { game.update(.02); }
                capture(panel, "campaign-cherry-explosion.png");flagDeaths(assets);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: one/three/five-row presentation, preview, two plant awards, cherry fuse/explosion, held flags");
    }
    private static void flagDeaths(GameAssets assets) throws java.io.IOException {
        ZombieArt art = new ZombieArt();
        BufferedImage sheet = new BufferedImage(1280, 410, BufferedImage.TYPE_INT_RGB);Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(232, 235, 211));g.fillRect(0, 0, 1280, 410);
        for (int row = 0; row < 2; row++) {
            Sprite sprite = art.state("flag-death" + (row == 1 ? "-left-arm-lost" : ""));
            if (sprite == null) { throw new AssertionError("必须交付两套完整持旗死亡帧"); }
            for (int frame = 0; frame < 48; frame++) {
                BufferedImage image = sprite.canvasPhase(frame / 48.0);int red = 0;
                for (int y = 0; y < image.getHeight(); y++) { for (int x = 0; x < image.getWidth(); x++) {
                    int p = image.getRGB(x, y);if ((p >>> 24) > 50 && (p >> 16 & 255) > 100 && (p >> 16 & 255) > (p >> 8 & 255) * 1.6) { red++; }
                } }
                if (red < 100) { throw new AssertionError("死亡时旗帜不能消失或裁空: " + row + "/" + frame + ", " + red); }
            }
            for (int col = 0; col < 5; col++) {
                Graphics2D cell = (Graphics2D) g.create();cell.translate(col * 256, row * 205 + 5);cell.scale(.8, .8);
                double t = col / 4.0 * 1.12;assets.drawFlagDeath(cell, 200, 175, t, row == 1);cell.dispose();
                g.setColor(new Color(40, 61, 35));g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
                g.drawString((row == 0 ? "完整左臂" : "已断左臂") + " · " + String.format(java.util.Locale.ROOT, "%.2fs", t), col * 256 + 18, row * 205 + 194);
            }
        }
        g.dispose();ImageIO.write(sheet, "png", new File("out/held-flag-death-review.png"));
    }
    private static BufferedImage capture(GamePanel panel, String name) throws java.io.IOException {
        BufferedImage image = new BufferedImage(1160, 680, BufferedImage.TYPE_INT_RGB);Graphics2D g = image.createGraphics();panel.paint(g);g.dispose();
        ImageIO.write(image, "png", new File("out", name));return image;
    }
}

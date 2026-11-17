package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

/** 比较实际绘制结果，检查前后遮挡、房屋镜头和两种不同的波次提示。 */
public final class DefensePresentationTest {
    private DefensePresentationTest() { }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameAssets assets = new GameAssets();
                BufferedImage first = overlap(assets, false), reverse = overlap(assets, true);
                for (int y = 0; y < first.getHeight(); y++) {
                    for (int x = 0; x < first.getWidth(); x++) {
                        check(first.getRGB(x, y) == reverse.getRGB(x, y), "前后遮挡不能取决于僵尸添加顺序");
                    }
                }
                ImageIO.write(first, "png", new File("out/front-zombie-cover.png"));
                GameModel house = running();house.addZombie(new NormalZombie(2, -70));house.update(.02);
                GamePanel panel = panel(house, assets);
                check(panel.getHousePan() > 0 && house.getState() == GameState.RUNNING, "过道仍正常行走，镜头显示房屋");
                capture(panel, "house-approach.png");
                house.addZombie(new NormalZombie(2, GameConfig.HOUSE_ENTRY_X));house.update(.02);
                check(house.getState() == GameState.LOST, "房屋入口才出现失败画面");
                capture(panel, "house-entered-loss.png");
                GameModel waves = running();GamePanel wavePanel = panel(waves, assets);int warnings = 0, finals = 0;
                while (waves.getState() == GameState.RUNNING) {
                    waves.update(.02);
                    for (GameEvent event : waves.drainEvents()) {
                        if (event == GameEvent.HUGE_WAVE) {
                            warnings++;check(wavePanel.getWaveNotice().equals("一大波僵尸正在来临！"), "大波提示简洁");
                            captureWarning(wavePanel, "synchronized-warning-" + warnings + ".png");
                        }
                        if (event == GameEvent.FINAL_WAVE) {
                            finals++;check(wavePanel.getWaveNotice().equals("最后一波"), "最终波显示四个字，音效同帧触发");
                            captureWarning(wavePanel, "synchronized-final-wave.png");
                        }
                    }
                    for (Zombie zombie : waves.getZombies()) {
                        zombie.takeDamage(zombie.getHealth() + (zombie instanceof ConeheadZombie cone ? cone.getArmor() : 0));
                    }
                }
                check(warnings == waves.getWaves().getHugeWaveCount() && finals == 1, "按关卡提示大波，只显示一次最终波画面");
            } catch (IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: insertion-independent overlap, house approach/loss, synchronized flags, configured warnings and final-wave text");
    }
    private static GameModel running() { GameModel game = new GameModel(LevelConfig.THIRD,42L);game.start();return game; }
    private static GamePanel panel(GameModel game, GameAssets assets) {
        GamePanel panel = new GamePanel(game, assets, () -> { });panel.setSize(GamePanel.WIDTH, GamePanel.HEIGHT);return panel;
    }
    private static BufferedImage overlap(GameAssets assets, boolean reverse) {
        GameModel game = running();Zombie front = new NormalZombie(2, 355), back = new ConeheadZombie(2, 370);
        if (reverse) { game.addZombie(back);game.addZombie(front); }
        else { game.addZombie(front);game.addZombie(back); }
        return render(panel(game, assets));
    }
    private static BufferedImage render(GamePanel panel) {
        BufferedImage image = new BufferedImage(GamePanel.WIDTH, GamePanel.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();panel.paint(g);g.dispose();return image;
    }
    private static void capture(GamePanel panel, String name) throws IOException {
        ImageIO.write(render(panel), "png", new File("out", name));
    }
    private static void captureWarning(GamePanel panel,String name)throws IOException{
        BufferedImage image=render(panel);
        int red=0;
        for(int y=290;y<390;y++){
            for(int x=320;x<840;x++){
                if((image.getRGB(x,y)&0xffffff)==0xed4227){red++;}
            }
        }
        check(red>600,"草坪波次提示应为屏幕中央的解谜红字");
        ImageIO.write(image,"png",new File("out",name));
    }
    private static void check(boolean value, String message) { if (!value) { throw new AssertionError(message); } }
}


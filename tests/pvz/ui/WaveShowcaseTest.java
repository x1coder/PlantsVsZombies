package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.model.*;

/** 正常布阵推进完整关卡，按配置验证预警、暂停与旗帜领队，不注入额外出怪。 */
public final class WaveShowcaseTest {
    private WaveShowcaseTest() { }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);game.start();game.plantSunflower(0, 0);
                GamePanel panel = new GamePanel(game);panel.setSize(1160, 680);
                int expected=game.getWaves().getHugeWaveCount();
                boolean[] warnings = new boolean[expected], flags = new boolean[expected];
                double[] flagAt = new double[expected];java.util.Arrays.fill(flagAt,-1);boolean crowd = false;
                int warningEvents = 0;
                for (int i = 0; i < 6500 && game.getState() == GameState.RUNNING; i++) {
                    for (Sun sun : game.getSuns().toArray(new Sun[0])) { game.collectSun(sun.getX(), sun.getY()); }
                    if (game.getPlant(1, 0) == null && game.getPlantCooldown(PlantType.SUNFLOWER) <= 0
                            && game.getSunshine() >= Sunflower.COST) { game.plantSunflower(1, 0); }
                    if (game.getPlantCooldown() <= 0 && game.getSunshine() >= Peashooter.COST) {
                        for (int row = 0; row < GameConfig.ROWS; row++) {
                            if (game.getPlant(row, 1) == null) { game.plantPeashooter(row, 1);break; }
                        }
                    }
                    game.update(GameConfig.TICK_SECONDS);
                    for (GameEvent event : game.drainEvents()) { if (event == GameEvent.HUGE_WAVE) { warningEvents++; } }
                    if (game.getWaves().isHugeWaveWarning()) {
                        int n = game.getWaves().getWarningWaveNumber() - 1;
                        if (!warnings[n]) {
                            capture(panel, "huge-wave-" + (n + 1) + "-warning.png");warnings[n] = true;
                            if (n == expected-1) { capture(panel, "huge-wave-warning.png"); }
                            double time = game.getElapsed();int spawned = game.getWaves().getSpawned();
                            game.togglePause();for (int j = 0; j < 250; j++) { game.update(GameConfig.TICK_SECONDS); }
                            if (game.getElapsed() != time || game.getWaves().getSpawned() != spawned || !game.getWaves().isHugeWaveWarning()) {
                                throw new AssertionError("每次大波的预警暂停都应冻结");
                            }
                            game.togglePause();
                        }
                    }
                    int n = game.getWaves().getHugeWaveNumber() - 1;
                    if (n >= 0 && flagAt[n] < 0 && game.getZombies().stream().anyMatch(z -> z instanceof FlagZombie && z.isAlive())) {
                        flagAt[n] = game.getElapsed();
                    }
                    if (n >= 0 && !flags[n] && flagAt[n] > 0 && game.getElapsed() - flagAt[n] >= 3.1) {
                        if (game.getZombies().stream().noneMatch(z -> z instanceof FlagZombie && z.isAlive())) {
                            throw new AssertionError("每次大波的旗帜必须真实在场");
                        }
                        capture(panel, "huge-wave-" + (n + 1) + "-leader.png");flags[n] = true;
                        if (n == expected-1) { capture(panel, "flag-wave.png"); }
                    }
                    if (!crowd && game.getWaves().isFinished()) { capture(panel, "final-wave.png");crowd = true; }
                }
                boolean complete=true;for(int n=0;n<expected;n++){complete &= warnings[n] && flags[n];}
                if (!complete || !crowd || warningEvents != expected || game.getState() != GameState.WON) {
                    throw new AssertionError("必须有对应次数的预警、旗帜领队和正常通关");
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        });
        System.out.println("PASS: configured huge-wave warnings and flag leaders, pause freeze, full natural victory");
    }
    private static void capture(GamePanel panel, String name) throws java.io.IOException {
        BufferedImage image = new BufferedImage(1160, 680, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image, "png", new File("out", name));
    }
}


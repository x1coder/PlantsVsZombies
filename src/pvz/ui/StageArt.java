package pvz.ui;

import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import pvz.model.ConeheadZombie;
import pvz.model.FlagZombie;
import pvz.model.Zombie;

/** 街道待机和烧焦塌落使用各自的原版动作，不复用行走帧或逐帧撑满图片。 */
final class StageArt {
    private final Map<String, Sprite> sprites = new HashMap<>();
    static final double CHARRED_SECONDS = 43.0 / 15;
    StageArt() {
        if (Boolean.getBoolean("pvz.assets.disabled")) { return; }
        for (String name : new String[]{"normal-idle", "normal-idle2", "cone-idle", "flag-idle", "charred"}) {
            var url = StageArt.class.getResource("/graphics/Zombies/Stage/" + name + ".png");
            if (url == null) { continue; }
            try { sprites.put(name, Sprite.loadAtlas(url, name.equals("charred") ? 43 : 48, 8, 166, 160)); }
            catch (java.io.IOException error) { System.err.println("过场动画不可用：" + name); }
        }
    }
    int stateCount() { return sprites.size(); }
    boolean drawIdle(Graphics2D graphics, Zombie zombie, double baseline, double time, int index) {
        String name = zombie instanceof FlagZombie ? "flag-idle" : zombie instanceof ConeheadZombie ? "cone-idle"
                : index % 2 == 0 ? "normal-idle" : "normal-idle2";
        Sprite sprite = sprites.get(name);if (sprite == null) { return false; }
        double duration = name.endsWith("idle2") ? 1.15 : 2.2;
        draw(graphics, sprite, zombie.getX(), baseline, (time + index * .37) / duration);return true;
    }
    boolean drawCharred(Graphics2D graphics, double x, double baseline, double age) {
        Sprite sprite = sprites.get("charred");if (sprite == null) { return false; }
        // 固定校准脚底，保留原塌落轨迹，不能按每帧包围框重新居中或拉伸。
        draw(graphics, sprite, x - 12.5, baseline + 8, Math.min(.999999, age / CHARRED_SECONDS));return true;
    }
    private void draw(Graphics2D graphics, Sprite sprite, double x, double baseline, double phase) {
        Graphics2D g = (Graphics2D)graphics.create();
        g.translate(x - ZombieArt.ANCHOR_X * ZombieArt.SCALE, baseline - ZombieArt.ANCHOR_Y * ZombieArt.SCALE);
        g.scale(ZombieArt.SCALE, ZombieArt.SCALE);sprite.drawPhase(g,phase,false);g.dispose();
    }
}

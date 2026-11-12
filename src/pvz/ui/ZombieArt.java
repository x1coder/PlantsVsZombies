package pvz.ui;

import java.awt.Graphics2D;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** 完整状态动画：原版左臂断口、三张路障图；运行时只选帧，不挖透明洞或重画腿。 */
final class ZombieArt {
    static final double SCALE = .92;
    static final int WIDTH = 166, HEIGHT = 160, ANCHOR_X = 107, ANCHOR_Y = 155;
    private static final String ROOT = "/graphics/Zombies/Original/";
    private final Map<String, Sprite> states = new HashMap<>();

    ZombieArt() {
        if (Boolean.getBoolean("pvz.assets.disabled")) { return; }
        try (var input = ZombieArt.class.getResourceAsStream(ROOT + "motion.properties")) {
            if (input == null) { return; }
            Properties metadata = new Properties(); metadata.load(input);
            for (String key : metadata.stringPropertyNames()) {
                if (!key.endsWith(".frames") || key.equals("walk.frames") || key.equals("eat.frames")) { continue; }
                String name = key.substring(0, key.length() - ".frames".length());
                var url = ZombieArt.class.getResource(ROOT + name + ".png");
                if (url == null) { throw new IOException("缺少完整状态: " + name); }
                boolean death = name.startsWith("flag-death");
                Sprite sprite = Sprite.loadAtlas(url, Integer.parseInt(metadata.getProperty(key)), 8, death ? 320 : WIDTH, death ? 220 : HEIGHT);
                if (name.startsWith("left-arm-") || name.startsWith("dropped-cone-")) { sprite.preparePieces(); }
                states.put(name, sprite);
            }
        } catch (IOException | RuntimeException error) {
            states.clear();
            System.err.println("原版状态图集不可用，将使用绘图：" + error.getMessage());
        }
    }

    int stateCount() { return states.size(); }
    boolean drawFlagDeath(Graphics2D graphics, double x, double baseline, double seconds, boolean armLost) {
        Sprite sprite = states.get("flag-death" + (armLost ? "-left-arm-lost" : ""));
        if (sprite == null) { return false; }
        Graphics2D g = (Graphics2D) graphics.create();g.translate(x - 200 * SCALE, baseline - 175 * SCALE);g.scale(SCALE, SCALE);
        sprite.drawPhase(g,Math.min(.99999, Math.max(0, seconds) / 1.12),false);g.dispose();return true;
    }
    Sprite state(String name) { return states.get(name); }

    boolean draw(Graphics2D g, GameAssets.Key key, double x, double baseline, double phase,
                 boolean armLost, boolean eating, int coneStage) {
        return draw(g,key,x,baseline,phase,armLost,eating,coneStage,false);
    }
    boolean draw(Graphics2D g,GameAssets.Key key,double x,double baseline,double phase,boolean armLost,boolean eating,int coneStage,boolean chilled){
        boolean flag = key == GameAssets.Key.FLAG_WALK || key == GameAssets.Key.FLAG_ATTACK;
        String type = flag ? "flag" : coneStage < 3 ? "cone" + (coneStage + 1) : "normal";
        String name = type + (eating ? "-eat" : "-walk")
                + (armLost && coneStage == 3 ? "-left-arm-lost" : "");
        Sprite sprite = states.get(name);
        if (sprite == null) { return false; }
        Graphics2D body = (Graphics2D) g.create();
        body.translate(x - ANCHOR_X * SCALE, baseline - ANCHOR_Y * SCALE);
        body.scale(SCALE, SCALE);
        sprite.drawPhase(body,phase,chilled);
        body.dispose();
        return true;
    }

    Sprite.Piece arm(boolean eating, double phase) {
        Sprite sprite = states.get(eating ? "left-arm-eat" : "left-arm-walk");
        return sprite == null ? null : sprite.piecePhase(phase);
    }

    Sprite.Piece cone(boolean eating, double phase) {
        Sprite sprite = states.get(eating ? "dropped-cone-eat" : "dropped-cone-walk");
        return sprite == null ? null : sprite.piecePhase(phase);
    }
}

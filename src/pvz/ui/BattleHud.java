package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.PlantType;

/** 操作反馈只占用现有底栏，避免挡住首排目标。冷却显示使用战斗时间，按键反馈使用真实时间。 */
final class BattleHud {
    private static final int TOP = WaveProgressView.TOP;
    private static final Color CREAM = new Color(255, 245, 201);
    private static final Color MINT = new Color(186, 238, 141);
    private static final Color AMBER = new Color(255, 202, 111);
    private static final Color INK = new Color(31, 41, 31);
    private static final Color BRASS = new Color(184, 149, 83);
    private static final Color LINE = new Color(100, 118, 83);
    private static final GradientPaint BASE = new GradientPaint(0, TOP, new Color(55, 72, 51), 0, 680, new Color(25, 38, 32));
    private static final Font KEY = new Font(Font.DIALOG, Font.BOLD, 12);
    private static final Font BODY = new Font(Font.DIALOG, Font.BOLD, 13);
    private static final BasicStroke THIN = new BasicStroke(1);
    private static final String BADGES = BattleKeys.DIGITS + "S";
    private static final BufferedImage[][] BADGE_IMAGES = badges();
    private BufferedImage controls;
    private int controlSlots = -1;
    private PlantType rejected;
    private long until;

    void clear() { rejected = null; }

    void unavailable(PlantType card) {
        rejected = card;
        until = System.nanoTime() + 1_600_000_000L;
    }

    static String cardStatus(GameModel game, PlantType card) {
        double remaining = game.getPlantCooldown(card);
        int missing = game.getPlantCost(card) - game.getSunshine();
        if (remaining > 0) {
            int tenths = Math.max(1, (int) Math.ceil(remaining * 10 - 1e-8));
            String time = "冷却 " + (tenths / 10) + "." + (tenths % 10) + " 秒";
            return missing > 0 ? time + "   ·   还差 " + missing + " 阳光" : time;
        }
        if (missing > 0) { return "还差 " + missing + " 阳光"; }
        return game.getPlantCost(card) + " 阳光   ·   可以使用";
    }

    private static String name(GameModel model, PlantType card) {
        if (card == PlantType.IMITATER && model.getImitaterTarget() != null) {
            return "模仿 " + model.getImitaterTarget().getName();
        }
        return card.getName();
    }

    void draw(Graphics2D graphics, GameModel model, PlantType hover, PlantType selected,
              int row, int col, boolean shovel, boolean aiming) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean blocked = rejected != null && System.nanoTime() - until < 0 && model.isPlantAvailable(rejected)
                && (model.getPlantCooldown(rejected) > 0 || model.getSunshine() < model.getPlantCost(rejected));
        if (!blocked) { rejected = null; }
        if (model.getState() == GameState.RUNNING && !model.isSurvivalTransition()
                && !aiming && !shovel && !blocked && hover == null && selected == null) {
            drawControls(g, model.getBankPlants().size());
            g.dispose();
            return;
        }
        background(g);
        g.setFont(BODY);
        if (model.getState() != GameState.RUNNING || model.isSurvivalTransition()) {
            if (model.isChoosingSeeds()) { info(g, "选卡", "退格移除末张   ·   回车确认", CREAM); }
            else if (model.getState() == GameState.PAUSED) { info(g, "已暂停", "按空格继续", CREAM); }
        } else if (blocked) {
            info(g, name(model, rejected), cardStatus(model, rejected), AMBER);
        } else if (aiming) {
            info(g, "瞄准", "点击战场开火   ·   右键取消", AMBER);
        } else if (shovel) {
            info(g, "铲子", "点击植物铲除   ·   右键取消", AMBER);
        } else if (hover != null) {
            boolean ready = model.getPlantCooldown(hover) <= 0 && model.getSunshine() >= model.getPlantCost(hover);
            info(g, name(model, hover), cardStatus(model, hover), ready ? MINT : AMBER);
        } else if (selected != null) {
            String problem = row < 0 ? "" : model.getPlantingProblem(selected, row, col);
            String hint = row < 0 ? "选择种植位置" : "第 " + (row + 1) + " 行  第 " + (col + 1) + " 列";
            info(g, name(model, selected), problem.isEmpty() ? hint + "   ·   右键取消" : problem,
                    problem.isEmpty() ? MINT : AMBER);
        }
        g.dispose();
    }

    private static void background(Graphics2D g) {
        g.setPaint(BASE);
        g.fillRect(0, TOP, GamePanel.WIDTH, GamePanel.HEIGHT - TOP);
        g.setColor(INK);
        g.fillRect(0, TOP, GamePanel.WIDTH, 2);
        g.setColor(LINE);
        g.fillRect(0, TOP + 2, GamePanel.WIDTH, 1);
    }

    /** 只保留当前显示比例的一条静态底栏。悬停信息和波次仍逐帧更新。 */
    private void drawControls(Graphics2D g, int slots) {
        var transform = g.getTransform();
        int width = GamePanel.WIDTH, height = GamePanel.HEIGHT - TOP;
        int w = (int) Math.ceil(width * Math.min(4, Math.max(.5, transform.getScaleX())));
        int h = (int) Math.ceil(height * Math.min(4, Math.max(.5, transform.getScaleY())));
        if (controls == null || controls.getWidth() != w || controls.getHeight() != h || slots != controlSlots) {
            controlSlots = slots;
            controls = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D bar = controls.createGraphics();
            bar.setRenderingHints(g.getRenderingHints());
            bar.scale(w / (double) width, h / (double) height);
            bar.translate(0, -TOP);
            background(bar);
            int x = slots == 0 ? 15 : control(bar, 15, BattleKeys.ACTIVE.range(slots), "选卡");
            x = control(bar, x, "S", "铲子");
            x = control(bar, x, "F", "倍速");
            x = control(bar, x, "空格", "暂停");
            control(bar, x, "F11", "全屏");
            bar.dispose();
        }
        g.drawImage(controls, 0, TOP, width, height, null);
    }

    private static BufferedImage[][] badges() {
        BufferedImage[][] images = new BufferedImage[2][BADGES.length()];
        for (int state = 0; state < images.length; state++) {
            for (int i = 0; i < BADGES.length(); i++) {
                BufferedImage icon = new BufferedImage(54, 60, BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g = icon.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.scale(3, 3);
                key(g, BADGES.substring(i, i + 1), 1, 1, 16, state == 1);
                g.dispose();
                images[state][i] = icon;
            }
        }
        return images;
    }

    static void badge(Graphics2D g, String label, int x, int y, boolean active) {
        if (label.isEmpty()) { return; }
        BufferedImage badge = BADGE_IMAGES[active ? 1 : 0][BADGES.indexOf(label)];
        g.drawImage(badge, x - 1, y - 1, 18, 20, null);
    }

    private static void info(Graphics2D g, String label, String text, Color accent) {
        g.setColor(accent);
        g.fillRoundRect(16, TOP + 11, 4, 14, 4, 4);
        g.drawString(label, 28, TOP + 22);
        int x = 40 + g.getFontMetrics().stringWidth(label);
        g.setColor(LINE);
        g.fillRect(x, TOP + 11, 1, 14);
        g.setColor(CREAM);
        g.drawString(text, x + 12, TOP + 22);
    }

    private static int control(Graphics2D g, int x, String key, String action) {
        g.setFont(KEY);
        int width = Math.max(20, g.getFontMetrics().stringWidth(key) + 12);
        key(g, key, x, TOP + 8, width, false);
        g.setFont(BODY);
        g.setColor(CREAM);
        g.drawString(action, x + width + 6, TOP + 22);
        return x + width + g.getFontMetrics().stringWidth(action) + 24;
    }

    private static void key(Graphics2D g, String key, int x, int y, int width, boolean active) {
        if (key.isEmpty()) { return; }
        g.setStroke(THIN);
        g.setColor(active ? MINT : INK);
        g.fillRoundRect(x, y, width, 18, 7, 7);
        g.setColor(active ? CREAM : BRASS);
        g.drawRoundRect(x, y, width, 18, 7, 7);
        g.setFont(KEY);
        g.setColor(active ? INK : CREAM);
        g.drawString(key, x + (width - g.getFontMetrics().stringWidth(key)) / 2, y + 13);
    }
}

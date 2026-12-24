package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JPanel;
import pvz.model.GameModel;
import pvz.model.GameState;

/** 战场菜单与重开确认共用一套可缩放的绘制参数。交互仍由 Swing 按钮处理。 */
final class BattleMenu extends JPanel {
    private static final long serialVersionUID = 1L;
    static final int WIDTH = 424, HEIGHT = 382;
    private static final Color INK = new Color(21, 33, 26);
    private static final Color CREAM = new Color(255, 246, 206);
    private static final Color GOLD = new Color(225, 190, 117);
    private static final Color MINT = new Color(188, 231, 161);
    private static final Color ALERT = new Color(255, 189, 137);
    private final JButton resume, sound, fullscreen, guide, restart, back;
    private String title = "", stage = "", status = "";

    BattleMenu(JButton resume, JButton sound, JButton fullscreen, Runnable showGuide,
               Runnable restartGame, Runnable returnToMenu) {
        super(null);
        setOpaque(false);
        this.resume = resume;
        this.sound = sound;
        this.fullscreen = fullscreen;
        guide = button("图鉴", false);
        restart = button("重新开始", false);
        back = button("返回菜单", false);
        guide.addActionListener(e -> showGuide.run());
        restart.addActionListener(e -> restartGame.run());
        back.addActionListener(e -> returnToMenu.run());
        for (JButton button : new JButton[]{resume, sound, fullscreen, guide, restart, back}) { add(button); }
    }

    void update(GameModel model, String saveStatus) {
        String nextTitle = model.getState() == GameState.PAUSED ? "游戏暂停" : "游戏菜单";
        String nextStage = model.getStageName();
        if (title.equals(nextTitle) && stage.equals(nextStage) && status.equals(saveStatus)) { return; }
        title = nextTitle;
        stage = nextStage;
        status = saveStatus;
        getAccessibleContext().setAccessibleName(title + " " + stage);
        repaint();
    }

    @Override public void doLayout() {
        double sx = getWidth() / (double) WIDTH, sy = getHeight() / (double) HEIGHT;
        place(resume, sx, sy, 37, 102, 350, 55);
        place(sound, sx, sy, 37, 168, 170, 45);
        place(fullscreen, sx, sy, 217, 168, 170, 45);
        place(guide, sx, sy, 37, 222, 170, 45);
        place(restart, sx, sy, 217, 222, 170, 45);
        place(back, sx, sy, 37, 276, 350, 45);
    }

    private static void place(JButton b, double sx, double sy, int x, int y, int w, int h) {
        b.setBounds((int) Math.round(x * sx), (int) Math.round(y * sy),
                (int) Math.round(w * sx), (int) Math.round(h * sy));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = card(graphics, getWidth(), getHeight(), HEIGHT);
        centered(g, title, 56, 27, CREAM);
        centered(g, stage, 83, 15, GOLD);
        boolean failed = status.contains("失败");
        String hint = failed ? "存档写入失败，请检查存档目录" : status.equals("进度已保存") ? status : "";
        if (resume.isEnabled()) { hint += (hint.isEmpty() ? "" : "    ·    ") + "空格继续"; }
        centered(g, hint, 347, 14, failed ? ALERT : MINT);
        g.dispose();
    }

    private static Graphics2D card(Graphics graphics, int width, int height, int designHeight) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(width / (double) WIDTH, height / (double) designHeight);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(12, 19, 13, 120));
        g.fillRoundRect(2, 9, WIDTH - 4, designHeight - 10, 42, 42);
        g.setColor(INK);
        g.fillRoundRect(2, 1, WIDTH - 4, designHeight - 10, 42, 42);
        g.setPaint(new GradientPaint(0, 0, new Color(68, 88, 61), 0, designHeight, new Color(29, 46, 38)));
        g.fillRoundRect(7, 6, WIDTH - 14, designHeight - 20, 34, 34);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(7, 6, WIDTH - 14, designHeight - 20, 34, 34);
        g.setColor(new Color(135, 146, 101));
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(13, 12, WIDTH - 26, designHeight - 32, 23, 23);
        for (int x : new int[]{37, WIDTH - 37}) {
            g.drawLine(x, 46, x < WIDTH / 2 ? 92 : WIDTH - 92, 46);
            g.fillPolygon(new int[]{x - 4, x, x + 4, x}, new int[]{46, 42, 46, 50}, 4);
        }
        return g;
    }

    private static void centered(Graphics2D g, String text, int baseline, int size, Color color) {
        g.setFont(new Font(Font.DIALOG, Font.BOLD, size));
        int x = (WIDTH - g.getFontMetrics().stringWidth(text)) / 2;
        g.setColor(INK);
        g.drawString(text, x, baseline + 2);
        g.setColor(color);
        g.drawString(text, x, baseline);
    }

    static void drawRoofPause(Graphics2D graphics, String stage) {
        Graphics2D panel = (Graphics2D) graphics.create();
        panel.translate(229, 143);
        Graphics2D g = card(panel, 342, 342, 424);
        centered(g, "游戏暂停", 55, 27, CREAM);
        centered(g, stage, 86, 17, GOLD);
        centered(g, "空格继续", 111, 14, MINT);
        g.dispose();
        panel.dispose();
    }

    static JButton button(String name, boolean primary) {
        return new MenuButton(name, primary);
    }

    private static final class MenuButton extends ImmediateButton {
        private static final long serialVersionUID = 1L;
        private final boolean primary;

        MenuButton(String label, boolean primary) {
            super(label);
            this.primary = primary;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusable(false);
            setRolloverEnabled(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            boolean on = isEnabled() && getModel().isRollover();
            boolean pressed = getModel().isPressed();
            int edge = Math.max(2, h / 13), radius = Math.max(6, h / 3);
            g.setColor(INK);
            g.fillRoundRect(0, edge, w, h - edge, radius, radius);
            if (pressed) { g.translate(0, edge); }
            Color top = primary && isEnabled() ? new Color(255, 223, 136) : new Color(84, 109, 80);
            Color bottom = primary && isEnabled() ? new Color(226, 167, 72) : new Color(49, 73, 56);
            g.setPaint(new GradientPaint(0, 0, on ? top.brighter() : top, 0, h, on ? bottom.brighter() : bottom));
            g.fillRoundRect(1, 0, w - 2, h - edge - 1, radius, radius);
            g.setColor(primary || on ? GOLD : new Color(130, 153, 110));
            g.drawRoundRect(1, 0, w - 3, h - edge - 1, radius, radius);
            int size = Math.max(8, (int) (h * .38));
            g.setFont(new Font(Font.DIALOG, Font.BOLD, size));
            int textWidth = g.getFontMetrics().stringWidth(getText());
            if (textWidth > w - 10 && w > 10) {
                g.setFont(g.getFont().deriveFont(Math.max(8f, (float) size * (w - 10) / textWidth)));
            }
            var metrics = g.getFontMetrics();
            int x = (w - metrics.stringWidth(getText())) / 2;
            int y = (h - edge + metrics.getAscent() - metrics.getDescent()) / 2;
            g.setColor(!isEnabled() ? new Color(157, 166, 149) : primary ? INK : CREAM);
            g.drawString(getText(), x, y);
            g.dispose();
        }
    }

    /** 临时玻璃层阻止点击穿透，Esc 只取消，重开须明确点击。 */
    static final class RestartPrompt extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int HEIGHT = 230;
        private final JButton keep = button("保留进度", true);
        private final JButton reset = button("从第 1 天开始", false);
        private final String stage;

        RestartPrompt(GameModel model, Consumer<Boolean> decision) {
            super(null);
            setOpaque(false);
            stage = model.getStageName();
            getAccessibleContext().setAccessibleName("确认重新开始 " + stage);
            addMouseListener(new MouseAdapter() { });
            keep.addActionListener(e -> decision.accept(false));
            reset.addActionListener(e -> decision.accept(true));
            add(keep);
            add(reset);
        }

        void cancel() { keep.doClick(0); }

        private double scale() { return Math.min(getWidth() / 1160.0, getHeight() / 680.0); }

        @Override public void doLayout() {
            double scale = scale();
            int left = (int) Math.round((getWidth() - BattleMenu.WIDTH * scale) / 2);
            int top = (int) Math.round((getHeight() - HEIGHT * scale) / 2);
            for (JButton b : new JButton[]{keep, reset}) {
                place(b, scale, scale, b == keep ? 37 : 217, 135, 170, 46);
                b.setLocation(b.getX() + left, b.getY() + top);
            }
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D shade = (Graphics2D) graphics.create();
            shade.setColor(new Color(5, 15, 11, 170));
            shade.fillRect(0, 0, getWidth(), getHeight());
            int w = (int) Math.round(BattleMenu.WIDTH * scale()), h = (int) Math.round(HEIGHT * scale());
            shade.translate((getWidth() - w) / 2, (getHeight() - h) / 2);
            Graphics2D g = card(shade, w, h, HEIGHT);
            centered(g, "重新开始生存？", 55, 26, CREAM);
            centered(g, stage, 84, 16, GOLD);
            centered(g, "将清空这张地图的阵地和进度", 111, 16, ALERT);
            centered(g, "按 Esc 取消", 202, 13, MINT);
            g.dispose();
            shade.dispose();
        }
    }
}

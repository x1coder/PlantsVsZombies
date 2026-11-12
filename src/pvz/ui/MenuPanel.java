package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 参考原版布局：木牌标题、四块凸起石牌、底部图鉴书与花盆入口。 */
public final class MenuPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    @SuppressWarnings("serial") private final GameAssets assets;
    private final MenuButton start;
    private final MenuButton sound;
    private MenuButton levelSelect;
    private MenuButton survivalButton;
    @SuppressWarnings("serial") private Runnable onSurvival=()->{};
    void setSurvivalAction(Runnable action){onSurvival=action;}
    void setSurvivalResume(boolean value){if(survivalButton!=null){String title=value?"继续生存":"生存模式";if(!title.equals(survivalButton.getText())){survivalButton.setText(title);}}}
    private boolean levelSelectionUnlocked;
    private boolean resume;
    private String notice = "欢迎回来，准备好守住你的花园！";
    private transient BufferedImage backgroundCache;
    private String cachedNotice;
    private String audioText;
    private String saveStatus="";
    private boolean campaignCompleted;
    void setCampaignCompleted(boolean value) { if(campaignCompleted!=value){campaignCompleted=value;backgroundCache=null;repaint();} }
    void setLevelSelectionUnlocked(boolean value) {
        if(levelSelectionUnlocked==value){return;}levelSelectionUnlocked=value;
        if(value){notice="冒险已通关，可以自由选择关卡重玩";backgroundCache=null;}
        levelSelect.setText(value?"选择关卡":"通关后选关");
        levelSelect.setToolTipText(value?"自由重玩白天八关与夜间2-1、2-2":"首次冒险需要按顺序完成全部十关");repaint();
    }
    void setSaveStatus(String text) { if(!text.equals(saveStatus)){saveStatus=text;repaint();} }

    MenuPanel(GameAssets assets, Runnable onStart, Runnable onAlmanac, Runnable onHelp,
              Runnable onSound, Runnable onExit, Runnable onStoneClick) {
        this(assets,onStart,onAlmanac,onHelp,onSound,onExit,onStoneClick,()->{});
    }
    MenuPanel(GameAssets assets, Runnable onStart, Runnable onAlmanac, Runnable onHelp,
              Runnable onSound, Runnable onExit, Runnable onStoneClick, Runnable onSelectLevel) {
        this.assets = assets;
        setLayout(null);
        setPreferredSize(new Dimension(1160, 740));
        start = stone("冒险模式", 0.00, 0.34, true, () -> {
            onStoneClick.run();
            onStart.run();
        });
        String[] modes = {"玩玩小游戏", "解谜模式", "生存模式"};
        double[] tops = {0.37, 0.58, 0.79};
        for (int i = 0; i < modes.length; i++) {
            String mode = modes[i];
            boolean selection=i==0;
            boolean survival=i==2;
            MenuButton button = stone(mode, tops[i], tops[i] + 0.20, false, () -> {
                onStoneClick.run();
                if(survival){onSurvival.run();return;}
                if(selection && levelSelectionUnlocked){onSelectLevel.run();return;}
                if(selection){notice="首次冒险请依次通关，完成十关后开放选关";repaint();return;}
                notice = mode + "尚未开放，请选择冒险模式";
                repaint();
            });
            if(survival){survivalButton=button;button.setToolTipText("选择白天草坪或白天泳池，各有独立进度");continue;}
            if(selection){
                levelSelect=button;button.putClientProperty("nativeKey",GameAssets.Key.NATIVE_MINI);
                button.setText("通关后选关");button.setToolTipText("首次冒险需要按顺序完成全部十关");continue;
            }
            button.setToolTipText("未开放：当前课程版实现冒险模式");
        }
        bottom("图鉴", 369, 433, 105, 115, onAlmanac);
        sound = bottom("选项", 642, 481, 78, 55, onSound);
        bottom("帮助", 726, 514, 70, 50, onHelp);
        bottom("退出", 797, 502, 68, 50, onExit);
    }

    private MenuButton stone(String title, double top, double bottom, boolean adventure, Runnable action) {
        MenuButton button = new MenuButton(title, top, bottom, adventure);
        button.putClientProperty("stoneEntry", Boolean.TRUE);
        button.addActionListener(event -> action.run());
        add(button);
        return button;
    }

    private MenuButton bottom(String title, int x, int y, int width, int height, Runnable action) {
        MenuButton button = new MenuButton(title, new Rectangle(x, y, width, height));
        button.addActionListener(event -> action.run());
        add(button);
        return button;
    }

    JButton getStartButton() { return start; }
    void setResume(boolean value) {
        if (resume == value) { return; }
        resume = value;
        start.setText(value ? "继续游戏" : "冒险模式");
    }
    void setAudioText(String text) {
        if (text.equals(audioText)) { return; }
        audioText = text;
        sound.setToolTipText(text + "，点击切换；快捷键 M");
        backgroundCache = null;repaint();
    }

    @Override public void doLayout() {
        for (java.awt.Component component : getComponents()) { ((MenuButton) component).place(); }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (backgroundCache == null || backgroundCache.getWidth() != getWidth() || backgroundCache.getHeight() != getHeight()
                || !notice.equals(cachedNotice)) {
            backgroundCache = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), BufferedImage.TYPE_INT_RGB);
            paintBackground(backgroundCache.createGraphics());cachedNotice = notice;
        }
        graphics.drawImage(backgroundCache, 0, 0, null);
        if(!saveStatus.isEmpty()) {
            Graphics2D label=(Graphics2D)graphics.create();label.scale(getWidth()/900.0,getHeight()/600.0);
            label.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));label.setColor(new Color(25,44,25,170));label.drawString(saveStatus,36,564);
            label.setColor(new Color(246,241,194));label.drawString(saveStatus,35,563);label.dispose();
        }
    }

    /** 静态石材与字形只生成一次，日常重绘直接贴缓存，不能阻塞鼠标事件队列。 */
    void prepareCaches() {
        doLayout();
        for (java.awt.Component component : getComponents()) { ((MenuButton) component).prepareCache(); }
        String original=start.getText();start.setText("继续游戏");start.prepareCache();start.setText(original);start.prepareCache();
        BufferedImage warm = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = warm.createGraphics();paint(g);g.dispose();
    }

    private void paintBackground(Graphics2D g) {
        quality(g);
        g.scale(getWidth() / 900.0, getHeight() / 600.0);
        if (!assets.drawStretch(GameAssets.Key.MENU, g, 0, 0, 900, 600)) {
            g.setPaint(new GradientPaint(0, 0, new Color(33, 87, 50), 900, 600, new Color(159, 179, 111)));
            g.fillRect(0, 0, 900, 600);
            g.setPaint(new GradientPaint(460, 65, new Color(157, 158, 142), 830, 470, new Color(74, 80, 81)));
            g.fill(StoneFace.slice(-0.15, 1.2, 900, 600));
        }
        drawWelcome(g);
        if(campaignCompleted) { assets.drawSilverTrophy(g,288,419,70,120); }
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        g.setColor(new Color(238, 237, 205));
        g.drawString("空格 / 回车进入冒险  ·  M 声音  |  " + (audioText == null ? "声音加载中" : audioText), 35, 582);
        g.dispose();
    }

    private void drawWelcome(Graphics2D g) {
        // 两根吊绳和多边形木牌对应参考图左侧的欢迎牌；标题使用游戏正式名称。
        g.setColor(new Color(36, 40, 28));
        g.setStroke(new BasicStroke(5));
        g.drawLine(69, 0, 69, 180); g.drawLine(308, 0, 308, 174);
        Path2D board = polygon(37, 62, 80, 54, 315, 57, 340, 68, 333, 135,
                312, 143, 43, 140, 30, 124);
        g.translate(3, 5); g.setColor(new Color(24, 34, 19, 155)); g.fill(board); g.translate(-3, -5);
        g.setPaint(new GradientPaint(0, 57, new Color(146, 130, 84), 0, 143, new Color(91, 78, 48)));
        g.fill(board);
        Graphics2D grain = (Graphics2D) g.create();
        grain.clip(board);
        grain.setStroke(new BasicStroke(0.8f));
        for (int i = 0; i < 22; i++) {
            int y = 62 + i * 4;
            grain.setColor(new Color(i % 2 == 0 ? 204 : 51, i % 2 == 0 ? 180 : 45, i % 2 == 0 ? 120 : 29, 45));
            grain.drawArc(19 - i % 4 * 9, y, 330 + i % 3 * 19, 7, 0, 180);
        }
        grain.dispose();
        g.setStroke(new BasicStroke(3)); g.setColor(new Color(51, 47, 28)); g.draw(board);
        g.setColor(new Color(187, 164, 103, 135)); g.drawLine(44, 70, 327, 75); g.drawLine(45, 131, 319, 135);
        g.setColor(new Color(72, 66, 41)); g.fillRoundRect(46, 80, 279, 46, 13, 13);
        // 简单骷髅装饰由Java2D绘制，避免依赖参考截图里的完整游戏界面。
        g.setColor(new Color(125, 115, 78)); g.fillOval(149, 8, 75, 62);
        g.setColor(new Color(47, 47, 34)); g.setStroke(new BasicStroke(3)); g.drawOval(149, 8, 75, 62);
        g.fill(polygon(161, 32, 175, 24, 182, 40, 173, 46, 161, 43));
        g.fill(polygon(191, 27, 207, 31, 214, 43, 195, 47));
        g.fill(polygon(182, 48, 188, 48, 191, 57, 179, 57));
        g.setColor(new Color(175, 162, 113)); g.fillRect(172, 60, 7, 12); g.fillRect(184, 60, 7, 14); g.fillRect(196, 59, 7, 12);
        center(g, "植物大战僵尸", 185, 107, 31, new Color(146, 210, 53));
        Path2D strip = polygon(37, 153, 326, 148, 338, 164, 329, 190, 42, 195, 31, 178);
        g.setColor(new Color(51, 47, 29)); g.fill(strip);
        g.setStroke(new BasicStroke(2)); g.setColor(new Color(173, 151, 96)); g.draw(strip);
        center(g, notice, 184, 178, 13, new Color(248, 239, 195));
    }

    private static Path2D.Double polygon(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) { p.lineTo(xy[i], xy[i + 1]); }
        p.closePath();
        return p;
    }

    private static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static void center(Graphics2D g, String text, double x, double y, int size, Color color) {
        g.setFont(new Font("KaiTi", Font.BOLD, size));
        int left = (int) (x - g.getFontMetrics().stringWidth(text) / 2.0);
        g.setColor(new Color(19, 27, 20, 140)); g.drawString(text, left + 1, (int) y + 1);
        g.setColor(color); g.drawString(text, left, (int) y);
    }

    private final class MenuButton extends ImmediateButton {
        private static final long serialVersionUID = 1L;
        private final double top, bottom;
        private final boolean adventure;
        private final Rectangle accessory;
        private Path2D.Double surface = new Path2D.Double();
        private transient BufferedImage[] appearance;
        private String cachedText;
        private final transient java.util.Map<String,BufferedImage[]> variants = new java.util.HashMap<>();
        private transient Shape logicalSurface;
        private GameAssets.Key nativeKey() {
            if(getClientProperty("nativeKey") instanceof GameAssets.Key key){return key;}
            return adventure ? GameAssets.Key.ADVENTURE : getText().equals("玩玩小游戏") ? GameAssets.Key.NATIVE_MINI
                    : getText().equals("解谜模式") ? GameAssets.Key.NATIVE_PUZZLE : GameAssets.Key.NATIVE_SURVIVAL;
        }

        MenuButton(String title, double top, double bottom, boolean adventure) {
            super(title); this.top = top; this.bottom = bottom; this.adventure = adventure; accessory = null;
            setup();
        }
        MenuButton(String title, Rectangle accessory) {
            super(title); this.accessory = accessory; top = bottom = 0; adventure = false;
            setup();
        }
        private void setup() {
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setFocusable(false);
            setRolloverEnabled(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void place() {
            if (accessory != null) {
                setBounds((int) (accessory.x * MenuPanel.this.getWidth() / 900.0),
                        (int) (accessory.y * MenuPanel.this.getHeight() / 600.0),
                        (int) (accessory.width * MenuPanel.this.getWidth() / 900.0),
                        (int) (accessory.height * MenuPanel.this.getHeight() / 600.0));
                return;
            }
            logicalSurface = StoneSurface.outline(assets, nativeKey(), top, bottom);
            Shape shape = AffineTransform.getScaleInstance(MenuPanel.this.getWidth()/900.0,MenuPanel.this.getHeight()/600.0).createTransformedShape(logicalSurface);
            Rectangle bounds = shape.getBounds();
            // 给外凸石牌的侧面和投影留出绘制空间，点击仍只认石碑正面。
            bounds.grow(9, 9);
            setBounds(bounds);
            surface = new Path2D.Double(shape);
            surface.transform(AffineTransform.getTranslateInstance(-bounds.x, -bounds.y));
        }

        @Override public boolean contains(int x, int y) {
            if (accessory == null) { return surface.contains(x, y); }
            return new Ellipse2D.Double(0, 0, getWidth(), getHeight()).contains(x, y);
        }

        @Override protected void paintComponent(Graphics graphics) {
            prepareCache();
            graphics.drawImage(appearance[getModel().isPressed() ? 2 : getModel().isRollover() ? 1 : 0], 0, 0, null);
        }

        void prepareCache() {
            if (appearance != null && appearance[0].getWidth() == getWidth() && appearance[0].getHeight() == getHeight()
                    && getText().equals(cachedText)) { return; }
            String key=getText()+"/"+getWidth()+"/"+getHeight();
            BufferedImage[] known=variants.get(key);
            if(known!=null){appearance=known;cachedText=getText();return;}
            appearance = new BufferedImage[3];cachedText = getText();
            for (int state = 0; state < 3; state++) {
                appearance[state] = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), BufferedImage.TYPE_INT_ARGB);
                paintContents(appearance[state].createGraphics(), state);
            }
            variants.put(key,appearance);
        }

        private void paintContents(Graphics2D g, int state) {
            quality(g);
            // 全部元素用同一900×600逻辑坐标，缩放不会让图片、刻字和点击区分离。
            g.scale(MenuPanel.this.getWidth() / 900.0, MenuPanel.this.getHeight() / 600.0);
            g.translate(-getX() * 900.0 / MenuPanel.this.getWidth(), -getY() * 600.0 / MenuPanel.this.getHeight());
            if (state == 2) { g.translate(0, 1.5); }
            if (accessory != null) { drawAccessory(g, state != 0); }
            else { drawStone(g, state != 0); }
            g.dispose();
        }

        private void drawStone(Graphics2D g, boolean hover) {
            Shape plate = logicalSurface == null ? StoneFace.plate(top, bottom) : logicalSurface;
            StoneSurface.paint(g, assets, plate, hover, nativeKey());
            Rectangle bounds = plate.getBounds();double cx=bounds.getCenterX();
            double[] left=stoneSpan(plate,bounds.x+bounds.width*.20), middle=stoneSpan(plate,cx),
                    right=stoneSpan(plate,bounds.x+bounds.width*.80);
            double angle=Math.atan2((right[0]+right[1]-left[0]-left[1])*.5,bounds.width*.60);
            g.setFont(new Font("KaiTi",Font.BOLD,adventure?53:41));
            Shape letters=g.getFont().createGlyphVector(g.getFontRenderContext(),getText()).getOutline();
            var glyph=letters.getBounds2D();
            double height=Math.min(middle[1]-middle[0],Math.min(left[1]-left[0],right[1]-right[0]));
            double fit=Math.min(1,Math.min(bounds.width*.84/glyph.getWidth(),(height-9)/glyph.getHeight()));
            AffineTransform place=new AffineTransform();place.translate(cx,(middle[0]+middle[1])*.5);place.rotate(angle);
            place.scale(fit,fit);place.translate(-glyph.getCenterX(),-glyph.getCenterY());
            StoneSurface.engrave(g,place.createTransformedShape(letters),hover);
        }

        private double[] stoneSpan(Shape plate,double x) {
            Rectangle b=plate.getBounds();double lo=b.getMaxY(),hi=b.getMinY();
            for(double y=b.y;y<=b.getMaxY();y+=.5){if(plate.contains(x,y)){lo=Math.min(lo,y);hi=Math.max(hi,y);}}
            return new double[]{lo,hi};
        }

        private void drawAccessory(Graphics2D g, boolean hover) {
            if (getText().equals("图鉴")) {
                g.setColor(new Color(23, 32, 14, 45));
                g.fillOval(accessory.x + 7, accessory.y + accessory.height - 12, accessory.width - 6, 13);
                if (!assets.draw(GameAssets.Key.ALMANAC_BOOK, g, accessory.x, accessory.y,
                        accessory.width, accessory.height, 0)) {
                    g.setColor(new Color(154, 116, 50)); g.fillRoundRect(accessory.x + 8, accessory.y + 5, 88, 103, 8, 8);
                    g.setColor(new Color(235, 208, 139)); g.fillRoundRect(accessory.x + 13, accessory.y + 3, 82, 98, 8, 8);
                    center(g, "图鉴", accessory.getCenterX(), accessory.y + 58, 27, new Color(81, 55, 21));
                }
            } else {
                if (!assets.has(GameAssets.Key.MENU)) {
                    g.setColor(new Color(177, 183, 149));
                    g.fillOval(accessory.x, accessory.y, accessory.width, accessory.height);
                }
                // 花盆按钮使用水平基线，不旋转、不挤压字形，三处文字分别在袋面正中。
                g.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
                int tx = (int) (accessory.getCenterX() - g.getFontMetrics().stringWidth(getText()) / 2.0);
                int ty = (int) accessory.getCenterY() + 7;
                g.setColor(new Color(220, 223, 185, 150)); g.drawString(getText(), tx, ty + 1);
                g.setColor(new Color(25, 33, 20)); g.drawString(getText(), tx, ty);
            }
            if (hover) {
                g.setColor(new Color(235, 248, 181, 33));
                g.fillOval(accessory.x, accessory.y, accessory.width, accessory.height);
            }
        }
    }
}

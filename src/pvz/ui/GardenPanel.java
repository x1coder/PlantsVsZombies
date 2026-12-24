package pvz.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import pvz.garden.Garden;
import pvz.persistence.GardenStore;
import static pvz.ui.GardenSkin.*;

/** 单独的非战斗页面。使用真实按钮，布局、点击和键盘焦点共用逻辑边界。 */
@SuppressWarnings("serial")
final class GardenPanel extends JPanel {
    static final int HOME = 0, MARKET = 1, WATER = 2, JOURNAL = 3;
    static final int WIDTH = 1160, HEIGHT = 680;
    private static final String[] TABS = {"温室", "集市", "引水渠", "成就簿"};

    final Garden garden;
    final GardenSkin skin;
    private final GardenStore store;
    private final Runnable back, click;
    private int page;
    private String notice = "";
    private BufferedImage scene;
    private String visibleStatus = "";
    private final Timer statusTimer = new Timer(500, event -> refreshStatus());
    private final Timer motion = new Timer(25, event -> advance());
    private long started;
    private double age;
    private int amount, burstX, burstY;
    private boolean watering;

    GardenPanel(GameAssets assets, GardenStore store, Runnable back, Runnable click) {
        skin = new GardenSkin(assets);
        this.store = store;
        this.garden = store.garden();
        this.back = back;
        this.click = click;
        setLayout(null);
        setBackground(INK);
        getAccessibleContext().setAccessibleName("四季花房");
        setName("garden");
        statusTimer.setRepeats(true);
    }

    void open() {
        showPage(HOME);
        int amount = garden.acknowledgeBonus();
        if (amount > 0) {
            notifyPlayer("战斗收入   +" + amount + " 金币    已存入花房钱包");
            store.save();
        }
        refreshStatus();
        if (isShowing()) { statusTimer.start(); }
    }

    void stop() {
        statusTimer.stop();
        motion.stop();
        scene = null;
        store.save();
    }

    private void refreshStatus() {
        String status = store.status();
        if (visibleStatus.equals(status)) { return; }
        visibleStatus = status;
        repaint(0,(int)(getHeight()*.92),getWidth(),getHeight());
    }

    void shortcut(int index) {
        if (index >= 0 && index < TABS.length) { click.run(); showPage(index); }
    }

    int page() { return page; }

    void showPage(int next) {
        if (page != next) { scene = null; }
        page = next;
        notifyPlayer("");
        motion.stop();
        rebuild();
    }

    void rebuild() {
        removeAll();
        for (int i=0;i<TABS.length;i++) {
            int tab = i;
            control("tab."+i, TABS[i],338+i*156,15,147,48,
                    (g,hover)->tab(g,tab,hover), ()->showPage(tab));
        }
        control("back","返回大厅",988,15,153,48,
                (g,hover)->skin.button(g,"大厅  Esc",0,0,153,48,true,hover),back);
        switch (page) {
            case HOME -> GreenhouseView.install(this);
            case MARKET -> GardenCatalog.market(this);
            case WATER -> CanalView.install(this);
            case JOURNAL -> GardenCatalog.journal(this);
            default -> throw new IllegalStateException();
        }
        doLayout();
        revalidate();
        repaint();
    }

    private String guide() {
        return switch (page) {
            case HOME -> GreenhouseView.guide(garden);
            case MARKET -> "种袋只买一次，之后可以反复播种。工具购买后立即生效。";
            case WATER -> "左键顺时针，右键逆时针。让水流过每段管道，接通所有出口。";
            case JOURNAL -> "点击亮起的勋章领取金币，每项奖励可领取一次。";
            default -> throw new IllegalStateException();
        };
    }

    void notifyPlayer(String text) {
        notice = text.isEmpty() ? guide() : text;
        getAccessibleContext().setAccessibleDescription(notice);
        repaint();
    }

    private void tab(Graphics2D g, int index, boolean hover) {
        String caption = (index+1)+"   "+TABS[index];
        if (index == JOURNAL && garden.availableBadges() > 0) { caption += "  •"; }
        skin.button(g,caption,0,0,147,48,index==page,hover);
        if (index==page) {
            g.setColor(GOLD);
            g.drawRect(2,2,142,43);
        }
    }

    @FunctionalInterface
    interface Painter { void draw(Graphics2D graphics, boolean highlighted); }

    void control(String id, String text, int x, int y, int w, int h, Painter paint, Runnable onClick) {
        control(id,()->text,x,y,w,h,paint,onClick,null);
    }

    void control(String id, Supplier<String> title, int x, int y, int w, int h, Painter paint, Runnable onClick) {
        control(id,title,x,y,w,h,paint,onClick,null);
    }

    void control(String id, Supplier<String> title, int x, int y, int w, int h,
                 Painter paint, Runnable onClick, Runnable onRight) {
        add(new Control(id,title,new Rectangle(x,y,w,h),paint,onClick,onRight));
    }

    private final class Control extends JButton {
        final Rectangle rect;
        final Painter painter;
        final Supplier<String> title;

        Control(String id, Supplier<String> text, Rectangle rect, Painter painter, Runnable action, Runnable reverse) {
            this.rect = rect;
            this.painter = painter;
            this.title = text;
            setName("garden."+id);
            describe();
            setRequestFocusEnabled(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(event -> perform(this,action));
            if (reverse != null) {
                addMouseListener(new MouseAdapter() {
                    @Override public void mousePressed(MouseEvent event) {
                        if (SwingUtilities.isRightMouseButton(event)) { perform(Control.this,reverse); }
                    }
                });
            }
        }

        void describe() {
            String description = title.get();
            if (!description.equals(getText())) {
                setText(description);
                getAccessibleContext().setAccessibleName(description);
            }
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D)graphics.create();
            quality(g);
            g.scale(getWidth()/(double)rect.width,getHeight()/(double)rect.height);
            if (getModel().isPressed()) { g.translate(0,1); }
            painter.draw(g,getModel().isRollover() || hasFocus() || getModel().isPressed());
            if (hasFocus()) { g.setColor(GOLD); g.drawRect(2,2,rect.width-5,rect.height-5); }
            g.dispose();
        }
    }

    private void perform(Control source, Runnable action) {
        if (source.getParent() != this || !isVisible()) { return; }
        String id = source.getName();
        int balance = garden.balance(), used = garden.water(), day = garden.day();
        long revision = garden.revision();
        if (!id.equals("garden.back")) { click.run(); }
        action.run();
        if (garden.revision() != revision) {
            store.save();
            for (Component c : getComponents()) { ((Control)c).describe(); }
            int gain = garden.balance() - balance;
            if (gain > 0 || garden.water() < used && day == garden.day()) {
                Rectangle r = source.rect;
                burstX = r.x + r.width/2;
                burstY = r.y + r.height/2;
                amount = gain;
                watering = gain == 0;
                age = 0;
                started = System.nanoTime();
                if (isShowing()) { motion.start(); }
            }
        }
        repaint();
    }

    private void advance() {
        age = (System.nanoTime()-started)/780_000_000.0;
        if (age >= 1 || !isShowing()) { motion.stop(); }
        repaint();
    }

    @Override public void doLayout() {
        double sx = getWidth()/(double)WIDTH, sy = getHeight()/(double)HEIGHT;
        for (Component c : getComponents()) {
            Rectangle r = ((Control)c).rect;
            int x = (int)Math.round(r.x*sx), y = (int)Math.round(r.y*sy);
            c.setBounds(x,y,(int)Math.round((r.x+r.width)*sx)-x,(int)Math.round((r.y+r.height)*sy)-y);
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getWidth() <= 0 || getHeight() <= 0) { return; }
        Graphics2D g = (Graphics2D)graphics.create();
        quality(g);
        double scale = Math.min(2,getWidth()*g.getTransform().getScaleX()/WIDTH);
        int w = Math.max(1,(int)Math.round(WIDTH*scale)), h = Math.max(1,(int)Math.round(HEIGHT*scale));
        if (scene == null || scene.getWidth()!=w || scene.getHeight()!=h) {
            scene = new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            Graphics2D bg = scene.createGraphics();
            bg.scale(w/(double)WIDTH,h/(double)HEIGHT);
            skin.background(bg,page);
            bg.dispose();
        }
        g.drawImage(scene,0,0,getWidth(),getHeight(),null);
        g.scale(getWidth()/(double)WIDTH,getHeight()/(double)HEIGHT);
        fit(g,Integer.toString(garden.balance()),104,47,22,GOLD,81);
        switch (page) {
            case HOME -> GreenhouseView.paint(g,this);
            case MARKET -> GardenCatalog.marketHeader(g,this);
            case WATER -> CanalView.paint(g,this);
            case JOURNAL -> GardenCatalog.journalHeader(g,this);
            default -> throw new IllegalStateException();
        }
        fit(g,notice,460,660,18,CREAM,875);
        fit(g,visibleStatus,1027,659,15,visibleStatus.contains("失败") || visibleStatus.contains("无法") ? GOLD : MUTED,215);
        g.dispose();
    }

    @Override protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (!motion.isRunning()) { return; }
        Graphics2D g = (Graphics2D)graphics.create();
        quality(g);
        g.scale(getWidth()/(double)WIDTH,getHeight()/(double)HEIGHT);
        double t = Math.min(1,age);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float)Math.min(1,3*(1-t))));
        if (watering) {
            for (int i=0;i<6;i++) {
                double time = t*1.6 - i*.07;
                if (time < 0 || time > 1) { continue; }
                double x=burstX+Math.cos(i*2.1)*31, y=burstY-58+time*time*69;
                skin.water(g,(int)x,(int)y,21);
            }
        } else {
            double k=t*(2-t);
            int x=(int)Math.round(burstX+(42-burstX)*k);
            int y=(int)Math.round(burstY+(40-burstY)*k-116*k*(1-k));
            skin.coin(g,x,y,33);
            text(g,"+"+amount,x+36,y+6,18,GOLD);
        }
        g.dispose();
    }
}

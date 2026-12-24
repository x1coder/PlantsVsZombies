package pvz;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import pvz.ui.GameFrame;
import pvz.ui.GamePanel;
import pvz.ui.MenuPanel;

/** 需要桌面的窗口检查：启动、真实界面点击、截图、暂停、重置，最后自动关闭。 */
public final class UiSmokeTest {
    private UiSmokeTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("pvz.save.disabled","true");
        if (GraphicsEnvironment.isHeadless()) { throw new IllegalStateException("本检查需要图形桌面"); }
        AtomicReference<GameFrame> reference = new AtomicReference<>();
        String screenshotName = Boolean.getBoolean("pvz.assets.disabled") ? "stage1-fallback.png" : "stage1-running.png";
        try {
            SwingUtilities.invokeAndWait(() -> {
                GameFrame frame = new GameFrame();
                reference.set(frame);
                frame.setVisible(true);
                Rectangle screen = frame.getGraphicsConfiguration().getBounds();
                Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(frame.getGraphicsConfiguration());
                Rectangle workArea = new Rectangle(screen.x + insets.left, screen.y + insets.top,
                        screen.width - insets.left - insets.right, screen.height - insets.top - insets.bottom);
                check(workArea.contains(frame.getBounds()), "窗口应完整显示在屏幕工作区");
                check(!panel(frame).isShowing(), "启动时应显示独立开始菜单");
                MenuPanel menu = (MenuPanel) find(frame, component -> component instanceof MenuPanel);
                double scale=Math.min(menu.getWidth()/800.0,menu.getHeight()/600.0);
                double left=(menu.getWidth()-800*scale)/2,top=(menu.getHeight()-600*scale)/2;
                var placement=java.awt.geom.AffineTransform.getTranslateInstance(left,top);
                placement.scale(scale,scale);
                java.awt.geom.Path2D stone = new java.awt.geom.Path2D.Double();
                stone.moveTo(399,75);
                stone.lineTo(744,105);
                stone.lineTo(674,447);
                stone.lineTo(405,392);
                stone.closePath();
                var stoneArea=placement.createTransformedShape(stone);
                for (Component child : menu.getComponents()) {
                    if (!(child instanceof JButton)
                            || !Boolean.TRUE.equals(((JButton) child).getClientProperty("stoneEntry"))) { continue; }
                    for (int y = 0; y < child.getHeight(); y += 5) {
                        for (int x = 0; x < child.getWidth(); x += 5) {
                            if (child.contains(x, y)) {
                                check(stoneArea.contains(child.getX() + x, child.getY() + y), "刻字点击区必须随石碑透视轮廓");
                            }
                        }
                    }
                }
                check(frame.getTitle().startsWith("植物大战僵尸") && !frame.getTitle().contains("草坪保卫战"),
                        "标题统一使用植物大战僵尸");
                saveScreenshot(frame, Boolean.getBoolean("pvz.assets.disabled")
                        ? "stage1-menu-fallback.png" : "stage1-menu.png");
                button(frame, "通关后选关").doClick(0);
                check(!panel(frame).isShowing(), "未开放模式只提示，不能误进入战斗");
                verifyAlmanac(frame, "帮助", 2);
                button(frame, "冒险模式").doClick(0);
                try {
                    var modelField = GameFrame.class.getDeclaredField("model");modelField.setAccessible(true);
                    CampaignModelTest.finishIntro((pvz.model.GameModel) modelField.get(frame));
                } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
                check(panel(frame).isShowing(), "点击菜单应直接进入游戏");
                check(button(frame, "菜单").isEnabled(), "战场右上方菜单可用");
                button(frame,"速度 ×1").doClick(0);button(frame,"速度 ×2").doClick(0);
                check(button(frame,"速度 ×3").isShowing(),"倍速按钮即时显示当前倍率");
                frame.getRootPane().getActionMap().get("speed").actionPerformed(new java.awt.event.ActionEvent(frame,0,"F"));
                check(button(frame,"速度 ×1").isShowing(),"F快捷键循环回普通速度");
                saveScreenshot(frame, Boolean.getBoolean("pvz.assets.disabled") ? "battle-full-fallback.png" : "battle-full.png");
                GamePanel panel = panel(frame);
                click(panel, GamePanel.CARD_X + 30, GamePanel.CARD_Y + 40); // 顶部第一个卡槽
                click(panel, GamePanel.lawnViewX(141), GamePanel.lawnViewY(pvz.model.GameConfig.CELL_HEIGHT * 5 / 2.0)); // 中间行第二列
            });
            // 只在检查线程等待；EDT 继续绘制和推进游戏，等待第一只僵尸与子弹出现。
            Thread.sleep(Long.getLong("pvz.ui.test.millis", 11000L));
            SwingUtilities.invokeAndWait(() -> {
                GameFrame frame = reference.get();
                saveScreenshot(frame, screenshotName);
                saveScreenshot(frame, Boolean.getBoolean("pvz.assets.disabled") ? "battle-current-fallback.png" : "battle-current.png");
                button(frame, "菜单").doClick(0);
                verifyAlmanac(frame);
                check(button(frame, "继续游戏").isEnabled(), "暂停按钮切换为继续");
                button(frame, "继续游戏").doClick(0);
                check(button(frame, "菜单").isEnabled(), "继续后收起菜单");
                BufferedImage beforeMenu = snapshot(panel(frame));
                button(frame, "菜单").doClick(0);
                button(frame, "返回菜单").doClick(0);
                check(!panel(frame).isShowing(), "返回菜单应隐藏草坪");
                button(frame, "继续游戏").doClick(0);
                check(panel(frame).isShowing(), "菜单可以继续原来的游戏");
                BufferedImage afterMenu = snapshot(panel(frame));
                checkSameLawn(beforeMenu, afterMenu);
                button(frame, "菜单").doClick(0);
                // 检查实际注册的快捷键动作，静音之后再恢复，不改变用户最终音量偏好。
                frame.getRootPane().getActionMap().get("sound").actionPerformed(
                        new java.awt.event.ActionEvent(frame, 0, "M"));
                check(find(frame, component -> component instanceof JButton && component.isShowing()
                        && ((JButton) component).getText().equals("声音：关")) != null, "M 键动作应静音");
                frame.getRootPane().getActionMap().get("sound").actionPerformed(
                        new java.awt.event.ActionEvent(frame, 0, "M"));
                button(frame, "重新开始").doClick(0);
                check(panel(frame).isShowing() && button(frame, "菜单").isEnabled(), "重新开始应直接运行新局");
            });
            System.out.println("PASS: reference-style stone menu, locked modes, title, garden, almanac, pause/continue, mute, restart");
            System.out.println("Screenshot: out/" + screenshotName + " (visually verify sunshine = 200)");
        } finally {
            if (reference.get() != null) { SwingUtilities.invokeAndWait(() -> reference.get().dispose()); }
        }
    }

    private static void verifyAlmanac(GameFrame frame) {
        verifyAlmanac(frame, "图鉴", 0);
    }

    private static void verifyAlmanac(GameFrame frame, String entry, int initialTab) {
        java.util.concurrent.atomic.AtomicReference<Throwable> error = new java.util.concurrent.atomic.AtomicReference<>();
        javax.swing.Timer closer = new javax.swing.Timer(200, null);
        int[] attempts = {0};
        closer.addActionListener(event -> {
            for (java.awt.Window window : java.awt.Window.getWindows()) {
                if (window instanceof pvz.ui.AlmanacDialog && window.isShowing()) {
                    try {
                        javax.swing.JTabbedPane tabs = (javax.swing.JTabbedPane) find((Container) window,
                                component -> component instanceof javax.swing.JTabbedPane);
                        check(tabs != null && tabs.getTabCount() == 3, "独立图鉴包含植物、僵尸、操作说明");
                        check(tabs.getSelectedIndex() == initialTab, "菜单帮助直接打开操作说明，图鉴默认打开植物页");
                        tabs.setSelectedIndex(0);
                        javax.swing.JList<?> plants = (javax.swing.JList<?>) find((Container) tabs.getSelectedComponent(),component -> component instanceof javax.swing.JList<?>);
                        var plantNames=new java.util.HashSet<String>();
                        for(int i=0;i<plants.getModel().getSize();i++){plantNames.add(plants.getModel().getElementAt(i).toString());}
                        check(plantNames.size()==pvz.model.PlantType.values().length
                                && plantNames.containsAll(java.util.Set.of("花盆","磁力菇","卷心菜投手")),"图鉴包含全部植物及三张屋顶卡");
                        tabs.setSelectedIndex(1);
                        javax.swing.JList<?> list = (javax.swing.JList<?>) find((Container) tabs.getSelectedComponent(),
                                component -> component instanceof javax.swing.JList<?>);
                        check(list.getModel().getSize() == 31, "图鉴包含三十一种僵尸");
                        java.util.Set<String> names=new java.util.HashSet<>();
                        for(int i=0;i<list.getModel().getSize();i++){names.add(list.getModel().getElementAt(i).toString());}
                        check(names.containsAll(java.util.Set.of("投石车僵尸","蹦极僵尸","扶梯僵尸","气球僵尸","矿工僵尸","僵王博士","跳跳僵尸","高坚果僵尸","告示牌伽刚特尔僵尸","告示牌红眼伽刚特尔僵尸")),"新旧僵尸介绍都在独立图鉴，不依赖排列顺序");
                        list.setSelectedIndex(0);
                        saveWindow(window, Boolean.getBoolean("pvz.assets.disabled")
                                ? "almanac-fallback.png" : "almanac.png");
                    } catch (Throwable failure) { error.set(failure); }
                    finally { closer.stop(); window.dispose(); }
                    return;
                }
            }
            if (++attempts[0] > 30) { error.set(new AssertionError("图鉴没有打开")); closer.stop(); frame.dispose(); }
        });
        closer.start();
        button(frame, entry).doClick(0);
        closer.stop();
        if (error.get() != null) { throw new AssertionError("图鉴检查失败", error.get()); }
        if (panel(frame).isShowing()) { check(button(frame, "继续游戏").isEnabled(), "从暂停菜单打开图鉴后仍保持暂停"); }
    }

    private static void saveWindow(Component window, String name) {
        try { ImageIO.write(snapshot(window), "png", new File("out", name)); }
        catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    private static void click(GamePanel panel, int logicalX, int logicalY) {
        Point point = new Point((int) (logicalX * panel.getWidth() / 1160.0),
                (int) (logicalY * panel.getHeight() / 680.0));
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                0, point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    private static JButton button(Container root, String text) {
        Component found = find(root, component -> component instanceof JButton
                && component.isShowing() && text.equals(((JButton) component).getText()));
        if (found == null) { throw new AssertionError("找不到按钮：" + text); }
        return (JButton) found;
    }

    private static GamePanel panel(Container root) {
        return (GamePanel) find(root, component -> component instanceof GamePanel);
    }

    private static BufferedImage snapshot(Component component) {
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        component.paintAll(graphics);
        graphics.dispose();
        return image;
    }

    private static void saveScreenshot(GameFrame frame, String name) {
        try { ImageIO.write(snapshot(frame), "png", new File("out", name)); }
        catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    private static void checkSameLawn(BufferedImage before, BufferedImage after) {
        for (int y = (GamePanel.LAWN_Y + 15) * before.getHeight() / 680;
                y < (GamePanel.lawnViewY(pvz.model.GameConfig.LAWN_HEIGHT) - 35) * before.getHeight() / 680; y++) {
            for (int x = GamePanel.LAWN_X * before.getWidth() / 1160;
                    x < GamePanel.lawnViewX(pvz.model.GameConfig.LAWN_WIDTH) * before.getWidth() / 1160; x++) {
                check(before.getRGB(x, y) == after.getRGB(x, y), "返回菜单后继续，应保留草坪和角色位置");
            }
        }
    }

    private static Component find(Container root, java.util.function.Predicate<Component> predicate) {
        for (Component child : root.getComponents()) {
            if (predicate.test(child)) { return child; }
            if (child instanceof Container) {
                Component found = find((Container) child, predicate);
                if (found != null) { return found; }
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}

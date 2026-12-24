package pvz.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import pvz.model.GameModel;
import pvz.model.GameState;
import pvz.model.PlantType;

/** 在真实窗口中走根面板键位、玻璃层和可见按钮，避免快捷键传给后台战场。 */
public final class BattleControlsWindowTest {
    private BattleControlsWindowTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("pvz.save.disabled", "true");
        System.setProperty("pvz.audio.disabled", "true");
        SwingUtilities.invokeAndWait(() -> {
            GameFrame frame = new GameFrame();
            try {
                frame.setVisible(true);
                verify(frame, false);
                verify(frame, true);
            } catch (Exception error) {
                throw new IllegalStateException(error);
            } finally {
                frame.dispose();
            }
        });
        System.out.println("PASS: numeric keypad, hidden screens, restart confirmation, resume and minimization");
    }

    private static void verify(GameFrame frame, boolean roof) throws Exception {
        click(frame, roof ? "继续生存" : "生存模式");
        click(frame, roof ? "屋顶生存" : "白天草坪");
        GameModel model = (GameModel) field(frame, "model");
        GamePanel board = (GamePanel) field(frame, "gamePanel");
        for (int i = 0; i < 180; i++) { model.update(.02); }
        check(model.isChoosingSeeds(), "停在选择界面");
        model.toggleSeed(PlantType.WALL_NUT);
        key(frame, "BACK_SPACE");
        check(model.getBankPlants().isEmpty(), "退格撤销");
        model.toggleSeed(PlantType.WALL_NUT);
        model.toggleSeed(PlantType.PEASHOOTER);
        model.toggleSeed(PlantType.POTATO_MINE);
        for (PlantType type : model.getSelectablePlants()) {
            if (model.getBankPlants().size() == 9) { break; }
            if (type != PlantType.COFFEE_BEAN && !model.getBankPlants().contains(type)) { model.toggleSeed(type); }
        }
        model.toggleSeed(PlantType.COFFEE_BEAN);
        var first = SeedChooserArt.gridBounds(model.getSelectablePlants().indexOf(PlantType.WALL_NUT));
        board.seedHover(first.x + 10, first.y + 10);
        key(frame, "NUMPAD0");
        check(model.getBankPlants().get(9) == PlantType.WALL_NUT
                && model.getBankPlants().get(0) == PlantType.COFFEE_BEAN, "按小键盘 0 交换首尾");
        key(frame, "1");
        for (int i = 0; i < 12; i++) { model.update(.02); }
        capture(frame, roof ? "roof-chooser" : "lawn-chooser");
        check(model.getBankPlants().get(0) == PlantType.WALL_NUT, "原位换回");
        key(frame, "ENTER");
        for (int i = 0; i < 172; i++) { model.update(.02); }
        check(model.getState() == GameState.RUNNING, "回车开始");
        key(frame, "NUMPAD1");
        check(board.isPlantSelected() && board.selectedPlant() == PlantType.WALL_NUT, "主键盘与小键盘映射同一槽");
        key(frame, "3");
        check(board.isPlantSelected() && board.selectedPlant() == PlantType.POTATO_MINE, "第三张不是铲子");
        key(frame, "0");
        check(board.selectedPlant() == PlantType.COFFEE_BEAN, "第十槽");
        key(frame, "S");
        check(board.isShovelSelected() && !board.isPlantSelected(), "铲子");
        double before = model.getElapsed();
        key(frame, "R");
        frame.validate();
        check(model.getState() == GameState.PAUSED && frame.getGlassPane().isShowing(), "重开时冻结战场");
        check(button(frame, "继续游戏") == null, "确认框下不叠放暂停菜单");
        capture(frame, roof ? "roof-confirm" : "lawn-confirm");
        key(frame, "R");
        key(frame, "SPACE");
        check(model.getState() == GameState.PAUSED && model.getElapsed() == before, "按键重复不应穿透");
        key(frame, "ESCAPE");
        check(model.getState() == GameState.RUNNING && !frame.getGlassPane().isVisible()
                && model.getElapsed() == before && board.isShovelSelected(), "取消后回到原局");
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_ICONIFIED));
        check(model.getState() == GameState.PAUSED, "最小化自动暂停");
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_ICONIFIED));
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_DEICONIFIED));
        check(model.getState() == GameState.PAUSED && model.getElapsed() == before, "重复最小化、还原均不自动继续");
        frame.validate();
        capture(frame, roof ? "roof-menu" : "lawn-menu");
        click(frame, roof ? "再玩一次" : "重新开始");
        click(frame, "保留进度");
        check(model.getState() == GameState.PAUSED && model.getElapsed() == before, "从菜单取消须保持暂停");
        check(button(frame, "继续游戏") != null, "取消后恢复暂停菜单");
        key(frame, "R");
        click(frame, "从第 1 天开始");
        check(model.getState() == GameState.INTRO && model.getElapsed() == 0 && model.getSurvivalRound() == 1,
                "明确确认后从头开始");
        key(frame, "SPACE");
        click(frame, roof ? "返回生存模式" : "返回菜单");
        if (roof) { click(frame, "返回主菜单"); }
        GameState previous = model.getState();
        key(frame, "R");
        key(frame, "S");
        key(frame, "1");
        check(model.getState() == previous && !board.isShovelSelected() && !board.isPlantSelected(), "隐藏的战场不响应按键");
    }

    private static void key(GameFrame frame, String key) {
        var root = frame.getRootPane();
        Object name = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key));
        check(name != null && root.getActionMap().get(name) != null, "按键未绑定 " + key);
        root.getActionMap().get(name).actionPerformed(new ActionEvent(root, ActionEvent.ACTION_PERFORMED, key));
    }

    private static JButton button(Container container, String text) {
        for (Component child : container.getComponents()) {
            if (!child.isShowing()) { continue; }
            if (child instanceof JButton b && text.equals(b.getText())) { return b; }
            if (child instanceof Container nested) {
                JButton found = button(nested, text);
                if (found != null) { return found; }
            }
        }
        return null;
    }

    private static void click(GameFrame frame, String text) {
        frame.validate();
        JButton button = button(frame, text);
        check(button != null && button.isEnabled(), "找不到可操作按钮 " + text);
        button.doClick(0);
        frame.validate();
    }

    private static Object field(Object target, String name) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void capture(GameFrame frame, String name) throws Exception {
        var panel = frame.getRootPane();
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        panel.paint(g);
        g.dispose();
        ImageIO.write(image, "png", Path.of("out", name + ".png").toFile());
    }

    private static void check(boolean valid, String message) {
        if (!valid) { throw new AssertionError(message); }
    }
}

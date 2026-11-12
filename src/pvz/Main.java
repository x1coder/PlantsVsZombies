package pvz;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import pvz.ui.GameFrame;

/** 程序入口。Swing 界面必须在事件派发线程中创建。 */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
                // 外观设置失败仍可用 Swing 默认外观启动。
                System.err.println("使用默认界面外观：" + e.getMessage());
            }
            GameFrame.launch();
        });
    }
}

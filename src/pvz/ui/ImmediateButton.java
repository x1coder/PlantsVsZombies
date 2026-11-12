package pvz.ui;

import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/** 鼠标按下就执行一次；松开不再重复触发。键盘与doClick仍遵守Swing按钮协议。 */
class ImmediateButton extends JButton {
    private static final long serialVersionUID = 1L;
    ImmediateButton(String text) { super(text); }
    @Override protected void processMouseEvent(MouseEvent event) {
        if (event.getButton() == MouseEvent.BUTTON1 && event.getID() == MouseEvent.MOUSE_PRESSED
                && isEnabled() && contains(event.getX(), event.getY())) {
            getModel().setArmed(true);getModel().setPressed(true);repaint();
            try { fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED,
                    getActionCommand(), event.getWhen(), event.getModifiersEx())); }
            finally { getModel().setArmed(false);getModel().setPressed(false);repaint(); }
            event.consume();return;
        }
        if (event.getButton() == MouseEvent.BUTTON1 && event.getID() == MouseEvent.MOUSE_RELEASED) {
            getModel().setArmed(false);getModel().setPressed(false);repaint();event.consume();return;
        }
        super.processMouseEvent(event);
    }
}

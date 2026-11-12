package pvz.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/** 凸起石质按钮：上沿亮、下沿暗，文字用浅色下边与深色字面表现刻痕。 */
final class GameButton extends ImmediateButton {
    private static final long serialVersionUID = 1L;
    GameButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setFocusable(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    @Override public Dimension getPreferredSize() {
        return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + 28, 33);
    }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int press = getModel().isPressed() ? 2 : 0;
        g.setColor(new Color(30, 31, 42));g.fillRoundRect(0, 3, getWidth(), getHeight() - 3, 6, 6);
        Color top = getModel().isRollover() ? new Color(150, 153, 170) : new Color(127, 130, 151);
        g.setPaint(new GradientPaint(0, 1, top, 0, getHeight(), new Color(76, 79, 101)));
        g.fillRoundRect(2, 1 + press, getWidth() - 6, getHeight() - 6, 5, 5);
        g.setColor(new Color(192, 194, 208));g.drawLine(4, 2 + press, getWidth() - 8, 2 + press);
        g.setColor(new Color(47, 49, 69));g.drawLine(4, getHeight() - 6 + press, getWidth() - 8, getHeight() - 6 + press);
        g.setFont(getFont());
        int offset = getModel().isPressed() ? 1 : 0;
        int tx = (getWidth() - g.getFontMetrics().stringWidth(getText())) / 2 + offset;
        int ty = (getHeight() + g.getFontMetrics().getAscent()) / 2 - 5 + offset;
        g.setColor(new Color(182, 186, 199));g.drawString(getText(), tx + 1, ty + 1);
        g.setColor(Boolean.TRUE.equals(getClientProperty("stoneMenu")) ? new Color(54, 225, 33) : new Color(25, 29, 40));
        g.drawString(getText(), tx, ty);
        g.dispose();
    }
}

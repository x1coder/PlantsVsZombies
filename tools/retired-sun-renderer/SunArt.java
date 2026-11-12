package pvz.ui;

import java.awt.*;
import java.awt.geom.Point2D;

/** 单颗柔光阳光：稳定圆心、短光芒；出现动作由Sun模型的位置和缩放驱动。 */
final class SunArt {
    private SunArt() { }
    static void draw(Graphics2D graphics, double x, double y, double radius, double time) {
        Graphics2D g = (Graphics2D) graphics.create();g.translate(x, y);
        float outer = (float) (radius * 1.7);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(0, 0), outer, new float[]{0, .65f, 1},
                new Color[]{new Color(255, 224, 95, 100), new Color(255, 222, 86, 40), new Color(255, 222, 86, 0)}));
        g.fillOval((int) -outer, (int) -outer, (int) (outer * 2), (int) (outer * 2));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 218, 83, 210));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + time * .28;
            g.draw(new java.awt.geom.Line2D.Double(Math.cos(a) * radius * 1.2, Math.sin(a) * radius * 1.2,
                    Math.cos(a) * radius * 1.43, Math.sin(a) * radius * 1.43));
        }
        int r = (int) Math.max(1, radius);
        g.setPaint(new GradientPaint(-r, -r, new Color(255, 248, 164), r, r, new Color(255, 201, 55)));
        g.fillOval(-r, -r, r * 2, r * 2);
        g.setColor(new Color(229, 162, 29));g.setStroke(new BasicStroke(1.5f));g.drawOval(-r, -r, r * 2, r * 2);
        g.setColor(new Color(255, 255, 209, 155));g.fillOval(-r / 2, -r * 2 / 3, r, r * 2 / 3);
        g.dispose();
    }
}

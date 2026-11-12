package pvz.ui;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** 按素材中石碑正面的四个角进行插值，刻字和点击区域随透视轮廓收窄、倾斜。 */
final class StoneFace {
    private StoneFace() { }
    /** 石牌有轻微缺口的边缘；同一透视坐标用于可见表面和按钮区域。 */
    static Path2D.Double plate(double top, double bottom) {
        double[][] corners = {{0.045, top + 0.012}, {0.09, top}, {0.43, top + 0.008},
                {0.46, top}, {0.93, top + 0.008}, {0.965, top + 0.03},
                {0.95, bottom - 0.025}, {0.92, bottom}, {0.57, bottom - 0.008},
                {0.54, bottom}, {0.075, bottom - 0.005}, {0.045, bottom - 0.03}};
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < corners.length; i++) {
            Point2D.Double p = point(corners[i][0], corners[i][1], 900, 600);
            if (i == 0) { path.moveTo(p.x, p.y); } else { path.lineTo(p.x, p.y); }
        }
        path.closePath();
        return path;
    }
    static Point2D.Double point(double u, double v, int width, int height) {
        double leftX = 465, leftY = 105 + (394 - 105) * v;
        double rightX = 820 + (757 - 820) * v, rightY = 122 + (419 - 122) * v;
        return new Point2D.Double((leftX + (rightX - leftX) * u) * width / 900.0,
                (leftY + (rightY - leftY) * u) * height / 600.0);
    }
    static Path2D.Double slice(double top, double bottom, int width, int height) {
        Path2D.Double path = new Path2D.Double();
        Point2D.Double a = point(0.045, top, width, height), b = point(0.965, top, width, height);
        Point2D.Double c = point(0.965, bottom, width, height), d = point(0.045, bottom, width, height);
        path.moveTo(a.x, a.y); path.lineTo(b.x, b.y); path.lineTo(c.x, c.y); path.lineTo(d.x, d.y); path.closePath();
        return path;
    }
}

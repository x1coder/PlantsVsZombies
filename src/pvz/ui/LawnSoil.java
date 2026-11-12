package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import pvz.model.GameConfig;

/** 第一关未开放的上下两行显示为土地区域；不改变中间三行的逻辑坐标。 */
final class LawnSoil {
    private static final BufferedImage TILE = tile();
    private LawnSoil() { }
    static void draw(Graphics2D g, int row) {
        int y = row * GameConfig.CELL_HEIGHT, w = GameConfig.LAWN_WIDTH, h = GameConfig.CELL_HEIGHT;
        g.setPaint(new TexturePaint(TILE, new Rectangle(0, 0, 96, 82)));g.fillRect(0, y, w, h);
        g.setPaint(new GradientPaint(0, y, new Color(51, 59, 30, 30), 0, y + h, new Color(239, 211, 153, 13)));
        g.fillRect(0, y, w, h);
        // 草叶边缘用不规则短齿衔接土壤，不画黑色格线。
        int base = row == 0 ? y + h : y;
        java.awt.geom.Path2D grass = new java.awt.geom.Path2D.Double();grass.moveTo(0, base);
        for (int x = 0; x <= w; x += 7) {
            double tip = 2 + 4 * Math.abs(Math.sin(x * .17));
            grass.lineTo(x, base + (row == 0 ? -tip : tip));grass.lineTo(x + 3, base);
        }
        grass.lineTo(w, base);grass.closePath();g.setColor(new Color(47, 143, 40));g.fill(grass);
    }
    private static BufferedImage tile() {
        BufferedImage image = new BufferedImage(96, 82, BufferedImage.TYPE_INT_RGB);Random random = new Random(119);
        for (int y = 0; y < 82; y++) { for (int x = 0; x < 96; x++) {
            int n = random.nextInt(15);image.setRGB(x, y, new Color(152 + n, 132 + n, 91 + n).getRGB());
        } }
        Graphics2D g = image.createGraphics();g.setColor(new Color(113, 102, 69, 80));
        for (int i = 0; i < 35; i++) { int x = random.nextInt(96), y = random.nextInt(82);g.drawLine(x, y, x + 2, y + 1); }
        g.dispose();return image;
    }
}

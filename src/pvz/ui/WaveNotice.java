package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/** 草坪、泳池和解谜复用同一套居中红字，每条提示只描字一次。 */
enum WaveNotice {
    HUGE("一大波僵尸正在来临！", 42),
    FINAL("最后一波", 56);

    final String text;
    private final BufferedImage artwork;

    WaveNotice(String text, int size) {
        this.text = text;
        Font font = new Font("Microsoft YaHei", Font.BOLD, size);
        var sample = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D measure = sample.createGraphics();
        ColumnArt.quality(measure);
        var letters = font.createGlyphVector(measure.getFontRenderContext(), text).getOutline();
        Rectangle2D bounds = letters.getBounds2D();
        measure.dispose();

        int padding = 5;
        artwork = new BufferedImage((int)Math.ceil(bounds.getWidth()) + padding * 2,
                (int)Math.ceil(bounds.getHeight()) + padding * 2, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D paint = artwork.createGraphics();
        ColumnArt.quality(paint);
        paint.translate(padding - bounds.getX(), padding - bounds.getY());
        paint.translate(2, 2);
        paint.setColor(new Color(30, 18, 16));
        paint.fill(letters);
        paint.translate(-2, -2);
        paint.setColor(new Color(57, 9, 5));
        paint.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        paint.draw(letters);
        paint.setColor(new Color(237, 66, 39));
        paint.fill(letters);
        paint.dispose();
    }

    void draw(Graphics2D g, int viewportWidth, int viewportHeight) {
        double scale = Math.min(viewportWidth / 800.0, viewportHeight / 600.0);
        int width = (int)Math.round(artwork.getWidth() * scale);
        int height = (int)Math.round(artwork.getHeight() * scale);
        g.drawImage(artwork, (viewportWidth-width)/2, (viewportHeight-height)/2, width, height, null);
    }
}

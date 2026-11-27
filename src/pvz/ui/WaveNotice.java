package pvz.ui;

import java.awt.BasicStroke;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/** 大波使用红字；生存清场沿用原版黑底淡黄的BIG_MIDDLE样式，文字只准备一次。 */
enum WaveNotice {
    HUGE("一大波僵尸正在来临！", 42),
    MORE("更多的僵尸要来了！", 28, true),
    FINAL("最后一波", 56);

    final String text;
    private final BufferedImage artwork;
    private final boolean clearMessage;

    WaveNotice(String text, int size) {
        this(text,size,false);
    }
    WaveNotice(String text,int size,boolean clearMessage){
        this.text = text;
        this.clearMessage=clearMessage;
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
        paint.setColor(clearMessage?new Color(0,0,0,128):new Color(30, 18, 16));
        paint.fill(letters);
        paint.translate(-2, -2);
        paint.setColor(clearMessage?new Color(0,0,0,128):new Color(57, 9, 5));
        paint.setStroke(new BasicStroke(clearMessage?1.2f:2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        paint.draw(letters);
        paint.setColor(clearMessage?new Color(253,245,173):new Color(237, 66, 39));
        paint.fill(letters);
        paint.dispose();
    }

    void draw(Graphics2D g, int viewportWidth, int viewportHeight) {
        draw(g,viewportWidth,viewportHeight,0);
    }
    void draw(Graphics2D g,int viewportWidth,int viewportHeight,double age){
        double scale = Math.min(viewportWidth / 800.0, viewportHeight / 600.0);
        int width = (int)Math.round(artwork.getWidth() * scale);
        int height = (int)Math.round(artwork.getHeight() * scale);
        int y=(viewportHeight-height)/2;
        if(clearMessage){
            int bandHeight=(int)Math.round(110*scale),top=(viewportHeight-bandHeight)/2;
            Graphics2D notice=(Graphics2D)g.create();notice.setColor(new Color(0,0,0,128));notice.fillRect(0,top,viewportWidth,bandHeight);
            float opacity=(float)(192.0/255+(63.0/255)*(.5+.5*Math.cos(age*2*Math.PI/.75)));
            notice.setComposite(AlphaComposite.SrcOver.derive(opacity));y=top+(bandHeight-height)/2;
            notice.drawImage(artwork,(viewportWidth-width)/2,y,width,height,null);notice.dispose();return;
        }
        g.drawImage(artwork, (viewportWidth-width)/2, y, width, height, null);
    }
}

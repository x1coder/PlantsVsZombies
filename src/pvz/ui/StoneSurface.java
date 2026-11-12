package pvz.ui;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

/** 使用原版按钮的真实缺口轮廓与石边，中文在同一石面上凿刻；静态结果由MenuPanel缓存。 */
final class StoneSurface {
    private static final Map<GameAssets.Key, Shape> OUTLINES = new EnumMap<>(GameAssets.Key.class);
    private StoneSurface() { }
    static Shape outline(GameAssets assets, GameAssets.Key key, double top, double bottom) {
        BufferedImage image = assets.image(key);
        if (image == null) { return StoneFace.plate(top, bottom); }
        Shape nativeShape = OUTLINES.get(key);
        if (nativeShape == null) {
            Path2D p = new Path2D.Double();boolean begun = false;
            int[] right = new int[image.getHeight()];java.util.Arrays.fill(right, -1);
            for (int y = 0; y < image.getHeight(); y++) {
                int left = -1;
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getRGB(x,y) >>> 24) > 80) { if (left < 0) { left = x; }right[y] = x; }
                }
                if (left >= 0) { if (!begun) { p.moveTo(left,y);begun = true; }else { p.lineTo(left,y); } }
            }
            for (int y = image.getHeight() - 1; y >= 0; y--) { if (right[y] >= 0) { p.lineTo(right[y] + 1,y); } }
            p.closePath();nativeShape = p;OUTLINES.put(key,p);
        }
        Rectangle b = StoneFace.slice(top,bottom,900,600).getBounds();
        AffineTransform placement = new AffineTransform();placement.translate(b.x,b.y);
        placement.scale(b.width/(double)image.getWidth(),b.height/(double)image.getHeight());
        Area result = new Area(placement.createTransformedShape(nativeShape));
        result.intersect(new Area(StoneFace.slice(0,1,900,600)));return result;
    }
    static void paint(Graphics2D graphics, GameAssets assets, Shape face, boolean hover, GameAssets.Key key) {
        Graphics2D g = (Graphics2D)graphics.create();Rectangle b = face.getBounds();
        g.setColor(new Color(12,15,25,130));g.fill(AffineTransform.getTranslateInstance(2.3,4.1).createTransformedShape(face));
        g.setPaint(new GradientPaint(b.x,b.y,new Color(106,108,124),b.x+20,b.y+b.height,new Color(48,51,66)));
        g.fill(face);
        // 原图石碑的斑驳、明暗与整块石材连续；不再用一层平滑渐变盖住石面。
        BufferedImage backdrop=assets.image(GameAssets.Key.MENU);
        if(backdrop!=null){
            Graphics2D stone=(Graphics2D)g.create();stone.clip(face);stone.drawImage(backdrop,0,-1,900,600,null);
            stone.setColor(new Color(166,171,190,hover?23:12));stone.fill(face);stone.dispose();
        }
        Graphics2D bevel=(Graphics2D)g.create();bevel.clip(face);
        bevel.setStroke(new BasicStroke(4.1f));bevel.setColor(new Color(18,22,34,140));
        bevel.draw(AffineTransform.getTranslateInstance(-.7,-1.4).createTransformedShape(face));
        bevel.setStroke(new BasicStroke(2.1f));bevel.setColor(new Color(171,176,194,125));
        bevel.draw(AffineTransform.getTranslateInstance(.5,1).createTransformedShape(face));bevel.dispose();
        g.setColor(new Color(29,32,44,195));g.setStroke(new BasicStroke(1.05f));g.draw(face);
        Graphics2D cracks = (Graphics2D)g.create();cracks.clip(face);
        java.util.Random random = new java.util.Random(43L + key.ordinal());
        for (int i=0;i<3;i++) {
            double x=b.x+15+random.nextInt(Math.max(1,b.width-30)), y=i%2==0?b.y+2:b.y+b.height-2;
            double d=i%2==0?1:-1;
            Path2D cut=new Path2D.Double();cut.moveTo(x,y);cut.lineTo(x-4,y+5*d);cut.lineTo(x+1,y+8*d);cut.lineTo(x-3,y+15*d);
            cracks.setColor(new Color(24,29,44,165));cracks.setStroke(new BasicStroke(1.2f));cracks.draw(cut);
            cracks.translate(.7,.6);cracks.setColor(new Color(155,157,175,80));cracks.draw(cut);cracks.translate(-.7,-.6);
        }
        cracks.dispose();g.dispose();
    }
    static void engrave(Graphics2D graphics, Shape letters) {
        engrave(graphics,letters,false);
    }
    static void engrave(Graphics2D graphics,Shape letters,boolean hover){
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(.65,1);g.setColor(new Color(175,180,198,145));g.fill(letters);g.translate(-.65,-1);
        g.setPaint(new GradientPaint(0,(float)letters.getBounds2D().getMinY(),hover?new Color(72,139,17):new Color(8,11,19),0,(float)letters.getBounds2D().getMaxY(),hover?new Color(97,172,25):new Color(28,31,43)));
        g.fill(letters);
        g.clip(letters);g.translate(.65,.75);g.setColor(new Color(0,0,0,92));g.setStroke(new BasicStroke(1.0f));g.draw(letters);g.dispose();
    }
}

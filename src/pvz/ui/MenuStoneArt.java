package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.SplittableRandom;

/** 四块牌共用石材、描边和刻字的光向，轮廓和裂纹各自贴合石碑的透视。 */
final class MenuStoneArt {
    private record Slab(Shape face,Shape cracks,double x,double y,double slope,int fontSize,int labelWidth) { }

    private static final Font CARVED=new Font("KaiTi",Font.BOLD,48);
    private static final Color OUTLINE=new Color(28,29,38);
    private static final LinearGradientPaint STONE=new LinearGradientPaint(415,0,734,36,
            new float[]{0,.22f,.67f,1},new Color[]{
                    new Color(123,123,125),new Color(102,102,112),
                    new Color(86,87,101),new Color(73,76,91)
            });
    private static final TexturePaint GRAIN=grain();
    private static final Slab FIRST=new Slab(path(true,
            405,104,407,92,416,82,438,80,465,82,483,85,503,84,532,86,555,88,568,91,573,89,
            592,91,603,95,627,95,651,98,679,99,696,102,718,104,730,109,734,115,732,139,
            730,164,725,185,719,191,705,194,675,191,650,186,618,183,598,182,593,192,
            582,197,549,193,529,188,510,188,498,181,494,169,469,165,439,161,418,156,407,151),
            cracks(path(false,575,92,570,100,574,106,570,111),
                    path(false,621,97,615,108,618,112,612,118),
                    path(false,709,191,705,180,708,172,717,164)),562,129,.097,51,264);
    private static final Slab SECOND=new Slab(path(true,
            409,184,415,176,425,177,443,184,456,184,473,190,486,191,510,196,530,201,551,202,
            574,207,597,211,616,214,624,216,646,216,668,220,695,222,710,222,719,228,716,249,
            711,275,704,293,697,300,688,302,662,296,640,293,619,287,606,286,582,281,565,279,
            538,274,521,269,497,263,481,260,465,254,440,251,419,246,412,239),
            cracks(path(false,480,191,474,200,477,208,470,213),
                    path(false,625,216,618,224,622,233),
                    path(false,504,265,500,257,490,251,492,246)),561,239,.154,47,255);
    private static final Slab THIRD=new Slab(path(true,
            410,271,413,261,423,257,442,260,463,265,484,266,501,270,519,270,545,276,565,281,
            586,283,604,288,623,293,647,297,666,298,685,302,692,305,694,312,690,329,686,353,
            681,367,675,375,666,376,648,372,625,368,604,365,581,360,560,356,538,351,520,351,
            502,345,482,341,469,337,450,334,433,330,415,324,411,316),
            cracks(path(false,539,275,534,284,538,291,535,297),
                    path(false,661,374,660,365,667,358),
                    path(false,439,331,436,323,440,316)),546,319,.167,46,232);
    private static final Slab FOURTH=new Slab(path(true,
            415,344,419,333,427,330,442,332,462,339,478,340,503,345,522,347,549,353,570,357,
            592,360,621,367,644,373,665,379,676,382,681,389,678,407,674,429,665,438,655,439,
            625,434,603,430,579,425,556,423,537,419,514,413,498,410,481,405,460,403,444,397,
            429,394,419,389,413,382),
            cracks(path(false,478,340,471,348,474,355),
                    path(false,628,369,624,379,628,388,625,393),
                    path(false,550,421,549,412,542,407)),544,390,.184,43,218);
    private static final Shape BADGE=path(true,505,157,521,157,547,161,576,164,593,168,
            590,183,585,188,576,188,551,185,524,182,509,178,504,173);

    private MenuStoneArt() { }

    static void draw(Graphics2D g,MenuSelectorArt.Entry entry,String title,String level,
                     boolean hovered,BufferedImage backdrop){
        Slab slab=switch(entry){
            case ADVENTURE -> FIRST;
            case LEVELS -> SECOND;
            case PUZZLE -> THIRD;
            case SURVIVAL -> FOURTH;
            default -> throw new IllegalArgumentException("不是石牌入口："+entry);
        };
        Shape face=slab.face();
        g.setStroke(stroke(4));
        g.setColor(new Color(24,24,32,105));
        g.fill(shift(face,2.8,5.5));g.draw(shift(face,2.8,5.5));
        g.setColor(OUTLINE);
        g.fill(shift(face,1.3,3.3));
        g.setPaint(STONE);
        g.fill(face);

        Graphics2D grain=(Graphics2D)g.create();
        grain.clip(face);
        if(backdrop!=null){
            // 从整座石碑无字的正面取纹理，四块石牌共用连续的光影。
            grain.setComposite(AlphaComposite.SrcOver.derive(.24f));
            grain.drawImage(backdrop,404,78,740,446,435,91,703,350,null);
            grain.setComposite(AlphaComposite.SrcOver);
        }
        grain.setPaint(GRAIN);
        grain.fill(face);
        if(hovered){
            grain.setColor(new Color(232,226,181,20));grain.fill(face);
        }
        grain.setColor(new Color(179,179,165,180));grain.setStroke(stroke(2.6f));
        grain.draw(shift(face,.9,1.35));
        grain.setColor(new Color(41,45,62,176));grain.setStroke(stroke(3.2f));
        grain.draw(shift(face,-1.15,-1.6));
        grain.setStroke(stroke(1.55f));grain.setColor(new Color(158,157,158,110));
        grain.draw(shift(slab.cracks(),.7,.65));
        grain.setStroke(stroke(1.1f));grain.setColor(new Color(36,38,54,192));
        grain.draw(slab.cracks());
        grain.dispose();
        g.setStroke(stroke(1.4f));g.setColor(OUTLINE);g.draw(face);

        String mainTitle=entry==MenuSelectorArt.Entry.ADVENTURE?"冒险模式":title;
        label(g,mainTitle,slab,hovered);
        if(entry==MenuSelectorArt.Entry.ADVENTURE){badge(g,title,level);}
    }

    private static void label(Graphics2D g,String title,Slab slab,boolean hovered){
        Shape letters=CARVED.deriveFont((float)slab.fontSize())
                .createGlyphVector(g.getFontRenderContext(),title).getOutline();
        var box=letters.getBounds2D();
        AffineTransform position=AffineTransform.getTranslateInstance(slab.x(),slab.y());
        position.rotate(slab.slope());
        double fit=Math.min(1,slab.labelWidth()/box.getWidth());
        position.scale(fit,fit);
        position.translate(-box.getCenterX(),-box.getCenterY());
        letters=position.createTransformedShape(letters);
        g.setColor(new Color(178,175,168,140));g.fill(shift(letters,.45,1.25));
        g.setColor(new Color(40,41,52,190));g.fill(shift(letters,-.35,-.45));
        g.setPaint(new GradientPaint(0,(float)slab.y()-20,
                hovered?new Color(64,107,28):new Color(16,17,25),
                0,(float)slab.y()+21,hovered?new Color(121,172,55):new Color(40,41,52)));
        g.fill(letters);
    }

    private static void badge(Graphics2D g,String title,String level){
        g.setColor(new Color(156,156,155));g.fill(shift(BADGE,.1,1.25));
        g.setColor(new Color(30,31,40));g.fill(BADGE);
        Graphics2D badge=(Graphics2D)g.create();
        badge.rotate(.10,549,172);
        String label=(title.equals("继续游戏")?"继续 ":"关卡 ")+level;
        MenuSelectorArt.center(badge,label,549,178,CARVED.deriveFont(15f),new Color(227,223,211),79,true);
        badge.dispose();
    }

    private static BasicStroke stroke(float width){
        return new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND);
    }

    private static TexturePaint grain(){
        int span=192;
        var image=new BufferedImage(span*2,span*2,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        var random=new SplittableRandom(104);
        for(int i=0;i<1050;i++){
            double x=random.nextDouble(image.getWidth()-5),y=random.nextDouble(image.getHeight()-4);
            double width=random.nextDouble(.7,3.3),height=random.nextDouble(.6,2.5);
            g.setColor(i%3==0?new Color(181,179,166,61):new Color(32,35,45,45));
            g.fill(new Ellipse2D.Double(x,y,width,height));
        }
        g.dispose();
        return new TexturePaint(image,new Rectangle(0,0,span,span));
    }

    private static Shape shift(Shape shape,double x,double y){
        return AffineTransform.getTranslateInstance(x,y).createTransformedShape(shape);
    }

    private static Path2D cracks(Path2D... paths){
        var combined=new Path2D.Double();
        for(Path2D path:paths){combined.append(path,false);}
        return combined;
    }

    private static Path2D path(boolean closed,double... points){
        var path=new Path2D.Double();
        path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2){path.lineTo(points[i],points[i+1]);}
        if(closed){path.closePath();}
        return path;
    }
}

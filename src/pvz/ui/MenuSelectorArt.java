package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** 大厅画布沿用初代的 800×600；刻字、原画与鼠标区域共用这套坐标。 */
final class MenuSelectorArt {
    static final int WIDTH=800, HEIGHT=600;
    private static final Font HAND=new Font("KaiTi",Font.BOLD,24);
    private static final Font STATUS=new Font("Microsoft YaHei",Font.PLAIN,11);
    private static final Color POT_INK=new Color(28,30,22), POT_HOVER=new Color(53,96,29);

    enum Entry {
        ADVENTURE(400,75,338,127, polygon(408,84,732,112,724,191,594,185,586,197,508,188,493,167,406,153)),
        LEVELS(404,172,319,136, polygon(412,179,718,225,698,302,412,244)),
        PUZZLE(405,253,293,130, polygon(411,262,693,304,678,376,411,323)),
        SURVIVAL(409,325,276,121, polygon(419,333,680,384,668,440,415,386)),
        ALMANAC(327,427,100,103, polygon(350,434,423,453,402,526,332,506)),
        CREDITS(405,467,130,89, polygon(461,492,485,473,530,468,533,514,493,520,
                470,515,463,524,446,528,408,552,426,527,435,506,451,501)),
        GARDEN(28,432,213,106,polygon(35,469,50,449,172,449,212,433,232,459,237,514,224,528,35,528)),
        OPTIONS(548,425,103,112, polygon(579,474,603,466,619,473,627,482,639,492,645,503,
                639,515,624,524,607,531,588,530,571,524,561,512,559,502,566,488)),
        HELP(635,410,84,152, polygon(654,478,680,473,693,478,691,492,703,516,706,535,
                700,547,688,554,671,558,654,552,644,543,639,529,645,505)),
        EXIT(702,439,89,114, polygon(720,486,757,481,772,485,775,498,781,512,780,527,
                772,539,755,546,732,548,716,544,707,535,705,521,708,506));

        final Rectangle bounds;
        final Shape hit;
        Entry(int x,int y,int width,int height,Shape hit){
            bounds=new Rectangle(x,y,width,height);this.hit=hit;
        }
        boolean stone(){return ordinal()<=SURVIVAL.ordinal();}
        boolean pot(){return ordinal()>=OPTIONS.ordinal();}
    }

    private final BufferedImage backdrop=load("background");
    private final BufferedImage signs=load("signs");
    private final BufferedImage flower1=load("flower1"),flower2=load("flower2"),flower3=load("flower3");
    private final Map<Entry,BufferedImage> controls=new EnumMap<>(Entry.class);
    private BufferedImage scaledBackdrop;

    MenuSelectorArt(){
        for(Entry entry:Entry.values()){
            if(entry.stone() || entry.pot() || entry==Entry.GARDEN){continue;}
            BufferedImage image=load(entry.name().toLowerCase(Locale.ROOT));
            if(image!=null){controls.put(entry,image);}
        }
    }

    BufferedImage backdropAt(int width,int height){
        if(backdrop==null){return null;}
        if(scaledBackdrop==null || scaledBackdrop.getWidth()!=width || scaledBackdrop.getHeight()!=height){
            scaledBackdrop=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=scaledBackdrop.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(backdrop,0,0,width,height,null);
            g.dispose();
        }
        return scaledBackdrop;
    }

    void backdrop(Graphics2D g,GameAssets assets,double graveOffset){
        if(backdrop!=null){g.drawImage(backdrop,0,0,null);return;}
        if(assets.drawStretch(GameAssets.Key.MENU,g,0,0,WIDTH,HEIGHT)){return;}
        g.setPaint(new GradientPaint(0,0,new Color(42,102,141),0,HEIGHT,new Color(93,126,60)));
        g.fillRect(0,0,WIDTH,HEIGHT);
        int y=42+(int)Math.round(graveOffset);
        g.setPaint(new GradientPaint(402,y,new Color(135,138,138),775,y+445,new Color(60,63,75)));
        g.fillRoundRect(393,y,420,466,125,107);
    }

    void sign(Graphics2D g,String notice){
        if(signs!=null){g.drawImage(signs,23,0,291,218,null);}
        else{
            g.setColor(new Color(45,42,27));g.fillRect(57,0,4,129);g.fillRect(272,0,4,129);
            g.setPaint(new GradientPaint(0,51,new Color(156,128,74),0,177,new Color(78,62,42)));
            g.fillRoundRect(25,53,283,73,12,12);
            g.fillRoundRect(27,133,280,43,12,12);
        }
        center(g,"植物大战僵尸",166,103,HAND.deriveFont(25f),new Color(180,226,81),245,true);
        center(g,notice,166,156,STATUS.deriveFont(Font.BOLD,13f),new Color(248,233,194),251,true);
    }

    void control(Graphics2D g,Entry entry,String title,String level,boolean hovered){
        if (entry == Entry.GARDEN) {
            if (signs != null) {
                g.drawImage(signs,30,452,238,520,0,258,571,353,null);
                g.drawImage(flower3,186,432,39,45,null);
            } else { fallback(g,entry,title,hovered); return; }
            center(g,title,134,483,HAND.deriveFont(22f),hovered?new Color(217,255,111):new Color(255,238,185),155,true);
            center(g,level,134,503,STATUS.deriveFont(Font.BOLD,12f),new Color(245,230,193),175,true);
            return;
        }
        if(entry.stone()){
            MenuStoneArt.draw(g,entry,title,level,hovered,backdrop);
            return;
        }
        if(entry.pot() && backdrop!=null){
            paintPotLabel(g,entry,title,hovered);
            return;
        }
        BufferedImage sprite=controls.get(entry);
        if(sprite==null){
            fallback(g,entry,title,hovered);
            return;
        }
        Rectangle b=entry.bounds;
        g.drawImage(sprite,b.x,b.y,b.width,b.height,null);
        if(hovered){
            // 只在物件本身的实体面上提亮，透明边和截图里的地面都不参与。
            Graphics2D highlight=(Graphics2D)g.create();
            highlight.setComposite(AlphaComposite.SrcAtop);
            highlight.setColor(new Color(241,227,168,32));
            highlight.fill(entry.hit);
            highlight.dispose();
        }
        if(entry==Entry.CREDITS){
            Graphics2D tag=(Graphics2D)g.create();
            tag.rotate(-.10,502,493);
            center(tag,title,502,500,HAND.deriveFont(17f),new Color(49,34,22),61,false);
            tag.dispose();
        }
    }

    private void paintPotLabel(Graphics2D g,Entry entry,String title,boolean hovered){
        // 花盆已画在原版背景里。点击层只画独立花朵和刻字，避免重复叠出一圈边。
        Color ink=hovered?POT_HOVER:POT_INK;
        switch(entry){
            case OPTIONS -> center(g,title,604,514,HAND,ink,58,false);
            case HELP -> {
                g.drawImage(flower1,680,414,null);
                g.drawImage(flower2,640,437,null);
                center(g,title,675,547,HAND.deriveFont(22f),ink,49,false);
            }
            case EXIT -> {
                g.drawImage(flower3,740,458,null);
                center(g,title,744,536,HAND,ink,58,false);
            }
            default -> { }
        }
    }

    private static void fallback(Graphics2D g,Entry entry,String title,boolean hover){
        Rectangle b=entry.hit.getBounds();
        g.setPaint(new GradientPaint(b.x,b.y,new Color(216,205,157),b.x,b.y+b.height,new Color(146,131,91)));
        g.fill(entry.hit);g.setColor(new Color(46,47,48));g.draw(entry.hit);
        center(g,title,b.getCenterX(),b.getCenterY()+7,HAND.deriveFont(19f),
                hover?new Color(215,246,145):new Color(26,25,25),b.width-10,false);
    }

    static void center(Graphics2D g,String text,double x,double y,Font font,Color color,double width,boolean shadow){
        if(text.isEmpty()){return;}
        g.setFont(font);
        double size=g.getFontMetrics().stringWidth(text);
        if(size>width){g.setFont(font.deriveFont((float)(font.getSize2D()*width/size)));size=g.getFontMetrics().stringWidth(text);}
        float left=(float)(x-size/2);
        if(shadow){g.setColor(new Color(31,26,22,186));g.drawString(text,left+1,(float)y+1);}
        g.setColor(color);g.drawString(text,left,(float)y);
    }

    private static Shape polygon(double... points){
        var path=new Path2D.Double();
        path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2){path.lineTo(points[i],points[i+1]);}
        path.closePath();return path;
    }

    private static BufferedImage load(String name){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var url=MenuSelectorArt.class.getResource("/graphics/MenuSelector/"+name+".png");
        if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(IOException ex){return null;}
    }
}

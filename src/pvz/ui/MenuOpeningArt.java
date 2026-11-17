package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/** 初代菜单入场图层和冒险开场的僵尸手。坐标沿用原作的 800×600 画布。 */
final class MenuOpeningArt {
    static final double LANDING_SECONDS=13.0/30;
    static final double OPEN_SECONDS=41.0/30;
    static final double ADVENTURE_SECONDS=4.5;
    static final double LAUGH_SECONDS=1.25;
    private static final double[] SIGN_Y={-173,-152,-130,-109,-88,-67,-45,-24,-3,0,2,4,3,2,0,-1,
            -2,-3,-2,-1,0,1,1.4,1,.5,0};

    private final BufferedImage sky=image("sky.jpg");
    private final BufferedImage cloud=image("cloud.png");
    private final BufferedImage center=image("center.png");
    private final BufferedImage left=image("left.png");
    private final BufferedImage right=image("right.png");
    private final Sprite hand=loadHand();
    private Entrance entrance;

    static double graveOffset(double seconds){return 559*remainingEntrance(seconds);}

    private static double remainingEntrance(double seconds){return 1-Math.min(1,seconds*30/12);}

    static double signOffset(double seconds){
        if(seconds<LANDING_SECONDS){return -200;}
        double frame=(seconds-LANDING_SECONDS)*30;
        int current=Math.min((int)frame,SIGN_Y.length-1);
        int next=Math.min(current+1,SIGN_Y.length-1);
        return SIGN_Y[current]+(SIGN_Y[next]-SIGN_Y[current])*(frame-current);
    }

    void prepareEntrance(int width,int height){
        if(sky==null || center==null || left==null || right==null){return;}
        if(entrance==null || entrance.frame.getWidth()!=width || entrance.frame.getHeight()!=height){
            entrance=new Entrance(width,height);
        }
    }

    BufferedImage entranceFrame(int width,int height,double seconds){
        prepareEntrance(width,height);
        return entrance==null?null:entrance.frameAt(seconds);
    }

    void releaseEntrance(){entrance=null;}

    /** 入场的各张图只缩放一次，逐帧以实际像素平移并合成。 */
    private final class Entrance {
        private final BufferedImage frame,skyLayer,houseLayer,treeLayer,stoneLayer;
        private final double sx,sy;

        Entrance(int width,int height){
            sx=width/(double)MenuSelectorArt.WIDTH;
            sy=height/(double)MenuSelectorArt.HEIGHT;
            frame=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
            skyLayer=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
            Graphics2D skyGraphics=skyLayer.createGraphics();
            skyGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            skyGraphics.scale(sx,sy);
            skyGraphics.drawImage(sky,0,0,MenuSelectorArt.WIDTH,MenuSelectorArt.HEIGHT,null);
            if(cloud!=null){skyGraphics.drawImage(cloud,279,137,null);}
            skyGraphics.dispose();
            houseLayer=scaledLayer(center);
            treeLayer=scaledLayer(left);
            stoneLayer=scaledLayer(right);
        }

        private BufferedImage scaledLayer(BufferedImage source){
            int width=Math.max(1,(int)Math.round(source.getWidth()*sx));
            int height=Math.max(1,(int)Math.round(source.getHeight()*sy));
            var scaled=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(source,0,0,width,height,null);
            g.dispose();
            return scaled;
        }

        BufferedImage frameAt(double seconds){
            double remainder=remainingEntrance(seconds);
            Graphics2D g=frame.createGraphics();
            g.drawImage(skyLayer,0,0,null);
            g.drawImage(houseLayer,(int)Math.round(80*sx),(int)Math.round((250+60*remainder)*sy),null);
            g.drawImage(treeLayer,0,(int)Math.round((-80+80*remainder)*sy),null);
            g.drawImage(stoneLayer,(int)Math.round(71*sx),(int)Math.round((41+559*remainder)*sy),null);
            g.dispose();
            return frame;
        }
    }

    static int handFrame(double seconds){return Math.min(24,(int)(seconds*30));}

    void drawHand(Graphics2D g,double seconds){
        if(hand!=null){
            hand.drawIndexAt(g,handFrame(seconds),165,235);
            return;
        }
        if(seconds<.13){return;}
        double progress=Math.min(1,(seconds-.13)/.45);
        Graphics2D actor=(Graphics2D)g.create();
        actor.clipRect(229,345,230,215);
        actor.translate(347,560+168*(1-progress));
        actor.rotate(-.15+.1*Math.sin(Math.PI*progress));
        Path2D outline=new Path2D.Double();
        outline.moveTo(-25,0);
        outline.lineTo(-28,-82);
        outline.curveTo(-50,-97,-59,-122,-45,-121);
        outline.lineTo(-26,-108);
        outline.lineTo(-44,-156);
        outline.quadTo(-40,-171,-30,-160);
        outline.lineTo(-13,-128);
        outline.lineTo(-19,-174);
        outline.quadTo(-10,-181,-4,-171);
        outline.lineTo(2,-130);
        outline.lineTo(6,-168);
        outline.quadTo(17,-175,19,-161);
        outline.lineTo(17,-124);
        outline.lineTo(28,-145);
        outline.quadTo(42,-146,36,-132);
        outline.lineTo(25,-83);
        outline.lineTo(22,0);
        outline.closePath();
        actor.setColor(new Color(120,151,91));actor.fill(outline);
        actor.setColor(new Color(43,58,32));actor.setStroke(new BasicStroke(3));actor.draw(outline);
        actor.setColor(new Color(104,71,54));actor.fillPolygon(new int[]{-24,22,24,-27},new int[]{-58,-51,1,1},4);
        actor.dispose();
    }

    private static BufferedImage image(String name){
        URL url=resource(name);if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(IOException | RuntimeException error){return null;}
    }

    private static Sprite loadHand(){
        URL url=resource("hand.png");if(url==null){return null;}
        try{return Sprite.loadAtlas(url,25,6,340,375);}catch(IOException | RuntimeException error){return null;}
    }

    private static URL resource(String name){
        return Boolean.getBoolean("pvz.assets.disabled")?null:MenuOpeningArt.class.getResource("/graphics/MenuOpening/"+name);
    }
}

package pvz.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import pvz.model.GameConfig;
import pvz.model.PlantPlacement;

/** 五行草坪的静态全景。巡视只移动图片，不逐帧裁切、拉伸整张原图。 */
final class LawnBackdrop {
    private static final int MARGIN=224;
    private final BufferedImage source;
    private final boolean pool;
    private final int rightMargin;
    private final BufferedImage nativeRaster;
    // 只保留原尺寸和当前显示比例，反复切换窗口不会积累几十张全景。
    private BufferedImage displayRaster;
    private double displayX,displayY;
    LawnBackdrop(BufferedImage source){this(source,false);}
    LawnBackdrop(BufferedImage source,boolean pool){
        this.source=source;this.pool=pool;rightMargin=pool?556:MARGIN;
        nativeRaster=source==null?null:raster(1,1);
    }
    void prepare(double sx,double sy){
        if(source!=null && (sx!=1 || sy!=1) && (displayRaster==null || displayX!=sx || displayY!=sy)){
            displayRaster=raster(sx,sy);displayX=sx;displayY=sy;
        }
    }
    boolean draw(Graphics2D graphics,int pan){
        if(source==null || pan>MARGIN || pan< -rightMargin){return false;}
        AffineTransform transform=graphics.getTransform();
        double sx=transform.getScaleX(),sy=transform.getScaleY();
        if(sx<=0 || sy<=0 || Math.abs(transform.getShearX())>1e-7 || Math.abs(transform.getShearY())>1e-7){return false;}
        BufferedImage image=nativeRaster;
        if(sx!=1 || sy!=1){
            prepare(sx,sy);
            image=displayRaster;
        }
        // 沿用屏幕裁剪，高清卡槽补绘仅复制顶部90像素，不重新生成整幅背景。
        Graphics2D g=(Graphics2D)graphics.create();g.setTransform(new AffineTransform());
        g.drawImage(image,(int)Math.round(transform.getTranslateX()+(pan-MARGIN)*sx),
                (int)Math.round(transform.getTranslateY()),null);g.dispose();return true;
    }
    private BufferedImage raster(double sx,double sy){
        int width=GamePanel.WIDTH,height=GamePanel.HEIGHT;
        BufferedImage image=new BufferedImage((int)Math.ceil((width+MARGIN+rightMargin)*sx),
                (int)Math.ceil(height*sy),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.scale(sx,sy);g.translate(MARGIN,0);
        double horizontal=width/(double)(pool?PlantPlacement.POOL_SOURCE_WIDTH:PlantPlacement.LAWN_SOURCE_WIDTH);
        double left=-(pool?PlantPlacement.POOL_SOURCE_LEFT:PlantPlacement.LAWN_SOURCE_LEFT)*horizontal;
        int[] from=pool?new int[]{0,PlantPlacement.POOL_SOURCE_TOP,PlantPlacement.POOL_SOURCE_NEAR,PlantPlacement.POOL_SOURCE_FAR,PlantPlacement.BACKGROUND_HEIGHT}:
                new int[]{0,PlantPlacement.LAWN_SOURCE_TOP,PlantPlacement.LAWN_SOURCE_BOTTOM,PlantPlacement.BACKGROUND_HEIGHT};
        int[] to=pool?new int[]{0,PoolArt.bank(0),PoolArt.bank(2),PoolArt.bank(4),PoolArt.bank(6)}:
                new int[]{0,GamePanel.LAWN_Y,GamePanel.lawnViewY(GameConfig.LAWN_HEIGHT),height};
        for(int i=0;i<from.length-1;i++){
            Graphics2D band=(Graphics2D)g.create();
            band.clipRect(-MARGIN,to[i],width+MARGIN+rightMargin,to[i+1]-to[i]);
            double vertical=(to[i+1]-to[i])/(double)(from[i+1]-from[i]);
            band.translate(left,to[i]-from[i]*vertical);band.scale(horizontal,vertical);
            band.drawImage(source,0,0,null);band.dispose();
        }
        if(pool){g.setPaint(new java.awt.GradientPaint(0,to[4],new java.awt.Color(55,65,40),0,height,new java.awt.Color(29,42,28)));g.fillRect(-MARGIN,to[4],width+MARGIN+rightMargin,height-to[4]);}
        g.dispose();return image;
    }
}

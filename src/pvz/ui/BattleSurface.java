package pvz.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** 大窗口下先画战场，再整体放大。前景文字、提示和鼠标仍按窗口分辨率绘制。 */
final class BattleSurface {
    private final int width;
    private final int height;
    private BufferedImage image;
    private boolean buffered;

    BattleSurface(int width,int height){
        this.width=width;
        this.height=height;
    }
    boolean isBuffered(){return buffered;}

    Graphics2D begin(Graphics2D screen){
        var transform=screen.getTransform();
        buffered=Math.max(transform.getScaleX(),transform.getScaleY())>=1.25;
        Graphics2D field;
        if(buffered){
            if(image==null){image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);}
            field=image.createGraphics();
            field.setRenderingHints(screen.getRenderingHints());
        }else{
            field=(Graphics2D)screen.create();
        }
        field.clipRect(0,0,width,height);
        return field;
    }

    void finish(Graphics2D screen,Graphics2D field){
        field.dispose();
        if(buffered){
            screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            screen.drawImage(image,0,0,null);
            screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
    }
}

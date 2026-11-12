package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;

/** 保留原版草叶形状，只做像素级抗锯齿与接地阴影，不再裁成波浪状绿带。 */
final class LawnPatch {
    private LawnPatch() { }
    static BufferedImage soften(BufferedImage source) {
        int w=source.getWidth(),h=source.getHeight();int[] kernel={1,4,6,4,1};
        BufferedImage blades=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        BufferedImage shadow=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++){for(int x=0;x<w;x++){
            int original=source.getRGB(x,y),a=original>>>24;
            // 草坪内部不模糊，叶簇、花朵和原版格子纹理保持清晰。
            if(a==255 && x>2 && y>2 && x<w-3 && y<h-3
                    && (source.getRGB(x-2,y)>>>24)==255 && (source.getRGB(x+2,y)>>>24)==255
                    && (source.getRGB(x,y-2)>>>24)==255 && (source.getRGB(x,y+2)>>>24)==255){
                blades.setRGB(x,y,original);shadow.setRGB(x,y,0x182b2413);continue;
            }
            long alpha=0,red=0,green=0,blue=0;
            for(int dy=-2;dy<=2;dy++){for(int dx=-2;dx<=2;dx++){
                int px=x+dx,py=y+dy;if(px<0 || py<0 || px>=w || py>=h){continue;}
                int pixel=source.getRGB(px,py),weight=kernel[dx+2]*kernel[dy+2]*(pixel>>>24);
                alpha+=weight;red+=(pixel>>16&255)*weight;green+=(pixel>>8&255)*weight;blue+=(pixel&255)*weight;
            }}
            if(alpha==0){continue;}
            int coverage=(int)(alpha/256);
            blades.setRGB(x,y,(coverage<<24)|((int)(red/alpha)<<16)|((int)(green/alpha)<<8)|(int)(blue/alpha));
            shadow.setRGB(x,y,((coverage*24/255)<<24)|0x2b2413);
        }}
        BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);Graphics2D g=result.createGraphics();
        g.drawImage(shadow,0,2,null);g.drawImage(blades,0,0,null);g.dispose();return result;
    }
}

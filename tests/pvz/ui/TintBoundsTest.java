package pvz.ui;
import java.awt.*;
import java.awt.image.*;
public final class TintBoundsTest {
    private TintBoundsTest(){ }
    public static void main(String[] args){
        BufferedImage a=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB_PRE);int[] data=((DataBufferInt)a.getRaster().getDataBuffer()).getData();
        for(int alpha=0;alpha<256;alpha++){for(int c=0;c<256;c++){int v=Math.min(c,alpha);data[alpha*256+c]=(alpha<<24)|(v<<16)|(v<<8)|v;}}
        BufferedImage b=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB_PRE);int[] pixels=a.getRGB(0,0,256,256,null,0,256);
        for(int i=0;i<pixels.length;i++){int p=pixels[i];pixels[i]=(p&0xff000000)|((int)((p>>16&255)*.55+16)<<16)|((int)((p>>8&255)*.73+24)<<8)|Math.min(255,(int)((p&255)*.72+80));}
        b.setRGB(0,0,256,256,pixels,0,256);SpriteBlitter.tintPixels(a);int[] expected=((DataBufferInt)b.getRaster().getDataBuffer()).getData();
        for(int i=0;i<data.length;i++){for(int shift:new int[]{0,8,16,24}){if(Math.abs((data[i]>>>shift&255)-(expected[i]>>>shift&255))>1){throw new AssertionError("tint differs at "+i);}}}
        BufferedImage full=new BufferedImage(100,90,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=full.createGraphics();g.setColor(Color.RED);g.fillRect(32,24,4,6);g.fillRect(67,55,5,3);g.dispose();BufferedImage sub=full.getSubimage(20,15,60,60);
        if(!SpriteBlitter.bounds(sub).equals(new Rectangle(12,9,40,34))){throw new AssertionError("cropped scan offset/holes");}
        if(!SpriteBlitter.bounds(new BufferedImage(10,10,BufferedImage.TYPE_INT_ARGB_PRE)).equals(new Rectangle(0,0,1,1))){throw new AssertionError("empty alpha");}
        for(int type:new int[]{BufferedImage.TYPE_4BYTE_ABGR,BufferedImage.TYPE_4BYTE_ABGR_PRE,BufferedImage.TYPE_BYTE_GRAY}){
            BufferedImage image=new BufferedImage(100,90,type);Graphics2D paint=image.createGraphics();paint.setColor(Color.RED);paint.fillRect(32,24,4,6);paint.fillRect(67,55,5,3);paint.dispose();
            Rectangle expectedBounds=type==BufferedImage.TYPE_BYTE_GRAY?new Rectangle(0,0,60,60):new Rectangle(12,9,40,34);
            if(!SpriteBlitter.bounds(image.getSubimage(20,15,60,60)).equals(expectedBounds)){throw new AssertionError("byte alpha subimage "+type);}
        }
        System.out.println("PASS: lookup cold tint within one premultiplied channel value for all alpha/components; sparse and cropped/empty bounds unchanged");
    }
}

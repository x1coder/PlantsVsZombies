package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
/** 新裁边保持固定原点；冰色和非整数缩放仅允许一个预乘通道舍入级差。 */
public final class CompactAtlasTest {
    private CompactAtlasTest(){ }
    public static void main(String[] args)throws Exception{
        var url=CompactAtlasTest.class.getResource("/graphics/Actors15/garg0-walk-back.png");Sprite full=Sprite.loadAtlas(url,48,8,260,260,false),compact=Sprite.loadAtlas(url,48,8,260,260,true);
        for(double scale:new double[]{.75,1,1.2*.92,1.5*1.2*.92}){for(boolean chilled:new boolean[]{false,true}){for(int i=0;i<48;i+=3){check(same(render(full,i/48.0,scale,chilled),render(compact,i/48.0,scale,chilled)),"裁边前后像素一致 "+i+"/"+scale+"/"+chilled);}}}
        check(same(full.canvasPhase(.37),compact.canvasPhase(.37)),"旧调用完整画布兼容");
        System.out.println("PASS: compact atlas preserves full-canvas anchors and fractional-scale/cold pixels within one premultiplied rounding level");
    }
    private static BufferedImage render(Sprite s,double phase,double scale,boolean cold){BufferedImage image=new BufferedImage(520,520,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();g.translate(31.37,17.83);g.scale(scale,scale*.947);s.drawPhase(g,phase,cold);g.dispose();return image;}
    private static boolean same(BufferedImage a,BufferedImage b){if(a.getWidth()!=b.getWidth() || a.getHeight()!=b.getHeight()){return false;}int[] aa=((java.awt.image.DataBufferInt)a.getRaster().getDataBuffer()).getData(),bb=((java.awt.image.DataBufferInt)b.getRaster().getDataBuffer()).getData();if(Arrays.equals(aa,bb)){return true;}for(int i=0;i<aa.length;i++){for(int shift:new int[]{0,8,16,24}){if(Math.abs((aa[i]>>>shift&255)-(bb[i]>>>shift&255))>1){return false;}}}return true;}
    private static void check(boolean v,String message){if(!v){throw new AssertionError(message);}}
}

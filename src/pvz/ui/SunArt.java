package pvz.ui;

import java.awt.Graphics2D;
import java.io.IOException;

/** 原版阳光三层时间轴的预合成帧，所有模式共用，不在绘制时生成图片。 */
final class SunArt {
    private final Sprite sprite;
    SunArt(){
        Sprite loaded=null;
        var url=SunArt.class.getResource("/graphics/Sun/sun.png");
        if(!Boolean.getBoolean("pvz.assets.disabled") && url!=null){
            try{loaded=Sprite.loadAtlas(url,96,8,160,160);}catch(IOException e){System.err.println("阳光动画读取失败："+e.getMessage());}
        }
        sprite=loaded;
    }
    boolean draw(Graphics2D graphics,int x,int y,int width,int height,double seconds){
        if(sprite==null){return false;}
        // 160像素是带透明边的画布，不能当成星芒本身的直径压缩。
        Graphics2D g=(Graphics2D)graphics.create();double size=Math.min(width,height)*2.2;
        g.translate(x+width/2.0-size/2,y+height/2.0-size/2);g.scale(size/160,size/160);
        sprite.drawPhase(g,seconds/2,false);g.dispose();return true;
    }
}

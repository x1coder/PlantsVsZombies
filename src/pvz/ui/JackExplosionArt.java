package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
/** 原JackExplode的紫色烟团、金属碎片与弹簧文字，不复用樱桃的POWIE。 */
final class JackExplosionArt {
    private final GameAssets assets;
    private final BufferedImage cloud;
    JackExplosionArt(GameAssets assets){this.assets=assets;BufferedImage original=assets.image(GameAssets.Key.EXPLOSION_CLOUD);
        if(original==null){cloud=null;return;}cloud=new BufferedImage(original.getWidth(),original.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        for(int y=0;y<cloud.getHeight();y++){for(int x=0;x<cloud.getWidth();x++){int p=original.getRGB(x,y);cloud.setRGB(x,y,(p&0xff000000)|((int)((p>>16&255)*.4)<<16)|(int)((p&255)*.6));}}
    }
    void draw(Graphics2D graphics,int x,int y,double age){
        java.util.Random random=new java.util.Random(615);Graphics2D g=(Graphics2D)graphics.create();
        for(int i=0;i<28;i++){
            double t=age-(i%14)/150.0,life=.4+random.nextDouble()*.2,angle=random.nextDouble()*Math.PI*2,reach=15+random.nextDouble()*45+70*(1-Math.exp(-Math.max(0,t)*14));
            if(t<0 || t>=life){continue;}double p=t/life,size=(i<14?38:100)*(1-Math.pow(p,1.4));g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(1-p)/.3)));
            int px=(int)(x+Math.cos(angle)*reach),py=(int)(y+Math.sin(angle)*reach*.7-15*t);
            if(cloud!=null){g.drawImage(cloud,px-(int)size/2,py-(int)size/2,(int)size,(int)size,null);}else{g.setColor(new Color(116,47,140));g.fillOval(px-(int)size/2,py-(int)size/2,(int)size,(int)size);}
        }
        g.setComposite(AlphaComposite.SrcOver);BufferedImage parts=assets.image(GameAssets.Key.CAR_PARTS);
        for(int i=0;i<6;i++){double t=age-i*.025;if(t<0){continue;}Graphics2D part=(Graphics2D)g.create();part.translate(x+(i-2.5)*35*t,y-40-80*t+280*t*t);part.rotate(i+t*7);if(parts!=null){int w=parts.getWidth()/5,h=parts.getHeight(),f=i%5;part.drawImage(parts,-13,-13,13,13,f*w,0,(f+1)*w,h,null);}part.dispose();}
        if(age<.4){assets.draw(GameAssets.Key.JACK_WORD,g,x-75,y-40,150,65,0);}g.dispose();
    }
}

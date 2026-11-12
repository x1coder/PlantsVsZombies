package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.VisualEffect;

/** 按原版ZamboniExplosion的部件种类与时序绘制；不再保留整辆车作淡出。 */
final class VehicleExplosionArt {
    private static BufferedImage source;
    private static BufferedImage blueCloud;
    private VehicleExplosionArt(){ }
    static void prepare(BufferedImage image){
        if(image==null || source==image){return;}source=image;
        blueCloud=new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){
            int p=image.getRGB(x,y),light=Math.max(p>>16&255,Math.max(p>>8&255,p&255));
            blueCloud.setRGB(x,y,(p&0xff000000)|((int)(light*.5)<<16)|((int)(light*.8)<<8)|light);
        }}
    }
    static void draw(GameAssets assets,Graphics2D graphics,VisualEffect effect,double baseline){
        prepare(assets.image(GameAssets.Key.EXPLOSION_CLOUD));double age=effect.getAge(),x=effect.getX(),y=baseline-48;
        // 两层各14团蓝灰烟；每团独立出生、膨胀和消散，避免一张爆炸图突然放大。
        for(int layer=0;layer<2;layer++){for(int i=0;i<14;i++){
            double born=i/150.0,t=age-born,life=.4+(i%5)*.04;if(t<0 || t>=life){continue;}
            double p=t/life,angle=i*2.399+layer*.9,range=(layer==0?29:53)*(1-Math.exp(-t*8));
            int size=(int)((layer==0?26:54)*(1+.8*p));
            Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(1-p)*1.7)));
            int px=(int)(x+Math.cos(angle)*range)-size/2,py=(int)(y+Math.sin(angle)*range*.7-t*16)-size/2;
            if(blueCloud!=null){g.drawImage(blueCloud,px,py,size,size,null);}else{g.setColor(new Color(117,163,185));g.fillOval(px,py,size,size);}g.dispose();
        }}
        if(age>=.8){return;}
        part(assets,graphics,GameAssets.Key.CAR_HOOD,x,y,age,0,-42,-210,.8,-3.8,0);
        for(int i=0;i<2;i++){part(assets,graphics,GameAssets.Key.CAR_WHEEL,x+(i==0?-24:29),y+24,age,.035+i*.03,(i==0?-1:1)*95,-185,.8,(i==0?-1:1)*7,0);}
        part(assets,graphics,GameAssets.Key.CAR_BRUSH,x+15,y-28,age,.05,71,-220,.8,5,0);
        for(int i=0;i<6;i++){part(assets,graphics,GameAssets.Key.CAR_PARTS,x-26+i*10,y+18,age,.02+i*.012,-130+i*50,-150-(i%3)*35,.4+(i%3)*.1,(i%2==0?1:-1)*(4+i),i%5);}
    }
    private static void part(GameAssets assets,Graphics2D graphics,GameAssets.Key key,double x,double y,double age,double born,double vx,double vy,double scale,double spin,int frame){
        double t=age-born;if(t<0){return;}BufferedImage image=assets.image(key);int frames=key==GameAssets.Key.CAR_PARTS?5:1;
        Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)Math.min(1,(.8-age)/.08)));
        g.translate(x+vx*t,y+vy*t+275*t*t);g.rotate(spin*t*(1-.4*t));g.scale(scale,scale);
        if(image!=null){int w=image.getWidth()/frames,h=image.getHeight();g.drawImage(image,-w/2,-h/2,w-w/2,h-h/2,frame*w,0,(frame+1)*w,h,null);}
        else{g.setColor(new Color(136,53,43));g.fillRect(-9,-6,18,12);}g.dispose();
    }
}

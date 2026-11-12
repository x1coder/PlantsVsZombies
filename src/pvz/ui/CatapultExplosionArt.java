package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.VisualEffect;

/** 原CatapultExplosion：棕灰烟、井盖、损坏投臂、机械碎片和三只篮球。 */
final class CatapultExplosionArt {
    private BufferedImage cloud,manhole,pole,parts,ball;
    CatapultExplosionArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try{
            BufferedImage source=read("catapult-cloud.png");manhole=read("catapult-manhole.png");pole=read("catapult-pole.png");parts=read("catapult-parts.png");ball=read("basketball.png");
            // 原PNG可能是灰度/索引图，直接改像素会被旧调色板量化回灰色。
            cloud=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
            for(int y=0;y<cloud.getHeight();y++){for(int x=0;x<cloud.getWidth();x++){
                int p=source.getRGB(x,y),light=Math.max(p>>16&255,Math.max(p>>8&255,p&255));
                cloud.setRGB(x,y,(p&0xff000000)|((int)(light*.55)<<16)|((int)(light*.3)<<8)|(int)(light*.2));
            }}
        }catch(java.io.IOException|RuntimeException e){System.err.println("投石车爆散素材不可用，使用简化烟尘。");}
    }
    private BufferedImage read(String name)throws java.io.IOException{return javax.imageio.ImageIO.read(getClass().getResource("/graphics/RoofThreats/"+name));}
    void draw(Graphics2D graphics,VisualEffect effect,double x,double baseline){
        double age=effect.getAge(),y=baseline-41;
        for(int layer=0;layer<2;layer++){for(int i=0;i<14;i++){
            double t=age-i/150.0,life=.4+i%5*.045;if(t<0 || t>=life){continue;}
            double p=t/life,angle=i*2.399+layer*.8,radius=(layer==0?31:61)*(1-Math.exp(-t*9));
            int size=(int)((layer==0?27:59)*(1+.7*p));Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,(1-p)*1.8)));
            int px=(int)(x+Math.cos(angle)*radius)-size/2,py=(int)(y+Math.sin(angle)*radius*.6-t*20)-size/2;
            if(cloud!=null){g.drawImage(cloud,px,py,size,size,null);}else{g.setColor(new Color(104,69,48));g.fillOval(px,py,size,size);}g.dispose();
        }}
        part(graphics,manhole,x+13,y+12,age,.1,-59,-165,.65,-4,0,1);
        part(graphics,pole,x,y-13,age,0,75,-185,.62,4,0,1);
        for(int i=0;i<6;i++){part(graphics,parts,x-26+i*10,y+18,age,.1,-120+i*46,-140-i%3*25,.4+i%3*.08,(i%2==0?1:-1)*(4+i),i%5,5);}
        for(int i=0;i<3;i++){part(graphics,ball,x+16,y+12,age,.3,-96+i*88,-150-i*20,.7,4+i,0,1);}
    }
    private static void part(Graphics2D graphics,BufferedImage image,double x,double y,double age,double born,double vx,double vy,double scale,double spin,int frame,int frames){
        double t=age-born;if(t<0 || t>=.8){return;}Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,(.8-t)/.08)));g.translate(x+vx*t,y+vy*t+260*t*t);g.rotate(spin*t*(1-.45*t));g.scale(scale,scale);
        if(image!=null){int w=image.getWidth()/frames,h=image.getHeight();g.drawImage(image,-w/2,-h/2,w-w/2,h-h/2,frame*w,0,(frame+1)*w,h,null);}else{g.setColor(new Color(108,77,54));g.fillRect(-8,-5,16,10);}g.dispose();
    }
}

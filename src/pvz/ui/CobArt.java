package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.ActorGeometry;
import pvz.model.CobProjectile;

/** 预合成爆米花和炮弹朝向：重画时每个炮击特效只贴一张图。 */
final class CobArt {
    private static final int IMPACT_FRAMES=31, IMPACT_X=160, IMPACT_Y=105;
    private final BufferedImage[] impacts=new BufferedImage[IMPACT_FRAMES];
    private final BufferedImage[] balls=new BufferedImage[4];

    CobArt(BufferedImage popcorn,BufferedImage kernel){
        for(int i=0;i<impacts.length;i++){
            var image=new BufferedImage(320,215,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.translate(IMPACT_X,IMPACT_Y);particles(g,popcorn,i/60.0);g.dispose();
            impacts[i]=image;SpriteBlitter.register(image);
        }
        int w=(int)Math.round(ActorGeometry.cobWidth()),h=(int)Math.round(ActorGeometry.cobHeight());
        balls[0]=ball(kernel,w,h,ActorGeometry.cobAngle());balls[1]=ball(kernel,w,h,Math.PI/2);
        balls[2]=ball(kernel,124,54,-Math.PI/2);balls[3]=ball(kernel,124,54,Math.PI/2);
    }
    void impact(Graphics2D g,int x,int y,double age){
        if(age<=.5 && g.hitClip(x-IMPACT_X,y-IMPACT_Y,320,215)){
            SpriteBlitter.drawAt(g,impacts[(int)Math.round(age*60)],x-IMPACT_X,y-IMPACT_Y);
        }
    }
    void projectile(Graphics2D g,CobProjectile shot){
        if(!shot.isVisible()){return;}
        int x=(int)Math.round(shot.getX()),y=(int)Math.round(shot.getY());
        BufferedImage image=balls[(shot.usesLegacyGeometry()?2:0)+(shot.isRising()?0:1)];
        int w=image.getWidth(),h=image.getHeight();
        if(g.hitClip(x-w/2,y-h/2,w,h)){SpriteBlitter.drawAt(g,image,x-w/2,y-h/2);}
    }
    private static BufferedImage ball(BufferedImage source,int w,int h,double angle){
        int extent=2+(int)Math.ceil(Math.hypot(w,h));extent+=extent%2;
        BufferedImage image=new BufferedImage(extent,extent,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.translate(extent/2,extent/2);g.rotate(angle);
        if(source==null){g.setColor(new Color(250,206,55));g.fillOval(-w/2,-h/2,w,h);}
        else{g.drawImage(source,-w/2,-h/2,w,h,null);}
        g.dispose();SpriteBlitter.register(image);return image;
    }
    private static void particles(Graphics2D g,BufferedImage pieces,double t){
        double expansion=1-Math.exp(-t*5);
        for(int i=0;i<50;i++){
            double angle=i*2.399,range=8+(i%6)*7+(60+i%5*12)*expansion;
            int x=(int)Math.floor(Math.cos(angle)*range),y=(int)Math.floor(-12+Math.sin(angle)*range*.65-55*t+180*t*t);
            Graphics2D puff=(Graphics2D)g.create();puff.translate(x,y);puff.rotate(angle+t*(i%2==0?6:-6));
            if(pieces!=null){
                int sw=pieces.getWidth()/5,sh=pieces.getHeight(),frame=i%5,size=12+i%4*3;
                puff.drawImage(pieces,-size/2,-size/2,size/2,size/2,frame*sw,0,(frame+1)*sw,sh,null);
            }else{puff.setColor(new Color(255,239,179));puff.fillOval(-4,-4,8,8);}
            puff.dispose();
        }
    }
}

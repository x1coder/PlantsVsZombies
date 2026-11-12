package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.Imitater;

/** 原版默剧植物的待机、旋转和变身云；图集预载，战斗中不解码。 */
final class ImitaterArt {
    private Sprite idle,morph;
    private BufferedImage clouds;
    ImitaterArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try{
            idle=Sprite.loadAtlas(getClass().getResource("/graphics/Imitater/idle.png"),32,8,144,144);
            morph=Sprite.loadAtlas(getClass().getResource("/graphics/Imitater/explode.png"),32,8,144,144);
            clouds=javax.imageio.ImageIO.read(getClass().getResource("/graphics/Imitater/clouds.png"));
            // 原粒子纹理的黑底用于透明混合，不能当成有黑色背景的普通贴图直接盖上去。
            int w=clouds.getWidth(),h=clouds.getHeight();int[] pixels=clouds.getRGB(0,0,w,h,null,0,w);
            for(int i=0;i<pixels.length;i++){int p=pixels[i],brightness=((p>>16&255)+(p>>8&255)+(p&255))/3;int alpha=(p>>>24)*brightness/255;pixels[i]=alpha<<24|0xeeeae0;}
            clouds.setRGB(0,0,w,h,pixels,0,w);
        }catch(java.io.IOException|RuntimeException error){System.err.println("变身素材不可用："+error.getMessage());}
    }
    void draw(Graphics2D graphics,int x,int y,double age){
        Graphics2D g=(Graphics2D)graphics.create();
        boolean turning=age>=1.5;Sprite sprite=turning?morph:idle;
        if(sprite!=null){g.translate(x-72,y+35-128);sprite.drawPhase(g,turning?Math.min(.999999,(age-1.5)/(Imitater.TRANSFORM_SECONDS-1.5)):age/2.4,false);}
        else{
            g.setColor(new Color(211,211,204));g.fillOval(x-24,y-23,48,57);g.setColor(new Color(48,48,46));g.fillOval(x-27,y-25,52,16);g.fillOval(x-12,y-3,5,9);g.fillOval(x+7,y-3,5,9);
        }g.dispose();
        if(turning && age>2.6 && clouds!=null){
            double p=(age-2.6)/.6;Graphics2D mist=(Graphics2D)graphics.create();mist.setComposite(AlphaComposite.SrcOver.derive((float)(Math.sin(Math.min(1,p)*Math.PI)*.78)));
            for(int i=0;i<3;i++){double angle=i*2*Math.PI/3;int cx=x+(int)(Math.cos(angle)*p*21),cy=y+(int)(Math.sin(angle)*p*16);int size=24+(int)(p*22),sx=i%2*clouds.getWidth()/2;
                mist.drawImage(clouds,cx-size/2,cy-size/2,cx+size/2,cy+size/2,sx,0,sx+clouds.getWidth()/2,clouds.getHeight(),null);
            }mist.dispose();
        }
    }
}

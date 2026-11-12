package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.*;

/** 冰层分成脚后和脚前两部分，角色即使定格也能看清姿势。 */
final class IceShroomArt {
    private final GameAssets assets;

    IceShroomArt(GameAssets assets) { this.assets = assets; }

    void plant(Graphics2D graphics,int x,int y,double time,double fuse,boolean asleep) {
        Graphics2D g=(Graphics2D)graphics.create();
        double pulse=asleep?0:Math.max(0,(fuse-.7)/.3);
        g.translate(x,y+35);g.scale(1+.06*pulse,1+.12*pulse);g.translate(-x,-y-35);
        if(!assets.draw(asleep?GameAssets.Key.ICE_SHROOM_SLEEP:GameAssets.Key.ICE_SHROOM,g,x-42,y-39,84,76,time)){
            g.setColor(new Color(75,153,191));g.fillRoundRect(x-14,y+4,29,32,16,14);
            g.setColor(new Color(143,214,240));
            g.fillPolygon(new int[]{x-32,x-22,x-17,x-6,x+1,x+12,x+20,x+31,x+26,x-26},
                    new int[]{y-1,y-26,y-12,y-32,y-16,y-35,y-12,y-19,y+6,y+7},10);
            g.setColor(new Color(25,54,83));
            if(asleep){g.drawLine(x-10,y+13,x-3,y+13);g.drawLine(x+4,y+13,x+11,y+13);}
            else{g.fillOval(x-10,y+9,4,7);g.fillOval(x+5,y+9,4,7);}
        }
        g.dispose();
    }

    void trap(Graphics2D graphics,Zombie zombie,int rowCenter,boolean front) {
        int x=(int)Math.round(zombie.getX()),y=rowCenter+38;
        double scale=zombie instanceof GargantuarZombie?1.6:zombie instanceof ImpZombie?.7:1;
        int w=(int)Math.round(62*scale),h=(int)Math.round(35*scale);
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,zombie.getFreezeSeconds()/.22)));
        if(!assets.draw(front?GameAssets.Key.ICE_TRAP:GameAssets.Key.ICE_TRAP_BACK,g,x-w/2,y-h+7,w,h,0)){
            g.setColor(front?new Color(108,213,251,210):new Color(55,126,187,185));
            g.fillPolygon(new int[]{x-w/2,x-w/4,x,x+w/4,x+w/2,x+w/3,x-w/3},
                    new int[]{y,y-h*2/3,y-h/2,y-h,y-2,y+7,y+7},7);
        }
        g.dispose();
    }

    void burst(Graphics2D g,int x,int y,double progress) {
        double fade=1-progress;
        BufferedImage shards=assets.image(GameAssets.Key.ICE_TRAP_PARTICLES);
        g.setComposite(AlphaComposite.SrcOver.derive((float)fade));
        for(int i=0;i<16;i++){
            double angle=i*2.399963;
            int px=x+(int)(Math.cos(angle)*progress*(43+i*3));
            int py=y+(int)(Math.sin(angle)*progress*36-94*progress+75*progress*progress);
            int size=5+i%4*2,part=i%4;
            if(shards!=null){
                g.drawImage(shards,px,py,px+size,py+size,part*shards.getWidth()/4,0,(part+1)*shards.getWidth()/4,shards.getHeight(),null);
            }else{
                g.setColor(new Color(177,230,251));g.fillOval(px,py,size,size);
            }
        }
    }
}

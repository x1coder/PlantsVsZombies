package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.*;

/** 冰层分成脚后和脚前两部分，角色即使定格也能看清姿势。 */
final class IceShroomArt {
    private final GameAssets assets;

    IceShroomArt(GameAssets assets) { this.assets = assets; }

    static void flash(Graphics2D g,int width,int height,double age){
        if(age>=.3){return;}
        g.setColor(new Color(128,255,255,(int)(127*(1-age/.3))));
        g.fillRect(0,0,width,height);
    }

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

    void trap(Graphics2D graphics,Zombie zombie,int baseline,boolean front) {
        int x=(int)Math.round(zombie.getX()),y=baseline-2;
        double scale=zombie instanceof GargantuarZombie?1.6:zombie instanceof ImpZombie?.7:1;
        int w=(int)Math.round(62*scale),h=(int)Math.round(35*scale);
        Graphics2D g=(Graphics2D)graphics.create();
        var ice=assets.image(front?GameAssets.Key.ICE_TRAP:GameAssets.Key.ICE_TRAP_BACK);
        if(ice!=null){
            int width=(int)Math.round(ice.getWidth()*scale),height=(int)Math.round(ice.getHeight()*scale);
            g.drawImage(ice,x-width/2,y-h,width,height,null);
        }else{
            g.setColor(front?new Color(108,213,251,210):new Color(55,126,187,185));
            g.fillPolygon(new int[]{x-w/2,x-w/4,x,x+w/4,x+w/2,x+w/3,x-w/3},
                    new int[]{y,y-h*2/3,y-h/2,y-h,y-2,y+7,y+7},7);
        }
        g.dispose();
    }

    void burst(Graphics2D g,int x,int y,double progress) {
        snow(g,x,y,progress,40,200);
    }

    void snow(Graphics2D graphics,double x,double y,double progress,int flakes,int radius){
        if(progress>=1){return;}
        BufferedImage snow=assets.image(GameAssets.Key.SNOWFLAKES);
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(.85,(1-progress)*3)));
        for(int i=0;i<flakes;i++){
            double angle=i*2.399963;
            double range=radius*(.12+.88*((i*37%101)/100.0))+80*progress;
            int px=(int)(x+Math.cos(angle)*range),py=(int)(y+Math.sin(angle)*range+32*progress*progress);
            int size=(int)((7+i%6*2)*Math.min(1,(1-progress)*4)),part=i%3;
            if(snow!=null){
                int frame=snow.getWidth()/3;
                g.drawImage(snow,px-size/2,py-size/2,px+size/2,py+size/2,part*frame,0,(part+1)*frame,snow.getHeight(),null);
            }else{
                g.setColor(new Color(207,248,255));
                for(int spoke=0;spoke<3;spoke++){
                    double rotation=angle+progress*4+spoke*Math.PI/3;
                    int dx=(int)(Math.cos(rotation)*size*.5),dy=(int)(Math.sin(rotation)*size*.5);
                    g.drawLine(px-dx,py-dy,px+dx,py+dy);
                }
            }
        }
        g.dispose();
    }

    void release(Graphics2D graphics,int x,int y,double progress){
        Graphics2D g=(Graphics2D)graphics.create();
        BufferedImage shards=assets.image(GameAssets.Key.ICE_TRAP_PARTICLES);
        g.setComposite(AlphaComposite.SrcOver.derive((float)(1-progress)));
        for(int i=0;i<9;i++){
            int px=x+(int)((i-4)*(5+12*progress));
            int py=y+(int)(-13-(i%3+1)*25*progress+60*progress*progress);
            int size=5+2*(i%4);
            if(shards!=null){
                int span=shards.getWidth()/4,part=i%4;
                g.drawImage(shards,px,py,px+size,py+size,part*span,0,(part+1)*span,shards.getHeight(),null);
            }else{
                g.setColor(new Color(165,224,250));
                g.fillPolygon(new int[]{px,px+size,px+size/2},new int[]{py,py+size/2,py+size},3);
            }
        }
        g.dispose();
    }
}

package pvz.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import pvz.model.GameConfig;

/** 西瓜命中仍有十五块碎片。每个时刻的旋转和轨迹合成一次，所有命中复用。 */
final class MelonImpactArt {
    private static final int ORIGIN_X=104,ORIGIN_Y=100,HEIGHT=162;
    private static final int FRAME_COUNT=(int)Math.ceil(.55/GameConfig.TICK_SECONDS)+1;
    private static final Color RIND=new Color(55,145,40), FLESH=new Color(243,96,104);
    private final BufferedImage[] frames=new BufferedImage[FRAME_COUNT];

    MelonImpactArt(BufferedImage parts){
        for(int index=0;index<frames.length;index++){
            double age=index*GameConfig.TICK_SECONDS;
            BufferedImage image=new BufferedImage(2*ORIGIN_X,HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for(int i=0;i<15;i++){
                double t=age-i/200.0;
                if(t<0 || t>.5){continue;}
                double angle=i*2.399;
                double range=8+(55+(i%4)*12)*(1-Math.exp(-t*3));
                Graphics2D shard=(Graphics2D)g.create();
                shard.translate(ORIGIN_X+Math.cos(angle)*range,ORIGIN_Y-48+Math.sin(angle)*range*.65+110*t*t);
                shard.rotate(i*.7+(i%2==0?1:-1)*t*9);
                if(parts!=null){
                    int w=parts.getWidth()/9,h=parts.getHeight(),frame=i%9;
                    shard.drawImage(parts,-w/2,-h/2,w-w/2,h-h/2,frame*w,0,(frame+1)*w,h,null);
                }else{
                    shard.setColor(i%2==0?RIND:FLESH);
                    shard.fillArc(-8,-6,17,14,i*41,90);
                }
                shard.dispose();
            }
            g.dispose();
            SpriteBlitter.register(image);
            frames[index]=image;
        }
    }

    void draw(Graphics2D g,int x,int y,double age){
        int index=(int)Math.round(age/GameConfig.TICK_SECONDS);
        if(index>=0 && index<frames.length){
            SpriteBlitter.drawAt(g,frames[index],x-ORIGIN_X,y-ORIGIN_Y);
        }
    }
}

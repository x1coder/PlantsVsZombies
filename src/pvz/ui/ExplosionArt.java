package pvz.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/** 参考原版Powie的大小烟团、摩擦减速和短暂文字；全部按效果年龄计算，暂停不闪烁。 */
final class ExplosionArt {
    private final BufferedImage[] clouds = new BufferedImage[3];
    private final BufferedImage word;
    ExplosionArt(GameAssets assets) {
        BufferedImage image = assets.image(GameAssets.Key.EXPLOSION_CLOUD);
        word = assets.trimmedImage(GameAssets.Key.EXPLOSION_WORD);
        if (image != null) {
            for (int shade = 0; shade < clouds.length; shade++) {
                BufferedImage cloud = new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_ARGB);
                int green = new int[]{160,205,235}[shade];
                for (int y=0;y<image.getHeight();y++) { for (int x=0;x<image.getWidth();x++) {
                    int p=image.getRGB(x,y), r=p>>16&255, gg=p>>8&255, b=p&255;
                    cloud.setRGB(x,y,(p&0xff000000)|(r<<16)|((gg*green/255)<<8)|(b*22/255));
                } }
                clouds[shade]=cloud;
            }
        }
    }
    void draw(Graphics2D graphics, int x, int y, double age) {
        Graphics2D g=(Graphics2D)graphics.create();
        // 两组各14个烟团，以150个/秒发射。取消大白圆和整齐的圆环，保留原烟团的轮廓。
        java.util.Random random=new java.util.Random(19890505);
        for (int i=0;i<28;i++) {
            boolean big=i>=14;double delay=(i%14)/150.0;
            double angle=random.nextDouble()*Math.PI*2, radius=10+random.nextDouble()*40;
            double speed=(big?500:2000)+random.nextDouble()*(big?700:500);
            double life=.4+random.nextDouble()*.2, initialSize=big?96+random.nextDouble()*32:40;
            double spin=random.nextDouble()*Math.PI*2, angular=(random.nextDouble()*400-200)*Math.PI/180;
            double t=age-delay;if(t<0 || t>=life) {continue;}double p=t/life;
            double friction=big?18:35, reach=radius+speed/friction*(1-Math.exp(-t*friction));
            double px=x+Math.cos(angle)*reach, py=y+Math.sin(angle)*reach*.82-t*12;
            double size=initialSize*Math.max(0,1-Math.max(0,p-.38)/.62);
            float opacity=(float)Math.min(1,(1-p)/.3);g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,opacity));
            BufferedImage cloud=clouds[i%3];
            if(cloud!=null) {
                AffineTransform pose=new AffineTransform();pose.translate(px,py);pose.rotate(spin+angular*t);
                pose.scale(size/cloud.getWidth(),size/cloud.getHeight());pose.translate(-cloud.getWidth()/2.0,-cloud.getHeight()/2.0);
                g.drawImage(cloud,pose,null);
            } else { g.setColor(i%2==0?new Color(255,214,35):new Color(255,155,25));g.fillOval((int)(px-size/2),(int)(py-size/2),(int)size,(int)size); }
        }
        if(age<.5) {
            float alpha=(float)Math.min(1,(.5-age)/.1);g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,alpha));
            int w=165;
            int h=word==null?55:(int)Math.round(w*word.getHeight()/(double)word.getWidth());
            if(word!=null) { g.drawImage(word,x-w/2,y-h/2,w,h,null); }
            else { g.setFont(new Font("Microsoft YaHei",Font.BOLD,38));g.setColor(Color.BLACK);g.drawString("嘭！",x-36,y+13); }
        }
        g.dispose();
    }
}

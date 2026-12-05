package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import pvz.model.StormWeather;

/** 原雨线贴图双层滚动，黑幕不影响卡槽和菜单；绘制不创建整屏临时图片。 */
final class StormArt {
    private final BufferedImage rain;
    private static final Color[] BLACK=new Color[256],WHITE=new Color[256];
    static{for(int i=0;i<256;i++){BLACK[i]=new Color(0,0,0,i);WHITE[i]=new Color(255,255,255,i);}}
    StormArt(GameAssets assets){rain=assets.image(GameAssets.Key.STORM_RAIN);}
    void draw(Graphics2D graphics,StormWeather weather){
        Graphics2D g=(Graphics2D)graphics.create();
        double t=weather.elapsed();
        if(rain!=null){layer(g,t,100,1,.2,.35f);layer(g,t,150,1.61,.33,.65f);}
        g.setColor(BLACK[weather.darkness()]);g.fillRect(0,0,GamePanel.WIDTH,GamePanel.HEIGHT);
        int white=weather.whiteness();if(white>0){g.setColor(WHITE[white]);g.fillRect(0,0,GamePanel.WIDTH,GamePanel.HEIGHT);}
        g.dispose();
    }
    private void layer(Graphics2D g,double t,int size,double horizontal,double vertical,float alpha){
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        int dx=-(int)(t/horizontal*size)%size,dy=(int)(t/vertical*size)%size-size;
        for(int y=dy;y<GamePanel.HEIGHT;y+=size){for(int x=dx;x<GamePanel.WIDTH;x+=size){g.drawImage(rain,x,y,size,size,null);}}
        g.setComposite(AlphaComposite.SrcOver);
    }
}

package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Properties;

/** 所有地图共用原花盆骨骼帧；不再把盆口当作完整花盆绘制。 */
final class FlowerPotArt {
    private final Sprite idle=loadIdle();
    private final BufferedImage top=ColumnArt.load("Pot_top.png"),bottom=ColumnArt.load("Pot_bottom.png");
    private final BufferedImage stem=ColumnArt.load("Pot_stem.png"),leaf1=ColumnArt.load("Pot_leaf1.png"),leaf2=ColumnArt.load("Pot_leaf2.png");
    private static final BufferedImage SHADOW=shadow();
    void draw(Graphics2D g,int x,int base,boolean empty,double frame){
        SpriteBlitter.drawAt(g,SHADOW,x-29,base-9);
        if(idle!=null){idle.drawIndexAt(g,Math.floorMod((int)frame,idle.frameCount()),x-48,base-80);return;}
        if(top!=null){
            if(bottom!=null){drawPart(g,bottom,x-26,base-14,54,15);}
            drawPart(g,top,x-34,base-56,68,53);
        }else{
            g.setColor(new Color(168,81,37));g.fillRoundRect(x-30,base-40,60,40,26,26);g.setColor(new Color(222,126,51));g.fillOval(x-34,base-53,68,36);g.setColor(new Color(102,54,29));g.fillOval(x-27,base-47,54,24);
        }
        if(empty && stem!=null){int sway=(int)Math.round(2*Math.sin(frame*.19));drawPart(g,stem,x-22,base-58,stem.getWidth(),stem.getHeight());if(leaf1!=null){drawPart(g,leaf1,x-31+sway,base-64,leaf1.getWidth(),leaf1.getHeight());}if(leaf2!=null){drawPart(g,leaf2,x-12+sway,base-66,leaf2.getWidth(),leaf2.getHeight());}}
    }
    private static void drawPart(Graphics2D g,BufferedImage image,int x,int y,int w,int h){BufferedImage colored=SpriteBlitter.plantColor(g,image);g.drawImage(colored,x,y,w,h,null);}
    private static Sprite loadIdle(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try(var input=FlowerPotArt.class.getResourceAsStream("/graphics/Column/pot.properties")){
            var url=FlowerPotArt.class.getResource("/graphics/Column/pot-idle.png");if(input==null || url==null){return null;}var data=new Properties();data.load(input);return Sprite.loadAtlas(url,Integer.parseInt(data.getProperty("pot-idle.frames")),8,96,96);
        }catch(java.io.IOException|NumberFormatException e){return null;}
    }
    private static BufferedImage shadow(){BufferedImage image=new BufferedImage(59,15,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();ColumnArt.quality(g);g.setColor(new Color(46,19,14,85));g.fillOval(0,0,59,15);g.dispose();return image;}
}

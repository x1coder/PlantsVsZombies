package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import pvz.model.BowlingModel;

/** 小游戏共用初代金杯。资源缺失时用 Java2D 绘制。 */
final class BowlingRewardArt {
    static final int CUP_WIDTH=166,CUP_HEIGHT=136;
    private static final int COIN_FRAMES=16, COIN_SIZE=34;
    private static final Color INK=new Color(65,38,19), LIGHT=new Color(255,239,163),
            GOLD=new Color(237,170,45), AMBER=new Color(166,90,26);
    private static final Color[] METAL={AMBER,new Color(252,208,87),LIGHT,GOLD,new Color(154,77,23)};
    private static final float[] METAL_STOPS={0f,.20f,.37f,.68f,1f};
    private final BufferedImage cup=loadCup();
    private final BufferedImage[] goldCoins=makeCoins(true),silverCoins=makeCoins(false);

    void trophy(Graphics2D g,int x,int y,int width,int height,boolean hover){
        Graphics2D painting=(Graphics2D)g.create();
        quality(painting);painting.translate(x,y);painting.scale(width/(double)CUP_WIDTH,height/(double)CUP_HEIGHT);
        painting.setColor(new Color(32,19,15,76));painting.fillOval(49,127,68,10);
        painting.drawImage(cup,0,0,null);
        if(hover){sparkle(painting,41,18,8);sparkle(painting,123,37,7);}
        painting.dispose();
    }

    void coin(Graphics2D g,BowlingModel.Coin coin){
        coin(g,coin.x(),coin.y(),coin.gold(),coin.age());
    }
    void coin(Graphics2D g,double coinX,double coinY,boolean gold,double age){
        int frame=Math.floorMod((int)(age*24+coinX*.052),COIN_FRAMES);
        int x=(int)Math.round(coinX),y=(int)Math.round(coinY);
        g.setColor(new Color(22,39,17,90));
        g.fillOval(x-9,y+12,18,5);
        g.drawImage((gold?goldCoins:silverCoins)[frame],x-COIN_SIZE/2,y-COIN_SIZE/2,null);
    }

    private static BufferedImage loadCup(){
        BufferedImage original=BowlingArt.image("trophy-hi-res.png");
        if(original!=null){return original;}
        BufferedImage image=new BufferedImage(CUP_WIDTH,CUP_HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();quality(g);
        g.translate(5,-1);
        Path2D handle=new Path2D.Double();
        handle.moveTo(45,35);handle.curveTo(30,36,16,27,11,38);
        handle.curveTo(5,56,24,79,53,80);handle.lineTo(52,68);
        handle.curveTo(38,66,26,60,24,49);handle.curveTo(23,43,35,47,45,47);
        handle.closePath();
        metal(g,handle,11,32,53,80);
        metal(g,new AffineTransform(-1,0,0,1,156,0).createTransformedShape(handle),103,38,145,79);

        Path2D stem=new Path2D.Double();
        stem.moveTo(64,81);stem.curveTo(72,100,69,109,61,116);
        stem.lineTo(54,122);stem.lineTo(102,122);stem.lineTo(95,116);
        stem.curveTo(87,110,84,98,92,81);stem.closePath();
        metal(g,stem,54,95,103,113);
        metal(g,new Ellipse2D.Double(43,112,70,19),43,114,113,129);

        Path2D bowl=new Path2D.Double();
        bowl.moveTo(36,27);bowl.curveTo(33,61,46,84,67,94);
        bowl.quadTo(78,100,89,94);bowl.curveTo(110,84,123,61,120,27);bowl.closePath();
        metal(g,bowl,33,48,122,60);
        g.setColor(new Color(255,246,187,185));g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.drawArc(42,29,61,52,174,76);
        metal(g,new Ellipse2D.Double(34,17,88,23),35,18,119,40);
        g.setColor(new Color(130,72,25));g.fillOval(41,22,74,12);
        g.setColor(new Color(234,161,45));g.fillOval(45,25,66,8);

        Path2D base=new Path2D.Double();
        base.moveTo(57,118);base.lineTo(99,118);base.lineTo(104,132);base.lineTo(52,132);base.closePath();
        metal(g,base,54,118,99,132);
        g.dispose();return image;
    }

    private static BufferedImage[] makeCoins(boolean gold){
        Color dark=gold?new Color(117,63,16):new Color(63,76,83);
        Color rim=gold?new Color(233,156,32):new Color(135,157,169);
        Color light=gold?new Color(255,245,171):new Color(240,251,251);
        Color face=gold?new Color(245,191,58):new Color(188,211,220);
        BufferedImage[] result=new BufferedImage[COIN_FRAMES];
        for(int i=0;i<result.length;i++){
            BufferedImage image=new BufferedImage(COIN_SIZE,COIN_SIZE,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();quality(g);
            double turn=Math.cos(i*Math.PI/COIN_FRAMES);
            g.translate(COIN_SIZE/2.0,COIN_SIZE/2.0);
            g.scale(.19+.81*Math.abs(turn),1);
            g.setColor(dark);g.fillOval(-15,-15,30,30);
            g.setPaint(new LinearGradientPaint(-10,-13,11,13,new float[]{0f,.25f,.61f,1f},
                    new Color[]{light,rim,light,dark}));
            g.fillOval(-13,-14,26,27);
            g.setColor(dark);g.fillOval(-10,-11,20,21);
            g.setPaint(new LinearGradientPaint(0,-9,1,9,new float[]{0f,1f},new Color[]{light,face}));
            g.fillOval(-9,-10,18,19);
            g.setColor(light);g.drawArc(-13,-13,26,26,80,93);
            g.setFont(new Font("Serif",Font.BOLD,17));
            g.drawString("$",-4,6);
            g.setColor(dark);g.drawString("$",-5,5);
            g.dispose();result[i]=image;
        }
        return result;
    }

    private static void metal(Graphics2D g,Shape shape,int x1,int y1,int x2,int y2){
        g.setPaint(new LinearGradientPaint(x1,y1,x2,y2,METAL_STOPS,METAL));g.fill(shape);
        g.setColor(INK);g.setStroke(new BasicStroke(2.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(shape);
    }

    private static void sparkle(Graphics2D g,int x,int y,int r){
        Path2D cross=new Path2D.Double();
        cross.moveTo(x,y-r);cross.quadTo(x+2,y-2,x+r,y);cross.quadTo(x+2,y+2,x,y+r);
        cross.quadTo(x-2,y+2,x-r,y);cross.quadTo(x-2,y-2,x,y-r);cross.closePath();
        g.setColor(new Color(255,249,203));g.fill(cross);
    }

    private static void quality(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}

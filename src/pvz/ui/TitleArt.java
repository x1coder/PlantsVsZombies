package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/** 开场专用的少量素材先于战斗素材读取。素材缺失时使用 JDK 绘图。 */
final class TitleArt {
    private final BufferedImage background=image("background.png");
    private final BufferedImage logo=image("logo.png");
    private final BufferedImage dirt=image("LoadBar_dirt.png");
    private final BufferedImage grass=image("LoadBar_grass.png");
    private final BufferedImage roll=image("SodRollCap.png");
    private final Sprite sprout=animation("sprout");
    private final Sprite zombie=animation("zombie");
    private final BufferedImage landscape=background==null?drawLandscape():background;

    void drawBackground(Graphics2D g){g.drawImage(landscape,0,0,800,600,null);}

    void drawLogo(Graphics2D g,int y){
        if(logo!=null){
            g.drawImage(logo,50,y,null);
            return;
        }
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,82));
        String label="植物大战僵尸";
        int x=(800-g.getFontMetrics().stringWidth(label))/2;
        var glyphs=g.getFont().createGlyphVector(g.getFontRenderContext(),label);
        var outline=glyphs.getOutline(x,y+98);
        g.setStroke(new BasicStroke(9,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(32,35,22));
        g.draw(outline);
        g.setPaint(new GradientPaint(0,y+25,new Color(232,252,155),0,y+101,new Color(95,148,45)));
        g.fill(outline);
    }

    void drawBar(Graphics2D g,int x,int y,int width,int full){
        if(dirt!=null){g.drawImage(dirt,x,y+18,null);}
        else{
            g.setPaint(new GradientPaint(x,y+18,new Color(143,95,45),x,y+71,new Color(71,43,27)));
            g.fillRoundRect(x,y+18,321,53,24,24);
            g.setColor(new Color(49,36,24));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(x,y+18,321,53,24,24);
        }
        Graphics2D strip=(Graphics2D)g.create();
        strip.clipRect(x,y,width,33);
        if(grass!=null){strip.drawImage(grass,x,y,null);}
        else{
            strip.setPaint(new GradientPaint(x,y,new Color(152,196,47),x,y+29,new Color(55,98,30)));
            strip.fillRoundRect(x,y,314,30,14,14);
            strip.setColor(new Color(90,124,25));
            for(int i=6;i<314;i+=11){strip.drawLine(x+i,y+11,x+i+4,y+23);}
        }
        strip.dispose();
        if(width<full){
            double edge=width*.94, scale=1-width/(2.0*full);
            Graphics2D spool=(Graphics2D)g.create();
            spool.translate(x+11+edge,y+32-35*scale);
            spool.rotate(-edge*Math.PI/90);
            spool.scale(scale,scale);
            if(roll!=null){spool.drawImage(roll,-roll.getWidth()/2,-roll.getHeight()/2,null);}
            else{
                spool.setColor(new Color(76,124,36));
                spool.fillOval(-27,-27,54,54);
                spool.setColor(new Color(143,186,60));
                spool.fillOval(-20,-20,40,40);
                spool.setColor(new Color(83,106,35));
                spool.drawArc(-15,-14,30,28,5,310);
            }
            spool.dispose();
        }
    }

    void drawEmergence(Graphics2D g,boolean head,double phase){
        Sprite motion=head?zombie:sprout;
        if(motion!=null){
            g.translate(-60,-48);
            motion.drawPhase(g,Math.min(.999999,phase),false);
            return;
        }
        g.clipRect(-35,-50,75,74);
        g.translate(0,30*(1-phase));
        if(head){zombieHead(g,22,7,.38);}
        else{
            g.setColor(new Color(61,127,24));
            g.fillOval(5,4,6,24);
            g.fillOval(7,13,14,6);
            g.setColor(new Color(238,201,53));
            g.fillOval(0,0,16,15);
            g.setColor(new Color(170,102,34));
            g.fillOval(5,4,6,6);
        }
    }

    private static BufferedImage drawLandscape(){
        BufferedImage image=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(110,40,new Color(32,87,136),590,386,new Color(249,179,110)));
        g.fillRect(0,0,800,600);
        g.setColor(new Color(255,223,152));
        g.fillOval(513,153,96,96);
        g.setColor(new Color(67,113,81));
        g.fillOval(-180,260,750,290);
        g.setColor(new Color(86,114,79));
        g.fillOval(292,264,700,244);
        g.setPaint(new GradientPaint(0,326,new Color(80,125,55),0,600,new Color(30,59,36)));
        g.fillRect(0,342,800,258);
        g.setPaint(new GradientPaint(0,340,new Color(179,151,94),0,600,new Color(102,81,63)));
        g.fillPolygon(new int[]{394,462,661,129},new int[]{340,340,600,600},4);
        g.setColor(new Color(192,183,137));
        g.fillRect(0,318,800,18);
        for(int x=16;x<800;x+=47){
            g.fillRoundRect(x,300,15,47,5,5);
        }
        plant(g,105,430,1.02,true);
        plant(g,216,467,1.15,false);
        plant(g,72,519,1.36,false);
        zombie(g,679,424,.84);
        zombie(g,573,467,1);
        zombie(g,733,514,1.25);
        g.dispose();
        return image;
    }

    private static void plant(Graphics2D g,int x,int y,double scale,boolean flower){
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(x,y);
        actor.scale(scale,scale);
        actor.setColor(new Color(35,67,34));
        actor.fillOval(-47,-7,94,16);
        actor.setColor(new Color(78,152,43));
        actor.setStroke(new BasicStroke(15,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        actor.drawLine(-2,-5,-9,-60);
        actor.fillOval(-39,-25,36,20);
        actor.fillOval(0,-19,34,19);
        if(flower){
            actor.setColor(new Color(247,187,48));
            for(int i=0;i<10;i++){
                double a=i*Math.PI/5;
                actor.fillOval(-21+(int)Math.round(Math.cos(a)*30),-73+(int)Math.round(Math.sin(a)*30),23,22);
            }
            actor.setColor(new Color(167,96,41));
            actor.fillOval(-37,-95,57,54);
        }else{
            actor.setColor(new Color(123,190,57));
            actor.fillOval(-34,-105,65,61);
            actor.fillRoundRect(4,-94,47,30,14,14);
            actor.setColor(new Color(47,86,30));
            actor.fillOval(36,-92,16,26);
        }
        actor.setColor(new Color(34,38,20));
        actor.fillOval(-9,-81,7,12);
        actor.fillOval(3,-81,7,12);
        actor.dispose();
    }

    private static void zombie(Graphics2D g,int x,int y,double scale){
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(x,y);
        actor.scale(scale,scale);
        actor.setColor(new Color(58,55,57));
        actor.fillOval(-38,-7,76,15);
        actor.setColor(new Color(49,62,74));
        actor.fillRoundRect(-17,-62,17,62,8,8);
        actor.fillRoundRect(12,-57,16,57,8,8);
        actor.setColor(new Color(99,65,51));
        actor.fillRoundRect(-19,-108,50,60,12,12);
        actor.setColor(new Color(152,135,104));
        actor.fillPolygon(new int[]{-5,13,2},new int[]{-103,-99,-58},3);
        actor.setColor(new Color(133,62,43));
        actor.fillRect(0,-98,7,27);
        actor.setColor(new Color(132,150,101));
        actor.fillRoundRect(-62,-90,58,14,10,10);
        zombieHead(actor,0,-129,.73);
        actor.dispose();
    }

    private static void zombieHead(Graphics2D g,int x,int y,double scale){
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(x,y);
        actor.scale(scale,scale);
        actor.setColor(new Color(66,82,56));
        actor.fillRoundRect(-39,-41,79,87,38,38);
        actor.setColor(new Color(143,161,114));
        actor.fillRoundRect(-37,-38,72,74,34,34);
        actor.setColor(new Color(246,239,194));
        actor.fillOval(-33,-21,24,26);
        actor.fillOval(-4,-20,22,23);
        actor.setColor(new Color(34,38,28));
        actor.fillOval(-29,-12,8,9);
        actor.fillOval(1,-11,7,8);
        actor.fillRoundRect(-29,11,43,22,10,10);
        actor.setColor(new Color(228,215,164));
        actor.fillRect(-24,12,10,9);
        actor.fillRect(-8,12,9,8);
        actor.dispose();
    }

    private static URL resource(String name){
        return Boolean.getBoolean("pvz.assets.disabled")?null:TitleArt.class.getResource("/graphics/Title/"+name);
    }
    private static BufferedImage image(String name){
        URL url=resource(name);
        if(url==null){return null;}
        try{return Sprite.readImage(url);}
        catch(IOException | RuntimeException error){return null;}
    }
    private static Sprite animation(String name){
        URL url=resource(name+".png");
        if(url==null){return null;}
        try{return Sprite.loadAtlas(url,18,6,120,104);}
        catch(IOException | RuntimeException error){return null;}
    }
}

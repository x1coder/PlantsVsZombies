package pvz.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import pvz.model.PlantType;
import pvz.model.SnorkelZombie;

/** 生存新增角色的绘制共用于实战、选卡和图鉴。 */
final class SurvivalCharacterArt {
    private SurvivalCharacterArt(){ }

    static boolean plant(Graphics2D graphics,PlantType type,int x,int y,double time,double condition){
        if(type!=PlantType.GARLIC && type!=PlantType.SPIKEWEED && type!=PlantType.TWIN_SUNFLOWER){return false;}
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(x,y);
        g.setColor(new Color(19,35,14,54));
        g.fillOval(-31,29,62,9);
        switch(type){
            case GARLIC -> garlic(g,time,condition);
            case SPIKEWEED -> spikes(g);
            case TWIN_SUNFLOWER -> twins(g,time,condition);
            default -> throw new AssertionError(type);
        }
        g.dispose();
        return true;
    }

    private static void garlic(Graphics2D g,double time,double health){
        g.rotate(Math.sin(time*2)*.035,0,31);
        Path2D bulb=new Path2D.Double();
        bulb.moveTo(-9,-28);bulb.quadTo(-8,-16,-22,-8);bulb.curveTo(-47,14,-26,37,-9,33);
        bulb.quadTo(2,39,14,32);bulb.curveTo(40,37,44,8,21,-7);bulb.quadTo(9,-17,11,-29);
        bulb.quadTo(0,-33,-9,-28);bulb.closePath();
        g.setPaint(new GradientPaint(-18,-21,skin(g,252,236,203),24,34,skin(g,165,141,134)));
        g.fill(bulb);
        g.setColor(new Color(82,66,63));
        g.setStroke(new BasicStroke(2));
        g.draw(bulb);
        g.setColor(skin(g,199,175,158));
        g.drawArc(-22,-10,43,43,113,142);g.drawArc(-12,-10,39,43,-72,138);
        g.setColor(new Color(65,46,49));
        g.fillOval(-17,5,5,8);g.fillOval(-3,3,5,8);g.drawArc(-12,13,16,12,25,125);
        if(health<.67){g.drawLine(25,16,16,21);g.drawLine(16,21,22,25);}
        if(health<.34){g.drawLine(-27,18,-23,25);g.drawLine(13,-8,10,0);}
        g.setColor(skin(g,133,149,85));
        g.fillArc(-7,-36,23,17,20,147);
    }

    private static void spikes(Graphics2D g){
        g.setPaint(new GradientPaint(0,17,skin(g,119,103,52),0,36,skin(g,58,74,39)));
        g.fillOval(-38,20,76,17);
        Color tipColor=skin(g,211,198,128),edge=skin(g,86,74,44);
        for(int i=0;i<7;i++){
            int x=-32+i*10, tip=11+(i*13%16);
            Path2D thorn=new Path2D.Double();
            thorn.moveTo(x-6,32);thorn.quadTo(x-2,25,x+3,tip);thorn.quadTo(x+6,26,x+8,34);
            thorn.closePath();
            g.setColor(tipColor);g.fill(thorn);
            g.setColor(edge);g.draw(thorn);
        }
    }

    private static Color skin(Graphics2D g,int r,int green,int b){
        Object copy=g.getRenderingHint(SpriteBlitter.IMITATED);
        if(copy instanceof PlantType || Boolean.TRUE.equals(copy)){
            int pale=Math.min(250,62+(r+green*2+b)/4);
            return new Color(pale,pale,pale);
        }
        return new Color(r,green,b);
    }

    private static void twins(Graphics2D g,double time,double glow){
        double swing=2.7*Math.sin(time*2.4);
        g.setColor(new Color(58,111,37));
        g.setStroke(new BasicStroke(5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.drawLine(-6,31,(int)(-19+swing),-4);
        g.drawLine(6,31,(int)(21+swing),-15);
        g.fillOval(-30,22,32,11);g.fillOval(2,21,33,12);
        g.fillOval(-15,28,33,10);
        flower(g,(int)(-19+swing),-11,15,glow);
        flower(g,(int)(21+swing),-20,19,glow);
    }

    private static void flower(Graphics2D g,int x,int y,int r,double glow){
        for(int i=0;i<11;i++){
            double a=i*Math.PI*2/11;
            int dx=(int)(r*Math.cos(a)),dy=(int)(r*Math.sin(a));
            g.setColor(new Color(145,91,29));g.fillOval(x+dx-6,y+dy-6,12,12);
            g.setColor(new Color(231+(int)(24*glow),177+(int)(61*glow),55));
            g.fillOval(x+dx-5,y+dy-5,10,10);
        }
        g.setColor(new Color(166,107,46));g.fillOval(x-r,y-r,r*2,r*2);
        g.setColor(new Color(232,166+(int)(38*glow),78));g.fillOval(x-r+2,y-r+2,r*2-4,r*2-4);
        g.setColor(new Color(63,47,33));g.fillOval(x-8,y-4,4,6);g.fillOval(x+4,y-4,4,6);
        g.drawArc(x-5,y,10,8,190,160);
    }

    static void snorkel(Graphics2D graphics,SnorkelZombie zombie,int baseline,boolean swimming,double time){
        boolean submerged=swimming && zombie.isSubmerged();
        double lift=swimming?Math.max(zombie.getSurfaceProgress(),1-zombie.getWaterDepth(true)):1;
        diver(graphics,(int)zombie.getX(),baseline,swimming,submerged,lift,time,zombie.isEating(),zombie.isArmLost());
    }

    static void diver(Graphics2D graphics,int x,int baseline,boolean water,boolean submerged,double lift,
                      double time,boolean eating,boolean armLost){
        Graphics2D g=(Graphics2D)graphics.create();
        int bob=water?(int)Math.round(2*Math.sin(x*.12+time*4)):0;
        g.translate(x,baseline+bob);
        g.setStroke(new BasicStroke(2.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        if(water){
            g.setColor(new Color(132,209,217,125));g.drawOval(-42,-11,76,14);
            g.setColor(new Color(96,192,214,65));g.drawOval(-34,-7,62,11);
            g.clipRect(-64,-125,128,126);
        }
        int offset=water?(int)(78-55*lift):0;
        g.translate(0,offset);
        if(!submerged || lift>.35){
            int stride=water?0:(int)(9*Math.sin(time*9+x*.09));
            g.setColor(new Color(39,55,64));
            g.fillRoundRect(-16,-48,29,35,13,13);
            g.drawLine(-10,-24,-19+stride,-5);g.drawLine(6,-23,11-stride,-2);
            if(!armLost){
                g.setColor(new Color(108,136,75));
                g.drawLine(-10,-46,eating?-33:-20,-35);g.drawLine(-20,-35,-25,-30);
            }
            g.setColor(new Color(191,108,47));g.fillOval(-33+stride,-7,28,8);g.fillOval(1-stride,-5,21,8);
            g.setColor(new Color(107,137,78));g.fillOval(-37,-78,42,eating?37:34);
            g.setColor(new Color(45,68,45));g.drawOval(-37,-78,42,eating?37:34);
            g.setColor(new Color(50,61,46));g.fillOval(-36,-57,16,9+(eating?5:0));
            g.setColor(new Color(215,176,69));g.fillRoundRect(-36,-75,35,16,6,6);
            g.setColor(new Color(105,167,176));g.fillRoundRect(-33,-72,14,11,3,3);g.fillRoundRect(-17,-72,13,11,3,3);
        }
        g.setStroke(new BasicStroke(5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(53,55,59));
        g.drawLine(1,-54,12,-56);g.drawLine(12,-56,12,-82);g.drawLine(12,-82,21,-84);
        g.setColor(new Color(207,124,58));g.drawLine(15,-83,23,-85);
        g.dispose();
    }
}

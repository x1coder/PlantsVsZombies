package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntToDoubleFunction;
import pvz.model.PlantPlacement;

/** 火爆辣椒原骨骼与单列火焰，共用场地的原坐标换算。 */
final class JalapenoArt {
    private JalapenoArt() { }

    static void plant(GameAssets assets, Graphics2D g, int x, int y, double time, double fuse) {
        int frame = fuse > 0 ? Math.min(12,(int)(fuse*13)) : (int)(time*12)%7;
        GameAssets.Key key = fuse > 0 ? GameAssets.Key.JALAPENO_FUSE : GameAssets.Key.JALAPENO_IDLE;
        if(assets.drawRegion(key,g,x-36,y-31,101,104,frame*112,0,112,116)){return;}
        int width=33+(int)(15*fuse), top=y-34;
        g.setColor(new Color(56,105,38));
        g.fillOval(x-9,top-4,23,13);
        g.setColor(new Color(144,28,21));
        g.fillRoundRect(x-width/2,top,width,55,20,20);
        g.fillArc(x-7,y,width,32,180,180);
        g.setColor(new Color(224,56,34));
        g.fillRoundRect(x-width/2+4,top+4,width-8,45,16,16);
        g.setColor(new Color(254,235,198));
        g.fillOval(x-13,top+12,10,10);
        g.fillOval(x+3,top+13,8,9);
        g.setColor(new Color(67,24,20));
        g.fillOval(x-10,top+15,5,5);
        g.fillOval(x+4,top+16,5,5);
        g.fillRoundRect(x-7,top+28,16,8,4,4);
    }

    static void fire(GameAssets assets, Graphics2D graphics, int row, double age, boolean pool) {
        double floor = PlantPlacement.projectRowY(pool,row,87);
        fire(assets,graphics,age,i->PlantPlacement.projectX(pool,0,-30+750.0*i/11),x->floor);
    }

    static void fireOnRoof(GameAssets assets,Graphics2D graphics,int row,double age){
        fire(assets,graphics,age,i->10+750.0*i/11,x->PlantPlacement.roofGroundY(row,x));
    }

    static void ballBurst(GameAssets assets,Graphics2D g,double x,double y,double age){
        for(int i=0;i<6;i++){
            double angle=i*Math.PI/3;
            int px=(int)(x+60*Math.cos(angle))-43,py=(int)(y+60*Math.sin(angle))-71;
            int frame=2+(int)(age*(20+i%3*2));
            if(frame>=12){continue;}
            if(!assets.drawRegion(GameAssets.Key.JALAPENO_FLAMES,g,px,py,86,113,frame*104,0,104,152)){
                g.setColor(new Color(255,123,26,(int)(190*(1-age/.5))));
                g.fillPolygon(new int[]{px+13,px+43,px+69},new int[]{py+87,py+17,py+87},3);
            }
        }
    }

    private static void fire(GameAssets assets,Graphics2D graphics,double age,IntToDoubleFunction xAt,DoubleUnaryOperator groundY){
        for(int i=0;i<12;i++){
            double endAt=.5+.5*i/11;
            double ending=age-endAt;
            int frame=ending<0?(int)(age*(9+(i*7%8)))%3:3+(int)(ending*15);
            if(frame>=12){continue;}
            double x=xAt.applyAsDouble(i);
            Graphics2D g=(Graphics2D)graphics.create();
            g.translate(x,groundY.applyAsDouble(x));
            g.scale((i%3==0?-1:1)*(.9+.04*(i%5)),1);
            if(!assets.drawRegion(GameAssets.Key.JALAPENO_FLAMES,g,-50,-125,100,130,frame*104,0,104,152)){
                g.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,1-Math.max(0,ending)*1.6)));
                int tip=30+frame*4+(i%3)*8;
                g.setColor(new Color(239,99,18,225));
                g.fillPolygon(new int[]{-49,-32,-14,-6,14,28,48},new int[]{3,-tip+8,-6,-tip,-7,-tip+17,3},7);
                g.setColor(new Color(255,225,116,220));
                g.fillOval(-37,-15,74,20);
            }
            g.dispose();
        }
    }
}

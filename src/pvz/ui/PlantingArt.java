package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import pvz.model.*;

/** 原Planting/PlantingPool粒子：只发8颗土屑或16滴水，不缩放整株植物或制造格子光圈。 */
final class PlantingArt {
    private final BufferedImage[] dirt,water;
    private static final Motion[][] DIRT=motions(false),WATER=motions(true);
    private record Motion(double[] x,double[] y,double scale,double angle,double spin,int frame){ }
    PlantingArt(GameAssets assets){
        dirt=frames(assets.image(GameAssets.Key.GRAVE_DIRT_CHIPS),8,2);
        water=frames(assets.image(GameAssets.Key.PLANTING_WATER),6,1);
    }
    private static BufferedImage[] frames(BufferedImage sheet,int columns,int rows){
        if(sheet==null){return new BufferedImage[0];}BufferedImage[] result=new BufferedImage[columns];
        int w=sheet.getWidth()/columns,h=sheet.getHeight()/rows;
        for(int i=0;i<columns;i++){result[i]=sheet.getSubimage(i*w,0,w,h);}return result;
    }
    private static Motion[][] motions(boolean water){
        Motion[][] variants=new Motion[4][];
        for(int v=0;v<4;v++){
            Random random=new Random(0x504c414e54L+v+(water?999:0));Motion[] particles=new Motion[water?16:8];
            for(int i=0;i<particles.length;i++){
                double launch=Math.toRadians(110+random.nextDouble()*140),speed=(water?200:300)+random.nextDouble()*(water?100:200);
                double vx=Math.sin(launch)*speed/100,vy=Math.cos(launch)*speed/100;
                double[] xs=new double[water?41:31],ys=new double[xs.length];
                double radius=random.nextDouble()*10,position=random.nextDouble()*Math.PI*2;
                xs[0]=Math.cos(position)*radius;ys[0]=Math.sin(position)*radius;
                for(int tick=1;tick<xs.length;tick++){
                    vx*=water?.97:.92;vy=vy*(water?.99:.92)+.08;
                    xs[tick]=xs[tick-1]+vx;ys[tick]=ys[tick-1]+vy;
                }
                particles[i]=new Motion(xs,ys,.7+random.nextDouble()*(water?.3:.2),water?0:random.nextDouble()*Math.PI*2,
                        Math.toRadians((random.nextDouble()*2-1)*(water?100:520)),random.nextInt(water?6:8));
            }variants[v]=particles;
        }return variants;
    }
    boolean draw(Graphics2D graphics,VisualEffect effect,GameModel scene){
        boolean pool=effect.getKind()==VisualEffect.Kind.PLANTING_WATER;
        if(!pool && effect.getKind()!=VisualEffect.Kind.PLANTING_DIRT){return false;}
        BufferedImage[] textures=pool?water:dirt;if(textures.length==0){return true;}
        double age=effect.getAge(),frame=age*100;
        float alpha=(float)Math.max(0,Math.min(1,(1-effect.getProgress())/.15));
        for(Motion p:(pool?WATER:DIRT)[effect.getPlantingVariant()]){
            int a=Math.min(p.x.length-1,(int)frame),b=Math.min(p.x.length-1,a+1);double t=frame-a;
            double x=p.x[a]+(p.x[b]-p.x[a])*t,y=p.y[a]+(p.y[b]-p.y[a])*t;
            BufferedImage sprite=textures[p.frame];Graphics2D g=(Graphics2D)graphics.create();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));g.translate(effect.getX(),effect.getWorldY());
            g.scale(scene.isRoof()?1:scene.actorWidthScale(),1);g.translate(x,y);g.rotate(p.angle+age*p.spin);g.scale(p.scale,p.scale);
            g.drawImage(sprite,-sprite.getWidth()/2,-sprite.getHeight()/2,null);g.dispose();
        }return true;
    }
}

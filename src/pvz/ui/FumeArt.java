package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;

/** 原骨骼保留统一脚底锚点；紫烟的粒子组合在加载时预画，不随植物数反复计算。 */
final class FumeArt {
    private final Map<String,Sprite> states=new HashMap<>();
    private static final int FUME_ORIGIN_X=22,FUME_ORIGIN_Y=48;
    private final BufferedImage[] fumeCloud,gloomCloud;
    FumeArt(BufferedImage puff){
        Muzzle[] muzzleTrack={new Muzzle(38,-50.5)};
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            try(var in=getClass().getResourceAsStream("/graphics/Fumes/fumes.properties")){
                if(in!=null){
                    Properties data=new Properties();data.load(in);
                    for(String key:data.stringPropertyNames()){
                        if(!key.endsWith(".frames")){continue;}
                        String name=key.substring(0,key.length()-7);
                        var url=getClass().getResource("/graphics/Fumes/"+name+".png");
                        if(url!=null){states.put(name,Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,128,128));}
                    }
                    if(states.containsKey("fume-shooting")){
                        int count=Integer.parseInt(data.getProperty("fume-shooting.frames"));
                        Muzzle[] frames=new Muzzle[count];
                        for(int i=0;i<count;i++){
                            String[] offset=data.getProperty("fume.muzzle."+i,"53.3,-44.1").split(",");
                            frames[i]=new Muzzle(Double.parseDouble(offset[0]),Double.parseDouble(offset[1]));
                        }
                        muzzleTrack=frames;
                    }
                }
            }catch(java.io.IOException ex){System.err.println("喷菇素材无法读取："+ex.getMessage());}
        }
        fumeCloud=makeFumeCloud(puff,muzzleTrack);
        gloomCloud=makeGloomCloud(puff);
    }
    boolean plant(Graphics2D g,PlantType type,int x,int y,double time,double action,double duration,boolean asleep){
        String name=type==PlantType.FUME_SHROOM?"fume":type==PlantType.GLOOM_SHROOM?"gloom":"coffee";
        boolean bean=type==PlantType.COFFEE_BEAN;
        String pose=asleep?"sleep":action>=0?bean?"crumble":"shooting":"idle";
        Sprite sprite=states.get(name+"-"+pose);
        if(sprite!=null){
            Graphics2D body=(Graphics2D)g.create();body.translate(x-64,y+(bean?-32:35)-112);
            sprite.drawPhase(body,action>=0?Math.min(.999999,action/duration):bean?Math.min(.999999,time/.67):time/1.45,false);body.dispose();
        }else if(bean){
            g.setColor(new Color(155,77,35));g.fillOval(x-13,y-55,26,29);
            g.setColor(new Color(91,150,36));g.fillOval(x+2,y-60,15,9);
        }else{
            g.setColor(new Color(220,184,143));g.fillRoundRect(x-25,y-9,50,43,18,18);
            g.setColor(new Color(149,99,177));g.fillOval(x-35,y-35,70,43);
            g.setColor(new Color(79,40,99));
            if(type==PlantType.GLOOM_SHROOM){for(int i=0;i<5;i++){g.fillOval(x-26+i*10,y-29+i%2*13,12,9);}}
            else{g.fillOval(x+20,y-24,20,17);}
        }
        if(asleep){
            g.setColor(new Color(235,221,246,185));g.setFont(new Font("Dialog",Font.BOLD,13));
            g.drawString("z",x+26,y-35-(int)(time*14%22));
        }
        return sprite!=null;
    }
    void cloud(Graphics2D g,VisualEffect effect,int x,int y){
        boolean radial=effect.getKind()==VisualEffect.Kind.GLOOM_CLOUD;
        BufferedImage[] cloud=radial?gloomCloud:fumeCloud;
        BufferedImage image=cloud[(int)(effect.getProgress()*(cloud.length-1))];
        int left=radial?x-145:x-FUME_ORIGIN_X;
        int top=radial?y-105:y-FUME_ORIGIN_Y;
        SpriteBlitter.drawAt(g,image,left,top);
    }
    private record Muzzle(double x,double yFromPlantBase) {
        int cloudX(){return FUME_ORIGIN_X+(int)Math.round(x*PlantArt.SCALE*ActorGeometry.plantSize(PlantType.FUME_SHROOM));}
        int cloudY(){return FUME_ORIGIN_Y+35+(int)Math.round(yFromPlantBase*PlantArt.SCALE*ActorGeometry.plantSize(PlantType.FUME_SHROOM));}
    }
    private record FumeParticle(double birth,double life,double scale,double reach,double spread,Muzzle muzzle) { }

    private static Muzzle muzzleAt(Muzzle[] track,double cloudAge){
        double action=FumePlant.FORWARD_CLOUD_START+cloudAge;
        int frame=(int)(action/FumePlant.FORWARD_SHOT_DURATION*track.length);
        return track[Math.min(track.length-1,frame)];
    }
    private static BufferedImage[] makeFumeCloud(BufferedImage puff,Muzzle[] muzzleTrack){
        // 初代 FumeCloud 的发射器在前 0.4 秒把活跃粒子数提高到 40。
        // 粒子在各自生命的前 60% 向前铺开，随后只缓慢漂移。
        FumeParticle[] particles=new FumeParticle[40];
        Random random=new Random(615);
        for(int i=0;i<particles.length;i++){
            double birth=i*.01;
            particles[i]=new FumeParticle(birth,.50+random.nextDouble()*.10,
                    .70+random.nextDouble()*.40,random.nextDouble(),random.nextDouble()*2-1,
                    muzzleAt(muzzleTrack,birth));
        }
        double gridScale=GameConfig.CELL_WIDTH/80.0;
        int nativeWidth=puff==null?27:puff.getWidth();
        int nativeHeight=puff==null?29:puff.getHeight();
        BufferedImage[] frames=new BufferedImage[51];
        for(int frame=0;frame<frames.length;frame++){
            double age=frame/50.0;
            BufferedImage image=new BufferedImage(460,96,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int currentLip=muzzleAt(muzzleTrack,age).cloudX();
            for(FumeParticle particle:particles){
                double p=(age-particle.birth())/particle.life();
                if(p<0 || p>=1){continue;}
                double spreadDistance=(20+280*particle.reach())*Math.min(1,p/.60);
                double drift=(5+5*particle.reach())*Math.max(0,(p-.60)/.40);
                int launchX=particle.muzzle().cloudX();
                int x=launchX+(int)Math.round((spreadDistance+drift)*gridScale);
                int y=particle.muzzle().cloudY()+(int)Math.round(particle.spread()*(5+15*p)*GameConfig.CELL_HEIGHT/100);
                int w=(int)Math.round(nativeWidth*particle.scale()*gridScale);
                int h=(int)Math.round(nativeHeight*particle.scale());
                float alpha=(float)(.81*fadeLastFifth(p)*fadeLastFifth(age));
                // 新烟粒只从这一帧嘴口前方出现，已经喷出的烟粒继续在场上走。
                int clipLeft=Math.max(launchX,currentLip);
                g.setClip(clipLeft,0,image.getWidth()-clipLeft,image.getHeight());
                g.setComposite(AlphaComposite.SrcOver.derive(alpha));
                drawPuff(g,puff,x,y,w,h);
            }
            g.dispose();
            SpriteBlitter.register(image);
            frames[frame]=image;
        }
        return frames;
    }
    private static double fadeLastFifth(double progress){return Math.max(0,Math.min(1,(1-progress)/.20));}
    private static void drawPuff(Graphics2D g,BufferedImage puff,int x,int y,int w,int h){
        if(puff!=null){g.drawImage(puff,x-w/2,y-h/2,w,h,null);}
        else{g.setColor(new Color(171,103,202));g.fillOval(x-w/2,y-h/2,w,h);}
    }
    private static BufferedImage[] makeGloomCloud(BufferedImage puff){
        int w=290,h=220;
        BufferedImage[] result=new BufferedImage[32];
        for(int frame=0;frame<result.length;frame++){
            BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            Random rng=new Random(615);
            double progress=frame/(result.length-1.0);
            // 侧孔、后孔和前孔是不同的发射点。斜向粒子从相邻孔分出。
            int[] holeX={33,22,0,-22,-33,-22,0,22};
            int[] holeY={-2,18,25,18,-2,-23,-28,-23};
            for(int i=0;i<40;i++){
                double birth=rng.nextDouble(),reach=rng.nextDouble(),spread=rng.nextDouble();
                double delay=.30*birth;
                double p=(progress-delay)/(1-delay);
                if(p<0 || p>=1){continue;}
                double travel=1-Math.pow(1-p,2);
                int size=(int)(8+p*21+reach*7);
                int nozzle=i%8;
                double angle=nozzle*Math.PI/4+(spread-.5)*.48;
                double distance=travel*(38+reach*52);
                double sizeFactor=ActorGeometry.plantSize(PlantType.GLOOM_SHROOM);
                int x=(int)(145+holeX[nozzle]*sizeFactor+Math.cos(angle)*distance);
                int y=(int)(105+35+(holeY[nozzle]-35)*sizeFactor+Math.sin(angle)*distance*.70);
                float opacity=(float)(.55*Math.min(1,p*15)*(1-p*p));
                g.setComposite(AlphaComposite.SrcOver.derive(opacity));
                drawPuff(g,puff,x,y,size,size);
            }
            g.dispose();SpriteBlitter.register(image);result[frame]=image;
        }
        return result;
    }
}

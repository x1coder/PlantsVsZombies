package pvz.ui;

import java.awt.*;
import java.awt.image.*;
import java.util.*;
import pvz.model.PlantType;

/** 在同一株素材上应用原射手的轻微收缩/吐射曲线，脚底与待机相位保持不变。 */
final class PlantArt {
    static final double SCALE=pvz.model.ActorGeometry.PLANT_SCALE, MINE_FACTOR=.76, CHOMPER_FACTOR=1.12;
    private static final Map<BufferedImage,java.awt.geom.Point2D.Double> MOUTHS=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BufferedImage,Source> SOURCES=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BufferedImage,BufferedImage> PADDED=Collections.synchronizedMap(new WeakHashMap<>());
    private record PoseKey(BufferedImage frame,PlantType type,int stage){ }
    private record Source(int[] pixels,int width,int height,int offset,int stride){ }
    private static final LinkedHashMap<PoseKey,BufferedImage> POSES=new LinkedHashMap<>(128,.75f,true);
    private static long posePixels;
    private static final int PADDING=5;
    private PlantArt(){ }
    static void prepare(BufferedImage frame){mouth(frame);}
    private static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*x*(10+x*(-15+6*x));}
    private static java.awt.geom.Point2D.Double mouth(BufferedImage frame){
        return MOUTHS.computeIfAbsent(frame,image->{
            double sx=0,sy=0,count=0;
            for(int py=0;py<image.getHeight()*.62;py++){for(int px=(int)(image.getWidth()*.8);px<image.getWidth();px++){
                int pixel=image.getRGB(px,py),r=pixel>>16&255,g=pixel>>8&255,b=pixel&255;
                if((pixel>>>24)>160 && g<125 && r<90 && Math.max(g,b)>r*1.1){sx+=px+.5;sy+=py+.5;count++;}
            }}
            return new java.awt.geom.Point2D.Double(count==0?image.getWidth()*.92:sx/count,count==0?image.getHeight()*.27:sy/count);
        });
    }
    /** 子弹与发射瞬间同一帧、同一个嘴部变换共用坐标。 */
    static double muzzleY(BufferedImage frame,double x,double y,double time,double actionAge){
        return muzzleY(frame,x,y,time,actionAge,PlantType.PEASHOOTER);
    }
    static double muzzleY(BufferedImage frame,double x,double y,double time,double actionAge,PlantType type){
        double s=Math.min(72.0/frame.getWidth(),72.0/frame.getHeight());
        var point=mouth(frame);ShooterMotion.Pose pose=ShooterMotion.at(type,quantizedAge(actionAge));
        double weight=headWeight(point.y,frame.getHeight());
        double mouthY=point.y+((point.y-frame.getHeight()*.28)*pose.sy()+pose.dy())*weight;
        return y+35+(-32+(72-frame.getHeight()*s)/2+mouthY*s-35)*SCALE*pvz.model.ActorGeometry.plantSize(type);
    }
    static double recoil(PlantType type,double age){
        ShooterMotion.Pose pose=ShooterMotion.at(type,age);return pose.dx()+pose.lip();
    }
    static void pea(Graphics2D g,BufferedImage frame,int x,int y,double time,double age){pea(g,frame,x,y,time,age,PlantType.PEASHOOTER);}
    static void pea(Graphics2D graphics,BufferedImage original,int x,int y,double time,double age,PlantType type){
        double s=Math.min(72.0/original.getWidth(),72.0/original.getHeight());BufferedImage image=pose(original,type,age);
        Graphics2D g=(Graphics2D)graphics.create();double pad=(image.getWidth()-original.getWidth())*.5;
        g.translate(x-original.getWidth()*s/2-pad*s,y-32+(72-original.getHeight()*s)/2-PADDING*s);g.scale(s,s);SpriteBlitter.draw(g,image);g.dispose();
    }
    private static double quantizedAge(double age){return age<0?-1:Math.round(age*120)/120.0;}
    private static double headWeight(double y,int height){return 1-smooth((y/height-.40)/.39);}
    private static synchronized BufferedImage pose(BufferedImage frame,PlantType type,double age){
        double sampleAge=quantizedAge(age);ShooterMotion.Pose motion=ShooterMotion.at(type,sampleAge);
        if(Math.abs(motion.sx())+Math.abs(motion.sy())+Math.abs(motion.dx())+Math.abs(motion.dy())+Math.abs(motion.lip())<1e-8){return PADDED.computeIfAbsent(frame,original->{BufferedImage padded=new BufferedImage(original.getWidth()+PADDING*2,original.getHeight()+PADDING*2,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=padded.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(original,PADDING,PADDING,null);g.dispose();SpriteBlitter.register(padded);return padded;});}
        PoseKey key=new PoseKey(frame,type,(int)Math.round(sampleAge*120));BufferedImage known=POSES.get(key);if(known!=null){return known;}
        Source source=SOURCES.computeIfAbsent(frame,PlantArt::source);int w=source.width,h=source.height,stride=w+PADDING*2;
        BufferedImage output=new BufferedImage(stride,h+PADDING*2,BufferedImage.TYPE_INT_ARGB_PRE);int[] pixels=((DataBufferInt)output.getRaster().getDataBuffer()).getData();double cx=w*.46,cy=h*.28;
        for(int y=-PADDING;y<h+PADDING;y++){
            double weight=headWeight(y,h);
            if(weight==0 && y>=0 && y<h){System.arraycopy(source.pixels,source.offset+y*source.stride,pixels,(y+PADDING)*stride+PADDING,w);continue;}
            double sy=cy+(y-cy-motion.dy()*weight)/(1+motion.sy()*weight);
            for(int x=-PADDING;x<w+PADDING;x++){
                double right=smooth((x/(double)w-.54)/.33),sx=cx+(x-cx-(motion.dx()+motion.lip()*right)*weight)/(1+motion.sx()*weight);
                int left=(int)Math.floor(sx),top=(int)Math.floor(sy);double fx=sx-left,fy=sy-top;
                pixels[(y+PADDING)*stride+x+PADDING]=blend(blend(pixel(source,left,top),pixel(source,left+1,top),fx),blend(pixel(source,left,top+1),pixel(source,left+1,top+1),fx),fy);
            }
        }
        remember(key,output);return output;
    }
    private static void remember(PoseKey key,BufferedImage image){SpriteBlitter.register(image);POSES.put(key,image);posePixels+=(long)image.getWidth()*image.getHeight();var iterator=POSES.entrySet().iterator();while((posePixels>3_000_000 || POSES.size()>512) && iterator.hasNext()){BufferedImage old=iterator.next().getValue();posePixels-=(long)old.getWidth()*old.getHeight();iterator.remove();}}
    private static synchronized BufferedImage glowPose(BufferedImage frame,int stage){if(stage==0){return frame;}PoseKey key=new PoseKey(frame,PlantType.SUNFLOWER,stage);BufferedImage image=POSES.get(key);if(image==null){image=flowerGlow(frame,stage/32.0);remember(key,image);}return image;}
    private static Source source(BufferedImage frame){
        BufferedImage packed=frame;if(frame.getType()!=BufferedImage.TYPE_INT_ARGB_PRE){packed=new BufferedImage(frame.getWidth(),frame.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=packed.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(frame,0,0,null);g.dispose();}
        var raster=packed.getRaster();var buffer=(DataBufferInt)raster.getDataBuffer();int stride=((SinglePixelPackedSampleModel)raster.getSampleModel()).getScanlineStride();
        return new Source(buffer.getData(),packed.getWidth(),packed.getHeight(),buffer.getOffset()-raster.getSampleModelTranslateY()*stride-raster.getSampleModelTranslateX(),stride);
    }
    private static int pixel(Source source,int x,int y){return x<0 || y<0 || x>=source.width || y>=source.height?0:source.pixels[source.offset+y*source.stride+x];}
    private static int blend(int a,int b,double f){int pixel=0;for(int shift=0;shift<=24;shift+=8){pixel|=(int)Math.round((a>>>shift&255)*(1-f)+(b>>>shift&255)*f)<<shift;}return pixel;}
    static void flower(Graphics2D graphics, BufferedImage original, int x, int y, double glow) {
        int stage=(int)Math.round(Math.max(0,Math.min(1,glow))*32);
        BufferedImage single=glowPose(original,stage);
        double scale = Math.min(72.0 / original.getWidth(), 72.0 / original.getHeight());
        int w = (int) Math.round(original.getWidth() * scale), h = (int) Math.round(original.getHeight() * scale);
        Graphics2D paint=(Graphics2D)graphics.create();paint.translate(x-w/2,y-32+(72-h)/2);paint.scale(w/(double)single.getWidth(),h/(double)single.getHeight());SpriteBlitter.draw(paint,single);paint.dispose();
    }
    private static BufferedImage flowerGlow(BufferedImage original,double glow){
        int w=original.getWidth(),h=original.getHeight();int[] pixels=original.getRGB(0,0,w,h,null,0,w);
        BufferedImage single=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        for(int y=0;y<h;y++){
            // 原版是产出前渐亮；只提亮现有花盘，保留五官、花瓣纹理和原有摆动。
            double head=1-smooth((y/(double)h-.52)/.30),light=glow*head*.40;
            for(int x=0;x<w;x++){
                int i=y*w+x,p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
                double details=.2+.8*smooth((r+g+b-90)/270.0),amount=light*details;
                pixels[i]=(p&0xff000000)|((int)Math.round(r+(255-r)*amount)<<16)
                        |((int)Math.round(g+(250-g)*amount)<<8)|(int)Math.round(b+(202-b)*amount);
            }
        }single.setRGB(0,0,w,h,pixels,0,w);return single;
    }
}

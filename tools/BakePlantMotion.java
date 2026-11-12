package pvz.ui;
import java.awt.*;
import java.awt.image.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** 离线补帧：先对齐相邻帧的花盘/头部，再混合，避免直接叠图产生双轮廓。 */
public final class BakePlantMotion {
    private static final int COUNT=120,COLUMNS=12;
    private record Moment(double x,double y,double sx,double sy){ }
    private record Frame(int[] pixels,int w,int h,Moment head){ }
    private BakePlantMotion(){ }
    public static void main(String[] args)throws Exception{
        ImageIO.setUseCache(false);Path output=Path.of("resources/graphics/Plants/SmoothMotion");Files.createDirectories(output);Properties data=new Properties();
        String[][] entries={{"PEASHOOTER","Peashooter/1.gif","1.90"},{"SNOW_PEA","SnowPea/1.gif","1.95"},{"REPEATER","Repeater/1.gif","1.90"},{"GATLING","GatlingPea/1.gif","1.80"},{"SUNFLOWER","SunFlower/1.gif","2.40"},{"WALL_NUT","WallNut/1.gif","2.30"},{"WALL_CRACK1","WallNut/Wallnut_cracked1.gif","2.30"},{"WALL_CRACK2","WallNut/Wallnut_cracked2.gif","2.30"},{"TORCHWOOD","Torchwood/1.gif",".90"}};
        for(String[] entry:entries){
            Sprite sprite=Sprite.load(Path.of("resources/graphics/Plants/"+entry[1]).toUri().toURL());var images=sprite.preparationFrames();Frame[] frames=new Frame[images.size()];
            for(int i=0;i<frames.length;i++){frames[i]=frame(images.get(i));}
            int w=frames[0].w,h=frames[0].h;BufferedImage atlas=new BufferedImage(w*COLUMNS,h*((COUNT+COLUMNS-1)/COLUMNS),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=atlas.createGraphics();g.setComposite(AlphaComposite.Src);
            for(int i=0;i<COUNT;i++){double p=i/(double)COUNT*frames.length;int a=(int)p,b=(a+1)%frames.length;BufferedImage image=interpolate(frames[a],frames[b],p-a,!entry[0].equals("TORCHWOOD"));g.drawImage(image,i%COLUMNS*w,i/COLUMNS*h,null);}
            g.dispose();ImageIO.write(atlas,"png",output.resolve(entry[0]+".png").toFile());String key=entry[0];data.setProperty(key+".frames",""+COUNT);data.setProperty(key+".width",""+w);data.setProperty(key+".height",""+h);data.setProperty(key+".seconds",entry[2]);System.out.println("Smoothed "+key+": "+frames.length+" -> "+COUNT+" frames, "+entry[2]+"s");
        }
        try(var writer=Files.newBufferedWriter(output.resolve("motion.properties"))){data.store(writer,"Existing GIF silhouettes, aligned head interpolation, fixed canvas and root");}
    }
    private static Frame frame(BufferedImage input){
        int w=input.getWidth(),h=input.getHeight();BufferedImage copy=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=copy.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(input,0,0,null);g.dispose();int[] pixels=((DataBufferInt)copy.getRaster().getDataBuffer()).getData();
        double mass=0,x=0,y=0,xx=0,yy=0;for(int py=0;py<h*.66;py++){for(int px=0;px<w;px++){double alpha=(pixels[py*w+px]>>>24)/255.0;mass+=alpha;x+=px*alpha;y+=py*alpha;xx+=px*px*alpha;yy+=py*py*alpha;}}
        mass=Math.max(1,mass);x/=mass;y/=mass;return new Frame(pixels,w,h,new Moment(x,y,Math.sqrt(Math.max(1,xx/mass-x*x)),Math.sqrt(Math.max(1,yy/mass-y*y))));
    }
    private static BufferedImage interpolate(Frame a,Frame b,double t,boolean align){
        BufferedImage image=new BufferedImage(a.w,a.h,BufferedImage.TYPE_INT_ARGB_PRE);int[] out=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
        Moment target=new Moment(mix(a.head.x,b.head.x,t),mix(a.head.y,b.head.y,t),mix(a.head.sx,b.head.sx,t),mix(a.head.sy,b.head.sy,t));
        for(int y=0;y<a.h;y++){double weight=align?1-smooth((y/(double)a.h-.47)/.36):0;for(int x=0;x<a.w;x++){
            int ca=sampleAligned(a,target,x,y,weight),cb=sampleAligned(b,target,x,y,weight);out[y*a.w+x]=blend(ca,cb,t);
        }}return image;
    }
    private static int sampleAligned(Frame frame,Moment target,int x,int y,double weight){
        Moment m=frame.head;double sx=1+(clamp(target.sx/m.sx,.94,1.06)-1)*weight,sy=1+(clamp(target.sy/m.sy,.94,1.06)-1)*weight;
        return sample(frame,m.x+(x-(target.x-m.x)*weight-m.x)/sx,m.y+(y-(target.y-m.y)*weight-m.y)/sy);
    }
    static int sample(Frame frame,double x,double y){int left=(int)Math.floor(x),top=(int)Math.floor(y);double fx=x-left,fy=y-top;return blend(blend(pixel(frame,left,top),pixel(frame,left+1,top),fx),blend(pixel(frame,left,top+1),pixel(frame,left+1,top+1),fx),fy);}
    private static int pixel(Frame frame,int x,int y){return x<0 || y<0 || x>=frame.w || y>=frame.h?0:frame.pixels[y*frame.w+x];}
    private static int blend(int a,int b,double t){int result=0;for(int shift=0;shift<=24;shift+=8){result|=(int)Math.round(mix(a>>>shift&255,b>>>shift&255,t))<<shift;}return result;}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}
    private static double clamp(double x,double a,double b){return Math.max(a,Math.min(b,x));}
    private static double smooth(double x){x=clamp(x,0,1);return x*x*(3-2*x);}
}

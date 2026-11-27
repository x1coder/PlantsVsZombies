package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/** 初代片尾的三个主时间轴。挂接的角色、舞台和背景沿用素材中的骨骼与节拍。 */
final class CreditsArt {
    static final double DURATION=159.34;
    private static final String ROOT="/graphics/Credits/";
    private static final Color INK=new Color(25,17,14);
    private static final int DANCE_SAMPLES=4;
    private final Map<String,Rig> rigs=new HashMap<>();
    private final Map<String,BufferedImage> images=new HashMap<>();
    private final List<Mouth> mouths=new ArrayList<>();
    private final BufferedImage[] singing=new BufferedImage[7];
    private CircleFade circleFade;
    private record Mouth(double frame,int shape,int x) { }
    private record Attachment(String rig,String clip,double fps,boolean hold) { }
    private record Range(int first,int last) { }
    private record DanceFrame(BufferedImage image,int x,int y) { }
    private record Track(String name,List<Pose> frames) { }
    private record Pose(double x,double y,double kx,double ky,double sx,double sy,float alpha,
                        boolean shown,BufferedImage picture,String text,Attachment child,int childStart) { }

    CreditsArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        readLines("animations.txt",name->{
            Rig rig=loadRig(name);
            if(rig!=null){rigs.put(name,rig);}
        });
        readLines("mouth.txt",line->{
            String[] columns=line.split(" ");
            mouths.add(new Mouth(Double.parseDouble(columns[0]),Integer.parseInt(columns[1]),
                    Integer.parseInt(columns[2])));
        });
        for(int i=1;i<6;i++){singing[i]=picture("sunflower_head_sing"+i);}
        singing[6]=picture("sunflower_head_wink");
        for(String name:List.of("brain","pool","pool_night","background1","background2","background3")){picture(name);}
        BufferedImage mask=picture("credits_circlefade");
        if(mask!=null){circleFade=new CircleFade(mask);}
        Rig dancers=rigs.get("zombie_credits_dance");
        if(dancers!=null){dancers.prepareDanceFrames();}
    }

    boolean draw(BufferedImage frame,double seconds){
        Graphics2D g=frame.createGraphics();
        ColumnArt.quality(g);
        g.setComposite(AlphaComposite.Src);
        g.setColor(Color.BLACK);
        g.fillRect(0,0,frame.getWidth(),frame.getHeight());
        g.setComposite(AlphaComposite.SrcOver);
        boolean nativeFrame=frame.getType()==BufferedImage.TYPE_INT_RGB && frame.getWidth()==ColumnArt.WIDTH
                && frame.getHeight()==ColumnArt.HEIGHT && frame.getRaster().getParent()==null;
        int[] pixels=nativeFrame?((DataBufferInt)frame.getRaster().getDataBuffer()).getData():null;
        boolean drawn=draw(g,seconds,pixels);
        g.dispose();
        return drawn;
    }

    boolean draw(Graphics2D g,double seconds){return draw(g,seconds,null);}

    private boolean draw(Graphics2D g,double seconds,int[] pixels){
        int scene=seconds<57.142?0:seconds<112?1:2;
        Rig rig=rigs.get(scene==0?"credits_main":scene==1?"credits_main2":"credits_main3");
        if(rig==null){return false;}
        double frame=7*(seconds-(scene==0?0:scene==1?57.142:112));
        double cue=frame+(scene==0?2:scene==1?400:785);
        int current=-1;
        while(current+1<mouths.size() && mouths.get(current+1).frame()<=cue){current++;}
        int shape=current<0?0:mouths.get(current).shape();
        if(shape>0 && current+1<mouths.size() && mouths.get(current+1).frame()-cue<.4){shape=1;}
        if(scene==2 && frame>255){shape=6;}
        rig.paint(g,frame,frame,shape,pixels);
        if(current>=0 && current+1<mouths.size()){drawBeat(g,cue,mouths.get(current),mouths.get(current+1));}
        return true;
    }

    private void drawBeat(Graphics2D g,double frame,Mouth a,Mouth b){
        BufferedImage brain=picture("brain");
        if(a.x()==0 || b.x()==0 || brain==null){return;}
        double p=(frame-a.frame())/(b.frame()-a.frame());
        double x=a.x()-15+(b.x()-a.x())*p;
        double y=505-20*Math.sin(p*Math.PI);
        g.drawImage(brain,(int)x,(int)y,24,18,null);
    }

    private static void readLines(String file,Consumer<String> reader){
        try(var input=CreditsArt.class.getResourceAsStream(ROOT+file)){
            if(input==null){return;}
            try(var lines=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))){
                for(String line;(line=lines.readLine())!=null;){if(!line.isBlank()){reader.accept(line);}}
            }
        }catch(IOException ex){System.err.println("片尾资源未能读取 "+file);}
    }

    private Rig loadRig(String name){
        try(var input=CreditsArt.class.getResourceAsStream(ROOT+name+".reanim")){
            if(input==null){return null;}
            var factory=DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var xml=new InputSource(new StringReader("<rig>"+new String(input.readAllBytes(),StandardCharsets.UTF_8)+"</rig>"));
            return new Rig(name,factory.newDocumentBuilder().parse(xml).getDocumentElement());
        }catch(IOException | org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException ex){
            System.err.println("片尾动画未能读取 "+name);
            return null;
        }
    }

    private BufferedImage picture(String base){
        if(!images.containsKey(base)){
            BufferedImage png=readImage(base+".png");
            if(png==null){
                png=readImage(base+".jpg");
                BufferedImage alpha=readImage(base+"_.png");
                if(png!=null && alpha!=null && png.getWidth()==alpha.getWidth() && png.getHeight()==alpha.getHeight()){
                    var rgba=new BufferedImage(png.getWidth(),png.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
                    for(int y=0;y<rgba.getHeight();y++){
                        for(int x=0;x<rgba.getWidth();x++){
                            rgba.setRGB(x,y,(alpha.getRGB(x,y)&255)<<24|png.getRGB(x,y)&0xffffff);
                        }
                    }
                    png=rgba;
                }
            }
            images.put(base,png);
        }
        return images.get(base);
    }

    private static BufferedImage readImage(String name){
        var url=CreditsArt.class.getResource(ROOT+name);
        if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(IOException ex){return null;}
    }

    private static Attachment attachment(String command){
        int flags=command.indexOf('[');
        String name=(flags<0?command:command.substring(0,flags)).toLowerCase(Locale.ROOT);
        String[] key=name.split("__",3);
        double fps=-1;
        while(flags>=0){
            int end=command.indexOf(']',flags+1);
            if(end<0){break;}
            String flag=command.substring(flags+1,end);
            if(!flag.isEmpty() && Character.isDigit(flag.charAt(0))){fps=Double.parseDouble(flag);}
            flags=command.indexOf('[',end+1);
        }
        // 个别时间轴把舞蹈 9 写成了旧别名，仍由同一个舞蹈骨骼播放。
        if(key[1].equals("zombie9")){return new Attachment("zombie_credits_dance","anim_dance9",fps,false);}
        return new Attachment(key[1],key.length==3?key[2]:"",fps,command.contains("[hold]"));
    }

    private static final class CircleFade {
        private final BufferedImage mask;
        private final int width,height,stride;
        private final int[] alpha,rowSum;
        private final int[] columns=new int[ColumnArt.WIDTH],nextColumns=new int[ColumnArt.WIDTH];
        private final int[] horizontalWeights=new int[ColumnArt.WIDTH];

        CircleFade(BufferedImage mask){
            this.mask=mask;
            width=mask.getWidth();height=mask.getHeight();stride=width+1;
            alpha=mask.getRGB(0,0,width,height,null,0,width);
            rowSum=new int[stride*height];
            for(int y=0;y<height;y++){
                for(int x=0;x<width;x++){
                    int p=y*width+x;
                    alpha[p]>>>=24;
                    rowSum[y*stride+x+1]=rowSum[y*stride+x]+alpha[p];
                }
            }
        }

        void draw(Graphics2D g,int[] frame,float opacity){
            var transform=g.getTransform();
            double sx=transform.getScaleX(),sy=transform.getScaleY();
            if(frame==null || sx<=0 || sy<=0 || Math.abs(transform.getShearX())>1e-8 || Math.abs(transform.getShearY())>1e-8){
                g.drawImage(mask,0,0,null);
                return;
            }
            double tx=transform.getTranslateX(),ty=transform.getTranslateY();
            int left=Math.max(0,(int)Math.ceil(tx-.5)),right=Math.min(ColumnArt.WIDTH,(int)Math.ceil(tx+sx*width-.5));
            int top=Math.max(0,(int)Math.ceil(ty-.5)),bottom=Math.min(ColumnArt.HEIGHT,(int)Math.ceil(ty+sy*height-.5));
            if(left>=right || top>=bottom){return;}
            for(int x=left;x<right;x++){
                double u=Math.max(0,Math.min(width-1,(x+.5-tx)/sx-.5));
                columns[x]=(int)u;nextColumns[x]=Math.min(width-1,columns[x]+1);
                horizontalWeights[x]=(int)Math.round(256*(u-columns[x]));
            }
            int lo=columns[left],hi=nextColumns[right-1]+1;
            int opaqueSpan=255*2*(hi-lo);
            for(int y=top;y<bottom;y++){
                double v=Math.max(0,Math.min(height-1,(y+.5-ty)/sy-.5));
                int ay=(int)v,by=Math.min(height-1,ay+1);
                int sum=rowSum[ay*stride+hi]-rowSum[ay*stride+lo]+rowSum[by*stride+hi]-rowSum[by*stride+lo];
                if(sum==0){continue;}
                int into=y*ColumnArt.WIDTH;
                if(sum==opaqueSpan && opacity==1){
                    java.util.Arrays.fill(frame,into+left,into+right,0);
                    continue;
                }
                int vertical=(int)Math.round(256*(v-ay));
                int upper=ay*width,lower=by*width;
                for(int x=left;x<right;x++){
                    int a=columns[x],b=nextColumns[x],wx=horizontalWeights[x];
                    int one=alpha[upper+a]*(256-wx)+alpha[upper+b]*wx;
                    int two=alpha[lower+a]*(256-wx)+alpha[lower+b]*wx;
                    int darkness=(one*(256-vertical)+two*vertical+32768)>>>16;
                    if(darkness==0){continue;}
                    int pixel=frame[into+x],light=256-(int)(darkness*opacity+.5f);
                    // 遮罩只有黑色，直接混合像素。全透明行跳过，全黑行一次填满。
                    int redBlue=((pixel&0xff00ff)*light>>>8)&0xff00ff;
                    int green=((pixel&0xff00)*light>>>8)&0xff00;
                    frame[into+x]=redBlue|green;
                }
            }
        }
    }

    private final class Rig {
        private final String name;
        private final List<Track> tracks=new ArrayList<>();
        private final Map<String,Range> clips=new HashMap<>();
        private double fps=12;
        private int length=1;
        private DanceFrame[] danceFrames;
        private final java.util.Set<Integer> sceneCuts=new java.util.HashSet<>();

        Rig(String name,Element xml){
            this.name=name;
            for(Node node=xml.getFirstChild();node!=null;node=node.getNextSibling()){
                if(!(node instanceof Element element)){continue;}
                if(element.getTagName().equals("fps")){fps=Double.parseDouble(element.getTextContent());}
                else if(element.getTagName().equals("track")){addTrack(element);}
            }
            if(name.startsWith("credits_main")){
                tracks.sort(Comparator.comparingInt(t->layer(t.name())));
                // 原时间轴的相邻布景会共存一帧。统一找出所有切镜，而非只修补某三个时间点。
                for(Track track:tracks){if(track.name().startsWith("Background")){
                    for(int i=0;i+1<track.frames().size();i++){
                        if(track.frames().get(i).shown() && !track.frames().get(i+1).shown()){sceneCuts.add(i);}
                    }
                }}
            }
        }

        private void addTrack(Element track){
            String name=track.getElementsByTagName("name").item(0).getTextContent();
            List<Pose> frames=new ArrayList<>();
            double x=0,y=0,kx=0,ky=0,sx=1,sy=1;
            float opacity=1;
            boolean shown=true,drawable=false;
            String text="";
            BufferedImage art=null;
            Attachment child=null;
            int childStart=0;
            for(Node node=track.getFirstChild();node!=null;node=node.getNextSibling()){
                if(!(node instanceof Element frame) || !frame.getTagName().equals("t")){continue;}
                if(!frame.hasChildNodes() && !frames.isEmpty()){frames.add(frames.get(frames.size()-1));continue;}
                for(Node field=frame.getFirstChild();field!=null;field=field.getNextSibling()){
                    if(!(field instanceof Element value)){continue;}
                    String data=value.getTextContent();
                    switch(value.getTagName()){
                        case "x" -> x=Double.parseDouble(data);
                        case "y" -> y=Double.parseDouble(data);
                        case "kx" -> kx=Double.parseDouble(data);
                        case "ky" -> ky=Double.parseDouble(data);
                        case "sx" -> sx=Double.parseDouble(data);
                        case "sy" -> sy=Double.parseDouble(data);
                        case "a" -> opacity=Float.parseFloat(data);
                        case "f" -> {
                            boolean visible=Double.parseDouble(data)>=0;
                            if(visible && !shown){childStart=frames.size();}
                            shown=visible;
                        }
                        case "i" -> art=picture(data.replaceFirst("^IMAGE_(REANIM_)?","").toLowerCase(Locale.ROOT));
                        case "text" -> {
                            child=data.startsWith("attacher__")?attachment(data):null;
                            text=child==null && !data.equals("_")?data:"";
                            childStart=frames.size();
                        }
                        default -> { }
                    }
                }
                drawable|=art!=null || child!=null || !text.isEmpty();
                frames.add(new Pose(x,y,kx,ky,sx,sy,opacity,shown,art,text,child,childStart));
            }
            if(frames.isEmpty()){return;}
            length=Math.max(length,frames.size());
            if(drawable){tracks.add(new Track(name,frames));}
            if(name.startsWith("anim_")){
                int first=0;
                while(first<frames.size() && !frames.get(first).shown()){first++;}
                int last=first;
                while(last+1<frames.size() && frames.get(last+1).shown()){last++;}
                if(first<frames.size()){clips.put(name.toLowerCase(Locale.ROOT),new Range(first,last));}
            }
        }

        private void prepareDanceFrames(){
            // 每个舞步先合成一个带透明边的角色。相同舞步的几十只僵尸可以复用。
            int margin=192,side=384;
            var work=new BufferedImage(side,side,BufferedImage.TYPE_INT_ARGB_PRE);
            int last=clips.values().stream().mapToInt(Range::last).max().orElse(length-1);
            var samples=new DanceFrame[(last+1)*DANCE_SAMPLES];
            int[] atLoopEnd=new int[last+1];
            java.util.Arrays.fill(atLoopEnd,-1);
            for(var clip:clips.entrySet()){
                if(clip.getKey().startsWith("anim_dance")){
                    Range range=clip.getValue();
                    atLoopEnd[range.last()]=range.first();
                }
            }
            var g=work.createGraphics();
            ColumnArt.quality(g);
            int[] pixels=((DataBufferInt)work.getRaster().getDataBuffer()).getData();
            for(int i=0;i<samples.length;i++){
                java.util.Arrays.fill(pixels,0);
                g.setTransform(AffineTransform.getTranslateInstance(margin,margin));
                double frame=i/(double)DANCE_SAMPLES;
                // 一段舞步结束后回到自己的第一帧，不能插值到图集里紧接着的另一段舞步。
                paint(g,frame,frame,0,null,atLoopEnd[(int)frame]);
                int left=side,top=side,right=0,bottom=0;
                for(int y=0;y<side;y++){
                    for(int x=0;x<side;x++){
                        if(pixels[y*side+x]==0){continue;}
                        left=Math.min(left,x);right=Math.max(right,x+1);
                        top=Math.min(top,y);bottom=Math.max(bottom,y+1);
                    }
                }
                if(left>=right){continue;}
                // 保留一圈透明边，让放大、翻转时的双线性采样自然过渡。
                if(left==0 || top==0 || right==side || bottom==side){
                    g.dispose();return;
                }
                var sprite=new BufferedImage(right-left+2,bottom-top+2,BufferedImage.TYPE_INT_ARGB_PRE);
                sprite.getRaster().setRect(1,1,work.getRaster().createChild(left,top,right-left,bottom-top,0,0,null));
                samples[i]=new DanceFrame(sprite,left-margin-1,top-margin-1);
            }
            g.dispose();
            danceFrames=samples;
        }

        private void paint(Graphics2D graphics,double frame,double clockFrame,int mouth,int[] pixels){
            paint(graphics,frame,clockFrame,mouth,pixels,-1);
        }

        private void paint(Graphics2D graphics,double frame,double clockFrame,int mouth,int[] pixels,int loopStart){
            if(danceFrames!=null){
                DanceFrame sample=danceFrames[Math.min(danceFrames.length-1,(int)(frame*DANCE_SAMPLES))];
                if(sample!=null && graphics.hitClip(sample.x(),sample.y(),sample.image().getWidth(),sample.image().getHeight())){
                    graphics.drawImage(sample.image(),sample.x(),sample.y(),null);
                }
                return;
            }
            Graphics2D g=(Graphics2D)graphics.create();
            AffineTransform base=g.getTransform();
            float opacity=g.getComposite() instanceof AlphaComposite alpha?alpha.getAlpha():1;
            int keyframe=(int)frame;
            // 素材让新旧舞台在交接处重叠一帧。切到新镜头时一并关掉旧背景、灯光和舞者。
            boolean sceneCut=sceneCuts.contains(keyframe);
            for(Track track:tracks){
                int index=Math.min(track.frames().size()-1,Math.max(0,keyframe));
                int next=loopStart>=0?loopStart:index+1;
                Pose a=track.frames().get(index),b=track.frames().get(Math.min(next,track.frames().size()-1));
                if(!a.shown() || (sceneCut && !b.shown()) || opacity==0){continue;}
                double p=b.shown()?frame-keyframe:0;
                float alpha=(float)Math.max(0,Math.min(1,opacity*mix(a.alpha(),b.alpha(),p)));
                if(alpha==0){continue;}
                double kx=Math.toRadians(angle(a.kx(),b.kx(),p)),ky=Math.toRadians(angle(a.ky(),b.ky(),p));
                double sx=mix(a.sx(),b.sx(),p),sy=mix(a.sy(),b.sy(),p);
                g.setTransform(base);g.transform(new AffineTransform(Math.cos(kx)*sx,Math.sin(kx)*sx,
                        -Math.sin(ky)*sy,Math.cos(ky)*sy,mix(a.x(),b.x(),p),mix(a.y(),b.y(),p)));
                g.setComposite(AlphaComposite.SrcOver.derive(alpha));
                BufferedImage art=a.picture();
                if(name.equals("sunflower") && track.name().equals("anim_idle") && mouth>0 && singing[mouth]!=null){art=singing[mouth];}
                if(art!=null){
                    paintClippedBoard(g,track.name(),frame,art);
                    if(circleFade!=null && art==circleFade.mask){circleFade.draw(g,pixels,alpha);}
                    else{g.drawImage(art,0,0,null);}
                    if(track.name().equals("Background2")){
                        if(name.equals("credits_main") && (frame>203 && frame<268 || frame>305 && frame<339)){
                            drawPool(g,"pool");
                        }else if(name.equals("credits_main2") && frame>187 && frame<249){drawPool(g,"pool_night");}
                    }
                }
                if(a.child()!=null){paintChild(g,clockFrame,a,mouth);}
                if(!a.text().isEmpty()){
                    boolean dialogue=track.name().startsWith("bubbletext")
                            || frame<124 && (name.equals("credits_main2") || name.equals("credits_main3"))
                                    && (track.name().equals("Words") || track.name().equals("Words2"));
                    paintWords(g,track.name(),a.text(),dialogue);
                }
            }
            g.dispose();
        }

        private void paintClippedBoard(Graphics2D g,String track,double frame,BufferedImage art){
            if(frame>=125 || !track.startsWith("Background")){return;}
            String board=null;
            if(name.equals("credits_main2")){
                if(track.equals("Background2") || track.equals("Background3")){board="background1";}
                else if(track.equals("Background4")){board="background2";}
            }else if(name.equals("credits_main3")){
                if(track.equals("Background")){board="background1";}
                else if(track.equals("Background3")){board="background3";}
                else if(track.equals("Background4")){board="background2";}
            }
            if(board==null){return;}
            BufferedImage backdrop=picture(board);
            if(backdrop==null){return;}
            // 一代的分镜小窗使用白框和裁过尺寸的原场景，僵尸在这个区域上方绘制。
            Graphics2D clip=(Graphics2D)g.create();
            clip.clipRect(0,0,art.getWidth()-1,art.getHeight()-1);
            if(board.equals("background3")){
                clip.drawImage(backdrop,-240,-260,null);
                BufferedImage pool=picture("pool");
                if(pool!=null){clip.drawImage(pool,14,18,null);}
            }else{clip.drawImage(backdrop,-400,-300,null);}
            clip.dispose();
        }

        private void drawPool(Graphics2D g,String asset){
            BufferedImage pool=picture(asset);
            if(pool!=null){g.drawImage(pool,254,278,null);}
        }

        private void paintChild(Graphics2D g,double frame,Pose pose,int mouth){
            Attachment link=pose.child();
            Rig child=rigs.get(link.rig());
            if(child==null || child==this){return;}
            Range range=child.clips.get(link.clip());
            if(range==null){range=new Range(0,child.length-1);}
            double age=Math.max(0,frame-pose.childStart())/fps;
            boolean portraitIdle=link.clip().equals("anim_idle")
                    && (child.name.equals("zombie_football") || child.name.equals("zombie_digger"));
            double rate=link.fps()>=0?link.fps():portraitIdle?12:child.fps;
            double animation=age*rate;
            int count=range.last()-range.first()+1;
            double position=link.hold()?Math.min(count-1,animation):animation%count;
            // 原版待机循环以最后一帧为终点。它们后面紧接跑步或挖掘，不能跨轨道插值。
            if(portraitIdle && !link.hold()){
                position*=(count-1)/(double)count;
            }
            double childFrame=range.first()+position;
            // 群舞的外层轨道只摆放角色，循环这段轨道时角色自己的舞步继续计时。
            double clock=child.name.startsWith("credits_zombiearmy")?animation:childFrame;
            child.paint(g,childFrame,clock,mouth,null);
        }
    }

    private static void paintWords(Graphics2D g,String track,String value,boolean dialogue){
        boolean title=value.equals("Plants vs. Zombies") || value.equals("Credits");
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,title?33:23));
        var glyphs=g.getFont().createGlyphVector(g.getFontRenderContext(),value);
        float width=(float)glyphs.getLogicalBounds().getWidth();
        // 对话关键帧存的是文字顶部，原引擎会补一个字体上行高度。歌词本身沿用基线。
        float baseline=dialogue?g.getFontMetrics().getAscent():0;
        var outline=glyphs.getOutline(-width/2,baseline);
        if(dialogue){
            g.setColor(INK);
            g.fill(outline);
            return;
        }
        g.setColor(INK);g.setStroke(new java.awt.BasicStroke(3,java.awt.BasicStroke.CAP_ROUND,java.awt.BasicStroke.JOIN_ROUND));g.draw(outline);
        g.setColor(track.startsWith("Words")?new Color(255,241,161):Color.WHITE);g.fill(outline);
    }

    private static int layer(String track){
        if(track.startsWith("Background")){return 0;}
        if(track.startsWith("attacher__Zombie") || track.startsWith("attacher__undead") || track.startsWith("attacher__DiscoLights")){return 1;}
        return track.startsWith("Words") || track.startsWith("SpotFront") || track.startsWith("attacher__cattail")?3:2;
    }
    private static double mix(double a,double b,double p){return a+(b-a)*p;}
    private static double angle(double a,double b,double p){return a+((b-a+540)%360-180)*p;}
}

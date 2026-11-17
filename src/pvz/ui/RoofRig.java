package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/** 读取屋顶新增角色的骨骼关键帧。每帧只插值并合成已经载入的部件。 */
final class RoofRig {
    private static final String ROOT="/graphics/Boss/";
    private record Pose(double x,double y,double kx,double ky,double sx,double sy,float alpha,
                        boolean shown,BufferedImage image) { }
    private record Track(String name,Pose[] poses) { }
    private record Clip(int first,int last) { }
    private final List<Track> tracks=new ArrayList<>();
    private final Map<String,Clip> clips=new HashMap<>();

    static RoofRig load(String name){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try(var input=RoofRig.class.getResourceAsStream(ROOT+name+".reanim")){
            if(input==null){return null;}
            var xml=DocumentBuilderFactory.newInstance();
            xml.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var source=new InputSource(new StringReader("<rig>"+new String(input.readAllBytes(),StandardCharsets.UTF_8)+"</rig>"));
            return new RoofRig(xml.newDocumentBuilder().parse(source).getDocumentElement());
        }catch(java.io.IOException|org.xml.sax.SAXException|javax.xml.parsers.ParserConfigurationException ex){
            return null;
        }
    }
    static BufferedImage image(String filename){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var url=RoofRig.class.getResource(ROOT+filename.toLowerCase(Locale.ROOT));
        if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(java.io.IOException ex){return null;}
    }
    private RoofRig(Element root){
        var images=new HashMap<String,BufferedImage>();
        for(Node child=root.getFirstChild();child!=null;child=child.getNextSibling()){
            if(!(child instanceof Element track) || !track.getTagName().equals("track")){continue;}
            String name=track.getElementsByTagName("name").item(0).getTextContent();
            var poses=new ArrayList<Pose>();
            double x=0,y=0,kx=0,ky=0,sx=1,sy=1;
            float alpha=1;
            boolean shown=true,hasImage=false;
            BufferedImage image=null;
            for(Node frame=track.getFirstChild();frame!=null;frame=frame.getNextSibling()){
                if(!(frame instanceof Element t) || !t.getTagName().equals("t")){continue;}
                for(Node value=t.getFirstChild();value!=null;value=value.getNextSibling()){
                    if(!(value instanceof Element e)){continue;}
                    String text=e.getTextContent();
                    switch(e.getTagName()){
                        case "x" -> x=Double.parseDouble(text);
                        case "y" -> y=Double.parseDouble(text);
                        case "kx" -> kx=Double.parseDouble(text);
                        case "ky" -> ky=Double.parseDouble(text);
                        case "sx" -> sx=Double.parseDouble(text);
                        case "sy" -> sy=Double.parseDouble(text);
                        case "a" -> alpha=Float.parseFloat(text);
                        case "f" -> shown=Double.parseDouble(text)>=0;
                        case "i" -> {
                            String key=text.replace("IMAGE_REANIM_","").toLowerCase(Locale.ROOT);
                            if(!images.containsKey(key)){images.put(key,part(key));}
                            image=images.get(key);hasImage|=image!=null;
                        }
                        default -> { }
                    }
                }
                poses.add(new Pose(x,y,kx,ky,sx,sy,alpha,shown,image));
            }
            if(hasImage){tracks.add(new Track(name,poses.toArray(Pose[]::new)));}
            if(name.startsWith("anim_") && !poses.isEmpty()){
                int start=0;
                while(start<poses.size() && !poses.get(start).shown()){start++;}
                int end=start;
                while(end+1<poses.size() && poses.get(end+1).shown()){end++;}
                if(start<poses.size()){clips.put(name.substring(5),new Clip(start,end));}
            }
        }
    }
    private static BufferedImage part(String key){
        BufferedImage image=image(key+".png");
        if(image!=null){return image;}
        image=image(key+".jpg");
        BufferedImage mask=image(key+"_.png");
        if(image==null || mask==null || image.getWidth()!=mask.getWidth() || image.getHeight()!=mask.getHeight()){
            return image;
        }
        var result=new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        for(int y=0;y<image.getHeight();y++){
            for(int x=0;x<image.getWidth();x++){
                result.setRGB(x,y,((mask.getRGB(x,y)&255)<<24)|(image.getRGB(x,y)&0xFFFFFF));
            }
        }
        return result;
    }
    void draw(Graphics2D g,String action,double progress,boolean loop){
        draw(g,action,progress,loop,name->true,Map.of(),null);
    }
    void draw(Graphics2D g,String action,double progress,boolean loop,Predicate<String> layer,
              Map<String,BufferedImage> replacements,BiConsumer<String,Graphics2D> attachment){
        Clip clip=clips.get(action);
        if(clip==null){return;}
        double frame=frameAt(clip,progress,loop);
        Graphics2D part=(Graphics2D)g.create();
        AffineTransform base=part.getTransform();
        float opacity=part.getComposite() instanceof AlphaComposite alpha?alpha.getAlpha():1;
        for(Track track:tracks){
            if(!layer.test(track.name())){continue;}
            Pose[] poses=track.poses();
            int i=Math.min((int)frame,poses.length-1);
            Pose a=poses[i],b=poses[Math.min(i+1,poses.length-1)];
            if(!a.shown() || a.alpha()<=0 || a.image()==null){continue;}
            double p=b.shown()?frame-(int)frame:0;
            double kx=Math.toRadians(angle(a.kx(),b.kx(),p)),ky=Math.toRadians(angle(a.ky(),b.ky(),p));
            double sx=lerp(a.sx(),b.sx(),p),sy=lerp(a.sy(),b.sy(),p);
            AffineTransform pose=new AffineTransform(Math.cos(kx)*sx,Math.sin(kx)*sx,-Math.sin(ky)*sy,Math.cos(ky)*sy,
                    lerp(a.x(),b.x(),p),lerp(a.y(),b.y(),p));
            part.setTransform(base);part.transform(pose);
            float alpha=opacity*(float)Math.max(0,Math.min(1,lerp(a.alpha(),b.alpha(),p)));
            part.setComposite(alpha==1?AlphaComposite.SrcOver:AlphaComposite.SrcOver.derive(alpha));
            part.drawImage(SpriteBlitter.rigColor(g,replacements.getOrDefault(track.name(),a.image())),0,0,null);
            if(attachment!=null){attachment.accept(track.name(),part);}
        }
        part.dispose();
    }
    java.awt.geom.Point2D trackOrigin(String action,double progress,boolean loop,String name){
        Clip clip=clips.get(action);
        if(clip==null){return null;}
        double frame=frameAt(clip,progress,loop);
        for(Track track:tracks){
            if(!track.name().equals(name)){continue;}
            Pose[] poses=track.poses();
            int i=Math.min((int)frame,poses.length-1);
            Pose a=poses[i],b=poses[Math.min(i+1,poses.length-1)];
            double p=b.shown()?frame-(int)frame:0;
            return new java.awt.geom.Point2D.Double(lerp(a.x(),b.x(),p),lerp(a.y(),b.y(),p));
        }
        return null;
    }
    private static double frameAt(Clip clip,double progress,boolean loop){
        double portion=loop?progress-Math.floor(progress):Math.max(0,Math.min(1,progress));
        return clip.first()+(clip.last()-clip.first())*portion;
    }
    private static double lerp(double a,double b,double p){return a+(b-a)*p;}
    private static double angle(double a,double b,double p){return a+((b-a+540)%360-180)*p;}
}

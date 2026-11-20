package pvz.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import pvz.model.DaveDialogue;

/** 原版部件和骨骼仅在加载时读取一次。单个NPC直接插值绘制，避免大图集挤占战斗内存。 */
final class CrazyDaveArt {
    static final double SCALE=680.0/600;
    static final Rectangle TEXT=new Rectangle(310,26,233,119);
    private record Pose(double x,double y,double kx,double ky,double sx,double sy,double alpha,int show,String image){ }
    private record Track(String name,List<Pose> poses){ }
    private final List<Track> tracks=new ArrayList<>();
    private final Map<String,int[]> ranges=new HashMap<>();
    private final Map<String,BufferedImage> parts=new HashMap<>();
    private BufferedImage bubble;
    CrazyDaveArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/CrazyDave/CrazyDave.reanim")){
            if(input==null){return;}
            var factory=DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var doc=factory.newDocumentBuilder().parse(new InputSource(new java.io.StringReader("<rig>"+new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)+"</rig>")));
            for(Node node=doc.getDocumentElement().getFirstChild();node!=null;node=node.getNextSibling()){
                if(!(node instanceof Element element) || !element.getTagName().equals("track")){continue;}
                String name=element.getElementsByTagName("name").item(0).getTextContent();
                List<Pose> poses=new ArrayList<>();double x=0,y=0,kx=0,ky=0,sx=1,sy=1,a=1;int f=0;String image="";
                for(Node child=element.getFirstChild();child!=null;child=child.getNextSibling()){
                    if(!(child instanceof Element frame) || !frame.getTagName().equals("t")){continue;}
                    // reanim只保存发生变化的属性；空白帧必须沿用上一帧，不能回到默认位置。
                    for(Node value=frame.getFirstChild();value!=null;value=value.getNextSibling()){
                        if(!(value instanceof Element e)){continue;}String text=e.getTextContent();
                        switch(e.getTagName()){
                            case "x"->x=Double.parseDouble(text);case "y"->y=Double.parseDouble(text);
                            case "kx"->kx=Double.parseDouble(text);case "ky"->ky=Double.parseDouble(text);
                            case "sx"->sx=Double.parseDouble(text);case "sy"->sy=Double.parseDouble(text);
                            case "a"->a=Double.parseDouble(text);case "f"->f=Integer.parseInt(text);
                            case "i"->image=text.replace("IMAGE_REANIM_","").toLowerCase(Locale.ROOT);default->{ }
                        }
                    }
                    poses.add(new Pose(x,y,kx,ky,sx,sy,a,f,image));
                    if(!image.isEmpty() && !parts.containsKey(image)){parts.put(image,load(image+".png"));}
                }
                tracks.add(new Track(name,List.copyOf(poses)));
                if(name.startsWith("anim_")){
                    int start=-1,end=-1;
                    for(int i=0;i<poses.size();i++){if(poses.get(i).show>=0){if(start<0){start=i;}end=i;}else if(start>=0){break;}}
                    if(start>=0){ranges.put(name.substring(5),new int[]{start,end});}
                }
            }
            bubble=load("speechbubble.png");
        }catch(Exception error){System.err.println("疯狂戴夫原版动作读取失败："+error.getClass().getSimpleName());}
    }
    private BufferedImage load(String name)throws java.io.IOException{
        var url=getClass().getResource("/graphics/CrazyDave/"+name);return url==null?null:ImageIO.read(url);
    }
    boolean available(){return ranges.size()>=7 && bubble!=null && parts.get("crazydave_body1")!=null;}
    void draw(Graphics2D graphics,DaveDialogue dialogue){
        if(dialogue==null || dialogue.done()){return;}
        Graphics2D g=(Graphics2D)graphics.create();g.scale(SCALE,SCALE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if(dialogue.showsBubble()){
            if(bubble!=null){g.drawImage(bubble,285,20,null);}else{g.setColor(Color.WHITE);g.fillRoundRect(285,20,284,160,18,18);}
            drawWords(g,dialogue.line().text());g.setFont(new Font("Microsoft YaHei",Font.PLAIN,12));g.setColor(new Color(54,43,32));
            String hint="点击继续";g.drawString(hint,424-g.getFontMetrics().stringWidth(hint)/2,160);
        }
        int[] range=ranges.get(dialogue.action());
        if(range!=null){
            double phase=dialogue.phase();if(dialogue.action().equals("idle")){phase-=Math.floor(phase);}
            double frame=range[0]+(range[1]-range[0])*Math.max(0,Math.min(1,phase));
            for(Track track:tracks){drawPart(g,track,frame);}
        }
        g.dispose();
    }
    private void drawPart(Graphics2D graphics,Track track,double frame){
        if(track.poses.isEmpty()){return;}int i=Math.max(0,Math.min(track.poses.size()-1,(int)frame));
        Pose a=track.poses.get(i),b=track.poses.get(Math.min(i+1,track.poses.size()-1));
        BufferedImage image=parts.get(a.image);if(a.show<0 || a.alpha<=0 || image==null){return;}
        double p=frame-i,x=lerp(a.x,b.x,p),y=lerp(a.y,b.y,p),sx=lerp(a.sx,b.sx,p),sy=lerp(a.sy,b.sy,p);
        double kx=Math.toRadians(angle(a.kx,b.kx,p)),ky=Math.toRadians(angle(a.ky,b.ky,p));
        Graphics2D g=(Graphics2D)graphics.create();g.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,Math.min(1,lerp(a.alpha,b.alpha,p)))));
        g.transform(new AffineTransform(Math.cos(kx)*sx,Math.sin(kx)*sx,-Math.sin(ky)*sy,Math.cos(ky)*sy,x,y));
        g.drawImage(image,0,0,null);g.dispose();
    }
    private static double lerp(double a,double b,double p){return a+(b-a)*p;}
    private static double angle(double a,double b,double p){return a+((b-a+540)%360-180)*p;}
    private static void drawWords(Graphics2D g,String text){
        List<String> lines=new ArrayList<>();g.setFont(new Font("Microsoft YaHei",Font.BOLD,18));
        FontMetrics font=g.getFontMetrics();StringBuilder line=new StringBuilder();
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);boolean punctuation="，。！？；：、）》」』".indexOf(c)>=0;
            if(line.length()>0 && !punctuation && font.stringWidth(line.toString()+c)>TEXT.width){lines.add(line.toString());line.setLength(0);}line.append(c);
        }
        if(line.length()>0){lines.add(line.toString());}int lineHeight=font.getHeight()+3,total=lines.size()*lineHeight;
        int y=TEXT.y+(TEXT.height-total)/2+font.getAscent();g.setColor(new Color(39,31,24));
        for(String value:lines){g.drawString(value,TEXT.x+(TEXT.width-font.stringWidth(value))/2,y);y+=lineHeight;}
    }
}

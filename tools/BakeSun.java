import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.StringReader;
import java.util.*;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

/** 将原版 Sun.reanim 的三层旋转、缩放和透明度预合成为图集，运行时不解析 XML。 */
public final class BakeSun {
    private record Pose(double x,double y,double kx,double ky,double sx,double sy,double alpha) { }
    public static void main(String[] args)throws Exception {
        Path source=Path.of(args[0]),output=Path.of(args[1]);Files.createDirectories(output);
        var xml=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new InputSource(new StringReader("<rig>"+Files.readString(source.resolve("Sun.reanim"))+"</rig>")));
        var tracks=xml.getElementsByTagName("track");int side=160,count=96,columns=8;
        var atlas=new BufferedImage(side*columns,side*(count/columns),BufferedImage.TYPE_INT_ARGB_PRE);
        for(int t=0;t<tracks.getLength();t++){
            Element track=(Element)tracks.item(t);String name=track.getElementsByTagName("name").item(0).getTextContent();
            var image=ImageIO.read(source.resolve(name+".png").toFile());var frames=new ArrayList<Pose>();
            var values=new HashMap<String,Double>();values.put("sx",1.0);values.put("sy",1.0);values.put("a",1.0);
            var nodes=track.getElementsByTagName("t");
            for(int i=0;i<nodes.getLength();i++){
                for(Node field=nodes.item(i).getFirstChild();field!=null;field=field.getNextSibling()){
                    if(field instanceof Element e && !e.getTagName().equals("i")){values.put(e.getTagName(),Double.parseDouble(e.getTextContent()));}
                }
                frames.add(new Pose(v(values,"x"),v(values,"y"),v(values,"kx"),v(values,"ky"),v(values,"sx"),v(values,"sy"),v(values,"a")));
            }
            for(int i=0;i<count;i++){
                double frame=i*(frames.size()-1.0)/count;int index=(int)frame;double p=frame-index;Pose a=frames.get(index),b=frames.get(index+1);
                Graphics2D g=atlas.createGraphics();g.clipRect(i%columns*side,i/columns*side,side,side);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.translate(i%columns*side+side/2.0,i/columns*side+side/2.0);
                double kx=Math.toRadians(m(a.kx,b.kx,p)),ky=Math.toRadians(m(a.ky,b.ky,p)),sx=m(a.sx,b.sx,p),sy=m(a.sy,b.sy,p);
                g.transform(new AffineTransform(Math.cos(kx)*sx,Math.sin(kx)*sx,-Math.sin(ky)*sy,Math.cos(ky)*sy,m(a.x,b.x,p),m(a.y,b.y,p)));
                g.setComposite(AlphaComposite.SrcOver.derive((float)m(a.alpha,b.alpha,p)));g.drawImage(image,0,0,null);g.dispose();
            }
        }
        ImageIO.write(atlas,"png",output.resolve("sun.png").toFile());
        System.out.println("Baked 96 original sun poses (2-second loop).");
    }
    private static double v(Map<String,Double> values,String key){return values.getOrDefault(key,0.0);}
    private static double m(double a,double b,double p){return a+(b-a)*p;}
}

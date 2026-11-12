import java.nio.file.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import java.io.StringReader;

/** 离线提取原射手头部与嘴的相对运动；游戏只读数字，不再解析XML。 */
public final class BakeShooterMotion {
    private record Pose(double x,double y,double sx,double sy,int show){ }
    private BakeShooterMotion(){ }
    public static void main(String[] args)throws Exception{
        Properties data=new Properties();
        String[][] entries={{"PEASHOOTER","tools/plant-motion-reference/PeaShooterSingle.reanim","idle_mouth"},{"SNOW_PEA","tools/plant-motion-reference/SnowPea.reanim","SnowPea_mouth"},{"REPEATER","tools/plant-reference/PeaShooter.reanim","idle_mouth"},{"GATLING_PEA","tools/plant-motion-reference/GatlingPea.reanim","GatlingPea_mouth"}};
        for(String[] entry:entries){
            var factory=DocumentBuilderFactory.newInstance();factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            var document=factory.newDocumentBuilder().parse(new InputSource(new StringReader("<root>"+Files.readString(Path.of(entry[1]))+"</root>")));
            Map<String,List<Pose>> tracks=new HashMap<>();
            for(Node node=document.getDocumentElement().getFirstChild();node!=null;node=node.getNextSibling()){
                if(!(node instanceof Element track)||!track.getTagName().equals("track")){continue;}
                List<Pose> poses=new ArrayList<>();double x=0,y=0,sx=1,sy=1;int show=0;
                for(Node child=track.getFirstChild();child!=null;child=child.getNextSibling()){
                    if(!(child instanceof Element t)||!t.getTagName().equals("t")){continue;}
                    for(Node value=t.getFirstChild();value!=null;value=value.getNextSibling()){
                        if(!(value instanceof Element element)){continue;}String text=element.getTextContent();
                        switch(element.getTagName()){case "x"->x=Double.parseDouble(text);case "y"->y=Double.parseDouble(text);case "sx"->sx=Double.parseDouble(text);case "sy"->sy=Double.parseDouble(text);case "f"->show=Integer.parseInt(text);default->{ }}
                    }poses.add(new Pose(x,y,sx,sy,show));
                }tracks.put(track.getElementsByTagName("name").item(0).getTextContent(),poses);
            }
            List<Pose> marker=tracks.get("anim_shooting"),faces=tracks.get("anim_face"),mouths=tracks.get(entry[2]);int first=0;
            while(marker.get(first).show<0){first++;}int last=first;while(last+1<marker.size() && marker.get(last+1).show>=0){last++;}
            Pose base=faces.get(first),baseMouth=mouths.get(first);data.setProperty(entry[0]+".count",""+(last-first+1));
            for(int i=first;i<=last;i++){
                Pose face=faces.get(i),mouth=mouths.get(i);double sx=face.sx/base.sx,sy=face.sy/base.sy;
                double dx=face.x-base.x+45*(face.sx-base.sx),dy=face.y-base.y+40*(face.sy-base.sy);
                double lip=(mouth.x-face.x)-(baseMouth.x-base.x)*sx;
                data.setProperty(entry[0]+"."+(i-first),String.format(Locale.ROOT,"%.7f,%.7f,%.7f,%.7f,%.7f",sx-1,sy-1,dx,dy,lip));
            }System.out.println("Extracted "+entry[0]+" original head/mouth trajectory: "+(last-first+1)+" samples");
        }
        Path output=Path.of("resources/graphics/Plants/SmoothMotion/shooting.properties");try(var writer=Files.newBufferedWriter(output)){data.store(writer,"Relative original reanim face/mouth motion; existing GIF body and shape retained");}
    }
}

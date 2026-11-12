import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
/** 离线核对原始骨骼尺寸，正常运行不需要此工具。 */
public final class MeasureNativeActors {
    public static void main(String[] args)throws Exception{
        Class<?> tool=Class.forName("BakeZombieSprites");var constructor=tool.getDeclaredConstructors()[0];constructor.setAccessible(true);Object baker=constructor.newInstance(Path.of("tools/zombie-reference"),Path.of("out/measure"));
        var imagesField=tool.getDeclaredField("images");imagesField.setAccessible(true);
        @SuppressWarnings("unchecked") Map<String,BufferedImage> images=(Map<String,BufferedImage>)imagesField.get(baker);
        var read=tool.getDeclaredMethod("read",Path.class);read.setAccessible(true);var marker=tool.getDeclaredMethod("markerRange",List.class,String.class);marker.setAccessible(true);var bounds=tool.getDeclaredMethod("heavyBounds",List.class,double.class,String.class);bounds.setAccessible(true);
        Map<String,Path> parts=new HashMap<>();List<Path> rigs;
        try(var walk=Files.walk(Path.of("tools"))){var files=walk.filter(Files::isRegularFile).toList();rigs=files.stream().filter(p->p.toString().endsWith(".reanim") && !p.toString().contains("charred")).toList();for(Path file:files){if(file.toString().endsWith(".png")){parts.putIfAbsent(file.getFileName().toString().replace(".png","").toUpperCase(Locale.ROOT),file);}}}
        for(Path rig:rigs){
            String name=rig.getFileName().toString();String xml=Files.readString(rig);var matcher=java.util.regex.Pattern.compile("<i>IMAGE_REANIM_([^<]+)</i>").matcher(xml);
            while(matcher.find()){String key=matcher.group(1).toUpperCase(Locale.ROOT);if(!images.containsKey(key) && parts.containsKey(key)){images.put(key,ImageIO.read(parts.get(key).toFile()));}}
            try{
                List<?> tracks=(List<?>)read.invoke(null,rig);String action=xml.contains("<name>anim_full_idle</name>")?"full_idle":name.contains("SunShroom")?"bigidle":name.startsWith("Zombie")?"walk":"idle";
                int[] range=(int[])marker.invoke(null,tracks,action);var rect=(java.awt.geom.Rectangle2D)bounds.invoke(baker,tracks,(double)range[0],name.contains("gargantuar")?"garg":name.contains("Coffeebean")?"coffee":"measure");
                Class<?> trackClass=Class.forName("BakeZombieSprites$Track"),poseClass=Class.forName("BakeZombieSprites$Pose");var at=tool.getDeclaredMethod("at",trackClass,double.class);at.setAccessible(true);var draw=tool.getDeclaredMethod("draw",java.awt.Graphics2D.class,poseClass,String.class);draw.setAccessible(true);
                BufferedImage canvas=new BufferedImage(800,800,BufferedImage.TYPE_INT_ARGB_PRE);var g=canvas.createGraphics();g.translate(300,300);
                for(Object track:tracks){draw.invoke(baker,g,at.invoke(null,track,(double)range[0]),null);}g.dispose();int top=800,bottom=-1,left=800,right=-1;
                for(int y=0;y<800;y++){for(int x=0;x<800;x++){if((canvas.getRGB(x,y)>>>24)>180){top=Math.min(top,y);bottom=Math.max(bottom,y);left=Math.min(left,x);right=Math.max(right,x);}}}
                System.out.printf(Locale.ROOT,"%s\t%d\t%d\t%.2f%n",name,right-left+1,bottom-top+1,(bottom-top+1)*.82);
            }catch(Exception error){System.out.println(name+"\tmissing action/parts");}
        }
    }
}

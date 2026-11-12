import java.io.File;
import javax.imageio.ImageIO;
import org.w3c.dom.Node;
/** 开发时核对原素材画布、帧数和播放时长。 */
public final class InspectGif {
    public static void main(String[] args)throws Exception{
        for(String path:args){try(var in=ImageIO.createImageInputStream(new File(path))){var reader=ImageIO.getImageReaders(in).next();reader.setInput(in);int frames=reader.getNumImages(true),ms=0;
            for(int i=0;i<frames;i++){Node root=reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling()){if(n.getNodeName().equals("GraphicControlExtension")){ms+=Integer.parseInt(n.getAttributes().getNamedItem("delayTime").getNodeValue())*10;}}}
            var first=reader.read(0);System.out.println(new File(path).getName()+" "+first.getWidth()+"x"+first.getHeight()+" frames="+frames+" ms="+ms);reader.dispose();}}
    }
}

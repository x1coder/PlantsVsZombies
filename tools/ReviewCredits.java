package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
public final class ReviewCredits {
    public static void main(String[] args)throws Exception {
        var art=new CreditsArt();double[] times={28.8,29,29.3,38.2,38.4,38.6,43.4,43.6,43.9,83.8,84,84.3,92.4,92.6,92.9,142.7,142.9,143.2};
        var sheet=new BufferedImage(800,200*((times.length+2)/3),BufferedImage.TYPE_INT_RGB);var out=sheet.createGraphics();
        for(int i=0;i<times.length;i++){var frame=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);art.draw(frame,times[i]);out.drawImage(frame,i%3*266,i/3*200,266,200,null);out.setColor(Color.RED);out.drawString(Double.toString(times[i]),i%3*266+5,i/3*200+15);}
        out.dispose();Files.createDirectories(Path.of("out/polish-review"));ImageIO.write(sheet,"png",Path.of("out/polish-review/credits-before.png").toFile());
    }
}

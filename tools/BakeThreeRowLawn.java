import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** 原版三行草坪的颜色图与透明遮罩组合；仅开发时运行。 */
public final class BakeThreeRowLawn {
    private BakeThreeRowLawn() { }
    public static void main(String[] args) throws Exception {
        BufferedImage color = ImageIO.read(new File(args[0])), mask = ImageIO.read(new File(args[1]));
        if (color.getWidth() != mask.getWidth() || color.getHeight() != mask.getHeight()) { throw new IllegalArgumentException("颜色与遮罩尺寸不一致"); }
        BufferedImage result = new BufferedImage(color.getWidth(), color.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < result.getHeight(); y++) { for (int x = 0; x < result.getWidth(); x++) {
            int m = mask.getRGB(x, y), alpha = Math.min(m >>> 24, m & 255);
            result.setRGB(x, y, alpha << 24 | color.getRGB(x, y) & 0xffffff);
        } }
        ImageIO.write(result, "png", new File(args[2]));
        System.out.println("Baked native three-row lawn: " + result.getWidth() + "x" + result.getHeight());
    }
}

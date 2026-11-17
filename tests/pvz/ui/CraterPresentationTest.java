package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import pvz.model.PlantPlacement;

/** 检查每种地面的弹坑选帧、原点、完整尺寸和水面浮动。 */
public final class CraterPresentationTest {
    private CraterPresentationTest() { }

    public static void main(String[] args) throws Exception {
        GameAssets assets = new GameAssets();
        boolean fallback = Boolean.getBoolean("pvz.assets.disabled");
        BufferedImage sheet = new BufferedImage(400,420,BufferedImage.TYPE_INT_RGB);
        Graphics2D gallery = sheet.createGraphics();
        for(int terrain=0;terrain<4;terrain++){
            boolean night=terrain%2==1, water=terrain>=2;
            gallery.setColor(water?(night?new java.awt.Color(32,72,104):new java.awt.Color(40,155,178))
                    :night?new java.awt.Color(27,57,60):new java.awt.Color(76,140,49));
            gallery.fillRect(0,terrain*105,400,105);
            gallery.setColor(java.awt.Color.WHITE);
            gallery.drawString((water?"Pool":"Lawn")+(night?" night":" day"),10,terrain*105+19);
            for(int stage=0;stage<2;stage++){
                double remaining=stage==0?180:60;
                BufferedImage actual=paint(assets,remaining,0,night,water);
                if(!fallback){check(same(actual,original(assets,stage!=0,night,water)),"原版对应帧、位置与比例");}
                int cropX=(int)PlantPlacement.projectX(water,2,-8)-8;
                int cropY=(int)PlantPlacement.projectRowY(water,2,40)-8;
                gallery.drawImage(actual.getSubimage(cropX,cropY,124,81),105+stage*143,terrain*105+13,null);
            }
        }
        gallery.dispose();
        check(!same(paint(assets,100,0,false,true),paint(assets,100,1,false,true)),"泳池弹坑轻微上下浮动");
        check(!same(paint(assets,100,0,true,false),paint(assets,.1,0,true,false)),"弹坑最后逐渐透明");
        Path dir=Path.of("out","proofs");Files.createDirectories(dir);
        ImageIO.write(sheet,"png",dir.resolve(fallback?"crater-stages-fallback.png":"crater-stages.png").toFile());
        System.out.println("PASS: single-cell crater/day/night/water stages, water bob and final fade");
    }

    private static BufferedImage paint(GameAssets assets,double remaining,double time,boolean night,boolean water){
        BufferedImage image=surface();
        Graphics2D g=image.createGraphics();
        DoomShroomArt.crater(assets,g,2,2,remaining,time,night,water,water);
        g.dispose();
        return image;
    }

    private static BufferedImage original(GameAssets assets,boolean fading,boolean night,boolean water){
        GameAssets.Key key=water?(night?GameAssets.Key.CRATER_WATER_NIGHT:GameAssets.Key.CRATER_WATER_DAY)
                :fading?GameAssets.Key.CRATER_FADING:GameAssets.Key.CRATER_GROUND;
        BufferedImage source=assets.image(key);
        check(source!=null && source.getWidth()==(water?170:180),"原图包含并排两帧");
        int width=source.getWidth()/2,height=source.getHeight();
        double dy=water?42:40;
        double left=PlantPlacement.projectX(water,2,-8),top=PlantPlacement.projectRowY(water,2,dy);
        BufferedImage image=surface();
        Graphics2D g=image.createGraphics();
        g.translate(left,top);
        g.scale((PlantPlacement.projectX(water,2,width-8)-left)/width,
                (PlantPlacement.projectRowY(water,2,dy+height)-top)/height);
        g.drawImage(source.getSubimage((water?fading:night)?width:0,0,width,height),0,0,null);
        g.dispose();
        return image;
    }

    private static BufferedImage surface(){
        return new BufferedImage(400,300,BufferedImage.TYPE_INT_ARGB_PRE);
    }

    private static boolean same(BufferedImage a,BufferedImage b){
        for(int y=0;y<a.getHeight();y++){
            for(int x=0;x<a.getWidth();x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){return false;}}
        }
        return true;
    }
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

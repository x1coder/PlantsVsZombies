package pvz.ui;

import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioSystem;
import pvz.model.GameConfig;
import pvz.model.GameModel;
import pvz.model.Jalapeno;
import pvz.model.PlantType;

/** 从真实卡片点击到整行火焰，检查火焰不只出现在种植格附近。 */
public final class JalapenoPresentationTest {
    public static void main(String[] args) throws Exception {
        boolean fallback=Boolean.getBoolean("pvz.assets.disabled");
        GameAssets assets=new GameAssets();
        GameModel model=GameModel.survival(54);
        GamePanel panel=new GamePanel(model,assets,()->{});
        panel.setSize(1160,680);
        model.startIntro();
        for(int i=0;i<180;i++){model.update(.02);}
        var card=SeedChooserArt.gridBounds(model.getSelectablePlants().indexOf(PlantType.JALAPENO));
        click(panel,(int)card.getCenterX(),(int)card.getCenterY());
        check(model.getBankPlants().contains(PlantType.JALAPENO),"从卡池点击辣椒");
        for(PlantType plant:model.getSelectablePlants()){
            if(model.getBankPlants().size()==8){break;}
            if(plant!=PlantType.JALAPENO){model.toggleSeed(plant);}
        }
        check(pvz.SeedTestSupport.confirm(model),"确认后卡片留在槽内");
        for(int i=0;i<220;i++){model.update(.02);}
        click(panel,GamePanel.CARD_X+25,GamePanel.CARD_Y+30);
        click(panel,GamePanel.lawnViewX(4.5*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(2.5*GameConfig.CELL_HEIGHT));
        check(model.getPlant(2,4) instanceof Jalapeno,"点槽种植");
        for(int i=0;i<44;i++){model.update(.02);}
        BufferedImage fuse=capture(panel);
        for(int i=0;i<18;i++){model.update(.02);}
        BufferedImage fire=capture(panel);
        for(int x:new int[]{150,400,680,970}){
            int warm=0;
            for(int y=355;y<445;y++){
                for(int col=x;col<x+50;col++){
                    int p=fire.getRGB(col,y),r=p>>16&255,g=p>>8&255,b=p&255;
                    if(p!=fuse.getRGB(col,y) && r>220 && g>95 && r-b>40){warm++;}
                }
            }
            check(warm>40,"火焰从左侧覆盖到右侧 x="+x+" count="+warm);
        }
        if(!fallback){
            check(assets.has(GameAssets.Key.JALAPENO_CARD) && assets.has(GameAssets.Key.JALAPENO_FUSE),"卡片和蓄力原图");
            try(var wav=AudioSystem.getAudioInputStream(JalapenoPresentationTest.class.getResource("/audio/jalapeno.wav"))){
                check(wav.getFormat().getSampleSizeInBits()==16 && wav.getFrameLength()>10000,"原版辣椒 PCM");
            }
        }
        Path out=Path.of("out","proofs");Files.createDirectories(out);
        String suffix=fallback?"-fallback.png":".png";
        ImageIO.write(fuse,"png",out.resolve("jalapeno-fuse"+suffix).toFile());
        ImageIO.write(fire,"png",out.resolve("jalapeno-row-fire"+suffix).toFile());
        System.out.println("PASS: Jalapeno card click, original or fallback fuse and fire across the entire lane");
    }
    private static BufferedImage capture(GamePanel panel){
        var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();panel.paint(g);g.dispose();return image;
    }
    private static void click(GamePanel panel,int x,int y){
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));
    }
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

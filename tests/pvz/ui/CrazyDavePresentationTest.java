package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;
import pvz.audio.AudioManager;

/** 使用真实原骨骼和玻璃面板输出截图，检查绘制与模态输入，而非另画一个示意角色。 */
public final class CrazyDavePresentationTest {
    private CrazyDavePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");
        SwingUtilities.invokeAndWait(()->{try{verify();}catch(Exception error){throw new IllegalStateException(error);}});
        System.out.println("PASS: original Dave rig/parts, all dialogue pages, frozen backdrop, overlay continue/skip and immediate close");
    }
    private static void verify()throws Exception{
        CrazyDaveArt art=new CrazyDaveArt();check(art.available(),"完整原版戴夫骨骼、图片和气泡可用");
        for(DaveDialogue.Scene scene:DaveDialogue.Scene.values()){
            DaveDialogue dialogue=new DaveDialogue(scene);dialogue.next();
            for(int page=0;page<DaveDialogue.lines(scene).size();page++){
                dialogue.update(.26);BufferedImage image=paint(art,dialogue);
                int actor=0,bubble=0;
                for(int y=0;y<680;y+=3){for(int x=0;x<650;x+=3){if((image.getRGB(x,y)>>>24)!=0){if(x<300){actor++;}else if(y<215){bubble++;}}}}
                check(actor>1500 && bubble>1500,"每句使用真实角色和气泡");
                ImageIO.write(image,"png",Path.of("out","dave-"+scene.name().toLowerCase()+"-"+page+".png").toFile());dialogue.next();
            }
        }
        try(AudioManager audio=new AudioManager()){
            GameModel game=new GameModel(LevelConfig.NINTH,42);game.startIntro();
            JRootPane root=new JRootPane();root.setSize(1160,680);
            GamePanel board=new GamePanel(game);root.setContentPane(board);root.doLayout();board.doLayout();
            int[] saved={0},closed={0};CrazyDaveOverlay overlay=new CrazyDaveOverlay(art,audio,owner->saved[0]++);root.setGlassPane(overlay);root.doLayout();
            check(overlay.open(game,DaveDialogue.Scene.NIGHT,()->closed[0]++),"首次打开");
            check(!overlay.open(game,DaveDialogue.Scene.BOSS,()->{}),"不能叠出第二个戴夫");
            overlay.advance(.8);overlay.advance(.3);
            BufferedImage shot=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=shot.createGraphics();overlay.paint(g);g.dispose();
            ImageIO.write(shot,"png",Path.of("out/dave-night-overlay.png").toFile());
            double time=game.getIntroTime();game.update(.02);check(time==game.getIntroTime(),"背景预览暂停");
            overlay.next();check(game.getDaveDialogue().page()==1,"立即切下一句");
            overlay.skip();check(!overlay.active() && !overlay.isVisible() && closed[0]==1 && saved[0]>2,"退出隐藏、保存、恢复回调各正常");
            check(overlay.open(game,DaveDialogue.Scene.NIGHT,()->{}),"再次进入可以重新播放");
            check(game.getDaveDialogue().page()==0,"已完成的对话重播从第一页开始");overlay.skip();
        }
    }
    private static BufferedImage paint(CrazyDaveArt art,DaveDialogue dialogue){
        BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();art.draw(g,dialogue);g.dispose();return image;
    }
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

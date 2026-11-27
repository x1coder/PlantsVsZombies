package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 验证画面遮挡、原素材阳光和换镜无旧舞者，再验证小游戏的胜利音效调度。 */
public final class PresentationPolishTest {
    private PresentationPolishTest(){ }
    public static void main(String[] args)throws Exception {
        System.setProperty("pvz.audio.disabled","true");Path dir=Path.of("out/polish-review");Files.createDirectories(dir);
        GameAssets assets=new GameAssets();assets.prepareGameplay();GameModel game=GameModel.iZombie(42);
        game.addZombie(new NormalZombie(2,360));GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        BufferedImage board=paint(panel);ImageIO.write(board,"png",dir.resolve("i-zombie.png").toFile());
        int lineX=GamePanel.lawnViewX(360),covered=0;
        for(int y=GamePanel.lawnViewY(2*82-10);y<GamePanel.lawnViewY(3*82-20);y++){
            if((board.getRGB(lineX,y)&0xffffff)!=0xbf2621){covered++;}
        }
        check(covered>30,"僵尸身体遮挡地面红线");
        var sunArt=new SunArt();var suns=new BufferedImage(640,160,BufferedImage.TYPE_INT_RGB);var g=suns.createGraphics();g.setColor(new Color(64,122,39));g.fillRect(0,0,640,160);
        for(int i=0;i<8;i++){check(sunArt.draw(g,i*80,45,65,65,i*.25),"原版阳光图集已打包");}g.dispose();ImageIO.write(suns,"png",dir.resolve("sun-poses.png").toFile());
        try(AudioManager audio=new AudioManager()){
            int[] wins={0};IZombiePanel[] holder={null};
            SwingUtilities.invokeAndWait(()->{
                try{
                    IZombiePanel zombiePanel=new IZombiePanel(assets,audio,model->{for(GameEvent event:model.drainEvents()){if(event==GameEvent.WIN){try{check(field(audio,"requestedScene")==AudioManager.Scene.STOPPED,"胜利音效排在停背景音乐之后");}catch(Exception e){throw new IllegalStateException(e);}wins[0]++;audio.play(AudioManager.Cue.WIN);}}},()->{},()->{});holder[0]=zombiePanel;
                    zombiePanel.start();zombiePanel.stop();GameModel battle=(GameModel)field(zombiePanel,"game");Arrays.fill((double[])field(battle.getIZombieChallenge(),"brains"),0);
                    ((FrameClock)field(zombiePanel,"clock")).advance(System.nanoTime()-40_000_000,false);call(zombiePanel,"tick");call(zombiePanel,"tick");
                    check(battle.getState()==GameState.WON && wins[0]==1,"吃完五脑只触发一次胜利音效");
                }catch(Exception e){throw new IllegalStateException(e);}finally{if(holder[0]!=null){holder[0].stop();}}
            });
        }
        credits(dir);
        System.out.println("PASS: ground line behind zombies, original 96-pose suns, real I-Zombie tick victory ordering/once, all timeline cuts and history-independent credits frames");
    }
    private static void credits(Path dir)throws Exception {
        var art=new CreditsArt();var reused=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);
        double[] times={204/7.0,264/7.0,337/7.0,57.142+124/7.0,57.142+188/7.0,57.142+248/7.0,112+124/7.0,112+216/7.0,112+299/7.0};
        var sheet=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);var g=sheet.createGraphics();
        for(int i=0;i<times.length;i++){
            art.draw(reused,Math.max(0,times[i]-4));art.draw(reused,times[i]);
            var fresh=new BufferedImage(800,600,BufferedImage.TYPE_INT_RGB);art.draw(fresh,times[i]);check(Arrays.equals(pixels(reused),pixels(fresh)),"转场画面不依赖上一镜头："+times[i]);
            g.drawImage(reused,i%3*266,i/3*200,266,200,null);
        }
        g.dispose();ImageIO.write(sheet,"png",dir.resolve("credits-cuts.png").toFile());
        // 在白天草坪切泳池的那一帧，旧舞群即使仍在素材的显示区间内，也不再参与合成。
        @SuppressWarnings("unchecked") Map<String,Object> rigs=(Map<String,Object>)field(art,"rigs");Object rig=rigs.get("credits_main");
        @SuppressWarnings("unchecked") java.util.List<Object> tracks=(java.util.List<Object>)field(rig,"tracks");
        var all=new ArrayList<>(tracks);art.draw(reused,204.01/7.0);int[] before=pixels(reused).clone();
        try{
            tracks.removeIf(t->{try{var method=t.getClass().getDeclaredMethod("name");method.setAccessible(true);return Set.of("Background","attacher__ZombieArmy").contains(method.invoke(t));}catch(Exception e){throw new IllegalStateException(e);}});
            art.draw(reused,204.01/7.0);check(Arrays.equals(before,pixels(reused)),"切镜时旧背景和旧舞群没有叠成残影");
        }finally{tracks.clear();tracks.addAll(all);}
    }
    private static int[] pixels(BufferedImage image){return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();}
    private static BufferedImage paint(JPanel panel){var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void call(Object owner,String name)throws Exception{var m=owner.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(owner);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

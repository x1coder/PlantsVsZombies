package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioSystem;
import pvz.model.*;

/** 用真实鼠标种坚果、搭梯和铲除，检查缩放、原生动画与素材缺失后备画面。 */
public final class LadderPresentationTest {
    private LadderPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            check(assets.ladderArt.stateCount()==45 && assets.has(GameAssets.Key.LADDER_ZOMBIE) && assets.has(GameAssets.Key.LADDER_PLACED),"持梯三档、放梯、空手、断臂和死亡图集齐全");
        }
        for(double scale:new double[]{.75,1,1.5}){clicks(assets,scale);}
        BufferedImage chart=new BufferedImage(1200,265,BufferedImage.TYPE_INT_RGB);Graphics2D g=chart.createGraphics();g.setColor(new Color(142,179,98));g.fillRect(0,0,1200,265);
        for(int i=0;i<6;i++){
            LadderZombie z=new LadderZombie(2,90+i*200);if(i==1){z.hitByProjectile(200,false);}if(i==2){z.hitByProjectile(400,false);}if(i>=3){z.hitByProjectile(500,false);}if(i==4){z.hitByFumes(200);}
            if(i==5){VisualEffect e=VisualEffect.zombieDeath(z,1);e.update(.6);assets.ladderArt.effect(g,e,z.getX(),235,true);}
            else{check(assets.ladderArt.zombie(g,z,235,1,false),"每一档均有可绘制角色");}
        }g.dispose();ImageIO.write(chart,"png",proof("ladder-poses").toFile());
        try(var audio=AudioSystem.getAudioInputStream(LadderPresentationTest.class.getResource("/audio/ladderplace.wav"))){check(audio.getFrameLength()>1000 && audio.getFormat().getSampleSizeInBits()==16,"原版架梯PCM可由JDK读取");}
        System.out.println("PASS: 45 native ladder states or fallback, actual nut/ladder/shovel clicks at 75/100/150%, shared visible climbing, death/drop frames and original ladder PCM");
    }
    private static void clicks(GameAssets assets,double scale)throws Exception{
        GameModel model=GameModel.survival(42);model.start();set(model.getWaves(),"timer",100000.0);GamePanel panel=new GamePanel(model,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        tap(panel,GamePanel.CARD_X+3*GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+25);cell(panel,2,3);Plant wall=model.getPlant(2,3);check(wall instanceof WallNut,"实际点击坚果卡与格子");
        LadderZombie z=new LadderZombie(2,wall.getX()+47);model.addZombie(z);step(model,.24);check(z.isPlacingLadder(),"播放原生架设姿势");
        if(scale==1){capture(panel,"ladder-placing");}
        step(model,.9);check(model.getLadderAt(2,3)!=null && z.isClimbingLadder() && z.getLadderAltitude()>40,"梯子和僵尸出现在同一支撑植物处");
        if(scale==1){capture(panel,"ladder-climbing");}
        panel.selectShovel();cell(panel,2,3);check(model.getLadders().isEmpty() && model.getPlant(2,3)==null,"真实鼠标铲除时梯子立即移除");step(model,.1);check(z.getLadderAltitude()>0,"画面留出落下过程");step(model,.4);check(z.getLadderAltitude()==0,"自然回到地面");
    }
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",proof(name).toFile());}
    private static Path proof(String name){return Path.of("out/"+name+(Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"")+".png");}
    private static void cell(GamePanel panel,int row,int col){tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel model,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){model.update(.02);}}
    private static void set(Object object,String field,Object value)throws Exception{var f=object.getClass().getDeclaredField(field);f.setAccessible(true);f.set(object,value);}
    private static void check(boolean good,String message){if(!good){throw new AssertionError(message);}}
}

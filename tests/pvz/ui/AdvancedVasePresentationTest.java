package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 使用真实原素材绘制，并通过实际点击部署进阶卡，检查新巨人的待机/攻击/死亡。 */
public final class AdvancedVasePresentationTest {
    private AdvancedVasePresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();Path dir=Path.of("out/advanced-review");Files.createDirectories(dir);
        GameModel iz=GameModel.iZombie(42);GamePanel board=new GamePanel(iz,assets,()->{});board.setSize(1160,680);capture(board,dir.resolve("zombie-cards.png"));
        var field=GamePanel.class.getDeclaredField("iZombieArt");field.setAccessible(true);
        // 只要卡片已出现在实际界面，后续绘制应直接复用缓存，不反复解码/缩放图鉴。
        var artField=IZombieArt.class.getDeclaredField("cards");artField.setAccessible(true);Object art=field.get(board);var cards=(java.util.Map<?,?>)artField.get(art);check(cards.size()==3,"三张僵尸卡已缓存");for(Object image:cards.values()){check(((BufferedImage)image).getWidth()==256,"四倍清晰原姿态卡");}
        GameModel game=GameModel.vasebreaker(42,true);GamePanel v=new GamePanel(game,assets,()->{});v.setSize(1160,680);capture(v,dir.resolve("advanced-start.png"));
        for(PlantType type:new PlantType[]{PlantType.REPEATER,PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.FUME_SHROOM,PlantType.HYPNO_SHROOM}){
            var vase=game.getVaseChallenge().vases().stream().filter(s->s.plant()==type).findFirst().orElseThrow();check(game.getVaseChallenge().open(game,vase.row(),vase.col()),"原锤子开罐");for(int i=0;i<11;i++){game.update(.02);}
            var packet=game.getVaseChallenge().packets().stream().filter(p->p.type()==type).findFirst().orElseThrow();click(v,GamePanel.lawnViewX(packet.x()),GamePanel.lawnViewY(packet.y()));click(v,GamePanel.lawnViewX(47),GamePanel.lawnViewY(type==PlantType.REPEATER?40:type==PlantType.THREEPEATER?120:type==PlantType.STARFRUIT?200:type==PlantType.FUME_SHROOM?280:360));
            int row=type==PlantType.REPEATER?0:type==PlantType.THREEPEATER?1:type==PlantType.STARFRUIT?2:type==PlantType.FUME_SHROOM?3:4;check(game.getPlant(row,0)!=null && game.getPlant(row,0).getType()==type,"实际鼠标种植新掉落卡："+type);
        }
        capture(v,dir.resolve("advanced-planted.png"));
        var h=GameAssets.class.getDeclaredField("heavyArt");h.setAccessible(true);HeavyZombieArt heavy=(HeavyZombieArt)h.get(assets);
        check(assets.characterPortrait(GameAssets.Key.RED_SIGN_GARG)!=null,"图鉴使用自己的红眼告示牌头像");
        BufferedImage poses=new BufferedImage(1600,620,BufferedImage.TYPE_INT_RGB);Graphics2D g=poses.createGraphics();g.setColor(new Color(93,127,73));g.fillRect(0,0,1600,620);
        for(int i=0;i<5;i++){
            var giant=new RedEyeSignGargantuarZombie(2,i==3?3.5*GameConfig.CELL_WIDTH+40:i==4?650:0);if(i>0){giant.takeDamage(i==1 || i==3?6000:11000);}
            if(i>=3){GameModel scene=GameModel.iZombie(1);giant.update(.02,scene);giant.update(i==3?1:.55,scene);check(giant.getGargantuarState()==(i==3?GargantuarZombie.State.SMASHING:GargantuarZombie.State.THROWING),"真实触发砸击/投掷动作："+i+"/"+giant.getGargantuarState());}
            Graphics2D cell=(Graphics2D)g.create();cell.translate(150+i*320-giant.getX(),275);check(heavy.zombie(cell,giant,0,i*.3,i==0),"红眼告示牌各受损阶段及攻击");cell.dispose();
            VisualEffect death=VisualEffect.zombieDeath(giant,0);death.update(i*.45);cell=(Graphics2D)g.create();cell.translate(150+i*320,585);check(heavy.effect(cell,death,0,0,true),"死亡保留红眼和告示牌");cell.dispose();
        }
        g.dispose();ImageIO.write(poses,"png",dir.resolve("red-sign-poses.png").toFile());
        System.out.println("PASS: crisp cached original zombie packets, actual advanced vase card clicks/shared plants and native red sign/own almanac portrait/death; captures out/advanced-review");
    }
    private static void capture(GamePanel panel,Path file)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",file.toFile());}
    private static void click(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

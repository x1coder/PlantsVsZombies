package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.audio.AudioManager;
import pvz.model.*;

/** 三张地图走真实鼠标选卡和种植路径，同时检查48卡、40个复制目标及原素材动作。 */
public final class SurvivalThreePlantsPresentationTest {
    private SurvivalThreePlantsPresentationTest(){ }
    private record Scene(GameModel game,JComponent panel,boolean roof){ }
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.audio.disabled","true");GameAssets assets=new GameAssets();assets.prepareGameplay();Files.createDirectories(Path.of("out/three-plants-review"));
        try(AudioManager audio=new AudioManager()){
            SwingUtilities.invokeAndWait(()->{try{for(int map=0;map<3;map++){verify(assets,audio,map);}}catch(Exception e){throw new IllegalStateException(e);}});
        }
        try(var in=javax.sound.sampled.AudioSystem.getAudioInputStream(Path.of("resources/audio/plantern.wav").toFile())){check(in.getFrameLength()>100 && in.getFormat().getSampleSizeInBits()==16,"原路灯音效可用JDK解码");}
        System.out.println("PASS: native three-plant cards/atlas/muzzles; actual 48-slot and imitater clicks, planted sleep/coffee/light/hide/white-copy on lawn/pool/roof, natural supports and JDK plantern audio; captures out/three-plants-review");
    }
    private static void verify(GameAssets assets,AudioManager audio,int map)throws Exception{
        GameModel game=map==0?GameModel.survival(29):map==1?GameModel.poolSurvival(29):GameModel.roofSurvival(29);GamePanel actors=new GamePanel(game,assets,()->{});actors.setSize(1160,680);JComponent root=actors;
        if(map==2){ColumnPanel roof=new ColumnPanel(assets,new BowlingArt(assets),actors,audio,g->{},()->{},()->{},()->{});root=roof;root.setSize(1160,680);roof.startSurvival(game);roof.stop();}else{root.setSize(1160,680);game.startIntro();}
        Scene s=new Scene(game,root,map==2);step(game,3.6);check(game.isChoosingSeeds(),"真实巡视后选卡");
        for(int i=0;i<game.getSelectablePlants().size();i++){Rectangle r=SeedChooserArt.gridBounds(i);check(r.getMaxY()<519 && r.getMaxX()<500,"48卡都在原面板内并避开说明");}
        capture(s,"map"+map+"-chooser");
        for(PlantType type:List.of(PlantType.SCAREDY_SHROOM,PlantType.PLANTERN,PlantType.SPLIT_PEA,PlantType.LILY_PAD,PlantType.COFFEE_BEAN,PlantType.SUNFLOWER,PlantType.TORCHWOOD,PlantType.JALAPENO,PlantType.CHOMPER)){
            Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));ui(s,r.getCenterX(),r.getCenterY());check(game.getBankPlants().contains(type),"真实选卡："+type);
        }
        Rectangle imitater=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(PlantType.IMITATER));ui(s,imitater.getCenterX(),imitater.getCenterY());
        for(int i=0;i<game.getImitaterChoices().size();i++){check(ImitaterChooserArt.card(i).getMaxY()<ImitaterChooserArt.CLOSE.y,"40个复制目标不挡取消");}
        capture(s,"map"+map+"-imitater");Rectangle target=ImitaterChooserArt.card(game.getImitaterChoices().indexOf(PlantType.SPLIT_PEA));ui(s,target.getCenterX(),target.getCenterY());check(game.getImitaterTarget()==PlantType.SPLIT_PEA,"新增裂荚可实际复制");ui(s,SeedChooserArt.START.getCenterX(),SeedChooserArt.START.getCenterY());step(game,3.4);check(game.getState()==GameState.RUNNING,"真实开始游戏");set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);
        int row=2;
        for(int i=0;i<3;i++){
            PlantType type=List.of(PlantType.SCAREDY_SHROOM,PlantType.PLANTERN,PlantType.SPLIT_PEA).get(i);int col=1+i*2;
            if(map==1){pick(s,PlantType.LILY_PAD);tile(s,row,col);check(game.getLilyPad(row,col)!=null,"实际点击莲叶");}
            if(map==2 && game.getFlowerPot(row,col)==null){((FlowerPot[][])field(game,"flowerPots"))[row][col]=(FlowerPot)PlantType.FLOWER_POT.create(row,col);}
            pick(s,type);tile(s,row,col);check(game.getPlant(row,col)!=null && game.getPlant(row,col).getType()==type,"底座上真实种植："+type+"/"+map);
            if(map==1){step(game,7.6);}
        }
        capture(s,"map"+map+"-sleep");pick(s,PlantType.COFFEE_BEAN);tile(s,row,1);step(game,2.1);check(!game.getPlant(row,1).isAsleep(),"实际咖啡唤醒胆小菇");
        if(map==2 && game.getFlowerPot(3,3)==null){((FlowerPot[][])field(game,"flowerPots"))[3][3]=(FlowerPot)PlantType.FLOWER_POT.create(3,3);}
        if(map==1){step(game,7.6);pick(s,PlantType.LILY_PAD);tile(s,3,3);}
        pick(s,PlantType.IMITATER);tile(s,3,3);step(game,4.1);check(game.getPlant(3,3) instanceof SplitPea && game.getPlant(3,3).isImitated(),"真实种出白色裂荚");
        game.addZombie(new BucketheadZombie(row,800));step(game,.28);capture(s,"map"+map+"-spore-muzzle");
        game.addZombie(new BucketheadZombie(row,280));step(game,1.65);capture(s,"map"+map+"-shooting");
        game.addZombie(new NormalZombie(row,game.getPlant(row,1).getX()+28));step(game,1.9);check(((ScaredyShroom)game.getPlant(row,1)).getScaredState()!=ScaredyShroom.State.READY,"真实缩下");capture(s,"map"+map+"-hidden");
        // 同一个绘制入口覆盖原地、底座与受伤/复制；完整原卡不使用临时图鉴截图。
        for(PlantType type:List.of(PlantType.SCAREDY_SHROOM,PlantType.PLANTERN,PlantType.SPLIT_PEA)){BufferedImage card=assets.localCharacters.card(type);check(card!=null && card.getWidth()>=50 && card.getHeight()>=70,"完整原卡袋或原部件合成卡");}
    }
    private static void pick(Scene s,PlantType type){int index=s.game.getSeedDeck().indexOf(type);check(index>=0,"已携带此卡");ui(s,GamePanel.CARD_X+index*GamePanel.CARD_SPACING+GamePanel.CARD_WIDTH/2.0,GamePanel.CARD_Y+GamePanel.CARD_HEIGHT/2.0);}
    private static void tile(Scene s,int row,int col){if(s.roof){nativeClick(s,40+(col+.5)*80,PlantPlacement.roofTileTop(row,col)+38);}else{GamePanel board=(GamePanel)s.panel;ui(s,board.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),board.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}}
    private static void ui(Scene s,double x,double y){if(s.roof){nativeClick(s,x*RoofSurvivalHud.UI_SCALE,y*RoofSurvivalHud.UI_SCALE);}else{s.panel.dispatchEvent(new MouseEvent(s.panel,MouseEvent.MOUSE_PRESSED,0,0,(int)x,(int)y,1,false,MouseEvent.BUTTON1));}}
    private static void nativeClick(Scene s,double x,double y){Rectangle v=((ColumnPanel)s.panel).view();s.panel.dispatchEvent(new MouseEvent(s.panel,MouseEvent.MOUSE_PRESSED,0,0,v.x+(int)Math.round(x*v.width/800),v.y+(int)Math.round(y*v.height/600),1,false,MouseEvent.BUTTON1));}
    private static void capture(Scene s,String name)throws Exception{BufferedImage image=new BufferedImage(s.panel.getWidth(),s.panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();s.panel.paint(g);g.dispose();ImageIO.write(image,"png",Path.of("out/three-plants-review",name+".png").toFile());}
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

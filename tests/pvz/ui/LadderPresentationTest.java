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
        checkLadderFeet(assets);
        BufferedImage chart=new BufferedImage(1200,265,BufferedImage.TYPE_INT_RGB);Graphics2D g=chart.createGraphics();g.setColor(new Color(142,179,98));g.fillRect(0,0,1200,265);
        for(int i=0;i<6;i++){
            LadderZombie z=new LadderZombie(2,90+i*200);if(i==1){z.hitByProjectile(200,false);}if(i==2){z.hitByProjectile(400,false);}if(i>=3){z.hitByProjectile(500,false);}if(i==4){z.hitByFumes(200);}
            if(i==5){VisualEffect e=VisualEffect.zombieDeath(z,1);e.update(.6);assets.ladderArt.effect(g,e,z.getX(),235,true);}
            else{check(assets.ladderArt.zombie(g,z,235,1,false),"每一档均有可绘制角色");}
        }g.dispose();ImageIO.write(chart,"png",proof("ladder-poses").toFile());
        try(var audio=AudioSystem.getAudioInputStream(LadderPresentationTest.class.getResource("/audio/ladderplace.wav"))){check(audio.getFrameLength()>1000 && audio.getFormat().getSampleSizeInBits()==16,"原版架梯PCM可由JDK读取");}
        System.out.println("PASS: native ladder states or fallback, clicks at 75/100/150%, ladder placement on lawn/pool/roof, climbing, death/drop and original PCM");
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
    private static void checkLadderFeet(GameAssets assets)throws Exception{
        for(GameModel game:new GameModel[]{GameModel.survival(42),GameModel.poolSurvival(42),GameModel.columnChallenge(42)}){
            boolean roof=game.getColumnChallenge()!=null;
            int row=game.isPool()?4:2;
            game.start();
            set(game,"seedDeck",new java.util.ArrayList<>(java.util.List.of(
                    PlantType.WALL_NUT,PlantType.TALL_NUT,PlantType.PUMPKIN,PlantType.FLOWER_POT)));
            set(game,"sunshine",1000);
            PlantType[] supports={PlantType.WALL_NUT,PlantType.TALL_NUT,PlantType.PUMPKIN};
            for(int i=0;i<supports.length;i++){
                int col=2*i+1;
                if(roof && game.getFlowerPot(row,col)==null){
                    check(game.plant(PlantType.FLOWER_POT,row,col),"给屋顶支撑植物放花盆");
                }
                PlantType type=supports[i];
                check(game.plant(type,row,col),"放置"+type.getName());
                Plant support=type==PlantType.PUMPKIN?game.getPumpkin(row,col):game.getPlant(row,col);
                check(game.placeLadder(support),"梯子落在"+type.getName());
                var layer=new BufferedImage(1000,650,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=layer.createGraphics();
                LadderArt.placed(g,assets,game,game.getLadderAt(row,col));g.dispose();
                Rectangle visible=SpriteBlitter.bounds(layer);
                int center=roof?(int)PlantPlacement.roofX((col+.5)*GameConfig.CELL_WIDTH):game.plantVisualX(type,col);
                check(visible.height>65 && visible.getCenterX()>center,"梯子贴在植株右侧");
                if(roof){
                    double potBase=PlantPlacement.roofPlantY(row,col)+56;
                    check(Math.abs(visible.getMaxY()-potBase)<=9,"梯脚落在斜坡或平屋顶的盆脚旁");
                }else{
                    int base=row*GameConfig.CELL_HEIGHT+GameConfig.CELL_HEIGHT/2
                            +game.plantVisualOffset(type,row,col)+(type==PlantType.PUMPKIN?46:35);
                    check(visible.getMaxY()>=base && visible.getMaxY()<=base+14,"梯脚落在防御植物根部下方");
                }
            }
        }
    }
    private static void capture(GamePanel panel,String name)throws Exception{BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",proof(name).toFile());}
    private static Path proof(String name){return Path.of("out/"+name+(Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"")+".png");}
    private static void cell(GamePanel panel,int row,int col){tap(panel,panel.fieldViewX((col+.5)*GameConfig.CELL_WIDTH),panel.fieldViewY((row+.5)*GameConfig.CELL_HEIGHT));}
    private static void tap(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,x*panel.getWidth()/1160,y*panel.getHeight()/680,1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel model,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){model.update(.02);}}
    private static void set(Object object,String field,Object value)throws Exception{var f=object.getClass().getDeclaredField(field);f.setAccessible(true);f.set(object,value);}
    private static void check(boolean good,String message){if(!good){throw new AssertionError(message);}}
}

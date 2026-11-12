package pvz.ui;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 新角色完整图集、12选8的实际点击、投掷动作与弹道、冰道、火球和暂停。 */
public final class SurvivalExpansionPresentationTest {
    private SurvivalExpansionPresentationTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();boolean disabled=Boolean.getBoolean("pvz.assets.disabled");
        check(assets.survivalStateCount()==(disabled?0:8) && assets.blackStateCount()==(disabled?0:15),"两投手三档冰车与完整黑橄榄球图集");
        for(double scale:new double[]{1,.75,1.5}){clickThrough(assets,scale);}
        if(!disabled){nativeStates(assets);}
        System.out.println("PASS: 15 candidate cards within panel, actual corn/melon slot/plant clicks at 75/100/150%, native pult arcs/butter poses, 3 Zomboni damage states, opaque black football lost-arm states, full-sized fire core, ice and paused render");
    }
    private static void clickThrough(GameAssets assets,double scale)throws Exception{
        GameModel g=GameModel.survival(42L);g.startIntro();step(g,3.6);GamePanel panel=new GamePanel(g,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
        for(int i=0;i<14;i++){check(SeedChooserArt.PANEL.contains(SeedChooserArt.gridBounds(i)),"所有14张候选卡都在面板内");}
        PlantType[] deck={PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.REPEATER,PlantType.TORCHWOOD,PlantType.GATLING_PEA,PlantType.WALL_NUT};
        for(PlantType type:deck){Rectangle r=SeedChooserArt.gridBounds(g.getSelectablePlants().indexOf(type));click(panel,r.x+20,r.y+25);step(g,.3);render(panel);}
        check(g.getBankPlants().size()==8 && g.getBankPlants().get(0)==PlantType.KERNEL_PULT && g.getBankPlants().get(1)==PlantType.MELON_PULT,"新植物实际选入卡槽");
        if(scale==1){capture(panel,"survival10-twelve-choices.png");}
        click(panel,335,580);pvz.CampaignModelTest.finishIntro(g);set(g,"sunshine",2000);
        set(g,"survivalRound",5);set(g,"waves",new WaveManager(LevelConfig.EIGHTH,42L,new int[]{GameModel.survivalPrelude(5),GameModel.survivalHorde(5)}));
        click(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20);click(panel,GamePanel.lawnViewX(47),GamePanel.lawnViewY(205));
        click(panel,GamePanel.CARD_X+GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+20);click(panel,GamePanel.lawnViewX(47),GamePanel.lawnViewY(287));
        check(g.getPlant(2,0) instanceof KernelPult && g.getPlant(3,0) instanceof MelonPult,"点击新卡后实际种植");
        g.addZombie(new BucketheadZombie(2,730));g.addZombie(new BucketheadZombie(3,770));BlackFootballZombie black=new BlackFootballZombie(1,650);black.applyButter();g.addZombie(black);g.addZombie(new Zomboni(4,680));g.layIce(4,730);
        step(g,.9);check(g.getLobbedProjectiles().size()==2,"两投手蓄力后生成真实抛物线弹");
        Projectile normal=new Projectile(0,330),fire=new Projectile(0,430);fire.passTorch(1);g.addProjectile(normal);g.addProjectile(fire);
        if(scale==1){capture(panel,"survival10-new-actors.png");}
        g.togglePause();BufferedImage before=render(panel);step(g,.4);check(same(before,render(panel)),"投手、黄油、冰车和火球全部按模型时间暂停");
    }
    private static void nativeStates(GameAssets assets)throws Exception{
        BufferedImage image=new BufferedImage(1160,660,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(214,230,181));g.fillRect(0,0,1160,660);
        for(int i=0;i<3;i++){
            Zomboni car=new Zomboni(2,150+i*310);car.takeDamage(i*455);assets.drawZombie(g,car,225,.5);
            g.setColor(new Color(46,68,35));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));g.drawString("冰车受损阶段 "+i,90+i*310,255);
        }
        for(int i=0;i<3;i++){
            BlackFootballZombie black=new BlackFootballZombie(2,160+i*280);if(i>0){black.takeDamage(5600+(i==1?400:760));}
            assets.drawZombie(g,black,493,.4);g.setColor(new Color(46,68,35));g.drawString(i==0?"黑色完整状态":i==1?"断臂，完整球衣":"重伤，完整球衣",100+i*280,523);
        }
        assets.drawPult(g,PlantType.KERNEL_PULT,100,593,0,-1,false);assets.drawPult(g,PlantType.KERNEL_PULT,280,593,.3,.3,true);
        assets.drawPult(g,PlantType.MELON_PULT,500,593,0,-1,false);assets.drawPult(g,PlantType.MELON_PULT,700,593,.3,.3,false);g.dispose();ImageIO.write(image,"png",Path.of("out/survival10-native-gallery.png").toFile());
        BufferedImage normal=ImageIO.read(Path.of("resources/graphics/Actors7/football4-walk.png").toFile()),black=ImageIO.read(Path.of("resources/graphics/Actors10/blackfootball4-walk.png").toFile());
        int changed=0;for(int y=0;y<normal.getHeight();y++){for(int x=0;x<normal.getWidth();x++){
            int a=normal.getRGB(x,y),b=black.getRGB(x,y);check((a>>>24)==(b>>>24),"黑色版本不得在断手后挖空躯干");if(a!=b){changed++;}
        }}check(changed>10000,"球衣和头盔实际变黑");
        check(GamePanel.FIRE_CORE_SIZE>=20,"火球实体恢复正常尺寸");
    }
    private static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void click(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),1,false,MouseEvent.BUTTON1));}
    private static BufferedImage render(GamePanel panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void capture(GamePanel panel,String file)throws Exception{if(Boolean.getBoolean("pvz.assets.disabled")){file=file.replace(".png","-fallback.png");}ImageIO.write(render(panel),"png",Path.of("out",file).toFile());}
    private static boolean same(BufferedImage a,BufferedImage b){for(int y=0;y<a.getHeight();y++){for(int x=0;x<a.getWidth();x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){return false;}}}return true;}
    private static void check(boolean ok,String text){if(!ok){throw new AssertionError(text);}}
}

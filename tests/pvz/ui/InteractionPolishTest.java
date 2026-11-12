package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 一次选卡一次种植、冷却和阳光守卫、原种子袋比例、暖光与受寒画面。 */
public final class InteractionPolishTest {
    private InteractionPolishTest() { }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        for(double scale:new double[]{1,.75,1.5}){
            GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize((int)(1160*scale),(int)(680*scale));
            click(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+30,1);check(panel.isPlantSelected(),"可用卡片能拿起");
            click(panel,GamePanel.lawnViewX(47),GamePanel.lawnViewY(205),1);check(game.getPlant(2,0) instanceof Peashooter && !panel.isPlantSelected(),"种植后所有卡片都放回，不持续选中");
            click(panel,GamePanel.lawnViewX(141),GamePanel.lawnViewY(205),1);check(game.getPlant(2,1)==null,"不重新选卡不能再种下一株");
            panel.selectPeashooter();check(!panel.isPlantSelected(),"冷却中的卡不能拿起");panel.selectRepeater();check(panel.isPlantSelected(),"200阳光可拿双发");
            click(panel,0,0,3);check(!panel.isPlantSelected(),"右键取消");
            panel.selectSunflower();click(panel,GamePanel.lawnViewX(47),GamePanel.lawnViewY(287),1);check(!panel.isPlantSelected(),"向日葵同样一次一株");
            panel.selectRepeater();check(!panel.isPlantSelected(),"阳光不足不选中");
            panel.selectChomper();check(panel.isPlantSelected(),"阳光足够可选大嘴花");click(panel,GamePanel.lawnViewX(47),GamePanel.lawnViewY(205),1);check(panel.isPlantSelected(),"点已占格不扣卡，不丢失待种状态");
            game.togglePause();panel.clearSelection();panel.selectChomper();check(!panel.isPlantSelected(),"暂停快捷键不能选牌");game.togglePause();
            check(GamePanel.CARD_Y+GamePanel.CARD_HEIGHT<=GamePanel.BANK_HEIGHT,"新卡槽不越过原卡槽底部");
            if(scale==1){capture(panel,"polished-card-bank.png");}
        }
        BufferedImage original=assets.image(GameAssets.Key.CARD);check(Math.abs(original.getWidth()/(double)original.getHeight()-GamePanel.CARD_WIDTH/(double)GamePanel.CARD_HEIGHT)<.025,"卡片保持原种子袋比例");
        flowerTimeline(assets);iceScene(assets);clipCache();sceneReuse(assets);
        System.out.println("PASS: one-use card selection at window/75%/150%, affordability/cooldown/pause guards, packet aspect/cooldown mask, head-only warm light, shield-aware ice and clipped cached draws");
    }
    private static void flowerTimeline(GameAssets assets)throws Exception{
        BufferedImage strip=new BufferedImage(900,210,BufferedImage.TYPE_INT_RGB);Graphics2D g=strip.createGraphics();g.setColor(new Color(223,234,189));g.fillRect(0,0,900,210);
        GameModel game=new GameModel(LevelConfig.THIRD,42L);game.start();game.plantSunflower(2,2);Sunflower flower=(Sunflower)game.getPlant(2,2);
        var clock=Sunflower.class.getDeclaredField("produceTimer");clock.setAccessible(true);
        double[] times={0,5.4,5.7,5.94,6.08,6.55};
        for(int i=0;i<times.length;i++){
            while(game.getElapsed()+.01<times[i]){game.update(.02);}int x=75+i*150;
            assets.drawPlantGlow(g,x,95,flower.getAnimationTime(),flower.getGlow());g.setColor(new Color(54,77,39));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));g.drawString(String.format(java.util.Locale.ROOT,"%.2f秒",game.getElapsed()),x-24,183);
        }check(game.getSuns().stream().anyMatch(s->s.isPlantProduced() && s.getValue()==25 && s.getScale()==1),"阳光继续使用原星芒、原尺寸与25数值");
        BufferedImage frame=assets.image(GameAssets.Key.SUNFLOWER),normal=new BufferedImage(150,150,BufferedImage.TYPE_INT_ARGB),warm=new BufferedImage(150,150,BufferedImage.TYPE_INT_ARGB);
        Graphics2D a=normal.createGraphics(),b=warm.createGraphics();PlantArt.flower(a,frame,75,75,0);PlantArt.flower(b,frame,75,75,.78);a.dispose();b.dispose();int headChanges=0;
        for(int y=0;y<150;y++){for(int x=0;x<150;x++){check((normal.getRGB(x,y)>>>24)==(warm.getRGB(x,y)>>>24),"暖光不改变花的透明轮廓");if(y>=105){check(normal.getRGB(x,y)==warm.getRGB(x,y),"叶片不能整株漂白");}else if(normal.getRGB(x,y)!=warm.getRGB(x,y)){headChanges++;}}}check(headChanges>80,"花盘实际短暂变亮");
        g.dispose();ImageIO.write(strip,"png",new File("out/sunflower-warm-production.png"));
    }
    private static void iceScene(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();NormalZombie body=new NormalZombie(1,620);ScreenDoorZombie door=new ScreenDoorZombie(3,620);
        game.addZombie(body);game.addZombie(door);game.addProjectile(Projectile.fromPeashooter(new SnowPea(1,5)));game.addProjectile(Projectile.fromPeashooter(new SnowPea(3,5)));
        for(int i=0;i<12;i++){game.update(.02);}
        check(body.isChilled() && !door.isChilled(),"普通身体受寒，完整铁门挡寒冷");
        check(game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.ICE_HIT && e.isChilledTarget()) && game.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.ICE_HIT && !e.isChilledTarget()),"冰晶区分实际减速和盾牌挡冰");
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);capture(panel,"ice-slow-and-shield.png");
        game.togglePause();BufferedImage one=paint(panel),two=paint(panel);for(int y=0;y<680;y++){for(int x=0;x<1160;x++){check(one.getRGB(x,y)==two.getRGB(x,y),"暂停时冰霜画面冻结");}}
    }
    private static void clipCache(){
        BufferedImage source=new BufferedImage(40,60,BufferedImage.TYPE_INT_ARGB),target=new BufferedImage(200,200,BufferedImage.TYPE_INT_ARGB);Graphics2D brush=source.createGraphics();brush.setColor(Color.CYAN);brush.fillRect(8,9,23,42);brush.dispose();
        Graphics2D g=target.createGraphics();g.translate(20,20);g.scale(1.5,1.5);g.clipRect(10,10,10,20);SpriteBlitter.draw(g,source);g.dispose();int colored=0;
        for(int y=0;y<200;y++){for(int x=0;x<200;x++){if((target.getRGB(x,y)>>>24)>0){colored++;check(x>=35 && x<50 && y>=35 && y<65,"缩放缓存不能越过裁剪区域");}}}check(colored>100,"缓存必须实际绘制");
    }
    private static void sceneReuse(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.THIRD,42L);game.startIntro();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        BufferedImage first=paint(panel);var cache=GamePanel.class.getDeclaredField("scenery");cache.setAccessible(true);Object buffer=cache.get(panel);
        for(int i=0;i<175;i++){game.update(.02);}BufferedImage panned=paint(panel);check(cache.get(panel)==buffer,"镜头平移复用背景缓冲区，不反复分配大图片");
        int changes=0;for(int y=200;y<600;y+=4){for(int x=0;x<1160;x+=4){if(first.getRGB(x,y)!=panned.getRGB(x,y)){changes++;}}}check(changes>1000,"复用缓冲区时仍按新镜头刷新背景");
    }
    private static void click(GamePanel panel,int x,int y,int button){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)(x*panel.getWidth()/1160.0),(int)(y*panel.getHeight()/680.0),1,false,button));}
    private static BufferedImage paint(GamePanel panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void capture(GamePanel panel,String name)throws Exception{ImageIO.write(paint(panel),"png",new File("out",name));}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

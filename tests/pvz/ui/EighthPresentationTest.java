package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 对照受伤前后的原版手臂，以及预览/活体共用的脚底缩放。 */
public final class EighthPresentationTest {
    private EighthPresentationTest() { }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();BufferedImage sheet=new BufferedImage(1000,500,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=sheet.createGraphics();g.setColor(new Color(214,226,183));g.fillRect(0,0,1000,500);
        String[] labels={"完整双臂","失去左臂 · 走路","失去左臂 · 啃食","失去左臂 · 惊讶","失去左臂 · 死亡"};
        BufferedImage intact=null,lost=null;
        for(int i=0;i<5;i++){
            GameModel ground=new GameModel(LevelConfig.EIGHTH,42L);ground.start();
            if(i==2){ground.plantSunflower(2,0);}
            NewspaperZombie paper=new NewspaperZombie(2,i==2?94:100);paper.takeDamage(i==0?150:240);
            paper.update(.02,ground);
            if(i!=3){for(int frame=0;frame<82;frame++){paper.update(.02,ground);}}
            if(i==2){check(paper.isEating(),"啃食对照必须实际接触植物");}
            BufferedImage cell=new BufferedImage(200,230,BufferedImage.TYPE_INT_ARGB);Graphics2D pose=cell.createGraphics();
            pose.translate(100-paper.getX(),0);
            if(i==4){paper.takeDamage(1000);VisualEffect death=VisualEffect.zombieDeath(paper,0);death.update(.6);check(assets.drawAdvancedDeath(pose,death,paper.getX(),190),"断臂死亡可绘制");}
            else{check(assets.drawZombie(pose,paper,190,0),"读报动作可绘制");}
            pose.dispose();g.drawImage(cell,i*200,10,null);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));g.setColor(new Color(35,58,32));g.drawString(labels[i],i*200+18,244);
            if(i==0){intact=cell;}if(i==1){lost=cell;}
        }
        int missing=0;for(int y=65;y<185;y++){for(int x=35;x<165;x++){
            if((intact.getRGB(x,y)>>>24)>100 && (lost.getRGB(x,y)>>>24)<20){missing++;}
        }}check(missing>40,"断臂画面必须真正去掉前臂和手掌");
        Zombie[] all={new NormalZombie(2,0),new ConeheadZombie(2,0),new FlagZombie(2,0),new PoleVaultingZombie(2,0),new BucketheadZombie(2,0),new ScreenDoorZombie(2,0),new FootballZombie(2,0),new NewspaperZombie(2,0)};
        for(int i=0;i<all.length;i++){
            Graphics2D cell=(Graphics2D)g.create();cell.translate(55+i*124,275);cell.setColor(new Color(127,149,101));cell.drawLine(-53,190,60,190);
            Graphics2D small=GamePanel.zombieGraphics(cell,0,190);check(assets.drawZombie(small,all[i],190,0),"所有类型均可缩放绘制");
            Point foot=new Point();small.getTransform().transform(new Point(0,190),foot);Point expected=new Point();cell.getTransform().transform(new Point(0,190),expected);
            check(foot.equals(expected),"缩放保持脚底不移动");small.dispose();cell.dispose();
        }
        g.dispose();ImageIO.write(sheet,"png",new File("out/eighth-paper-arm-and-size.png"));
        final int[] selections={0};
        MenuPanel menu=new MenuPanel(assets,()->{},()->{},()->{},()->{},()->{},()->{},()->selections[0]++);
        menu.setSize(1160,680);menu.doLayout();
        for(Component c:menu.getComponents()){if(c instanceof javax.swing.JButton b && "通关后选关".equals(b.getText())){b.doClick(0);}}
        check(selections[0]==0,"锁定选关只解释条件");menu.setLevelSelectionUnlocked(true);menu.setCampaignCompleted(true);
        for(Component c:menu.getComponents()){if(c instanceof javax.swing.JButton b && "选择关卡".equals(b.getText())){b.doClick(0);}}
        check(selections[0]==1,"通关后同一石牌触发选关");menu.prepareCaches();
        BufferedImage main=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D mg=main.createGraphics();menu.paint(mg);mg.dispose();ImageIO.write(main,"png",new File("out/eighth-selection-menu.png"));
        footballAndChomper(assets);fourWaveViews(assets);
        System.out.println("PASS: removed newspaper forearm/hand, lost-arm gasp/death, all eight zombie types scale about feet; missing pixels="+missing);
    }
    private static void footballAndChomper(GameAssets assets)throws Exception{
        BufferedImage gallery=new BufferedImage(1200,280,BufferedImage.TYPE_INT_RGB);Graphics2D view=gallery.createGraphics();view.setColor(new Color(214,226,183));view.fillRect(0,0,1200,280);
        String[] labels={"完整球衣 · 走路","断臂 · 走路","重伤断臂 · 走路","完整球衣 · 啃食","断臂 · 啃食","重伤断臂 · 啃食"};
        BufferedImage[] poses=new BufferedImage[6];
        for(int i=0;i<6;i++){
            boolean eating=i>=3;GameModel ground=new GameModel(LevelConfig.EIGHTH,42L);ground.start();if(eating){ground.plantSunflower(2,0);}
            FootballZombie zombie=new FootballZombie(2,eating?94:100);zombie.takeDamage(1400+(i%3)*90);
            if(eating){zombie.update(.02,ground);check(zombie.isEating(),"断臂啃食检查必须处于啃食状态");}
            BufferedImage pose=new BufferedImage(200,230,BufferedImage.TYPE_INT_ARGB);Graphics2D g=pose.createGraphics();g.translate(100-zombie.getX(),0);
            check(assets.drawZombie(g,zombie,190,0),"橄榄球可绘制");g.dispose();poses[i]=pose;
            view.drawImage(pose,i*200,0,null);view.setFont(new Font("Microsoft YaHei",Font.PLAIN,13));view.setColor(new Color(35,58,32));view.drawString(labels[i],i*200+17,251);
        }
        for(int group=0;group<=3;group+=3){for(int damage=1;damage<=2;damage++){
            int samples=0,holes=0;
            for(int y=110;y<158;y++){for(int x=90;x<130;x++){
                if((poses[group].getRGB(x,y)>>>24)>240){samples++;if((poses[group+damage].getRGB(x,y)>>>24)<220){holes++;}}
            }}check(samples>400 && holes<Math.max(12,samples*.025),"断臂后躯干不能变透明：samples="+samples+", holes="+holes);
        }}
        view.dispose();ImageIO.write(gallery,"png",new File("out/football-arm-repaired.png"));
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();game.plant(PlantType.CHOMPER,2,4);Chomper chomper=(Chomper)game.getPlant(2,4);GamePanel panel=new GamePanel(game,assets,()->{});
        var draw=GamePanel.class.getDeclaredMethod("drawLivingPlant",Graphics2D.class,Plant.class,int.class,int.class);draw.setAccessible(true);
        var transform=GamePanel.class.getDeclaredMethod("plantGraphics",Graphics2D.class,PlantType.class,int.class,int.class);transform.setAccessible(true);
        for(int state=0;state<3;state++){
            if(state==1){game.addZombie(new NormalZombie(2,chomper.getX()+60));chomper.update(.02,game);check(chomper.getState()==Chomper.State.BITING,"攻击对照必须咬合");}
            if(state==2){for(int frame=0;frame<55;frame++){chomper.update(.02,game);}check(chomper.getState()==Chomper.State.DIGESTING,"消化对照必须处于咀嚼");}
            BufferedImage small=new BufferedImage(220,220,BufferedImage.TYPE_INT_ARGB),large=new BufferedImage(220,220,BufferedImage.TYPE_INT_ARGB);
            Graphics2D old=small.createGraphics();old.translate(100,175);old.scale(PlantArt.SCALE,PlantArt.SCALE);old.translate(-100,-175);check(assets.drawChomper(old,chomper,100,140),"原尺寸对照可绘制");old.dispose();
            Graphics2D bigger=large.createGraphics();draw.invoke(panel,bigger,chomper,100,140);
            Graphics2D anchored=(Graphics2D)transform.invoke(panel,bigger,PlantType.CHOMPER,100,140);var foot=anchored.getTransform().transform(new java.awt.geom.Point2D.Double(100,175),null);
            check(Math.abs(foot.getX()-100)<1e-9 && Math.abs(foot.getY()-175)<1e-9,"放大保持脚底锚点");anchored.dispose();bigger.dispose();
            Rectangle a=bounds(small),b=bounds(large);check(b.width>a.width*1.02 && b.width<a.width*1.10 && b.height>a.height*1.02,"待机/攻击/咀嚼按原版大嘴花体型校准");
            BufferedImage compare=new BufferedImage(440,240,BufferedImage.TYPE_INT_RGB);Graphics2D cg=compare.createGraphics();cg.setColor(new Color(214,226,183));cg.fillRect(0,0,440,240);cg.drawImage(small,0,0,null);cg.drawImage(large,220,0,null);cg.setColor(Color.DARK_GRAY);cg.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));cg.drawString("原尺寸",80,229);cg.drawString("放大12%",295,229);cg.dispose();ImageIO.write(compare,"png",new File("out/chomper-larger-"+state+".png"));
        }
        System.out.println("PASS: football torso stays opaque after arm loss in walk/eat/heavy states; reference-sized Chomper idle/bite/chew, feet anchored");
    }
    private static Rectangle bounds(BufferedImage image){int left=image.getWidth(),top=image.getHeight(),right=0,bottom=0;for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){if((image.getRGB(x,y)>>>24)>100){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}}}return new Rectangle(left,top,right-left+1,bottom-top+1);}
    private static void fourWaveViews(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);int warned=0;
        for(int i=0;i<20000 && game.getState()==GameState.RUNNING;i++){
            game.update(.02);for(GameEvent event:game.drainEvents()){
                if(event==GameEvent.HUGE_WAVE){warned++;check(WaveProgressView.label(game).endsWith(warned+"/4"),"进度条分母要随本局四波配置变化");BufferedImage screen=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=screen.createGraphics();panel.paint(g);g.dispose();ImageIO.write(screen,"png",new File("out/four-wave-warning-"+warned+".png"));}
            }for(Zombie zombie:game.getZombies()){if(zombie.isAlive()){zombie.takeDamage(10000);}}
        }check(warned==4,"四面旗帜和四次提示都生成画面");
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

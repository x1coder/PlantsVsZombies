package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 检查真正的出弹时刻、静止黄油连接点、图鉴完整角色及生产亮光连续性。 */
public final class OriginalActionPolishTest {
    private OriginalActionPolishTest(){ }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();butter(assets);portraits(assets);shots(assets);sunflower(assets);
        System.out.println("PASS: forward forehead butter/unchanged football anchor, actual black-football and Zomboni portraits, original head/mouth curves with every burst shot, stationary roots, muzzle trajectory, continuous production glow with unchanged sun and yield");
    }
    private static Zombie[] zombies(){return new Zombie[]{new NormalZombie(2,110),new ConeheadZombie(2,260),new FlagZombie(2,410),new BucketheadZombie(2,560),new ScreenDoorZombie(2,710),new NewspaperZombie(2,860),new PoleVaultingZombie(2,1010),new FootballZombie(2,1160),new BlackFootballZombie(2,1310)};}
    private static void butter(GameAssets assets)throws Exception{
        Properties raw=new Properties();try(var stream=OriginalActionPolishTest.class.getResourceAsStream("/graphics/Actors10/attachments.properties")){raw.load(stream);}
        GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();var phase=Zombie.class.getDeclaredField("walkPhase");phase.setAccessible(true);
        BufferedImage image=new BufferedImage(1430,420,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(133,178,75));g.fillRect(0,0,1430,420);
        GamePanel panel=new GamePanel(game,assets,()->{});var draw=GamePanel.class.getDeclaredMethod("drawZombie",Graphics2D.class,Zombie.class);draw.setAccessible(true);
        for(Zombie zombie:zombies()){
            phase.setDouble(zombie,.27);ActorGeometry.Offset head=ActorGeometry.head(zombie);String key=zombie instanceof FootballZombie?"football-walk":zombie instanceof NewspaperZombie?"paper-walk":zombie instanceof PoleVaultingZombie?"pole-run":"normal-walk";
            int count=Integer.parseInt(raw.getProperty(key+".count"));String[] anchor=raw.getProperty(key+"."+(int)(.27*count)).split(",");double correction=zombie instanceof FootballZombie?0:zombie instanceof NewspaperZombie?11:zombie instanceof PoleVaultingZombie?8:9;
            near(head.x(),(Double.parseDouble(anchor[0])-correction)*ActorGeometry.zombieSize(zombie),"原前额随角色等比缩放");near(head.y(),Double.parseDouble(anchor[1])*ActorGeometry.zombieSize(zombie),"头顶与身体使用同一比例");
            zombie.applyButter();game.addZombie(zombie);draw.invoke(panel,g,zombie);double frozen=zombie.getAnimationPhase();for(int step=0;step<15;step++){game.update(.02);}near(zombie.getAnimationPhase(),frozen,"黄油期间角色/连接点不能漂移");
            g.setColor(new Color(30,55,20));g.setFont(new Font("Microsoft YaHei",Font.PLAIN,15));g.drawString(zombie.getName(),(int)zombie.getX()-48,365);
        }g.dispose();ImageIO.write(image,"png",Path.of("out/original-butter-placement.png").toFile());
    }
    private static BufferedImage portrait(GameAssets assets,GameAssets.Key key){BufferedImage image=new BufferedImage(136,220,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();check(AlmanacDialog.drawPortrait(assets,key,true,g),"图鉴必须绘制该类型完整角色："+key);g.dispose();return image;}
    private static void portraits(GameAssets assets)throws Exception{
        BufferedImage normal=portrait(assets,GameAssets.Key.ZOMBIE_WALK),black=portrait(assets,GameAssets.Key.BLACK_HELMET),car=portrait(assets,GameAssets.Key.ZAMBONI);int changes=0;Rectangle b=bounds(car);
        for(int y=0;y<220;y++){for(int x=0;x<136;x++){if(normal.getRGB(x,y)!=black.getRGB(x,y)){changes++;}}}
        check(changes>1800,"黑球员图鉴不能还是普通僵尸");check(b.width>95 && b.height>90 && b.height<115 && b.x>0 && b.getMaxX()<136,"Zomboni portrait must fit: "+b);
        Rectangle football=bounds(black);check(football.x>0 && football.getMaxX()<136,"Black football portrait must include the whole shoulder: "+football);
        BufferedImage sheet=new BufferedImage(600,260,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();g.setColor(new Color(235,238,211));g.fillRect(0,0,600,260);g.drawImage(normal,22,0,null);g.drawImage(black,220,0,null);g.drawImage(car,420,0,null);g.setColor(Color.DARK_GRAY);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,16));g.drawString("普通僵尸",45,242);g.drawString("黑橄榄球僵尸",225,242);g.drawString("冰车僵尸",445,242);g.dispose();ImageIO.write(sheet,"png",Path.of("out/original-almanac-portraits.png").toFile());
    }
    private static void shots(GameAssets assets)throws Exception{
        for(Peashooter pea:new Peashooter[]{new Peashooter(2,0),new SnowPea(2,0),new Repeater(2,0),new GatlingPea(2,0)}){
            GameModel game=new GameModel(LevelConfig.EIGHTH,42L);game.start();game.addZombie(new BucketheadZombie(2,800));double time=0;int expected=pea instanceof GatlingPea?4:pea instanceof Repeater?2:1;
            while(time<1.20){pea.advanceAnimation(.02);pea.update(.02,game);time+=.02;}
            check(game.getProjectiles().size()==expected,"真实连发数量不因动作改变");int i=0;
            for(Projectile shot:game.getProjectiles()){
                double release=.24+(i++)*(expected==4?.17:.25);check(Math.abs(shot.getActionAge()-release)<=.020001,"每颗在原有释放时刻生成");double y=assets.peaShotY(shot,100);check(y>60 && y<110,"弹道仍从嘴高度出发");
                ShooterMotion.Pose action=ShooterMotion.at(pea.getType(),shot.getActionAge());check(action.sx()>.015 || action.lip()>.4,"每颗子弹都有相应的前送/吐射动作");
            }
            for(int n=0;n<=200;n++){ShooterMotion.Pose p=ShooterMotion.at(pea.getType(),n*.006);check(Math.abs(p.sx())<.12 && Math.abs(p.sy())<.18 && Math.abs(p.dx())<3 && Math.abs(p.dy())<3,"Small local motion: "+pea.getType()+" at "+n*.006+" "+p);}
        }
    }
    private static void sunflower(GameAssets assets)throws Exception{
        GameModel game=new GameModel(LevelConfig.THIRD,42L);game.start();Sunflower flower=new Sunflower(2,1);double previous=0;int sample=0;
        BufferedImage sheet=new BufferedImage(1120,230,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();g.setColor(new Color(133,178,75));g.fillRect(0,0,1120,230);
        for(int i=0;i<=350;i++){
            if(i>0){flower.advanceAnimation(.02);flower.update(.02,game);}double glow=flower.getGlow();check(Math.abs(glow-previous)<.085,"产出前后亮度不突然跳变");previous=glow;
            if(i>=240 && (i-240)%15==0 && sample<8){int x=70+sample++*140;assets.drawPlantGlow(g,x,100,flower.getAnimationTime(),glow);g.setColor(Color.DARK_GRAY);g.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));g.drawString(String.format(Locale.ROOT,"%.2f秒",i*.02),x-26,175);if(!game.getSuns().isEmpty()){g.drawString("产出25阳光",x-36,200);}}
        }
        check(game.getSuns().size()==1 && game.getSuns().get(0).getValue()==25,"首次6秒、原阳光外观与25产量保留");near(flower.getGlow(),0,"余光自然结束");g.dispose();ImageIO.write(sheet,"png",Path.of("out/original-sunflower-production.png").toFile());
    }
    private static Rectangle bounds(BufferedImage image){int l=image.getWidth(),r=-1,t=image.getHeight(),b=-1;for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){if((image.getRGB(x,y)>>>24)>32){l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}}}return new Rectangle(l,t,r-l+1,b-t+1);}
    private static void near(double a,double b,String message){check(Math.abs(a-b)<1e-7,message);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

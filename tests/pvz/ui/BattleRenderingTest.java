package pvz.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import pvz.model.GameConfig;

/** 缓存绘图仍保留瓜皮轨迹，战场在窗口缩放和切换时完整覆盖。 */
public final class BattleRenderingTest {
    private BattleRenderingTest(){ }

    public static void main(String[] args){
        GameAssets assets=new GameAssets();
        for(GameAssets.Key key:new GameAssets.Key[]{GameAssets.Key.MELON_PARTS,GameAssets.Key.WINTER_PARTS}){
            BufferedImage parts=assets.image(key);
            MelonImpactArt impact=new MelonImpactArt(parts);
            for(int frame=0;frame<28;frame++){
                double age=frame*GameConfig.TICK_SECONDS;
                BufferedImage expected=reference(parts,age);
                BufferedImage actual=new BufferedImage(320,300,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=actual.createGraphics();
                impact.draw(g,160,180,age);g.dispose();
                check(SpriteBlitter.bounds(expected).equals(SpriteBlitter.bounds(actual)),"十五块碎片的外沿不能被缓存裁掉");
                long delta=0;
                for(int y=0;y<actual.getHeight();y++){
                    for(int x=0;x<actual.getWidth();x++){
                        delta+=Math.abs((actual.getRGB(x,y)>>>24)-(expected.getRGB(x,y)>>>24));
                    }
                }
                check(delta<100,"缓存保留原瓜皮的形状和轨迹，frame="+frame);
            }
        }
        checkViewport();
        checkClipping();checkGiantSurfaces();
        System.out.println("PASS: melon/ice-melon particle bounds and alpha, viewport across scale changes, offscreen/partially visible cached sprites");
    }

    private static BufferedImage reference(BufferedImage parts,double age){
        BufferedImage image=new BufferedImage(320,300,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for(int i=0;i<15;i++){
            double t=age-i/200.0;
            if(t<0 || t>.5){continue;}
            double angle=i*2.399,range=8+(55+(i%4)*12)*(1-Math.exp(-t*3));
            Graphics2D shard=(Graphics2D)g.create();
            shard.translate(160+Math.cos(angle)*range,180-48+Math.sin(angle)*range*.65+110*t*t);
            shard.rotate(i*.7+(i%2==0?1:-1)*t*9);
            if(parts!=null){
                int w=parts.getWidth()/9,h=parts.getHeight(),frame=i%9;
                shard.drawImage(parts,-w/2,-h/2,w-w/2,h-h/2,frame*w,0,(frame+1)*w,h,null);
            }else{
                shard.setColor(i%2==0?new Color(55,145,40):new Color(243,96,104));
                shard.fillArc(-8,-6,17,14,i*41,90);
            }
            shard.dispose();
        }
        g.dispose();
        return image;
    }

    private static void checkViewport(){
        BattleSurface surface=new BattleSurface(80,60);
        for(double scale:new double[]{1,1.5,2,1}){
            BufferedImage image=new BufferedImage(240,180,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=image.createGraphics();
            g.setColor(Color.MAGENTA);g.fillRect(0,0,240,180);
            g.translate(17,13);g.scale(scale,scale);g.clipRect(0,0,80,60);
            Graphics2D field=surface.begin(g);
            field.setColor(Color.GREEN);field.fillRect(0,0,80,60);
            field.setColor(Color.BLUE);field.fillRect(20,20,30,20);
            surface.finish(g,field);g.dispose();
            check(image.getRGB(16,13)==Color.MAGENTA.getRGB(),"保留战场外的窗口边框");
            check(image.getRGB(17,13)==Color.GREEN.getRGB(),"战场左上角完整覆盖");
            check(image.getRGB(17+(int)(79*scale),13+(int)(59*scale))==Color.GREEN.getRGB(),"右下角没有旧帧残影");
            check(image.getRGB(17+(int)(30*scale),13+(int)(30*scale))==Color.BLUE.getRGB(),"场内位置随缩放对应");
        }
    }

    private static void checkClipping(){
        BufferedImage sprite=new BufferedImage(20,20,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D fill=sprite.createGraphics();
        fill.setColor(Color.BLUE);fill.fillRect(0,0,20,20);fill.dispose();
        BufferedImage image=new BufferedImage(60,60,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.clipRect(0,0,40,40);
        g.translate(100,0);
        SpriteBlitter.draw(g,sprite);
        check(image.getRGB(30,10)==0,"屏幕外角色没有残影");
        g.translate(-70,0);
        SpriteBlitter.draw(g,sprite);
        g.dispose();
        check(image.getRGB(30,10)==Color.BLUE.getRGB(),"部分进入视口的角色仍能绘制");
        check(image.getRGB(41,10)==0,"缓存绘制保留边缘裁剪");
    }

    private static void checkGiantSurfaces(){
        pvz.model.GameModel model=pvz.model.GameModel.survival(42);model.start();
        check(!BattleSurface.needsOpaqueCompositing(model),"普通开局保留原绘制路径");
        for(pvz.model.Zombie giant:new pvz.model.Zombie[]{new pvz.model.GargantuarZombie(2,400),new pvz.model.RedEyeGargantuarZombie(2,400),new pvz.model.SignGargantuarZombie(2,400),new pvz.model.RedEyeSignGargantuarZombie(2,400)}){
            pvz.model.GameModel game=pvz.model.GameModel.survival(42);game.start();game.addZombie(giant);
            check(BattleSurface.needsOpaqueCompositing(game),"四种巨人共用不透明战场");giant.takeDamage(Double.MAX_VALUE);game.update(.02);
            check(BattleSurface.needsOpaqueCompositing(game),"巨人死亡过程继续保持同一合成路径");
        }
        pvz.model.GameModel intro=pvz.model.GameModel.columnChallenge(42);intro.startIntro();
        check(BattleSurface.needsOpaqueCompositing(intro),"开场候场巨人也覆盖");
        BattleSurface surface=new BattleSurface(80,60);
        for(double scale:new double[]{.75,1,1.5,2,1}){
            BufferedImage screen=new BufferedImage(220,160,BufferedImage.TYPE_INT_RGB);Graphics2D g=screen.createGraphics();g.setColor(Color.MAGENTA);g.fillRect(0,0,220,160);g.translate(11,9);g.scale(scale,scale);
            for(int frame=0;frame<2;frame++){
                Graphics2D field=surface.begin(g,true);check(surface.isBuffered() && field.getDeviceConfiguration().getColorModel().getTransparency()==java.awt.Transparency.OPAQUE,"屏幕只接收不透明画布");
                field.setColor(Color.GREEN);field.fillRect(0,0,80,60);
                BufferedImage actor=new BufferedImage(frame==0?60:28,frame==0?48:30,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D a=actor.createGraphics();a.setColor(new Color(220,70,30,180));a.fillOval(8,4,12,20);a.dispose();field.drawImage(actor,15,10,null);surface.finish(g,field);
                check(screen.getRGB(11+(int)(70*scale),9+(int)(52*scale))==Color.GREEN.getRGB(),"动作包围框变化不在空白背景留痕");
                check(screen.getRGB(10,9)==Color.MAGENTA.getRGB(),"窗口外缘保留");
            }g.dispose();
        }
    }
    private static void check(boolean condition,String message){
        if(!condition){throw new AssertionError(message);}
    }
}

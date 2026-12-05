package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import pvz.model.BowlingModel;
import pvz.model.GameState;
import pvz.model.BucketheadZombie;
import pvz.model.NewspaperZombie;
import pvz.model.PoleVaultingZombie;
import pvz.model.Zombie;

/** 实际窗口用滚动后的卡片坐标投球，并验证菜单和全屏的输入路由。 */
public final class BowlingWindowTest {
    private BowlingWindowTest(){}
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        SwingUtilities.invokeAndWait(()->{
            GameFrame frame=new GameFrame();
            try{frame.setVisible(true);verify(frame);}
            catch(Exception error){throw new IllegalStateException(error);}
            finally{frame.dispose();}
        });
        System.out.println("PASS: bowling conveyor retains its original position behind first-lane zombies, moving card and lawn hit tests at both scales, mower, coin and trophy");
    }

    private static void verify(GameFrame frame)throws Exception{
        button(frame,"解谜模式").doClick(0);
        button(frame,"坚果保龄球").doClick(0);
        ((CrazyDaveOverlay)frame.getGlassPane()).skip();
        BowlingPanel panel=(BowlingPanel)find(frame,c->c instanceof BowlingPanel && c.isShowing());
        check(panel!=null,"解谜按钮打开坚果保龄球");
        var field=BowlingPanel.class.getDeclaredField("model");field.setAccessible(true);
        var game=new BowlingModel(1);
        field.set(panel,game);
        for(int i=0;i<1100;i++){game.update();}
        game.drainEvents();
        String suffix=Boolean.getBoolean("pvz.assets.disabled")?"-fallback":"";
        verifyTopLane(panel,game,suffix);
        int x=(int)game.packets().get(0).x()+15;
        click(panel,x,32,MouseEvent.BUTTON1);
        check(game.selected()!=null,"鼠标选中左移后的真卡片");
        click(panel,350,325,MouseEvent.BUTTON1);check(game.selected()!=null && game.balls().isEmpty(),"红线右侧禁止投球");
        click(panel,140,325,MouseEvent.BUTTON3);check(game.selected()==null,"右键取消");
        click(panel,x,32,MouseEvent.BUTTON1);click(panel,240,325,MouseEvent.BUTTON1);
        check(game.balls().get(0).y()==BowlingModel.laneY(2),"第 3 行投球落到该行");
        for(int i=0;i<34;i++){game.update();}
        check(!game.balls().isEmpty() && game.balls().get(0).x()>380,"使用一次后向右滚动");
        verifyCoins(panel,game);
        capture(panel,"wall-nut-bowling"+suffix+".png");
        frame.toggleFullscreen();
        x=(int)game.packets().get(0).x()+12;
        click(panel,x,32,MouseEvent.BUTTON1);click(panel,190,410,MouseEvent.BUTTON1);
        check(game.balls().size()==2 && game.balls().get(1).y()==BowlingModel.laneY(3),"全屏下取卡和第 4 行仍对齐");
        frame.toggleFullscreen();
        verifyWarnings(panel,game,suffix);
        button(frame,"菜单").doClick(0);check(game.state()==GameState.PAUSED,"菜单暂停");
        button(frame,"继续游戏").doClick(0);check(game.state()==GameState.RUNNING,"菜单恢复");
        button(frame,"菜单").doClick(0);button(frame,"再玩一次").doClick(0);
        ((CrazyDaveOverlay)frame.getGlassPane()).skip();
        check(field.get(panel)!=game && ((BowlingModel)field.get(panel)).wave()==0,"重新开始退回第一批怪");
        verifyPrize(panel,(BowlingModel)field.get(panel),suffix);
        button(frame,"返回解谜模式").doClick(0);
        button(frame,"返回主菜单").doClick(0);
        check(!panel.isShowing() && button(frame,"冒险模式")!=null,"返回石碑主菜单");
        var campaign=GameFrame.class.getDeclaredField("model");campaign.setAccessible(true);
        check(((pvz.model.GameModel)campaign.get(frame)).getState()==GameState.READY,"冒险模式未推进");
    }

    private static void verifyWarnings(BowlingPanel panel,BowlingModel current,String suffix)throws Exception{
        var field=BowlingPanel.class.getDeclaredField("model");field.setAccessible(true);
        var wave=BowlingModel.class.getDeclaredField("wave");wave.setAccessible(true);
        var clock=BowlingModel.class.getDeclaredField("waveClock");clock.setAccessible(true);
        var demo=new BowlingModel(5);wave.setInt(demo,19);clock.setDouble(demo,.02);
        field.set(panel,demo);
        try{
            demo.update();
            check(demo.warning() && !demo.finalWarning(),"末次旗帜前先显示大波预警");
            capture(panel,"bowling-wave-warning"+suffix+".png");
            for(int i=0;i<376;i++){demo.update();}
            check(!demo.warning() && demo.finalWarning(),"旗帜出场后只显示最终波");
            capture(panel,"bowling-final-wave"+suffix+".png");
        }finally{
            field.set(panel,current);
        }
    }

    private static void verifyTopLane(BowlingPanel panel,BowlingModel game,String suffix)throws Exception{
        Rectangle v=panel.view();
        check(Math.abs(v.width*3-v.height*4)<=4,"游戏画布使用初代的 4:3 构图");
        BufferedImage before=render(panel);
        var actors=zombies(game);
        var reader=new NewspaperZombie(0,502);
        actors.add(reader);
        var bucket=new BucketheadZombie(0,284);
        actors.add(bucket);
        BufferedImage walking=render(panel);
        check(!equalPixels(before,walking,area(v,235,44,325,80)),"第一排铁桶在传送带底边前面");
        check(!equalPixels(before,walking,area(v,450,51,535,80)),"第一排读报僵尸的头也能越过传送带底边");
        check(equalPixels(before,walking,area(v,90,0,210,BowlingArt.BELT_HEIGHT)),"第一排经过时，远处带面位置不变");
        check(darkPixels(walking,area(v,2,113,72,173))>25,"车体及车把落在窗口范围内");
        ImageIO.write(walking,"png",Path.of("out","bowling-top-lane"+suffix+".png").toFile());
        actors.remove(reader);
        actors.remove(bucket);

        var jumper=new PoleVaultingZombie(0,446);
        var jumping=PoleVaultingZombie.class.getDeclaredField("jumping");jumping.setAccessible(true);jumping.setBoolean(jumper,true);
        var jumpTime=PoleVaultingZombie.class.getDeclaredField("jumpTime");jumpTime.setAccessible(true);
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            var assetField=BowlingPanel.class.getDeclaredField("assets");assetField.setAccessible(true);
            var assets=(GameAssets)assetField.get(panel);
            var pose=new BufferedImage(220,270,BufferedImage.TYPE_INT_ARGB);
            int highest=270;
            double peak=0;
            for(int frame=0;frame<60;frame++){
                Graphics2D g=pose.createGraphics();
                g.setComposite(AlphaComposite.Clear);g.fillRect(0,0,220,270);
                g.setComposite(AlphaComposite.SrcOver);
                if(!assets.drawPole(g,110,BowlingModel.laneY(0)+131,false,false,frame/60.0,0)){g.dispose();break;}
                g.dispose();
                int y=SpriteBlitter.bounds(pose).y;
                if(y<highest){highest=y;peak=frame/60.0;}
            }
            check(highest<100+BowlingArt.BELT_HEIGHT,"撑杆素材在最高一帧进入传送带高度");
            jumpTime.setDouble(jumper,PoleVaultingZombie.JUMP_SECONDS*peak);
        }
        actors.add(jumper);
        var after=render(panel);
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            check(!equalPixels(before,after,area(v,350,12,540,80)),"撑杆跳到传送带高度时也画在带面前");
        }
        check(!equalPixels(before,after,area(v,350,70,540,176)),"第一排撑杆僵尸显示在场内");
        actors.remove(jumper);
    }

    private static void verifyCoins(BowlingPanel panel,BowlingModel game)throws Exception{
        var constructor=BowlingModel.Coin.class.getDeclaredConstructor(double.class,double.class,boolean.class);
        constructor.setAccessible(true);
        var gold=constructor.newInstance(400.0,359.0,true);
        var silver=constructor.newInstance(442.0,359.0,false);
        coins(game).add(gold);coins(game).add(silver);
        var first=render(panel);
        for(int i=0;i<12;i++){game.update();}
        Rectangle v=panel.view();
        check(!equalPixels(first,render(panel),area(v,385,330,458,378)),
                "金币和银币落下时会旋转");
        for(var coin:new BowlingModel.Coin[]{gold,silver}){click(panel,(int)coin.x(),(int)coin.y(),MouseEvent.BUTTON1);}
        check(game.coinsCollected()==60,"点击场地实际位置能拾取金币和银币");
        coins(game).add(constructor.newInstance(400.0,359.0,true));
        coins(game).add(constructor.newInstance(442.0,359.0,false));
    }

    private static void verifyPrize(BowlingPanel panel,BowlingModel game,String suffix)throws Exception{
        var state=BowlingModel.class.getDeclaredField("state");state.setAccessible(true);state.set(game,GameState.WON);
        var reward=new pvz.model.PuzzleReward(pvz.model.PuzzleReward.Kind.TROPHY,false);
        var rewardField=BowlingModel.class.getDeclaredField("reward");rewardField.setAccessible(true);rewardField.set(game,reward);
        var updateButtons=BowlingPanel.class.getDeclaredMethod("updateButtons");updateButtons.setAccessible(true);
        updateButtons.invoke(panel);
        check(find(panel,c->c instanceof JButton b && b.isShowing() && (b.getText().equals("再玩一次") || b.getText().equals("返回解谜模式")))==null,"领取前不显示结果按钮");
        capture(panel,"bowling-trophy"+suffix+".png");
        var art=BowlingPanel.class.getDeclaredField("rewardArt");art.setAccessible(true);
        var hit=((PuzzleRewardArt)art.get(panel)).bounds(reward,new java.awt.geom.Point2D.Double(game.rewardX(),game.rewardY()),800,600);
        click(panel,hit.x+2,(int)hit.getCenterY(),MouseEvent.BUTTON1);check(reward.collected(),"新版奖杯的边缘也可点击");
        for(int i=0;i<400;i++){game.update();}updateButtons.invoke(panel);
        check(button(panel,"再玩一次").isShowing() && button(panel,"返回解谜模式").getY()>viewY(panel.view(),500),"白光和奖励页淡入完成后，按钮显示在底部");
    }

    private static boolean equalPixels(BufferedImage a,BufferedImage b,Rectangle area){
        for(int y=area.y;y<area.y+area.height;y++){
            for(int x=area.x;x<area.x+area.width;x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){return false;}}
        }
        return true;
    }
    private static int darkPixels(BufferedImage im,Rectangle area){
        int count=0;
        for(int y=area.y;y<area.y+area.height;y++){
            for(int x=area.x;x<area.x+area.width;x++){
                int p=im.getRGB(x,y);
                if((p>>16&255)<62 && (p>>8&255)<65 && (p&255)<72){count++;}
            }
        }
        return count;
    }
    private static BufferedImage render(BowlingPanel panel){
        var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;
    }
    private static void capture(BowlingPanel panel,String name)throws java.io.IOException{
        ImageIO.write(render(panel),"png",Path.of("out",name).toFile());
    }
    @SuppressWarnings("unchecked") private static java.util.List<Zombie> zombies(BowlingModel model)throws Exception{
        var field=BowlingModel.class.getDeclaredField("zombies");field.setAccessible(true);
        return (java.util.List<Zombie>)field.get(model);
    }
    @SuppressWarnings("unchecked") private static java.util.List<BowlingModel.Coin> coins(BowlingModel model)throws Exception{
        var field=BowlingModel.class.getDeclaredField("coins");field.setAccessible(true);
        return (java.util.List<BowlingModel.Coin>)field.get(model);
    }
    private static Rectangle area(Rectangle v,int left,int top,int right,int bottom){
        return new Rectangle(viewX(v,left),viewY(v,top),viewX(v,right)-viewX(v,left),viewY(v,bottom)-viewY(v,top));
    }
    private static void click(BowlingPanel target,int x,int y,int mouseButton){
        Rectangle v=target.view();
        target.dispatchEvent(new MouseEvent(target,MouseEvent.MOUSE_PRESSED,0,0,viewX(v,x),viewY(v,y),1,false,mouseButton));
    }
    private static int viewX(Rectangle v,int x){return v.x+x*v.width/BowlingArt.WIDTH;}
    private static int viewY(Rectangle v,int y){return v.y+y*v.height/BowlingArt.HEIGHT;}

    private static JButton button(Container root,String title){
        var button=(JButton)find(root,c->c instanceof JButton b && title.equals(b.getText()) && b.isShowing());
        check(button!=null,"窗口缺少按钮 "+title);return button;
    }
    private static Component find(Container root,java.util.function.Predicate<Component> predicate){
        for(Component c:root.getComponents()){
            if(predicate.test(c)){return c;}
            if(c instanceof Container child){Component result=find(child,predicate);if(result!=null){return result;}}
        }
        return null;
    }
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

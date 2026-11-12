package pvz;

import java.awt.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.*;
import pvz.model.*;
import pvz.ui.GameFrame;

/** 真正关闭窗口，再创建一个新窗口读磁盘，防止只在同一个Java对象里保留进度。 */
public final class SaveUiTest {
    private SaveUiTest() { }
    public static void main(String[] args)throws Exception {
        Path directory=Files.createTempDirectory(Path.of("out"),"save-window-");
        System.setProperty("pvz.save.file",directory.resolve("adventure.dat").toString());System.setProperty("pvz.save.disabled","false");
        AtomicReference<GameFrame> window=new AtomicReference<>();double[] frozen=new double[3];
        try {
            SwingUtilities.invokeAndWait(()->{
                GameFrame frame=new GameFrame();window.set(frame);frame.setVisible(true);button(frame,"冒险模式").doClick(0);
                GameModel game=model(frame);CampaignModelTest.finishIntro(game);game.plantPeashooter(2,1);
                game.addZombie(new NormalZombie(2,600));for(int i=0;i<110;i++){game.update(.02);}
                button(frame,"速度 ×1").doClick(0);
                frozen[0]=game.getElapsed();frozen[1]=game.getZombies().get(0).getX();frozen[2]=game.getPlant(2,1).getAnimationTime();
                frame.dispose();window.set(null);
            });
            check(Files.size(directory.resolve("adventure.dat"))>100,"关闭窗口写出实际存档");
            SwingUtilities.invokeAndWait(()->{
                GameFrame frame=new GameFrame();window.set(frame);frame.setVisible(true);GameModel game=model(frame);
                check(game.getState()==GameState.PAUSED && game.getElapsed()==frozen[0],"重新启动在菜单等待继续，时间不偷跑");
                check(game.getZombies().get(0).getX()==frozen[1] && game.getPlant(2,1).getAnimationTime()==frozen[2],"恢复退出时的僵尸、植物及各自动作相位");
                check(game.getSpeedMultiplier()==2,"恢复倍速设置");
                button(frame,"继续游戏").doClick(0);check(game.getState()==GameState.RUNNING && game.getElapsed()==frozen[0],"继续当前战斗，不重播关卡开场");
                for(int i=0;i<20;i++){game.updateFrame(.02);}check(game.getElapsed()>frozen[0] && game.getZombies().get(0).getX()<frozen[1],"续玩后真实移动和计时恢复");
            });
            System.out.println("PASS: close/recreate real window, disk checkpoint, menu continue, same plants/zombie/timers/speed, no intro replay");
        } finally {if(window.get()!=null){SwingUtilities.invokeAndWait(()->window.get().dispose());}}
    }
    private static GameModel model(GameFrame frame) {
        try{var field=GameFrame.class.getDeclaredField("model");field.setAccessible(true);return (GameModel)field.get(frame);}
        catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
    }
    private static JButton button(Container root,String text) {
        for(Component c:root.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(text)){return b;}
            if(c instanceof Container child){JButton found=find(child,text);if(found!=null){return found;}}}
        throw new AssertionError("找不到按钮："+text);
    }
    private static JButton find(Container root,String text) {
        for(Component c:root.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(text)){return b;}
            if(c instanceof Container child){JButton found=find(child,text);if(found!=null){return found;}}}return null;
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

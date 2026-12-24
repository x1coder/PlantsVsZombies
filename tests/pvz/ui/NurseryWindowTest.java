package pvz.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import pvz.garden.Garden;
import pvz.model.BowlingModel;
import pvz.model.GameModel;
import pvz.model.GameState;
import static pvz.ui.NurseryPresentationTest.click;

/** 真实窗口验证独立钱包、按键、关窗续玩和保龄球拾取。始终使用临时进度目录。 */
public final class NurseryWindowTest {
    private NurseryWindowTest() { }

    public static void main(String[] args) throws Exception {
        Path folder=Files.createTempDirectory(Path.of("out"),"nursery-ui-");
        System.setProperty("pvz.save.file",folder.resolve("adventure.dat").toAbsolutePath().toString());
        System.setProperty("pvz.save.disabled","false");
        System.setProperty("pvz.audio.disabled","true");
        try {
            GameAssets assets=new GameAssets();
            SwingUtilities.invokeAndWait(()->run(assets,false));
            check(Files.size(folder.resolve("garden-adventure.dat"))>200,"关窗后写盘");
            SwingUtilities.invokeAndWait(()->run(assets,true));
            System.out.println("PASS: nursery lobby, G/number pad/Esc, fullscreen, bowling coins, isolated resume, no duplicate rewards");
        } finally {
            try (var files=Files.list(folder)) {
                for(Path file:files.toList()){ Files.delete(file); }
            }
            Files.delete(folder);
        }
    }

    private static void run(GameAssets assets,boolean resumed) {
        GameFrame frame=new GameFrame(assets);
        try {
            frame.setVisible(true);
            if (resumed) { press(frame,"四季花房"); } else { key(frame,"G"); }
            GardenPanel panel=(GardenPanel)field(frame,"gardenPanel");
            Garden g=panel.garden;
            check(panel.isShowing() && frame.getRootPane().getDefaultButton()==null,"进入花房");
            GameModel adventure=(GameModel)field(frame,"adventureModel");
            double elapsed=adventure.getElapsed();
            GameState state=adventure.getState();
            if (resumed) {
                check(g.balance()==79 && g.day()==2 && g.battleBonus()==0,"余额、水量、已读收入");
                check(g.owns(Garden.Crop.CABBAGE) && g.plot(2).growth()==1 && g.watered(2),"种子及水量续存");
                check(g.claimed(Garden.Badge.FIRST) && g.canal().moves()==1 && g.canal().helped(),"成就与未完成水渠续存");
                key(frame,"4"); click(panel,"badge.0");
                check(g.balance()==79,"重启后不重复奖励");
                click(panel,"back");check(!panel.isShowing(),"返回大厅按钮");
                return;
            }
            click(panel,"pot.0");
            key(frame,"NUMPAD4");click(panel,"badge.0");
            key(frame,"2");click(panel,"buy.2");
            key(frame,"1");click(panel,"pot.2");
            key(frame,"F11");
            check(frame.isFullscreen() && panel.isShowing(),"切换全屏不离开花房");
            click(panel,"day");click(panel,"pot.2");
            key(frame,"F11");
            check(!frame.isFullscreen() && g.balance()==19 && g.water()==2,"全屏点击记一次");
            key(frame,"NUMPAD3");click(panel,"hint");
            key(frame,"R");key(frame,"S");key(frame,"SPACE");key(frame,"ENTER");
            check(g.canal().moves()==1 && panel.isShowing() && adventure.getState()==state && adventure.getElapsed()==elapsed,
                    "按键不传给隐藏的冒险");
            key(frame,"ESCAPE");
            check(!panel.isShowing() && frame.getRootPane().getDefaultButton()!=null,"Esc 恢复大厅默认按钮");
            press(frame,"解谜模式");press(frame,"坚果保龄球");
            ((CrazyDaveOverlay)frame.getGlassPane()).skip();
            key(frame,"G");check(!panel.isShowing(),"战斗中禁用大厅快捷键");
            BowlingPanel bowling=(BowlingPanel)field(frame,"bowlingPanel");
            BowlingModel model=(BowlingModel)field(bowling,"model");
            collect(bowling,model,true);
            collect(bowling,model,false);
            check(model.coinsCollected()==60 && g.balance()==79 && g.battleBonus()==60,"拾取金额实际入账且无重复");
            press(frame,"菜单");press(frame,"返回解谜模式");press(frame,"返回主菜单");
            key(frame,"G");
            check(panel.isShowing() && g.balance()==79 && g.battleBonus()==0,"打开钱包只确认收入");
        } catch (Exception e) { throw new IllegalStateException(e); }
        finally { frame.dispose(); }
    }

    @SuppressWarnings("unchecked")
    private static void collect(BowlingPanel panel,BowlingModel model,boolean gold) throws Exception {
        var constructor=BowlingModel.Coin.class.getDeclaredConstructor(double.class,double.class,boolean.class);
        constructor.setAccessible(true);
        var coins=(List<BowlingModel.Coin>)field(model,"coins");
        coins.add(constructor.newInstance(400.0,300.0,gold));
        var view=panel.view();
        for (int i=0;i<2;i++) {
            panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,System.currentTimeMillis(),
                    0,view.x+view.width/2,view.y+view.height/2,1,false,MouseEvent.BUTTON1));
        }
    }

    private static Object field(Object owner,String name) throws Exception {
        var field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);return field.get(owner);
    }

    private static void key(GameFrame frame,String key) {
        var root=frame.getRootPane();
        Object action=root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key));
        root.getActionMap().get(action).actionPerformed(new ActionEvent(root,ActionEvent.ACTION_PERFORMED,key));
        frame.validate();
    }

    private static void press(GameFrame frame,String text) {
        frame.validate();
        JButton found=find(frame,text);
        check(found!=null,"可见按钮 "+text);
        found.doClick(0);
        frame.validate();
    }

    private static JButton find(Container parent,String text) {
        for(Component child:parent.getComponents()){
            if(!child.isShowing()){continue;}
            if(child instanceof JButton b && b.getText().equals(text)){return b;}
            if(child instanceof Container c){
                JButton b=find(c,text);
                if(b!=null){return b;}
            }
        }
        return null;
    }

    private static void check(boolean ok,String detail) { if(!ok){throw new AssertionError(detail);} }
}

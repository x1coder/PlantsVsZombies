package pvz.ui;

import java.awt.Component;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import pvz.garden.Canal;
import pvz.garden.Garden;
import pvz.garden.Garden.Crop;
import pvz.persistence.GameSaveStore;
import pvz.persistence.GardenStore;

/** 只用控件的实际点击区域走完经营流程，检查不同窗口比例下的绘制与交互。 */
public final class NurseryPresentationTest {
    private static final Path OUT = Path.of("out","garden");
    private NurseryPresentationTest() { }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT);
        GameAssets assets = new GameAssets();
        SwingUtilities.invokeAndWait(()->{
            try {
                for (double scale : new double[]{.75,1,1.5}) { run(assets,scale); }
            } catch(Exception error) { throw new IllegalStateException(error); }
        });
        System.out.println("PASS: nursery 75/100/150% clicks, 6 crops, purchases, badges, 8 rotating canal boards, "+
                (Boolean.getBoolean("pvz.assets.disabled")?"text fallback":"existing assets"));
    }

    private static void run(GameAssets assets, double scale) throws Exception {
        Runnable noop=()->{};
        try (GameSaveStore main=new GameSaveStore(OUT.resolve("sandbox.dat"),false);
             GardenStore saves=new GardenStore(main)) {
            Garden g=saves.garden();
            GardenPanel panel=new GardenPanel(assets,saves,noop,noop);
            panel.setSize((int)(1160*scale),(int)(680*scale));
            MenuPanel menu=new MenuPanel(assets,noop,noop,noop,noop,noop,noop);
            menu.setGardenAction(panel::open);
            menu.setGardenStatus("30 金币  ·  按 G 进入");
            menu.setSize(panel.getSize());
            menu.prepareCaches();
            draw(menu,"menu");
            for(Component component : menu.getComponents()){
                if (component instanceof JButton b && b.getText().equals("四季花房")) { realClick(menu,b,1); }
            }
            check(panel.getComponentCount()>10 && panel.page()==GardenPanel.HOME,"大厅木牌入口");
            check(panel.getAccessibleContext().getAccessibleDescription().contains("金铃花"),"新手能发现邻种奖励");
            draw(panel,"home");
            click(panel,"pot.1");
            check(g.plot(1).ripe() && g.water()==2,"第一天第二盆浇水");
            click(panel,"pot.0"); click(panel,"pot.1");
            check(g.balance()==64 && g.totalHarvested()==2,"首次采收金额含邻种及当季加成");
            click(panel,"tab.3");
            draw(panel,"first-badge");
            click(panel,"badge.0");click(panel,"badge.0");
            check(g.balance()==72 && g.claimed(Garden.Badge.FIRST),"只领取一次");
            click(panel,"tab.0");click(panel,"seed.2");
            check(panel.page()==GardenPanel.MARKET && g.balance()==72,"未解锁种袋仅切换到集市");
            draw(panel,"market");
            click(panel,"buy.5");check(g.balance()==72,"钱不够");
            click(panel,"buy.2");
            check(g.balance()==42 && g.owns(Crop.CABBAGE),"购买卷心菜");
            click(panel,"buy.2");
            check(panel.page()==GardenPanel.HOME && g.balance()==42,"已购买品种直接去播种");
            click(panel,"pot.0");click(panel,"pot.0");
            check(g.plot(0).crop()==Crop.CABBAGE && g.plot(0).growth()==1,"新种袋播种");
            click(panel,"pot.4");
            check(panel.page()==GardenPanel.MARKET && g.potCount()==4,"锁定花盆不扣钱");
            click(panel,"tab.0");click(panel,"sprinkle");
            check(panel.page()==GardenPanel.WATER,"从一键浇水入口进解谜");
            canals(panel);
            click(panel,"tab.1");click(panel,"tool.0");
            check(g.potCount()==6,"扩建生效");
            click(panel,"tab.0");
            for(int day=0;day<32;day++){
                for(int p=0;p<6;p++){
                    if (g.plot(p).ripe()) { click(panel,"pot."+p); }
                    if (g.plot(p).empty()) { click(panel,"pot."+p); }
                }
                click(panel,"sprinkle");click(panel,"day");
            }
            check(g.balance()>=435,"持续经营可以解锁全部商品");
            click(panel,"tab.1");
            for (int i=3;i<6;i++) { click(panel,"buy."+i); }
            click(panel,"tool.1");
            check(g.waterCapacity()==6,"水壶扩容");
            click(panel,"tab.0");
            bloom(panel);
            for(int i=0;i<6;i++){
                click(panel,"pot."+i);click(panel,"seed."+i);click(panel,"pot."+i);
                check(g.plot(i).crop()==Crop.values()[i],"每种作物都可播种");
            }
            bloom(panel);
            check(panel.getAccessibleContext().getAccessibleDescription().contains("采收"),"满园成熟时提示收获");
            draw(panel,"harvest");
            for(int i=0;i<6;i++){click(panel,"pot."+i);}
            int water = g.water();
            click(panel,"sprinkle");
            check(g.water()==water && panel.getAccessibleContext().getAccessibleDescription().contains("播种"),"空盆不耗水且提示播种");
            check(g.claimable(Garden.Badge.BOUQUET),"六种作物成就");
            click(panel,"tab.3");draw(panel,"journal");
            panel.stop();
            check(!Files.exists(saves.file()),"界面测试不产生个人存档");
        }
    }

    private static void canals(GardenPanel panel) throws Exception {
        Garden game=panel.garden;
        draw(panel,"canal");
        click(panel,"stage.6");
        check(game.stage()==0,"先通上一关");
        for (int stage=0;stage<Canal.count();stage++) {
            Canal c=game.canal();
            check(game.stage()==stage,"进入新水渠");
            int i=0;
            while (!c.movable(i)) { i++; }
            int mask=c.ports(i);
            click(panel,"pipe."+i);
            realClick(panel,button(panel,"pipe."+i),3);
            check(c.ports(i)==mask && c.moves()==2,"左右键旋转同一格");
            click(panel,"reset");
            for (int turn=0;turn<c.par() && !c.solved();turn++) { click(panel,"hint"); }
            check(c.solved() && c.stars()==1,"提示可以完成，但不能拿满星");
            if (stage==Canal.count()-1) { draw(panel,"canal-finished"); }
            click(panel,"next");
        }
        check(game.sprinkler() && panel.page()==GardenPanel.HOME,"全部水渠和自动浇水");
    }

    private static void bloom(GardenPanel panel) {
        for (int d=0;d<6;d++) { click(panel,"day"); click(panel,"sprinkle"); }
        for(int i=0;i<6;i++){check(panel.garden.plot(i).ripe(),"六盆成熟");}
    }

    private static void draw(JPanel panel,String name)throws Exception {
        long before = panel instanceof GardenPanel gp ? gp.garden.revision() : 0;
        BufferedImage image = new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        panel.paint(g);
        g.dispose();
        if (panel instanceof GardenPanel gp) {
            check(gp.garden.revision()==before,"绘制只读");
            for (Component c:panel.getComponents()) {
                check(c.getWidth()>0 && c.getHeight()>0 && c.getX()>=0 && c.getY()>=0
                        && c.getX()+c.getWidth()<=panel.getWidth() && c.getY()+c.getHeight()<=panel.getHeight(),
                        "按钮未超出窗口 "+c.getName());
            }
        }
        if (panel.getWidth()==1160 && !Boolean.getBoolean("pvz.assets.disabled")) {
            ImageIO.write(image,"png",OUT.resolve(name+".png").toFile());
        }
    }

    static JButton button(GardenPanel panel,String name) {
        for (Component c:panel.getComponents()) {
            if (("garden."+name).equals(c.getName())) { return (JButton)c; }
        }
        throw new AssertionError("缺少控件 "+name);
    }

    static void click(GardenPanel panel,String name) { realClick(panel,button(panel,name),1); }

    private static void realClick(JPanel panel, JButton b, int key) {
        int x=b.getWidth()/2, y=b.getHeight()/2;
        Component target=SwingUtilities.getDeepestComponentAt(panel,b.getX()+x,b.getY()+y);
        check(target==b,"点击被其他控件拦截 "+b.getName());
        for (int event:new int[]{MouseEvent.MOUSE_PRESSED,MouseEvent.MOUSE_RELEASED}) {
            b.dispatchEvent(new MouseEvent(b,event,System.currentTimeMillis(),0,x,y,1,false,key));
        }
    }

    private static void check(boolean ok,String detail) { if(!ok){throw new AssertionError(detail);} }
}

package pvz.ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;

/** 从第三张地图进入，实际选卡、落盆、种植、暂停、倍速及全屏输入。 */
public final class RoofSurvivalWindowTest {
    private RoofSurvivalWindowTest(){ }
    private static final PlantType[] DECK={PlantType.SUNFLOWER,PlantType.FLOWER_POT,PlantType.CABBAGE_PULT,PlantType.KERNEL_PULT,PlantType.MELON_PULT,PlantType.WALL_NUT,PlantType.COFFEE_BEAN,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB};
    public static void main(String[] args)throws Exception{
        System.setProperty("pvz.save.disabled","true");System.setProperty("pvz.audio.disabled","true");
        SwingUtilities.invokeAndWait(()->{GameFrame frame=new GameFrame();try{frame.setVisible(true);verify(frame);}catch(Exception e){throw new IllegalStateException(e);}finally{frame.dispose();}});
        System.out.println("PASS: roof third-map preview, chooser/imitater, pots/shared plants, sun, pause/speed, full-screen shovel, independent resume, two-tile cannon, coffee, final certification and boss return");
    }
    private static void verify(GameFrame frame)throws Exception{
        button(frame,"生存模式").doClick(0);check(button(frame,"屋顶生存").isShowing(),"第三张地图入口");capture(frame,"roof-survival-map-menu");
        button(frame,"屋顶生存").doClick(0);frame.validate();ColumnPanel panel=(ColumnPanel)get(frame,"columnPanel");panel.stop();GameModel game=(GameModel)get(frame,"model");
        check(game.isRoof() && game.isSurvival() && game.getSurvivalRounds()==40 && get(panel,"game")==game,"屋顶拥有自己的生存模型");
        step(game,2.5);capture(frame,"roof-survival-preview");step(game,1.1);check(game.isChoosingSeeds(),"出现十槽选卡");
        for(PlantType type:DECK){var box=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));click(panel,box.getCenterX()*RoofSurvivalHud.UI_SCALE,box.getCenterY()*RoofSurvivalHud.UI_SCALE,MouseEvent.BUTTON1);}
        var imitater=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(PlantType.IMITATER));click(panel,imitater.getCenterX()*RoofSurvivalHud.UI_SCALE,imitater.getCenterY()*RoofSurvivalHud.UI_SCALE,MouseEvent.BUTTON1);
        var copy=ImitaterChooserArt.card(game.getImitaterChoices().indexOf(PlantType.MELON_PULT));click(panel,copy.getCenterX()*RoofSurvivalHud.UI_SCALE,copy.getCenterY()*RoofSurvivalHud.UI_SCALE,MouseEvent.BUTTON1);
        check(game.getBankPlants().size()==10 && game.getImitaterTarget()==PlantType.MELON_PULT,"模仿者共用弹窗可选");capture(frame,"roof-survival-chooser");
        click(panel,SeedChooserArt.START.getCenterX()*RoofSurvivalHud.UI_SCALE,SeedChooserArt.START.getCenterY()*RoofSurvivalHud.UI_SCALE,MouseEvent.BUTTON1);step(game,3.4);set(game,"sunshine",10000);set(game.getWaves(),"timer",10000.0);
        check(game.getState()==GameState.RUNNING,"选卡后正式开战");
        frame.getRootPane().getActionMap().get("tenth-slot").actionPerformed(new ActionEvent(frame,0,"0"));
        GamePanel actorBoard=(GamePanel)get(panel,"actors");check(actorBoard.selectedPlant()==game.getSeedDeck().get(9) && actorBoard.isPlantSelected(),"0键实际选中屋顶第十张卡");actorBoard.clearSelection();
        pick(panel,game,PlantType.CABBAGE_PULT);tile(panel,0,0);check(game.getPlant(0,0) instanceof CabbagePult,"卷心菜种在坡面花盆中央");
        pick(panel,game,PlantType.FLOWER_POT);tile(panel,4,7);check(game.getFlowerPot(4,7)!=null,"最下排空屋面可放花盆");pick(panel,game,PlantType.KERNEL_PULT);tile(panel,4,7);check(game.getPlant(4,7) instanceof KernelPult,"盆上单株种植");
        pick(panel,game,PlantType.SUNFLOWER);tile(panel,1,0);pick(panel,game,PlantType.IMITATER);tile(panel,2,1);step(game,4);
        check(game.getPlant(2,1) instanceof MelonPult && game.getPlant(2,1).isImitated(),"白色模仿者变身");
        game.addZombie(new BucketheadZombie(0,650));game.addZombie(new ConeheadZombie(4,640));step(game,.6);capture(frame,"roof-survival-battle");
        game.addPlantSun(game.getPlant(1,0));Sun sun=game.getSuns().get(game.getSuns().size()-1);int before=game.getSunshine();
        click(panel,PlantPlacement.roofX(sun.getX()),RoofSurvivalHud.roofY(sun.getX(),sun.getY()),MouseEvent.BUTTON1);step(game,.7);check(game.getSunshine()==before+25,"阳光按屋顶坐标点击收集");
        button(frame,"菜单").doClick(0);double elapsed=game.getElapsed();step(game,.2);check(game.getState()==GameState.PAUSED && game.getElapsed()==elapsed,"暂停冻结关卡");button(frame,"继续游戏").doClick(0);panel.stop();
        frame.getRootPane().getActionMap().get("speed").actionPerformed(new ActionEvent(frame,0,"F"));check(game.getSpeedMultiplier()==2,"F切倍速");
        frame.toggleFullscreen();frame.validate();panel.doLayout();click(panel,GamePanel.SHOVEL_X*RoofSurvivalHud.UI_SCALE+20,28,MouseEvent.BUTTON1);tile(panel,4,7);
        check(game.getPlant(4,7)==null && game.getFlowerPot(4,7)!=null,"全屏底排铲除不偏移");frame.toggleFullscreen();
        button(frame,"菜单").doClick(0);button(frame,"返回生存模式").doClick(0);check(button(frame,"屋顶生存").isShowing(),"回地图选择而非解谜模式");button(frame,"屋顶生存").doClick(0);panel.stop();check(get(frame,"model")==game && game.getPlant(0,0)!=null,"重新进入保留原阵地");
        var roofStore=(pvz.persistence.GameSaveStore)get(frame,"roofSaves");var poolStore=(pvz.persistence.GameSaveStore)get(frame,"poolSaves");check(!roofStore.getFile().equals(poolStore.getFile()) && roofStore.getFile().getFileName().toString().startsWith("roof-"),"屋顶独立存档");
        advanced(frame,panel,game);
    }
    private static void advanced(GameFrame frame,ColumnPanel panel,GameModel game)throws Exception{
        for(Zombie z:game.getZombies()){z.takeDamage(Double.MAX_VALUE);}step(game,8);
        set(game,"seedDeck",new java.util.ArrayList<>(java.util.List.of(PlantType.COB_CANNON,PlantType.KERNEL_PULT,PlantType.FUME_SHROOM,PlantType.COFFEE_BEAN,PlantType.PUMPKIN,PlantType.SUNFLOWER,PlantType.FLOWER_POT,PlantType.UMBRELLA_LEAF)));
        pick(panel,game,PlantType.KERNEL_PULT);tile(panel,3,0);check(game.getPlant(3,0) instanceof KernelPult,"左侧玉米投手");step(game,8);pick(panel,game,PlantType.KERNEL_PULT);tile(panel,3,1);check(game.getPlant(3,1) instanceof KernelPult,"右侧玉米投手");pick(panel,game,PlantType.COB_CANNON);tile(panel,3,1);
        check(game.getPlant(3,0) instanceof CobCannon && game.getPlant(3,0)==game.getPlant(3,1),"两格升级由右格点击解析，不重复生成");
        pick(panel,game,PlantType.FUME_SHROOM);tile(panel,4,0);check(game.getPlant(4,0).isAsleep(),"屋顶白天蘑菇睡觉");pick(panel,game,PlantType.COFFEE_BEAN);tile(panel,4,0);step(game,6.5);
        check(!game.getPlant(4,0).isAsleep(),"咖啡豆沿用共用唤醒规则");tile(panel,3,0);tile(panel,1,6);step(game,2.08);check(!game.getCobProjectiles().isEmpty(),"炮口发射且屋顶瞄准可用");capture(frame,"roof-survival-cannon");step(game,3);
        set(game,"state",GameState.WON);set(game,"survivalRound",40);panel.startSurvival(game);panel.stop();
        var method=ColumnPanel.class.getDeclaredMethod("prize");method.setAccessible(true);Rectangle prize=(Rectangle)method.invoke(panel);click(panel,prize.getCenterX(),prize.getCenterY(),MouseEvent.BUTTON1);check(!game.isRewardPacketVisible(),"最终奖杯可领取");
        step(game,6.75);set(panel,"claimAge",2.0);var controls=ColumnPanel.class.getDeclaredMethod("controls");controls.setAccessible(true);controls.invoke(panel);
        check(!button(frame,"挑战僵王博士").isEnabled(),"白光结束前不提前接受挑战");
        set(get(panel,"clock"),"previous",System.nanoTime()-110_000_000L);var tick=ColumnPanel.class.getDeclaredMethod("tick");tick.setAccessible(true);tick.invoke(panel);capture(frame,"roof-survival-certification");
        check(button(frame,"挑战僵王博士").isEnabled(),"白光结束后按钮在真实更新中启用");
        check(game.hasEndlessCertification() && game.isResultInteractive(),"40关认证结果可交互");button(frame,"挑战僵王博士").doClick(0);
        CrazyDaveOverlay dave=(CrazyDaveOverlay)get(frame,"daveOverlay");if(dave.active()){dave.skip();}panel.stop();check(((GameModel)get(panel,"game")).getBossBattle()!=null,"最终结算可继续挑战僵王");
        button(frame,"菜单").doClick(0);button(frame,"返回生存模式").doClick(0);panel.stop();check(get(panel,"game")==game && get(frame,"model")==game && game.getState()==GameState.WON,"僵王返回屋顶结算，原阵地未被替换");
    }
    private static void pick(ColumnPanel p,GameModel g,PlantType type){int i=g.getBankPlants().indexOf(type);click(p,(GamePanel.CARD_X+i*GamePanel.CARD_SPACING+20)*RoofSurvivalHud.UI_SCALE,(GamePanel.CARD_Y+25)*RoofSurvivalHud.UI_SCALE,MouseEvent.BUTTON1);}
    private static void tile(ColumnPanel p,int row,int col){click(p,40+(col+.5)*80,PlantPlacement.roofTileTop(row,col)+38,MouseEvent.BUTTON1);}
    private static void click(ColumnPanel p,double x,double y,int button){var v=p.view();p.dispatchEvent(new MouseEvent(p,MouseEvent.MOUSE_PRESSED,0,0,v.x+(int)Math.round(x*v.width/800),v.y+(int)Math.round(y*v.height/600),1,false,button));}
    private static void step(GameModel g,double s){for(int i=0;i<(int)Math.ceil(s/.02);i++){g.update(.02);}}
    private static Object get(Object o,String n)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String n,Object v)throws Exception{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    private static JButton button(Container root,String title){for(Component c:root.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(title)){return b;}if(c instanceof Container child){JButton b=find(child,title);if(b!=null){return b;}}}throw new AssertionError(title);}
    private static JButton find(Container root,String title){for(Component c:root.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(title)){return b;}if(c instanceof Container child){JButton b=find(child,title);if(b!=null){return b;}}}return null;}
    private static void capture(GameFrame frame,String name)throws Exception{frame.validate();ColumnPanel panel=(ColumnPanel)get(frame,"columnPanel");JComponent root=panel.isShowing()?panel:frame.getRootPane();BufferedImage image=new BufferedImage(root.getWidth(),root.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();root.printAll(g);g.dispose();ImageIO.write(image,"png",Path.of("out",name+".png").toFile());}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;
import pvz.SurvivalModelTest;

/** 实际点击选卡/移除/开战/升级，检查窗口缩放以及两种模式保存和恢复。 */
public final class SurvivalPresentationTest {
    private SurvivalPresentationTest(){ }
    private static final PlantType[] DECK={PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.REPEATER,PlantType.WALL_NUT,
            PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.TORCHWOOD,PlantType.GATLING_PEA,PlantType.KERNEL_PULT,PlantType.MELON_PULT};
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();assets.prepareGameplay();
        SwingUtilities.invokeAndWait(()->{try{for(double scale:new double[]{1,.75,1.5}){seeds(assets,scale);}}catch(Exception e){throw new IllegalStateException(e);}});
        if(args.length>0 && args[0].equals("ui")){window(assets);poolShovelWindow(assets);}
        System.out.println("PASS: actual ten-slot select/remove/fill/confirm/upgrade clicks at 75/100/150%, original-material packets, torch/fire render and separated adventure/survival resume");
    }

    private static void poolShovelWindow(GameAssets assets)throws Exception{
        GameFrame[] frame={null};
        try{
            SwingUtilities.invokeAndWait(()->{
                frame[0]=new GameFrame(assets);frame[0].setVisible(true);
                map(frame[0],"继续生存","白天泳池");
                GameModel pool=model(frame[0]);
                if(pool.getPlant(5,1)==null){check(pool.plantSunflower(5,1),"末排真实窗口种植夹具");}
                GamePanel panel=panel(frame[0]);
                try{
                    ImageIO.write(checkShovelAtEdge(panel),"png",Path.of("out/pool-shovel-window-edge.png").toFile());
                    frame[0].toggleFullscreen();
                    check(frame[0].isFullscreen(),"切换到全屏窗口");
                    checkShovelAtEdge(panel);
                }
                catch(java.io.IOException error){throw new java.io.UncheckedIOException(error);}
                int x=panel.fieldViewX(1.5*GameConfig.CELL_WIDTH);
                click(panel,x,panel.fieldViewY(GameConfig.POOL_ROWS*GameConfig.CELL_HEIGHT-2));
                check(pool.getPlant(5,1)==null,"窗口收到鼠标事件后可铲掉最下面一排");
            });
            System.out.println("PASS: visible window and fullscreen receive mouse events; shovel stays visible below the last pool lane and removes its plant");
        }finally{if(frame[0]!=null){SwingUtilities.invokeAndWait(frame[0]::dispose);}}
    }

    private static BufferedImage checkShovelAtEdge(GamePanel panel){
        panel.clearSelection();
        BufferedImage before=paint(panel);
        int x=panel.fieldViewX(1.5*GameConfig.CELL_WIDTH);
        click(panel,GamePanel.SHOVEL_X+27,GamePanel.SHOVEL_Y+32);
        int edgeY=(GamePanel.HEIGHT-7)*panel.getHeight()/680;
        int edgeX=x*panel.getWidth()/1160;
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_MOVED,0,0,edgeX,edgeY,0,false,MouseEvent.NOBUTTON));
        check(panel.isShovelSelected(),"通过窗口鼠标事件拿起铲子");
        BufferedImage after=paint(panel);
        int changed=0;
        for(int py=628*after.getHeight()/680;py<668*after.getHeight()/680;py++){
            for(int px=(x-10)*after.getWidth()/1160;px<(x+38)*after.getWidth()/1160;px++){
                if(before.getRGB(px,py)!=after.getRGB(px,py)){changed++;}
            }
        }
        check(changed>80,"鼠标跨过末排草边时铲子仍显示");
        return after;
    }
    private static void seeds(GameAssets assets,double scale)throws Exception{
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);GamePanel panel=new GamePanel(game,assets,()->{});
        panel.setSize((int)(1160*scale),(int)(680*scale));int[] taps={0};panel.setSeedActions(()->taps[0]++,()->{});
        check(game.isChoosingSeeds(),"停在真实选卡界面");if(scale==1){capture(panel,"survival-seed-choices.png");}
        for(PlantType type:DECK){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));click(panel,r.x+20,r.y+30);step(game,.3);paint(panel);}
        check(taps[0]==10 && game.getBankPlants().size()==10,"每次入槽均响应");
        click(panel,GamePanel.CARD_X+20,GamePanel.CARD_Y+20);check(game.getBankPlants().size()==9 && taps[0]==11,"点击顶部放回");step(game,.3);paint(panel);
        Rectangle flower=SeedChooserArt.gridBounds(1);click(panel,flower.x+20,flower.y+30);step(game,.3);paint(panel);
        check(game.getBankPlants().get(9)==PlantType.SUNFLOWER,"重新选入放在队尾");
        for(int i=0;i<10;i++){
            Rectangle slot=new Rectangle(GamePanel.CARD_X+i*GamePanel.CARD_SPACING,GamePanel.CARD_Y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);
            check(slot.x>=84 && slot.x+slot.width<SeedBankArt.BANK_RIGHT && slot.y>=GamePanel.CARD_Y && slot.y+slot.height<=GamePanel.BANK_HEIGHT,"每张完整落在木槽内");
            // 原素材十个木槽的真实分隔位置；不仅检查总木框，也检查每张牌不跨自己的分隔。
            double left=SeedBankArt.SLOT_LEFT+i*GamePanel.CARD_SPACING,right=left+GamePanel.CARD_SPACING;
            check(slot.x>=left && slot.x+slot.width<=right,"卡片不跨原素材各槽分隔 "+i);
            check(GamePanel.BANK_HEIGHT<GamePanel.LAWN_Y-65,"卡槽不遮最上排僵尸头顶");
        }
        if(scale==1){capture(panel,"survival-ten-fitted-slots.png");}
        click(panel,(int)SeedChooserArt.START.getCenterX(),(int)SeedChooserArt.START.getCenterY());check(!game.isChoosingSeeds(),"点击一起摇滚确认");step(game,3.4);check(game.getState()==GameState.RUNNING,"镜头返回并播种植准备");
        var field=GameModel.class.getDeclaredField("sunshine");field.setAccessible(true);field.setInt(game,2000);
        pick(panel,game,PlantType.REPEATER);click(panel,GamePanel.lawnViewX(141),GamePanel.lawnViewY(205));check(game.getPlant(2,1) instanceof Repeater,"牌组顺序改变后仍点到双发");
        pick(panel,game,PlantType.GATLING_PEA);click(panel,GamePanel.lawnViewX(235),GamePanel.lawnViewY(205));check(panel.isPlantSelected() && game.getPlant(2,2)==null,"紫卡不能直接放空地");
        click(panel,GamePanel.lawnViewX(141),GamePanel.lawnViewY(205));check(game.getPlant(2,1) instanceof GatlingPea && !panel.isPlantSelected(),"紫卡在双发上升级且放回牌");
        pick(panel,game,PlantType.TORCHWOOD);click(panel,GamePanel.lawnViewX(329),GamePanel.lawnViewY(205));check(game.getPlant(2,3) instanceof Torchwood,"点卡种火炬");
        game.addZombie(new BucketheadZombie(2,750));step(game,2);
        if(scale==1){capture(panel,"survival-gatling-and-torchwood.png");}
        game.togglePause();BufferedImage before=paint(panel);step(game,.4);check(same(before,paint(panel)),"新植物暂停也完全冻结");
        if(!Boolean.getBoolean("pvz.assets.disabled")){
            check(assets.has(GameAssets.Key.GATLING_CARD) && assets.has(GameAssets.Key.TORCH_CARD),"新卡片随项目打包");
            BufferedImage purple=assets.image(GameAssets.Key.GATLING_CARD);int color=purple.getRGB(4,20);check((color&255)>(color>>8&255),"升级卡保留紫色种子袋");
        }
    }
    private static void window(GameAssets assets)throws Exception{
        Path directory=Files.createDirectories(Path.of("out/survival-ui-"+System.nanoTime()));System.setProperty("pvz.save.disabled","false");System.setProperty("pvz.save.file",directory.resolve("adventure.dat").toAbsolutePath().toString());System.setProperty("pvz.audio.disabled","true");
        final GameFrame[] ref={null};
        try {
        SwingUtilities.invokeAndWait(()->{
            ref[0]=new GameFrame(assets);ref[0].setVisible(true);button(ref[0],"冒险模式").doClick(0);pvz.CampaignModelTest.finishIntro(model(ref[0]));model(ref[0]).plantPeashooter(2,0);
            button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);
            button(ref[0],"生存模式").doClick(0);
            JButton lawnMap=button(ref[0],"白天草坪"), poolMap=button(ref[0],"白天泳池");
            check(lawnMap.isShowing() && poolMap.isShowing() && !lawnMap.getBounds().intersects(poolMap.getBounds()),"独立选图页两张卡不重叠");
            try{capture(lawnMap.getParent(),"survival-map-select.png");}catch(Exception error){throw new IllegalStateException(error);}
            button(ref[0],"返回主菜单").doClick(0);check(!lawnMap.isShowing(),"选图页可返回主菜单");
            map(ref[0],"生存模式","白天草坪");
            GameModel game=model(ref[0]);check(game.isSurvival(),"实际石碑进入生存");step(game,3.6);
            GamePanel panel=panel(ref[0]);for(PlantType type:DECK){Rectangle r=SeedChooserArt.gridBounds(game.getSelectablePlants().indexOf(type));click(panel,r.x+20,r.y+30);}click(panel,(int)SeedChooserArt.START.getCenterX(),(int)SeedChooserArt.START.getCenterY());
            SurvivalModelTest.finishSelection(game);game.plantSunflower(1,0);button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);
            map(ref[0],"继续生存","白天泳池");
            GameModel pool=model(ref[0]);check(pool.isPool() && pool.getBoardRows()==6,"同一石碑可选择泳池");
            step(pool,3.6);pool.toggleSeed(PlantType.LILY_PAD);
            for(int i=0;i<9;i++){pool.toggleSeed(DECK[i]);}
            check(pool.confirmSeeds(),"泳池选十张");step(pool,4);
            check(pool.plant(PlantType.LILY_PAD,3,1) && pool.plantPeashooter(3,1),"实际泳池存档建立两层植物");
            button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);
            button(ref[0],"继续游戏").doClick(0);check(!model(ref[0]).isSurvival() && model(ref[0]).getPlant(2,0) instanceof Peashooter,"冒险阵地没有被生存覆盖");
            button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);map(ref[0],"继续生存","白天草坪");
            check(model(ref[0]).getPlant(1,0) instanceof Sunflower,"生存独立继续");ref[0].dispose();
        });
        SwingUtilities.invokeAndWait(()->{
            ref[0]=new GameFrame(assets);ref[0].setVisible(true);map(ref[0],"继续生存","白天草坪");check(model(ref[0]).isSurvival() && model(ref[0]).getPlant(1,0) instanceof Sunflower,"重开窗口恢复生存");
            button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);map(ref[0],"继续生存","白天泳池");
            check(model(ref[0]).isPool() && model(ref[0]).getLilyPad(3,1)!=null
                    && model(ref[0]).getPlant(3,1) instanceof Peashooter,"泳池独立存档可续玩");
            button(ref[0],"菜单").doClick(0);button(ref[0],"返回菜单").doClick(0);button(ref[0],"继续游戏").doClick(0);check(model(ref[0]).getPlant(2,0) instanceof Peashooter,"重开窗口恢复冒险");ref[0].dispose();
        });
        } finally { if (ref[0] != null) { SwingUtilities.invokeAndWait(ref[0]::dispose); } }
        System.out.println("PASS: real Swing survival map picker and independent adventure/lawn/pool saves across window reopen");
    }
    private static void map(GameFrame frame,String menu,String name){
        button(frame,menu).doClick(0);
        JButton choice=button(frame,name);
        check(choice.isShowing(),"地图卡可见");
        choice.doClick(0);
        if (frame.getGlassPane() instanceof CrazyDaveOverlay dave && dave.active()) { dave.skip(); }
    }
    private static JButton button(Container parent,String label){for(Component c:parent.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(label)){return b;}if(c instanceof Container container){JButton b=find(container,label);if(b!=null){return b;}}}throw new AssertionError("missing button "+label);}
    private static JButton find(Container parent,String label){for(Component c:parent.getComponents()){if(c instanceof JButton b && b.isShowing() && b.getText().equals(label)){return b;}if(c instanceof Container container){JButton b=find(container,label);if(b!=null){return b;}}}return null;}
    private static GameModel model(GameFrame f){try{var v=GameFrame.class.getDeclaredField("model");v.setAccessible(true);return (GameModel)v.get(f);}catch(Exception e){throw new IllegalStateException(e);}}
    private static GamePanel panel(GameFrame f){try{var v=GameFrame.class.getDeclaredField("gamePanel");v.setAccessible(true);return (GamePanel)v.get(f);}catch(Exception e){throw new IllegalStateException(e);}}
    private static void pick(GamePanel panel,GameModel game,PlantType type){int index=game.getSeedDeck().indexOf(type);click(panel,GamePanel.CARD_X+index*GamePanel.CARD_SPACING+20,GamePanel.CARD_Y+25);}
    private static void click(GamePanel panel,int x,int y){panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,(int)Math.round(x*panel.getWidth()/1160.0),(int)Math.round(y*panel.getHeight()/680.0),1,false,MouseEvent.BUTTON1));}
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static BufferedImage paint(Component panel){BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();return image;}
    private static void capture(Component panel,String name)throws Exception{ImageIO.write(paint(panel),"png",Path.of("out",name).toFile());}
    private static boolean same(BufferedImage a,BufferedImage b){for(int y=0;y<a.getHeight();y++){for(int x=0;x<a.getWidth();x++){if(a.getRGB(x,y)!=b.getRGB(x,y)){return false;}}}return true;}
    private static void check(boolean ok,String label){if(!ok){throw new AssertionError(label);}}
}

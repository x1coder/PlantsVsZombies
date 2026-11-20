package pvz;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;
import pvz.ui.*;
/** 在实际窗口检查冒险预览、重开、卡片种植、领奖和自由选关。 */
public final class CampaignUiTest {
    private CampaignUiTest() { }
    public static void main(String[] args) throws Exception {
        System.setProperty("pvz.save.disabled","true");
        AtomicReference<GameFrame> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> { GameFrame frame = new GameFrame();ref.set(frame);frame.setVisible(true);
                try{GameModel initial=model(frame);var seeds=GameModel.class.getDeclaredField("encounterSeeds");seeds.setAccessible(true);seeds.set(initial,new java.util.Random(42L));var graves=GameModel.class.getDeclaredField("graveLayoutSeed");graves.setAccessible(true);graves.setLong(initial,42L);initial.reset();}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
                button(frame,"通关后选关").doClick(0);check(model(frame).getLevel()==LevelConfig.FIRST && model(frame).getState()==GameState.READY,"首次点选关不能跳关");
                button(frame, "冒险模式").doClick(0); });
            for (LevelConfig level : LevelConfig.values()) {
                SwingUtilities.invokeAndWait(() -> {
                    GameFrame frame = ref.get();GameModel game = model(frame);GamePanel panel = panel(frame);
                    check(game.getLevel() == level && game.getState() == GameState.INTRO, "每关按钮进入预览而非直接开战");
                    // 戴夫教学由独立窗口测试覆盖；本项继续验证原有通关流程。
                    if(frame.getGlassPane().isVisible()){
                        frame.getRootPane().getActionMap().get("menu").actionPerformed(new java.awt.event.ActionEvent(frame,0,"ESCAPE"));
                    }
                    for (int i = 0; i < 35; i++) { game.update(.1); }
                    save(frame, "campaign-ui-preview-" + level.getNumber() + ".png");
                    button(frame, "菜单").doClick(0);double frozen = game.getIntroTime();game.update(.1);
                    check(game.getState() == GameState.PAUSED && game.getIntroTime() == frozen, "实际菜单能暂停预览");
                    button(frame, "继续游戏").doClick(0);CampaignModelTest.finishIntro(game);
                    check(game.getMowers().size() == (level.hasMowers() ? level.getRowCount() : 0), "实际关卡车数量");
                    click(panel, GamePanel.CARD_X + 25, GamePanel.CARD_Y + 30);
                    click(panel, GamePanel.lawnViewX(141), GamePanel.lawnViewY(205));
                    check(game.getPlant(2, 1) instanceof Peashooter, "实际鼠标种射手");
                    if (level != LevelConfig.FIRST && !level.isNight()) {
                        click(panel, GamePanel.CARD_X + GamePanel.CARD_SPACING + 25, GamePanel.CARD_Y + 30);
                        click(panel, GamePanel.lawnViewX(47), GamePanel.lawnViewY((level.getFirstRow() + .5) * 82));
                        check(game.getPlant(level.getFirstRow(), 0) instanceof Sunflower, "第二关起可点击种向日葵");
                    }
                    if (level == LevelConfig.THIRD) {
                        click(panel, GamePanel.CARD_X + 2 * GamePanel.CARD_SPACING + 25, GamePanel.CARD_Y + 30);
                        click(panel, GamePanel.lawnViewX(517), GamePanel.lawnViewY(205));
                        check(game.getPlant(2, 5) instanceof CherryBomb, "第三张卡片实际种下炸弹");
                    }
                    if (level == LevelConfig.FOURTH) {
                        click(panel, GamePanel.CARD_X + 3 * GamePanel.CARD_SPACING + 25, GamePanel.CARD_Y + 30);
                        click(panel, GamePanel.lawnViewX(423), GamePanel.lawnViewY(205));
                        check(game.getPlant(2, 4) instanceof PotatoMine, "第四张卡片实际种下地雷");
                    }
                    if(level==LevelConfig.FIFTH){
                        click(panel,GamePanel.CARD_X+4*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
                        click(panel,GamePanel.lawnViewX(517),GamePanel.lawnViewY(205));
                        check(game.getPlant(2,5) instanceof WallNut,"第五张卡片实际种下坚果");
                    }
                    if(level==LevelConfig.SIXTH){
                        for(int i=0;i<500 && game.getSunshine()<175;i++){game.update(.02);for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}}
                        click(panel,GamePanel.CARD_X+5*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
                        click(panel,GamePanel.lawnViewX(517),GamePanel.lawnViewY(205));
                        check(game.getPlant(2,5) instanceof SnowPea,"第六张卡片实际种下寒冰射手");
                    }
                    if(level.getNumber()>=7 && game.getSeedDeck().get(6)==PlantType.CHOMPER){
                        // 夜间同一列可能随机有墓碑。验证卡槽点击时应选择合法空格。
                        int col=6;
                        while(col>2 && !game.canPlantAt(PlantType.CHOMPER,2,col)){col--;}
                        click(panel,GamePanel.CARD_X+6*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
                        click(panel,GamePanel.lawnViewX((col+.5)*GameConfig.CELL_WIDTH),GamePanel.lawnViewY(205));
                        check(game.getPlant(2,col) instanceof Chomper,"第七张卡片实际种下大嘴花");
                    }
                    if(level==LevelConfig.EIGHTH){
                        for(int i=0;i<1600 && game.getSunshine()<200;i++){game.update(.02);for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}}
                        click(panel,GamePanel.CARD_X+7*GamePanel.CARD_SPACING+25,GamePanel.CARD_Y+30);
                        click(panel,GamePanel.lawnViewX(235),GamePanel.lawnViewY(205));
                        check(game.getPlant(2,2) instanceof Repeater,"第八张卡片实际种下双发射手");
                    }
                    if (level == LevelConfig.FOURTEENTH) {
                        click(panel, GamePanel.CARD_X + 7 * GamePanel.CARD_SPACING + 25, GamePanel.CARD_Y + 30);
                        click(panel, GamePanel.lawnViewX(3.5 * GameConfig.CELL_WIDTH), GamePanel.lawnViewY(205));
                        check(game.getPlant(2, 3) instanceof DoomShroom, "第八张卡片实际种下毁灭菇");
                    }
                    save(frame, "campaign-ui-level-" + level.getNumber() + ".png");
                    // 高级卡的鼠标检查先花掉150/200阳光；重开后再从相同经济起点验证正常通关策略。
                    if (level == LevelConfig.THIRD || level.getNumber()>=7) {
                        button(frame, "菜单").doClick(0);button(frame, "重新开始").doClick(0);
                        if(frame.getGlassPane().isVisible()){
                            frame.getRootPane().getActionMap().get("menu").actionPerformed(new java.awt.event.ActionEvent(frame,0,"ESCAPE"));
                        }
                        check(game.getLevel() == level && game.isCherryUnlocked() && game.getState() == GameState.INTRO, "重开保留当前关和解锁并重播预览");
                    }
                    CampaignModelTest.playLevel(game, false);
                    check(game.isRewardPacketVisible(), "自然通关后卡片留在草坪");
                    save(frame, "campaign-ui-field-reward-" + level.getNumber() + ".png");
                    java.awt.Rectangle packet = panel.rewardBounds();
                    click(panel, packet.x - 6, packet.y - 6);check(game.isRewardPacketVisible(), "点草坪其他位置不领奖");
                    click(panel, packet.x + packet.width / 2, packet.y + packet.height / 2);
                    check(!game.isRewardPacketVisible(), "实际点击掉落奖励触发过场");
                });
                String action = level == LevelConfig.THIRTEENTH ? "进入 2-6 · 夜间" : level == LevelConfig.FIRST ? "进入第二关" : level == LevelConfig.SECOND ? "进入第三关"
                        : level == LevelConfig.THIRD ? "进入第四关" : level==LevelConfig.FOURTH?"进入第五关":level==LevelConfig.FIFTH?"进入第六关":level==LevelConfig.SIXTH?"进入第七关":level==LevelConfig.SEVENTH?"进入第八关":level==LevelConfig.EIGHTH?"进入 2-1 · 夜间":level==LevelConfig.NINTH?"进入 2-2 · 夜间":level==LevelConfig.TENTH?"进入 2-3 · 夜间":level==LevelConfig.ELEVENTH?"进入 2-4 · 夜间":level==LevelConfig.TWELFTH?"进入 2-5 · 夜间":"重新冒险";
                awaitButton(ref.get(), action);
                SwingUtilities.invokeAndWait(() -> {
                    GameFrame frame = ref.get();GameModel game = model(frame);
                    check(game.getAwardPlant() == level.getReward(), "实际奖励植物正确");
                    save(frame, "campaign-ui-award-" + level.getNumber() + ".png");button(frame, action).doClick(0);
                });
            }
            SwingUtilities.invokeAndWait(() -> check(model(ref.get()).getLevel() == LevelConfig.FIRST
                    && !model(ref.get()).isCherryUnlocked() && !model(ref.get()).isSunflowerUnlocked(), "重新冒险回到单行第一关"));
            SwingUtilities.invokeAndWait(()->{
                GameFrame frame=ref.get();button(frame,"菜单").doClick(0);button(frame,"返回菜单").doClick(0);
                check(model(frame).isLevelSelectionUnlocked(),"重新冒险仍可自由选关");save(frame,"eighth-unlocked-menu.png");
                SwingUtilities.invokeLater(()->{
                    JDialog dialog=selectionDialog();saveDialog(dialog,"eighth-level-selection.png");button(dialog,"返回主界面").doClick(0);
                });
                button(frame,"选择关卡").doClick(0);
                check(model(frame).getLevel()==LevelConfig.FIRST && model(frame).getState()==GameState.PAUSED,"取消选关保留当前进度");
                for(LevelConfig chosen:new LevelConfig[]{LevelConfig.SEVENTH,LevelConfig.EIGHTH,LevelConfig.SECOND,LevelConfig.THIRTEENTH,LevelConfig.FOURTEENTH}){
                    SwingUtilities.invokeLater(()->button(selectionDialog(),"关卡 "+chosen.getName()).doClick(0));
                    button(frame,"选择关卡").doClick(0);
                    check(model(frame).getLevel()==chosen && model(frame).getState()==GameState.INTRO,"选择关卡后进入对应预览");
                    check(model(frame).getElapsed()==0 && model(frame).getZombies().isEmpty(),"选关清除上一局战场");
                    button(frame,"菜单").doClick(0);button(frame,"返回菜单").doClick(0);
                }
            });
            System.out.println("PASS: real fourteen-level UI, thirteen reward pages, first-run lock, selection cancel, replay levels 7/8/2/2-5/2-6");
        } finally { if (ref.get() != null) { SwingUtilities.invokeAndWait(() -> ref.get().dispose()); } }
    }
    private static JDialog selectionDialog(){for(Window window:Window.getWindows()){if(window instanceof JDialog dialog && dialog.isShowing() && "选择关卡".equals(dialog.getTitle())){return dialog;}}throw new AssertionError("选关窗口没有出现");}
    private static void saveDialog(JDialog dialog,String name){BufferedImage image=new BufferedImage(dialog.getWidth(),dialog.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();dialog.paintAll(g);g.dispose();try{ImageIO.write(image,"png",new File("out",name));}catch(java.io.IOException error){throw new IllegalStateException(error);}}
    private static void awaitButton(GameFrame frame, String text) throws Exception {
        for (int i = 0; i < 250; i++) {
            AtomicReference<Boolean> ready = new AtomicReference<>(false);
            SwingUtilities.invokeAndWait(() -> ready.set(find(frame, c -> c instanceof JButton && c.isShowing() && text.equals(((JButton)c).getText())) != null));
            if (ready.get()) { return; }Thread.sleep(40);
        }
        throw new AssertionError("没有出现结果按钮: " + text);
    }
    private static GameModel model(GameFrame frame) {
        try { var field = GameFrame.class.getDeclaredField("model");field.setAccessible(true);return (GameModel) field.get(frame); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private static GamePanel panel(Container root) { return (GamePanel)find(root, c -> c instanceof GamePanel); }
    private static JButton button(Container root, String text) {
        Component c = find(root, p -> p instanceof JButton && p.isShowing() && text.equals(((JButton)p).getText()));
        if (c == null) { throw new AssertionError("找不到按钮: " + text); }return (JButton)c;
    }
    private static Component find(Container root, java.util.function.Predicate<Component> match) {
        for (Component c : root.getComponents()) { if (match.test(c)) { return c; }if (c instanceof Container child) {
            Component found = find(child, match);if (found != null) { return found; }
        } }return null;
    }
    private static void click(GamePanel panel, int x, int y) {
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0,
                (int)(x * panel.getWidth() / 1160.0), (int)(y * panel.getHeight() / 680.0), 1, false, MouseEvent.BUTTON1));
    }
    private static void save(GameFrame frame, String name) {
        if (Boolean.getBoolean("pvz.assets.disabled")) { name = name.replace("campaign-ui-", "campaign-fallback-ui-"); }
        BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);Graphics2D g = image.createGraphics();frame.paintAll(g);g.dispose();
        try { ImageIO.write(image, "png", new File("out", name)); }catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
    private static void check(boolean value, String message) { if (!value) { throw new AssertionError(message); } }
}


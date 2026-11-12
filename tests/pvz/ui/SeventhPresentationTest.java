package pvz.ui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;
import pvz.CampaignModelTest;

/** 新角色状态、双卡奖励和石碑实际绘制，便于与原作素材对照。 */
public final class SeventhPresentationTest {
    private SeventhPresentationTest() { }
    public static void main(String[] args)throws Exception{
        GameAssets assets=new GameAssets();if(assets.advancedStateCount()!=36){throw new AssertionError("完整新角色动作必须打包，包括断臂惊讶");}
        BufferedImage image=new BufferedImage(1050,520,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(157,185,98));g.fillRect(0,0,1050,520);
        for(int i=0;i<4;i++){
            FootballZombie football=new FootballZombie(2,130+i*245);football.takeDamage(new double[]{0,500,1000,1400}[i]);
            if(!assets.drawZombie(g,football,180,0)){throw new AssertionError("橄榄球状态缺失");}
            NewspaperZombie paper=new NewspaperZombie(2,130+i*245);paper.takeDamage(new double[]{0,55,110,150}[i]);
            GameModel ground=new GameModel(LevelConfig.SEVENTH,42L);ground.start();if(i==3){for(int t=0;t<85;t++){paper.update(.02,ground);}}
            if(!assets.drawZombie(g,paper,385,0)){throw new AssertionError("读报状态缺失");}
            g.setFont(new Font("Microsoft YaHei",Font.PLAIN,15));g.setColor(Color.BLACK);g.drawString(new String[]{"完整","受损","重度受损","失去护甲 / 愤怒"}[i],80+i*245,215);
        }
        assets.draw(GameAssets.Key.CHOMPER,g,165,420,76,85,0);assets.draw(GameAssets.Key.REPEATER,g,445,420,76,85,0);
        if(!assets.drawAdvancedArm(g,VisualEffect.armDrop(new FootballZombie(2,740),0),510)
                || !assets.drawAdvancedArm(g,VisualEffect.armDrop(new NewspaperZombie(2,920),0),510)){throw new AssertionError("掉臂应使用红手套/西装原部件");}
        g.dispose();ImageIO.write(image,"png",new File("out/seventh-actors.png"));
        BufferedImage deaths=new BufferedImage(1050,400,BufferedImage.TYPE_INT_RGB);Graphics2D dg=deaths.createGraphics();dg.setColor(new Color(157,185,98));dg.fillRect(0,0,1050,400);
        for(int i=0;i<4;i++){for(int row=0;row<2;row++){
            Zombie zombie=row==0?new FootballZombie(2,140+i*250):new NewspaperZombie(2,140+i*250);zombie.takeDamage(3000);VisualEffect effect=VisualEffect.zombieDeath(zombie,0);effect.update(new double[]{.18,.45,.9,1.4}[i]);
            if(assets.advancedHead(effect)==null || !assets.drawAdvancedDeath(dg,effect,zombie.getX(),180+row*190)){throw new AssertionError("死亡保留原角色和独立掉头");}
        }}dg.dispose();ImageIO.write(deaths,"png",new File("out/seventh-deaths.png"));
        MenuPanel menu=new MenuPanel(assets,()->{},()->{},()->{},()->{},()->{},()->{});menu.setSize(1160,680);menu.doLayout();menu.prepareCaches();capture(menu,"seventh-menu.png");
        for(LevelConfig level:new LevelConfig[]{LevelConfig.SIXTH,LevelConfig.SEVENTH}){
            GameModel reward=new GameModel(level,42L);reward.start();CampaignModelTest.playLevel(reward,true);GamePanel field=new GamePanel(reward,assets,()->{});field.setSize(1160,680);capture(field,"eighth-reward-drop-"+level.getNumber()+".png");
            reward.collectRewardPacket();for(int i=0;i<350;i++){reward.update(.02);}capture(field,"eighth-reward-award-"+level.getNumber()+".png");
        }
        GameModel arena=new GameModel(LevelConfig.EIGHTH,42L);arena.start();arena.plant(PlantType.CHOMPER,2,4);arena.addZombie(new FootballZombie(1,650));arena.addZombie(new NewspaperZombie(3,720));
        GamePanel panel=new GamePanel(arena,assets,()->{});panel.setSize(1160,680);capture(panel,"seventh-garden.png");
        System.out.println("PASS: 36 native advanced states, intact/damaged/missing helmet and paper rage, stone menu, separate Chomper/Repeater rewards");
    }
    private static void capture(javax.swing.JComponent panel,String name)throws Exception{BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",new File("out",name));}
}

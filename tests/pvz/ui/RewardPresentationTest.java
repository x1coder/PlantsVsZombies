package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import pvz.CampaignModelTest;
import pvz.model.*;

/** 观察原版动作帧和领奖移动，包含没有推进计时器就部署炸弹的检查。 */
public final class RewardPresentationTest {
    private RewardPresentationTest() { }
    public static void main(String[] args)throws Exception {
        SwingUtilities.invokeAndWait(()->{try{review();}catch(java.io.IOException error){throw new IllegalStateException(error);}});
        System.out.println("PASS: native buried/rise/armed/blinking mine, planted-foot pole idle, immediate cherry image, moving award and silver trophy");
    }
    private static void review()throws java.io.IOException {
        GameAssets assets=new GameAssets();check(assets.rewardStateCount()==5,"四个地雷状态和撑杆待机随项目交付");
        GameModel garden=new GameModel(LevelConfig.FOURTH,42L);garden.start();garden.plant(PlantType.POTATO_MINE,2,4);
        PotatoMine mine=(PotatoMine)garden.getPlant(2,4);BufferedImage sheet=new BufferedImage(1000,210,BufferedImage.TYPE_INT_RGB);Graphics2D all=sheet.createGraphics();
        all.setColor(new Color(129,170,66));all.fillRect(0,0,1000,210);double[] ages={0,12,13.76,14.02,14.23};String[] captions={"刚种下：地下","准备中：地下","出土","待命：亮灯","待命：灯灭"};
        for(int i=0;i<5;i++) {
            while(mine.getAge()+.00001<ages[i]){garden.update(.02);}
            Graphics2D cell=(Graphics2D)all.create();cell.translate(i*200,0);cell.clipRect(0,0,200,210);
            cell.setColor(new Color(67,103,31));cell.drawLine(0,146,200,146);assets.drawMine(cell,mine,100,110);
            cell.setColor(Color.BLACK);cell.setFont(new Font("Microsoft YaHei",Font.PLAIN,14));cell.drawString(captions[i],10,195);cell.dispose();
        }
        all.dispose();ImageIO.write(sheet,"png",new File("out/native-potato-stages.png"));
        PoleVaultingZombie pole=new PoleVaultingZombie(2,160);BufferedImage first=null;int changes=0;double foot=-1;
        for(int frame=0;frame<8;frame++) {
            BufferedImage image=new BufferedImage(320,240,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();assets.drawIdleZombie(g,pole,210,frame*.25,0);g.dispose();
            double sum=0,count=0;for(int y=202;y<214;y++){for(int x=0;x<320;x++){if((image.getRGB(x,y)>>>24)>100){sum+=x;count++;}}}
            if(count>0){if(foot<0){foot=sum/count;}check(Math.abs(sum/count-foot)<2.5,"撑杆等待时脚不能向前迈步");}
            if(first!=null){for(int y=40;y<180;y++){for(int x=70;x<240;x++){if(first.getRGB(x,y)!=image.getRGB(x,y)){changes++;}}}}first=image;
        }
        check(changes>100,"原版待机身体和杆应该有轻微动作");
        GameModel bombGame=new GameModel(LevelConfig.THIRD,42L);bombGame.start();GamePanel bombPanel=new GamePanel(bombGame,assets,()->{});bombPanel.setSize(1160,680);
        BufferedImage before=capture(bombPanel,"cherry-before-click.png");bombPanel.selectCherryBomb();
        bombPanel.dispatchEvent(new MouseEvent(bombPanel,MouseEvent.MOUSE_PRESSED,0,0,GamePanel.lawnViewX(423),GamePanel.lawnViewY(205),1,false,MouseEvent.BUTTON1));
        check(bombGame.getElapsed()==0 && bombGame.getPlant(2,4) instanceof CherryBomb,"鼠标按下即部署，不等待任何一次模型更新");
        BufferedImage after=capture(bombPanel,"cherry-immediate.png");int changed=0;
        for(int y=360;y<455;y++){for(int x=525;x<650;x++){if(before.getRGB(x,y)!=after.getRGB(x,y)){changed++;}}}
        check(changed>300,"没有推进时间也要立即显示樱桃实体");
        GameModel victory=new GameModel(pvz.model.LevelConfig.FIRST,42L);victory.start();CampaignModelTest.playLevel(victory,true);GamePanel field=new GamePanel(victory,assets,()->{});field.setSize(1160,680);
        capture(field,"reward-at-final-death.png");victory.collectRewardPacket();tick(victory,1.5);capture(field,"reward-moving-center.png");
        tick(victory,2);capture(field,"reward-at-center.png");check(victory.getVictoryFlash()==0,"卡片抵达中央时仍未白屏");tick(victory,2.4);capture(field,"reward-white.png");
        GameModel finalLevel=new GameModel(LevelConfig.EIGHTH,42L);finalLevel.start();CampaignModelTest.playLevel(finalLevel,true);GamePanel prize=new GamePanel(finalLevel,assets,()->{});prize.setSize(1160,680);
        capture(prize,"silver-trophy-drop.png");finalLevel.collectRewardPacket();tick(finalLevel,6.9);capture(prize,"silver-trophy-award.png");
        MenuPanel menu=new MenuPanel(assets,()->{},()->{},()->{},()->{},()->{},()->{});menu.setSize(1160,680);menu.setCampaignCompleted(true);menu.setSaveStatus("已读取存档，点击继续游戏");menu.setResume(true);menu.prepareCaches();
        BufferedImage screen=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=screen.createGraphics();menu.paint(g);g.dispose();ImageIO.write(screen,"png",new File("out/silver-trophy-menu.png"));
    }
    private static BufferedImage capture(GamePanel panel,String name)throws java.io.IOException {
        BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",new File("out",name));return image;
    }
    private static void tick(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

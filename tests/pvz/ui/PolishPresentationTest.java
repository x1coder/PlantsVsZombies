package pvz.ui;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.swing.*;
import pvz.model.*;

/** 真实鼠标按下/松开、缓存绘制耗时、原版待机脚底、烧焦逐帧和阳光飞行。 */
public final class PolishPresentationTest {
    private PolishPresentationTest() { }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                GameAssets assets=new GameAssets();check(assets.stageStateCount()==5,"四套待机和完整烧焦动画必须交付");
                int[] actions=new int[7];MenuPanel menu=new MenuPanel(assets,()->actions[0]++,()->actions[2]++,
                        ()->actions[3]++,()->actions[4]++,()->actions[5]++,()->actions[1]++);
                menu.setCreditsAction(()->actions[6]++);
                menu.setSize(1160,680);menu.setAudioText("声音：开");menu.prepareCaches();
                double[] paints=new double[40];BufferedImage surface=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);
                for(int i=0;i<paints.length;i++){Graphics2D g=surface.createGraphics();long at=System.nanoTime();menu.paint(g);paints[i]=(System.nanoTime()-at)/1e6;g.dispose();}
                Arrays.sort(paints);check(paints[38]<100,"缓存后的菜单绘制不能再堵塞界面线程100ms以上");
                long at=System.nanoTime();JButton button=menu.getStartButton();int x=button.getWidth()/2,y=button.getHeight()/2;
                button.dispatchEvent(new MouseEvent(button,MouseEvent.MOUSE_PRESSED,0,0,x,y,1,false,MouseEvent.BUTTON1));
                double callback=(System.nanoTime()-at)/1e6;
                check(actions[0]==1&&actions[1]==1,"按下时立即执行并报告石碑音效，不等松开");
                button.dispatchEvent(new MouseEvent(button,MouseEvent.MOUSE_RELEASED,0,0,x,y,1,false,MouseEvent.BUTTON1));
                check(actions[0]==1&&actions[1]==1,"松开不能重复触发");
                for(Component component:menu.getComponents()){
                    if(component==button){continue;}JButton item=(JButton)component;
                    int px=item.getWidth()/2,py=item.getHeight()/2;
                    item.dispatchEvent(new MouseEvent(item,MouseEvent.MOUSE_PRESSED,0,0,px,py,1,false,MouseEvent.BUTTON1));
                    item.dispatchEvent(new MouseEvent(item,MouseEvent.MOUSE_RELEASED,0,0,px,py,1,false,MouseEvent.BUTTON1));
                }
                check(actions[1]==4,"四块模式石牌各触发一次音效，片尾使用独立的点击声");
                for(int i=2;i<7;i++){check(actions[i]==1,"图鉴、帮助、选项、退出和片尾都即时执行且不重复");}
                ImageIO.write(surface,"png",new File("out/native-stone-menu.png"));
                verifyFooterFeedback(menu);
                verifyLobbyScale(menu);
                System.out.printf(java.util.Locale.ROOT,"PASS: cached menu median %.2f ms, p95 %.2f ms, press callback %.2f ms, no duplicate release%n",paints[20],paints[38],callback);
                idleAndCharred(assets);sunFlight(assets);
            } catch(java.io.IOException|ReflectiveOperationException error){throw new IllegalStateException(error);}
        });
    }

    private static void verifyFooterFeedback(MenuPanel menu)throws ReflectiveOperationException{
        for(Component component:menu.getComponents()){
            JButton button=(JButton)component;
            if(Boolean.TRUE.equals(button.getClientProperty("stoneEntry"))){continue;}
            var hitField=button.getClass().getDeclaredField("hit");
            hitField.setAccessible(true);
            Shape hit=(Shape)hitField.get(button);
            int width=button.getWidth(),height=button.getHeight();
            int[][] states=new int[3][];
            for(int state=0;state<states.length;state++){
                button.getModel().setRollover(state!=0);
                button.getModel().setPressed(state==2);
                var frame=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
                Graphics2D g=frame.createGraphics();
                button.paint(g);g.dispose();
                states[state]=frame.getRGB(0,0,width,height,null,0,width);
            }
            button.getModel().setPressed(false);
            button.getModel().setRollover(false);
            check(Arrays.equals(states[1],states[2]),"底部道具按下后不移动或产生重影");
            int changed=0;
            int inside=0, painted=0;
            for(int y=1;y<height-1;y++){
                for(int x=1;x<width-1;x++){
                    int i=y*width+x;
                    if(hit.contains(x+.5,y+.5)){
                        inside++;
                        if((states[0][i]>>>24)>0){painted++;}
                    }
                    if(states[0][i]==states[1][i]){continue;}
                    changed++;
                    check(hit.intersects(x-1,y-1,3,3),"底部道具的高亮不能照到底图："+button.getText());
                }
            }
            check(changed>0,"仍能看出悬停反馈："+button.getText());
            if(java.util.List.of("选项","帮助","退出").contains(button.getText())){
                check(painted*2<inside,"花盆主体从背景绘制一次，按钮只覆盖名字和独立花朵："+button.getText());
            }
        }
    }

    private static void verifyLobbyScale(MenuPanel menu)throws java.io.IOException,ReflectiveOperationException{
        var image=new BufferedImage(1740,1020,BufferedImage.TYPE_INT_RGB);
        Graphics2D screen=image.createGraphics();
        screen.scale(1.5,1.5);menu.paint(screen);screen.dispose();
        var field=MenuPanel.class.getDeclaredField("backgroundCache");
        field.setAccessible(true);
        var background=(BufferedImage)field.get(menu);
        check(background.getHeight()==1020,"大厅缓存按显示器实际像素绘制");
        JButton start=menu.getStartButton();
        var buttonCache=start.getClass().getDeclaredField("appearance");
        buttonCache.setAccessible(true);
        var images=(BufferedImage[])buttonCache.get(start);
        check(images[0].getHeight()==(int)Math.ceil(start.getHeight()*1.5),"石牌和刻字按照 150% 缩放重新绘制");
        ImageIO.write(image,"png",new File("out/lobby-hidpi.png"));
    }

    private static void idleAndCharred(GameAssets assets)throws java.io.IOException {
        BufferedImage sheet=new BufferedImage(1200,480,BufferedImage.TYPE_INT_RGB);Graphics2D g=sheet.createGraphics();
        g.setColor(new Color(212,224,176));g.fillRect(0,0,1200,480);
        for(int kind=0;kind<4;kind++){
            Zombie zombie=kind==2?new ConeheadZombie(2,100):kind==3?new FlagZombie(2,100):new NormalZombie(2,100);
            double first=-1;int changes=0;BufferedImage prior=null;
            for(int frame=0;frame<6;frame++){
                BufferedImage image=new BufferedImage(200,220,BufferedImage.TYPE_INT_ARGB);Graphics2D pose=image.createGraphics();
                check(assets.drawIdleZombie(pose,zombie,200,frame*.3,kind),"每种预览角色要有站立动作");pose.dispose();
                double sx=0,count=0;
                for(int yy=198;yy<210;yy++){for(int xx=0;xx<200;xx++){if((image.getRGB(xx,yy)>>>24)>100){sx+=xx;count++;}}}
                if(count>0){double center=sx/count;if(first<0){first=center;}check(Math.abs(center-first)<2.5,"站立时脚底不能向前迈步");}
                if(prior!=null){for(int yy=70;yy<175;yy++){for(int xx=30;xx<170;xx++){if(image.getRGB(xx,yy)!=prior.getRGB(xx,yy)){changes++;}}}}
                prior=image;if(frame==2){g.drawImage(image,kind*240+20,0,null);}
            }
            check(changes>30,"上半身应有小幅晃动，不能只是冻结图片");
        }
        for(int frame=0;frame<6;frame++){
            Graphics2D cell=(Graphics2D)g.create();cell.translate(frame*200,245);
            cell.setColor(new Color(57,81,34));cell.drawLine(10,200,190,200);
            check(assets.drawCharred(cell,100,200,frame*.55),"完整烧焦、眨眼和塌落动作");cell.dispose();
        }
        g.dispose();ImageIO.write(sheet,"png",new File("out/idle-charred-review.png"));
        System.out.println("PASS: idle feet stay planted, body sways, full native charred blink/crumble");
    }
    private static void sunFlight(GameAssets assets)throws java.io.IOException {
        GameModel game=new GameModel(pvz.model.LevelConfig.FIRST,42L);game.start();
        while(game.getState()==GameState.RUNNING){game.update(.02);for(Zombie z:game.getZombies()){if(z.isAlive()){z.takeDamage(z.getHealth());}}}
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(1160,680);
        for(int step=0;step<3;step++){
            BufferedImage image=new BufferedImage(1160,680,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();
            ImageIO.write(image,"png",new File("out/victory-sun-flight-"+step+".png"));
            for(int i=0;i<15;i++){game.update(.02);}
        }
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

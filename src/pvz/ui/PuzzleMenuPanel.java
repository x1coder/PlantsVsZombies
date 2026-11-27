package pvz.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 解谜入口下的小游戏选择。卡框及缩略图来自同一套初代挑战界面素材。 */
final class PuzzleMenuPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final transient BufferedImage background=ColumnArt.load("Challenge_Background.jpg");
    private final transient BufferedImage thumbnails=ColumnArt.load("Challenge_Thumbnails.jpg");
    private final transient BufferedImage frame=ColumnArt.load("Challenge_Window.png");
    private final transient BufferedImage highlight=ColumnArt.load("Challenge_Window_Highlight.png");
    private final JButton bowling,column,boss,vase,advancedVase,iZombie,back=new GameButton("返回主菜单");
    private final transient BufferedImage vaseIcon=VaseArt.load("Scary_Pot.png");
    private final transient BufferedImage brainIcon=IZombieArt.brainImage();
    private final JButton fullscreen=new GameButton("全屏 F11");

    PuzzleMenuPanel(Runnable onBowling,Runnable onColumn,Runnable onBoss,Runnable onVase,Runnable onAdvancedVase,Runnable onIZombie,Runnable onBack,Runnable onFullscreen){
        setLayout(null);setBackground(Color.BLACK);
        bowling=tile("坚果保龄球",6,onBowling);
        column=tile("排山倒海",4,onColumn);
        boss=tile("僵王博士",19,onBoss);
        vase=tile("砸罐子",-1,onVase);
        advancedVase=tile("进阶砸罐子",-1,onAdvancedVase);
        iZombie=tile("我是僵尸",-2,onIZombie);
        back.setFont(new Font("Microsoft YaHei",Font.BOLD,18));
        back.addActionListener(event->onBack.run());add(back);
        fullscreen.addActionListener(event->onFullscreen.run());add(fullscreen);
    }
    void setFullscreen(boolean enabled){fullscreen.setText(enabled?"窗口 F11":"全屏 F11");}
    private JButton tile(String title,int index,Runnable action){
        JButton tile=new JButton(title){
            private static final long serialVersionUID=1L;
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();
                g.scale(getWidth()/116.0,getHeight()/118.0);ColumnArt.quality(g);
                if(frame!=null){
                    g.drawImage(frame,0,0,null);
                    if(index>=0 && thumbnails!=null){g.drawImage(thumbnails,18,5,98,69,index*80,0,(index+1)*80,64,null);}
                    if(index==-1 && vaseIcon!=null){g.drawImage(vaseIcon,36,4,83,67,0,102,80,204,null);}
                    if(index==-2 && brainIcon!=null){g.drawImage(brainIcon,28,16,62,43,null);}
                    if(getModel().isRollover() || hasFocus()){g.drawImage(highlight,0,0,null);}
                }else{
                    g.setColor(new Color(88,101,89));g.fillRoundRect(0,0,116,118,12,12);
                    g.setColor(index==19?new Color(91,67,110):index==4?new Color(173,75,56):new Color(91,150,65));g.fillRect(17,7,82,61);
                }
                ColumnArt.centered(g,getText(),58,97,15,new Color(255,233,174));g.dispose();
            }
        };
        tile.setContentAreaFilled(false);tile.setBorderPainted(false);tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tile.addActionListener(event->action.run());add(tile);return tile;
    }
    @Override public void doLayout(){
        double scale=Math.min(getWidth()/800.0,getHeight()/600.0);
        int x=(int)((getWidth()-800*scale)/2),y=(int)((getHeight()-600*scale)/2);
        bowling.setBounds(x+(int)(62*scale),y+(int)(185*scale),(int)(151*scale),(int)(153*scale));
        column.setBounds(x+(int)(237*scale),y+(int)(185*scale),(int)(151*scale),(int)(153*scale));
        boss.setBounds(x+(int)(412*scale),y+(int)(185*scale),(int)(151*scale),(int)(153*scale));
        vase.setBounds(x+(int)(587*scale),y+(int)(185*scale),(int)(151*scale),(int)(153*scale));
        iZombie.setBounds(x+(int)(237*scale),y+(int)(350*scale),(int)(151*scale),(int)(153*scale));
        advancedVase.setBounds(x+(int)(412*scale),y+(int)(350*scale),(int)(151*scale),(int)(153*scale));
        back.setBounds(x+(int)(29*scale),y+(int)(528*scale),(int)(142*scale),(int)(43*scale));
        fullscreen.setBounds(x+(int)(634*scale),y+(int)(528*scale),(int)(134*scale),(int)(43*scale));
    }
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();ColumnArt.quality(g);
        double scale=Math.min(getWidth()/800.0,getHeight()/600.0);
        g.translate((getWidth()-800*scale)/2,(getHeight()-600*scale)/2);g.scale(scale,scale);
        if(background!=null){g.drawImage(background,0,0,800,600,null);}
        else{g.setColor(new Color(38,63,54));g.fillRect(0,0,800,600);}
        ColumnArt.centered(g,"解谜模式",400,62,31,new Color(246,223,157));g.dispose();
    }
}

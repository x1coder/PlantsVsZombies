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
    private final JButton bowling,column,advancedColumn,boss,vase,advancedVase,expertVase,iZombie,advancedIZombie,expertIZombie,lawn,nightLawn,pool,storm,roof,back=new GameButton("返回主菜单");
    private final transient BufferedImage vaseIcon=VaseArt.load("Scary_Pot.png");
    private final transient BufferedImage brainIcon=IZombieArt.brainImage();
    private final transient BufferedImage lawnIcon,nightIcon,poolIcon,stormIcon,roofIcon;
    private final JButton fullscreen=new GameButton("全屏 F11");

    PuzzleMenuPanel(GameAssets assets,Runnable onBowling,Runnable onColumn,Runnable onAdvancedColumn,Runnable onBoss,Runnable onVase,Runnable onAdvancedVase,Runnable onExpertVase,Runnable onIZombie,Runnable onAdvancedIZombie,Runnable onExpertIZombie,Runnable onLawn,Runnable onNightLawn,Runnable onPool,Runnable onStorm,Runnable onRoof,Runnable onBack,Runnable onFullscreen){
        lawnIcon=assets.image(GameAssets.Key.LAWN);nightIcon=assets.image(GameAssets.Key.NIGHT_LAWN);poolIcon=assets.pool.backdrop();
        stormIcon=assets.pool.nightBackdrop();
        roofIcon=assets.image(GameAssets.Key.ROOF_BACKGROUND);
        setLayout(null);setBackground(Color.BLACK);
        bowling=tile("坚果保龄球",6,onBowling);
        column=tile("排山倒海",4,onColumn);
        advancedColumn=tile("排山倒海2.0",4,onAdvancedColumn);
        boss=tile("僵王博士",19,onBoss);
        vase=tile("砸罐子",-1,onVase);
        advancedVase=tile("砸罐子2.0",-1,onAdvancedVase);
        expertVase=tile("砸罐子3.0",-1,onExpertVase);
        iZombie=tile("我是僵尸",-2,onIZombie);
        advancedIZombie=tile("我是僵尸2.0",-2,onAdvancedIZombie);
        expertIZombie=tile("我是僵尸3.0",-2,onExpertIZombie);
        lawn=tile("草坪",-3,onLawn);
        nightLawn=tile("黑夜草坪",-4,onNightLawn);
        pool=tile("泳池",-5,onPool);
        storm=tile("黑夜泳池",-6,onStorm);
        roof=tile("屋顶",-7,onRoof);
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
                    if(index==-3 && lawnIcon!=null){g.drawImage(lawnIcon,18,5,98,69,220,0,1020,600,null);}
                    if(index==-4 && nightIcon!=null){g.drawImage(nightIcon,18,5,98,69,220,0,1020,600,null);}
                    if(index==-5 && poolIcon!=null){g.drawImage(poolIcon,18,5,98,69,220,0,1020,600,null);}
                    if(index==-6 && stormIcon!=null){g.drawImage(stormIcon,18,5,98,69,220,0,1020,600,null);}
                    if(index==-7 && roofIcon!=null){g.drawImage(roofIcon,18,5,98,69,220,0,1020,600,null);}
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
        JButton[] games={bowling,column,advancedColumn,boss,vase,advancedVase,expertVase,iZombie,advancedIZombie,expertIZombie,lawn,nightLawn,pool,storm,roof};
        // 十五个入口采用五列、三行，卡框不缩小，末行居中，不挤占底部按钮。
        int perRow=games.length>12?5:4,spacing=perRow==5?142:174;
        for(int i=0;i<games.length;i++){
            int columns=Math.min(perRow,games.length-i/perRow*perRow),left=(800-(columns-1)*spacing-128)/2;
            games[i].setBounds(x+(int)((left+i%perRow*spacing)*scale),y+(int)((112+i/perRow*133)*scale),(int)(128*scale),(int)(130*scale));
        }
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

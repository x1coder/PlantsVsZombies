package pvz.ui;

import java.awt.*;
import pvz.model.*;

/** 与原版一样，先给模仿者指定一张普通植物卡，再占用一个携带卡槽。 */
final class ImitaterChooserArt {
    // 37种可复制植物需要五行；卡牌保持原尺寸，底部单独留出取消按钮区域。
    static final Rectangle PANEL=new Rectangle(286,112,618,538);
    static final Rectangle BODY=new Rectangle(293,119,604,524);
    static final Rectangle CLOSE=new Rectangle(521,598,150,39);
    static Rectangle card(int index){return new Rectangle(320+index%9*62,192+index/9*81,50,72);}
    static PlantType cardAt(GameModel model,int x,int y){
        var choices=model.getImitaterChoices();
        for(int i=0;i<choices.size();i++){if(card(i).contains(x,y)){return choices.get(i);}}return null;
    }
    static void draw(Graphics2D g,GameModel model,SeedBankArt packets){
        g.setColor(new Color(0,0,0,145));g.fillRect(0,0,GamePanel.WIDTH,GamePanel.HEIGHT);
        g.setColor(new Color(48,42,37));g.fillRoundRect(PANEL.x,PANEL.y,PANEL.width,PANEL.height,20,20);
        g.setColor(new Color(216,203,166));g.fillRoundRect(BODY.x,BODY.y,BODY.width,BODY.height,16,16);
        text(g,"变身茄子要模仿谁？",596,151,25,new Color(55,49,41));
        text(g,"复制一张普通植物卡，阳光与冷却相同，冷却分别计算",596,177,14,new Color(85,74,57));
        var choices=model.getImitaterChoices();
        for(int i=0;i<choices.size();i++){
            Rectangle r=card(i);PlantType type=choices.get(i);packets.drawPacket(g,type,r.x,r.y,r.width,r.height,false);
            if(type==model.getImitaterTarget()){g.setColor(new Color(106,83,36));g.setStroke(new BasicStroke(2));g.drawRect(r.x-2,r.y-2,r.width+3,r.height+3);}
        }
        g.setColor(new Color(110,100,81));g.fillRoundRect(CLOSE.x,CLOSE.y,CLOSE.width,CLOSE.height,10,10);
        text(g,"取消",596,CLOSE.y+27,21,new Color(251,241,214));
    }
    private static void text(Graphics2D g,String value,int x,int y,int size,Color color){g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));g.setColor(color);g.drawString(value,x-g.getFontMetrics().stringWidth(value)/2,y);}
}

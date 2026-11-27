package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 原版三列两行罐子图、九列碎片和锤子动作。角色与卡片继续由共用绘制器绘制。 */
final class VaseArt {
    static final Rectangle PRIZE=new Rectangle(497,270,166,136);
    private final BufferedImage pots=load("Scary_Pot.png"),chunks=load("vase_chunks.png"),shadow=load("plantshadow2.png");
    private final BufferedImage highlighted=highlight(pots);
    private final Sprite hammer=hammer();
    private final BowlingRewardArt rewards=new BowlingRewardArt();
    static BufferedImage load(String name){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var url=VaseArt.class.getResource("/graphics/Vasebreaker/"+name);
        if(url==null){return null;}try{return ImageIO.read(url);}catch(java.io.IOException e){return null;}
    }
    private static Sprite hammer(){var url=VaseArt.class.getResource("/graphics/Vasebreaker/hammer.png");if(url==null || Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try{return Sprite.loadAtlas(url,8,8,160,120);}catch(java.io.IOException e){return null;}}
    boolean available(){return pots!=null && chunks!=null && hammer!=null;}
    private static BufferedImage highlight(BufferedImage source){
        if(source==null){return null;}BufferedImage image=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){int c=source.getRGB(x,y);image.setRGB(x,y,c&0xff000000 | Math.min(255,(c>>16&255)+42)<<16 | Math.min(255,(c>>8&255)+42)<<8 | Math.min(255,(c&255)+42));}}
        return image;
    }
    void row(Graphics2D g,VaseChallenge challenge,int row,int hover){
        for(var vase:challenge.vases()){
            if(vase.row()!=row){continue;}int x=vase.col()*GameConfig.CELL_WIDTH+VaseChallenge.VASE_LEFT,y=(int)Math.round(PlantPlacement.projectRowY(false,row,-15));
            if(shadow!=null){g.drawImage(shadow,x-5,y+70,76,22,null);}
            // 背景格子较宽，道具仍保持原图比例，不把原版罐子横向压扁或拉胖。
            if(pots!=null){int cell=vase.green()?1:0;g.drawImage(vase.col()==hover && challenge.selected()==null?highlighted:pots,x,y,x+VaseChallenge.VASE_WIDTH,y+VaseChallenge.VASE_HEIGHT,cell*80,102,(cell+1)*80,204,null);}
            else{g.setColor(vase.green()?new Color(78,145,49):new Color(152,102,64));g.fillRoundRect(x+4,y+7,56,75,28,28);}
        }
    }
    void fragments(Graphics2D g,VaseChallenge challenge){
        if(chunks!=null){for(var shatter:challenge.shards()){
            double t=shatter.age();var vase=shatter.vase();int h=chunks.getHeight()/3,w=chunks.getWidth()/9;
            int style=vase.green()?1:0;double baseX=(vase.col()+.5)*GameConfig.CELL_WIDTH,baseY=PlantPlacement.projectRowY(false,vase.row(),75);
            // 原粒子定义：16片、9种碎片、绿罐用第二行；落地后反弹并在一秒末淡出。
            for(int i=0;i<16;i++){
                double vx=Math.sin(i*2.399+vase.col())*(40+i*3),startY=-14-i%4*13,vy=-45-i%5*12;
                double y=startY+vy*t+240*t*t;if(y>0){double impact=(-vy+Math.sqrt(vy*vy-960*startY))/480,after=t-impact;y=Math.min(0,-(vy+480*impact)*.4*after+240*after*after);}
                Graphics2D piece=(Graphics2D)g.create();piece.translate(baseX+vx*t,baseY+y);piece.rotate((i%2==0?1:-1)*t*(3+i%4));
                piece.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,(1-t)*10)));
                int index=i%9;piece.drawImage(chunks,-w/3,-h/3,w/3,h/3,index*w,style*h,(index+1)*w,(style+1)*h,null);piece.dispose();
            }
        }}
        if(hammer!=null && challenge.hammerAge()<VaseChallenge.HAMMER_SECONDS){
            int x=(int)((challenge.hammerCol()+.5)*GameConfig.CELL_WIDTH)-70,y=(int)PlantPlacement.projectRowY(false,challenge.hammerRow(),-8)-35;
            Graphics2D tool=(Graphics2D)g.create();tool.translate(x,y);hammer.drawPhase(tool,challenge.hammerAge()/VaseChallenge.HAMMER_SECONDS,false);tool.dispose();
        }
    }
    void hud(Graphics2D g,GameModel game,SeedBankArt cards,int pointerX,int pointerY){
        VaseChallenge challenge=game.getVaseChallenge();
        if(game.getState()==GameState.WON){
            if(!challenge.claimed()){rewards.trophy(g,PRIZE.x,PRIZE.y,PRIZE.width,PRIZE.height,PRIZE.contains(pointerX,pointerY));}
            ColumnArt.centered(g,"砸罐子成功！",580,235,29,new Color(255,231,150));return;
        }
        if(game.getState()!=GameState.LOST){
            for(var packet:challenge.packets()){
                if(packet==challenge.selected()){continue;}
                Graphics2D card=(Graphics2D)g.create();
                if(packet.age()>VaseChallenge.DROP_SECONDS+VaseChallenge.PACKET_SECONDS-3 && (int)(packet.age()*100)%60<30){card.setComposite(AlphaComposite.SrcOver.derive(.5f));}
                cards.drawUsablePacket(card,packet.type(),GamePanel.lawnViewX(packet.x())-28,GamePanel.lawnViewY(packet.y())-37,56,74);card.dispose();
            }
            ColumnArt.centered(g,challenge.isAdvanced()?"进阶砸罐子 · 利用混合植物守住五路":"砸开罐子，利用掉落的植物卡消灭僵尸",370,48,20,new Color(255,235,177));
            ColumnArt.centered(g,"绿罐一定有植物 · 右键放回植物卡 · 剩余罐子 "+challenge.vases().size(),580,668,15,new Color(239,230,189));
        }
    }
}

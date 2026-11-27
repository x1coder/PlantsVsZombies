package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;

/** 直接使用原脑子、种子袋和角色素材；纸板滤色、叠边来自原IZombieDrawPlant。 */
final class IZombieArt {
    static final Rectangle PRIZE=new Rectangle(497,270,166,136);
    private final BowlingRewardArt rewards=new BowlingRewardArt();
    private final GameAssets assets;
    private static final BufferedImage PACKET=packetBackground();
    private static BufferedImage packetBackground(){try(var in=IZombieArt.class.getResourceAsStream("/graphics/IZombie/SeedPacket_Larger.png")){return in==null?null:javax.imageio.ImageIO.read(in);}catch(java.io.IOException e){return null;}}
    private static final BufferedImage BRAIN=loadBrain();
    private final BufferedImage brain=BRAIN;
    private final EnumMap<PlantType,BufferedImage> cardboard=new EnumMap<>(PlantType.class);
    private final EnumMap<IZombieChallenge.Card,BufferedImage> cards=new EnumMap<>(IZombieChallenge.Card.class);
    private final EnumMap<IZombieChallenge.Card,BufferedImage> dimCards=new EnumMap<>(IZombieChallenge.Card.class);
    IZombieArt(GameAssets assets){this.assets=assets;}
    static BufferedImage brainImage(){return BRAIN;}
    private static BufferedImage loadBrain(){if(Boolean.getBoolean("pvz.assets.disabled")){return null;}try(var in=IZombieArt.class.getResourceAsStream("/graphics/IZombie/brain.png")){return in==null?null:javax.imageio.ImageIO.read(in);}catch(java.io.IOException e){return null;}}
    static Rectangle card(int index){return new Rectangle(GamePanel.CARD_X+index*GamePanel.CARD_SPACING,GamePanel.CARD_Y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);}
    void plant(Graphics2D g,Plant p,int x,int y,GamePanel painter,GameModel scene){
        BufferedImage image=cardboard.computeIfAbsent(p.getType(),type->{
            BufferedImage base=new BufferedImage(200,220,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D b=base.createGraphics();GamePanel.renderScene(b,scene);painter.drawPlantAtTime(b,type,100,160,0);b.dispose();
            BufferedImage result=new BufferedImage(200,220,BufferedImage.TYPE_INT_ARGB_PRE),silhouette=new BufferedImage(200,220,BufferedImage.TYPE_INT_ARGB_PRE);
            for(int py=0;py<220;py++){for(int px=0;px<200;px++){int color=base.getRGB(px,py),a=color>>>24;silhouette.setRGB(px,py,a<<24|0x7a563a);int red=color>>16&255,green=color>>8&255,blue=color&255;base.setRGB(px,py,a<<24|red<<16|((green*201/255)<<8)|blue*160/255);}}
            Graphics2D out=result.createGraphics();out.drawImage(silhouette,4,4,null);out.drawImage(silhouette,2,2,null);out.drawImage(silhouette,-2,-2,null);out.drawImage(base,0,0,null);out.dispose();return result;
        });SpriteBlitter.drawAt(g,image,x-100,y-160);
    }
    void row(Graphics2D g,GameModel game,int row){
        var challenge=game.getIZombieChallenge();if(challenge.getBrainHealth(row)<=0){return;}int x=(int)IZombieChallenge.BRAIN_X,y=(row+1)*GameConfig.CELL_HEIGHT-26;
        if(brain!=null){g.drawImage(brain,x-22,y-20,44,38,null);}else{g.setColor(new Color(225,149,158));g.fillOval(x-20,y-16,40,30);}
    }
    void line(Graphics2D g,GameModel game){g.setColor(new Color(191,38,33));g.setStroke(new BasicStroke(3));g.drawLine(4*GameConfig.CELL_WIDTH,0,4*GameConfig.CELL_WIDTH,game.getBoardHeight());}
    private final EnumMap<IZombieChallenge.Card,Zombie> ghosts=new EnumMap<>(IZombieChallenge.Card.class);
    void preview(Graphics2D g,GameModel game,int row,int col){
        var selected=game.getIZombieChallenge().getSelected();if(selected==null || game.getState()!=GameState.RUNNING || row<0 || row>=5 || col<0 || col>=9){return;}
        Zombie ghost=ghosts.computeIfAbsent(selected,type->type.create(0,0));int baseline=game.zombieVisualBaseline(row);double size=ActorGeometry.ZOMBIE_SCALE*ActorGeometry.zombieSize(ghost);
        Graphics2D pose=(Graphics2D)g.create();pose.setComposite(AlphaComposite.SrcOver.derive(col>=4?.48f:.18f));pose.translate(col*GameConfig.CELL_WIDTH+20,0);pose.translate(0,baseline);pose.scale(size,size);pose.translate(0,-baseline);assets.drawIdleZombie(pose,ghost,baseline,game.getElapsed(),row);pose.dispose();
    }
    void hud(Graphics2D g,GameModel game){
        var challenge=game.getIZombieChallenge();BufferedImage wood=assets.image(GameAssets.Key.SEED_BANK);if(wood!=null){g.drawImage(wood,7,0,681,90,null);}
        g.setColor(new Color(249,242,195));g.fillRect(17,65,58,19);ColumnArt.centered(g,Integer.toString(game.getSunshine()),46,82,21,new Color(28,29,16));
        for(var type:IZombieChallenge.Card.values()){
            Rectangle r=card(type.ordinal());BufferedImage card=cards.computeIfAbsent(type,this::packet);
            if(game.getSunshine()<type.getCost()){card=dimCards.computeIfAbsent(type,key->{BufferedImage original=cards.get(key),dim=new BufferedImage(original.getWidth(),original.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D mask=dim.createGraphics();mask.drawImage(original,0,0,null);mask.setComposite(AlphaComposite.SrcAtop);mask.setColor(new Color(20,20,20,100));mask.fillRect(0,0,dim.getWidth(),dim.getHeight());mask.dispose();return dim;});}
            SeedBankArt.drawCardImage(g,card,r.x,r.y,r.width,r.height);
            drawCost(g,r,type.getCost());
            if(challenge.getSelected()==type){g.setColor(new Color(255,244,132));g.setStroke(new BasicStroke(2));g.drawRect(r.x-1,r.y-1,r.width+2,r.height+2);}
        }
        ColumnArt.centered(g,"我是僵尸  ·  脑子 "+challenge.getBrainsEaten()+" / 5",846,104,22,new Color(255,234,161));
        ColumnArt.centered(g,challenge.getMessage(),580,665,15,new Color(247,234,180));
        if(game.getState()==GameState.WON){ColumnArt.centered(g,"五个脑子都吃到了！",580,215,36,new Color(251,235,171));if(!challenge.isClaimed()){rewards.trophy(g,PRIZE.x,PRIZE.y,PRIZE.width,PRIZE.height,false);}return;}
        if(game.getState()==GameState.PAUSED || game.getState()==GameState.WON || game.getState()==GameState.LOST){g.setColor(new Color(15,23,27,145));g.fillRect(0,108,1160,535);ColumnArt.centered(g,game.getState()==GameState.WON?"五个脑子都吃到了！":game.getState()==GameState.LOST?"进攻结束": "游戏已暂停",580,215,40,new Color(251,235,171));}
    }
    private BufferedImage packet(IZombieChallenge.Card type){
        // 原卡袋与原待机姿态直接合成到四倍缓存；不再缩小一次图鉴、再把小图放大。
        BufferedImage image=new BufferedImage(256,356,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=image.createGraphics();ColumnArt.quality(g);g.scale(4,4);
        BufferedImage frames=assets.image(GameAssets.Key.ROOF_SEED_PACKET);if(PACKET!=null){g.drawImage(PACKET,0,0,64,89,null);}else if(frames!=null){g.drawImage(frames,0,0,64,89,100,0,150,70,null);}else{g.setColor(new Color(226,215,174));g.fillRect(0,0,64,89);}
        BufferedImage actor=new BufferedImage(240,280,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D pose=actor.createGraphics();ColumnArt.quality(pose);assets.drawIdleZombie(pose,type.create(0,120),255,0,0);pose.dispose();
        Rectangle bounds=SpriteBlitter.bounds(actor);Graphics2D portrait=(Graphics2D)g.create();portrait.clipRect(5,9,54,61);
        double fit=Math.min(51.0/Math.max(1,bounds.width),60.0/Math.max(1,bounds.height));int w=(int)Math.round(bounds.width*fit),h=(int)Math.round(bounds.height*fit);
        // 包围框只用于布局；直接在四倍画布上绘制原角色，避免先压小再放大的二次采样。
        portrait.translate(32-w/2.0,70-h);portrait.scale(fit,fit);portrait.translate(-bounds.x,-bounds.y);
        assets.drawIdleZombie(portrait,type.create(0,120),255,0,0);portrait.dispose();
        g.dispose();return image;
    }
    static void drawCost(Graphics2D graphics,Rectangle card,int cost){
        Graphics2D g=(Graphics2D)graphics.create();
        // 数字在最终界面上画一次，不放进缩放卡图，也不叠加偏移阴影。
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        g.setFont(new Font("Dialog",Font.BOLD,16));g.setColor(new Color(27,27,20));String text=Integer.toString(cost);
        int priceWidth=card.width*2/3;g.drawString(text,card.x+3+(priceWidth-g.getFontMetrics().stringWidth(text))/2,card.y+card.height-6);g.dispose();
    }
}

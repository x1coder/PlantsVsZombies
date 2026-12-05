package pvz.ui;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import pvz.model.*;

/** 共用原版纸条、金杯、钻石及Starburst纹理；只合成一次领奖，不重绘角色。 */
final class PuzzleRewardArt {
    private final GameAssets assets;
    private final BowlingRewardArt trophies=new BowlingRewardArt();
    private final BufferedImage small=load("ZombieNoteSmall.png"),day=load("ZombieNote1.png"),night=load("ZombieNote2.png"),roofNote=roofNote(),paper=withAlpha(load("ZombieNote.jpg"),load("ZombieNote_.png")),
            glow=load("AwardPickupGlow.png"),star=load("Star40.png"),rays=load("AwardRays_star.png"),diamond=load("Diamond.png"),
            goldCoin=load("coin-gold.png"),
            sparkles=load("ice_sparkles.png"),award=read("/graphics/Screen/AwardScreen_Back.jpg");
    private final BufferedImage[] stars=new BufferedImage[3];
    private final BufferedImage seaPacket;
    private final double[][] bursts=new double[50][5];
    PuzzleRewardArt(GameAssets assets){this(assets,null);}
    PuzzleRewardArt(GameAssets assets,SeedBankArt cards){
        this.assets=assets;var random=new java.util.Random(1910);
        seaPacket=cards==null?null:new BufferedImage(128,178,BufferedImage.TYPE_INT_ARGB_PRE);
        if(cards!=null){Graphics2D packet=seaPacket.createGraphics();cards.drawPacket(packet,PlantType.SEA_SHROOM,0,0,128,178,false);packet.dispose();}
        for(double[] p:bursts){p[0]=random.nextDouble()*Math.PI*2;p[1]=1+random.nextDouble()*74;p[2]=500+random.nextDouble()*1300;p[3]=random.nextDouble()*6.28;p[4]=.1+random.nextDouble()*.2;}
        stars[0]=tint(star,new Color(255,230,50));stars[1]=tint(star,new Color(255,255,178));stars[2]=tint(rays,new Color(255,166,0));
    }
    private static BufferedImage load(String name){return read("/graphics/PuzzleAwards/"+name);}
    /** 原资源的黑色墨迹与灰度alpha遮罩分开保存；只在加载阶段合成一次。 */
    private static BufferedImage roofNote(){
        return withAlpha(load("ZombieFinalNoteBlack.png"),load("Zombiefinalnote.png"));
    }
    private static BufferedImage withAlpha(BufferedImage ink,BufferedImage alpha){
        if(ink==null || alpha==null){return null;}
        BufferedImage image=new BufferedImage(ink.getWidth(),ink.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        for(int y=0;y<image.getHeight();y++){for(int x=0;x<image.getWidth();x++){
            image.setRGB(x,y,((alpha.getRGB(x,y)&255)<<24)|(ink.getRGB(x,y)&0xffffff));
        }}return image;
    }
    private static BufferedImage read(String path){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try(var input=PuzzleRewardArt.class.getResourceAsStream(path)){return input==null?null:javax.imageio.ImageIO.read(input);}catch(java.io.IOException error){return null;}
    }
    private static BufferedImage tint(BufferedImage image,Color color){
        if(image==null){return null;}var result=new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();g.drawImage(image,0,0,null);g.setComposite(AlphaComposite.SrcAtop);g.setColor(color);g.fillRect(0,0,result.getWidth(),result.getHeight());g.dispose();return result;
    }
    static Point2D.Double origin(GameModel game){
        int row=Math.max(0,Math.min(game.getBoardRows()-1,(int)(game.getRewardY()/GameConfig.CELL_HEIGHT)));
        double x,y;
        if(game.isRoof()){x=PlantPlacement.roofX(game.getRewardX());y=PlantPlacement.roofGroundY(row,x)-35;}
        else if(game.isPool()){x=(PoolArt.FIELD_LEFT+game.getRewardX()*PlantPlacement.POOL_VIEW_SCALE_X)*800/1160;y=(PoolArt.FIELD_TOP+game.getRewardY()*PoolArt.FIELD_SCALE)*600/680;}
        else{x=GamePanel.lawnViewX(game.getRewardX())*800.0/1160;y=GamePanel.lawnViewY(game.getRewardY())*600.0/680;}
        return new Point2D.Double(Math.max(90,Math.min(730,x)),Math.max(145,Math.min(520,y)));
    }
    Rectangle bounds(PuzzleReward reward,Point2D.Double origin,int width,int height){
        double w=reward.isPlant()?54:reward.isNote()?54:83,h=reward.isPlant()?75:reward.isNote()?40:68;
        double y=origin.y-18*Math.pow(Math.max(0,1-reward.age()/.6),2);
        return new Rectangle((int)((origin.x-w/2)*width/800),(int)((y-h/2)*height/600),
                (int)Math.ceil(w*width/800),(int)Math.ceil(h*height/600));
    }
    void draw(Graphics2D screen,PuzzleReward reward,Point2D.Double origin,int width,int height){
        Graphics2D g=(Graphics2D)screen.create();g.scale(width/800.0,height/600.0);ColumnArt.quality(g);
        if(reward.pageVisible()){
            page(g,reward);fade(g,reward.isNote()?Color.BLACK:Color.WHITE,reward.revealFade());g.dispose();return;
        }
        if(!reward.collected()){
            double y=origin.y-18*Math.pow(Math.max(0,1-reward.age()/.6),2);
            if(glow!=null){g.drawImage(glow,(int)origin.x-64,(int)y-64,128,128,null);}
            item(g,reward,origin.x,y,1,1);sparkle(g,origin.x,y,reward.age());
        }else{
            double t=reward.collectAge();
            if(reward.isNote()){
                item(g,reward,origin.x,origin.y,1,Math.max(0,1-t/.15));
            }else{
                double p=reward.travel();item(g,reward,origin.x+(400-origin.x)*p,origin.y+(285-origin.y)*p,reward.scale(),1);
            }
            burst(g,origin,t,reward.isNote());payout(g,origin,t,reward);
            fade(g,reward.isNote()?Color.BLACK:Color.WHITE,reward.fade());
        }
        g.dispose();
    }
    private void item(Graphics2D target,PuzzleReward reward,double x,double y,double scale,double opacity){
        if(opacity<=0){return;}Graphics2D g=(Graphics2D)target.create();g.setComposite(AlphaComposite.SrcOver.derive((float)opacity));
        int w=(int)Math.round((reward.isPlant()?54:reward.isNote()?54:83)*scale),h=(int)Math.round((reward.isPlant()?75:reward.isNote()?40:68)*scale);
        if(reward.isPlant() && seaPacket!=null){SeedBankArt.drawCardImage(g,seaPacket,(int)x-w/2,(int)y-h/2,w,h);}
        else if(reward.isNote() && small!=null){g.drawImage(small,(int)x-w/2,(int)y-h/2,w,h,null);}
        else if(!reward.isNote() && !reward.isPlant()){trophies.trophy(g,(int)x-w/2,(int)y-h/2,w,h,false);}
        else{g.setColor(new Color(248,233,181));g.fillRect((int)x-w/2,(int)y-h/2,w,h);}
        g.dispose();
    }
    private void sparkle(Graphics2D target,double x,double y,double age){
        if(sparkles==null){return;}int sw=sparkles.getWidth()/3;
        for(int i=0;i<5;i++){
            double p=(age*.8+i*.23)%1;float a=(float)Math.max(0,Math.min(1,Math.min(p/.2,(1-p)/.2)));
            Graphics2D g=(Graphics2D)target.create();g.setComposite(AlphaComposite.SrcOver.derive(a));
            int px=(int)(x+Math.sin(i*2.4)*38),py=(int)(y+Math.cos(i*2.4)*35);
            int frame=(int)(p*3)%3;g.drawImage(sparkles,px-7,py-7,px+7,py+7,frame*sw,0,(frame+1)*sw,sparkles.getHeight(),null);g.dispose();
        }
    }
    private void burst(Graphics2D target,Point2D.Double origin,double t,boolean note){
        if(t>.5){return;}
        for(int i=0;i<bursts.length;i++){
            double[] p=bursts[i];BufferedImage sprite=stars[i<25?0:i<45?1:2];if(sprite==null){continue;}
            double distance=p[1]+p[2]*(1-Math.exp(-5*t))/5*(note?.45:1);
            Graphics2D g=(Graphics2D)target.create();g.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,1-t/.5)));
            g.translate(origin.x+Math.cos(p[0])*distance,origin.y+Math.sin(p[0])*distance+250*t*t);
            g.rotate(p[3]+t*(i%2==0?5:-5));g.scale(p[4],p[4]);g.drawImage(sprite,-sprite.getWidth()/2,-sprite.getHeight()/2,null);g.dispose();
        }
    }
    private void payout(Graphics2D g,Point2D.Double origin,double t,PuzzleReward reward){
        if(reward.isNote() || reward.isPlant() || t>2.4){return;}
        int count=reward.goldCoins()?5:1;
        for(int i=0;i<count;i++){
            double p=Math.min(1,t/2.4),x=origin.x+(i-(count-1)/2.0)*42*Math.sin(p*Math.PI/2),y=origin.y-80*Math.sin(Math.PI*p)+30*p;
            if(reward.goldCoins()){
                if(goldCoin!=null){int w=Math.max(4,(int)Math.round(28*Math.abs(Math.cos(t*10+i))));g.drawImage(goldCoin,(int)x-w/2,(int)y-14,w,28,null);}
                else{trophies.coin(g,x,y,true,t);}
            }else if(diamond!=null){
                g.drawImage(diamond,(int)x-20,(int)y-15,40,30,null);
            }
        }
    }
    private void page(Graphics2D g,PuzzleReward reward){
        if(reward.isNote()){
            BufferedImage yard=assets.image(reward.kind()==PuzzleReward.Kind.NOTE_NIGHT?GameAssets.Key.NIGHT_LAWN:GameAssets.Key.LAWN);
            if(yard!=null){g.drawImage(yard,-700,-300,2800,1200,null);}else{g.setColor(new Color(44,76,45));g.fillRect(0,0,800,600);}
            BufferedImage letter=reward.kind()==PuzzleReward.Kind.NOTE_ROOF?roofNote:reward.kind()==PuzzleReward.Kind.NOTE_NIGHT?night:day;
            if(reward.kind()==PuzzleReward.Kind.NOTE_ROOF && letter!=null && paper!=null){
                g.drawImage(paper,80,80,null);g.drawImage(letter,114,138,null);
                ColumnArt.centered(g,"僵王博士警告：交出房子和脑子，否则他将采取强硬措施。",400,513,14,new Color(255,237,176));
            }
            else if(letter!=null){g.drawImage(letter,90,100,620,407,null);}
            else{g.setColor(new Color(248,233,181));g.fillRect(90,100,620,407);ColumnArt.centered(g,"僵尸留下了一张纸条……",400,280,25,new Color(46,39,25));}
            ColumnArt.centered(g,"你发现了一张纸条！",400,70,27,new Color(255,200,0));
        }else if(reward.isPlant()){
            if(award!=null){g.drawImage(award,0,0,800,600,null);}else{g.setColor(new Color(243,223,177));g.fillRect(0,0,800,600);}
            ColumnArt.centered(g,"泳池终战完成！",400,58,27,new Color(213,159,43));
            if(seaPacket!=null){SeedBankArt.drawCardImage(g,seaPacket,350,132,100,139);}
            ink(g,"海蘑菇",326,23,new Color(213,159,43));
            ink(g,"水生蘑菇，发射短程孢子。",377,18,new Color(40,50,90));
            ink(g,"阳光：0 · 直接种在水中。",404,16,new Color(40,50,90));
            ink(g,"白天会睡觉。",431,16,new Color(40,50,90));
            ink(g,"生存模式中也可选用。",458,16,new Color(40,50,90));
        }else{
            if(award!=null){g.drawImage(award,0,0,800,600,null);}else{g.setColor(new Color(243,223,177));g.fillRect(0,0,800,600);}
            ColumnArt.centered(g,"你获得了一座奖杯！",400,58,27,new Color(213,159,43));
            trophies.trophy(g,317,137,166,136,false);
            ink(g,"奖杯",326,22,new Color(213,159,43));
            ink(g,"挑战完成！",382,20,new Color(40,50,90));
            ink(g,"再接再厉，迎接下一个挑战。",419,17,new Color(40,50,90));
        }
    }
    private static void ink(Graphics2D g,String text,int y,int size,Color color){
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));g.setColor(color);g.drawString(text,400-g.getFontMetrics().stringWidth(text)/2,y);
    }
    private static void fade(Graphics2D target,Color color,double opacity){
        if(opacity<=0){return;}Graphics2D g=(Graphics2D)target.create();g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,opacity)));g.setColor(color);g.fillRect(0,0,800,600);g.dispose();
    }
}

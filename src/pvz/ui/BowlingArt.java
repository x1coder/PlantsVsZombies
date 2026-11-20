package pvz.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.image.BufferedImage;
import java.io.IOException;
import pvz.model.BowlingModel;
import pvz.model.BowlingModel.Nut;

/** 保龄球专用的原版图层。滚轮帧、坚果着色和种子袋只准备一次。 */
final class BowlingArt {
    static final int WIDTH=800,HEIGHT=600;
    private static final int BELT_X=BowlingModel.BELT_LEFT-7,BELT_WIDTH=516;
    static final int BELT_HEIGHT=86;
    private final BufferedImage field=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
    private final BufferedImage[] belt=loadBelt();
    private final BufferedImage tray=image("ConveyorBelt_backdrop.png");
    private final BufferedImage nut=image("Wallnut_body.png");
    private final BufferedImage packetStock=image("seeds.png");
    private final BufferedImage redNut=tint(nut);
    private final Sprite normalRoll=roll("roll.png"), redRoll=roll("roll-red.png");
    private final BufferedImage normalCard,redCard;
    final ExplosionArt explosion;
    final BowlingRewardArt rewards=new BowlingRewardArt();

    BowlingArt(GameAssets assets){
        explosion=new ExplosionArt(assets);
        Graphics2D g=field.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        BufferedImage background=assets.image(GameAssets.Key.LAWN);
        if(background!=null){
            g.drawImage(background,0,0,WIDTH,HEIGHT,220,0,1020,600,null);
        }else{
            g.setPaint(new GradientPaint(0,0,new Color(133,173,94),0,HEIGHT,new Color(77,129,52)));
            g.fillRect(0,0,WIDTH,HEIGHT);
            g.setColor(new Color(180,166,131));g.fillRect(0,73,39,527);
            g.setColor(new Color(215,197,160));g.fillRect(760,70,40,530);
            for(int row=0;row<5;row++){
                g.setColor(new Color(38,74,18,row%2==0?45:16));
                g.fillRect(40,80+100*row,720,100);
            }
        }
        BufferedImage stripe=image("Wallnut_bowlingstripe.png");
        if(stripe!=null){g.drawImage(stripe,268,77,null);}
        else{g.setColor(new Color(145,39,30));g.fillRect(277,80,5,500);}
        g.dispose();
        normalCard=card(Nut.WALL_NUT);
        redCard=card(Nut.EXPLODE_O_NUT);
    }

    void field(Graphics2D g){SpriteBlitter.drawAt(g,field,0,0);}

    private static BufferedImage[] loadBelt(){
        BufferedImage sheet=image("ConveyorBelt.png");
        int width=BowlingModel.BELT_RIGHT+1-BowlingModel.BELT_LEFT;
        if(sheet==null || sheet.getWidth()<width || sheet.getHeight()<6*16){return null;}
        BufferedImage[] frames=new BufferedImage[6];
        for(int i=0;i<frames.length;i++){frames[i]=sheet.getSubimage(0,i*16,width,16);}
        return frames;
    }

    void belt(Graphics2D g,double elapsed){
        int left=BowlingModel.BELT_LEFT,right=BowlingModel.BELT_RIGHT+1;
        if(tray!=null && belt!=null){
            SpriteBlitter.drawAt(g,tray,BELT_X,0);
            SpriteBlitter.drawAt(g,belt[(int)(elapsed*25)%belt.length],left,63);
            return;
        }
        g.setColor(new Color(129,132,123));g.fillRoundRect(BELT_X,0,BELT_WIDTH,BELT_HEIGHT,8,8);
        g.setColor(new Color(24,29,25));g.fillRect(left,7,right-left,72);
        g.setColor(new Color(84,87,81));g.fillRect(left,63,right-left,16);
        g.setColor(new Color(45,47,44));
        for(int x=left+5-(int)(elapsed*25)%6;x<right;x+=6){g.drawLine(x,64,x,78);}
    }

    void packet(Graphics2D g,Nut type,int x){SeedBankArt.drawCardImage(g,type==Nut.WALL_NUT?normalCard:redCard,x,8,BowlingModel.PACKET_WIDTH,BowlingModel.PACKET_HEIGHT);}

    void rollingNut(Graphics2D g,BowlingModel.Ball ball){
        Sprite motion=ball.nut()==Nut.WALL_NUT?normalRoll:redRoll;
        if(motion==null){nut(g,ball.nut(),ball.x(),ball.y(),ball.rotation(),74);return;}
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(ball.x()-54,ball.y()-54);
        motion.drawPhase(actor,ball.rotation()/(2*Math.PI),false);
        actor.dispose();
    }

    void nut(Graphics2D g,Nut type,double x,double y,double rotation,int size){
        BufferedImage sprite=type==Nut.WALL_NUT?nut:redNut;
        Graphics2D actor=(Graphics2D)g.create();
        actor.translate(x,y);
        actor.rotate(rotation);
        if(sprite!=null){actor.drawImage(sprite,-size/2,-size/2,size,size,null);}
        else{
            actor.setColor(type==Nut.WALL_NUT?new Color(177,112,62):new Color(185,64,46));
            actor.fillOval(-size/3,-size/2,size*2/3,size);
            actor.setColor(new Color(251,241,208));
            actor.fillOval(-size/7,-size/7,size/7,size/6);
            actor.fillOval(size/12,-size/7,size/7,size/6);
            actor.setColor(new Color(57,33,20));
            actor.fillOval(-size/12,-size/11,size/15,size/11);
            actor.fillOval(size/8,-size/11,size/15,size/11);
        }
        actor.dispose();
    }

    BufferedImage blankPacket(){
        int w=BowlingModel.PACKET_WIDTH,h=BowlingModel.PACKET_HEIGHT;
        BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();
        if(packetStock!=null){g.drawImage(packetStock,0,0,w,h,2*w,0,3*w,h,null);}
        else{
            g.setColor(new Color(216,232,191));g.fillRoundRect(0,0,w,h,5,5);
            g.setColor(new Color(95,131,72));g.drawRoundRect(0,0,w-1,h-1,5,5);
        }
        g.dispose();return result;
    }
    private BufferedImage card(Nut type){
        BufferedImage result=new BufferedImage(BowlingModel.PACKET_WIDTH*2,BowlingModel.PACKET_HEIGHT*2,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();g.scale(2,2);g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(blankPacket(),0,0,null);
        nut(g,type,26,36,0,38);
        g.dispose();return result;
    }

    private static BufferedImage tint(BufferedImage source){
        if(source==null){return null;}
        int w=source.getWidth(),h=source.getHeight();
        BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        int[] pixels=source.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i];
            pixels[i]=(p&0xffff0000)|((p>>>8&255)*64/255<<8)|(p&255)*64/255;
        }
        result.setRGB(0,0,w,h,pixels,0,w);return result;
    }

    static BufferedImage image(String name){
        var url=resource(name);
        if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(IOException | RuntimeException error){return null;}
    }
    private static Sprite roll(String name){
        var url=resource(name);
        if(url==null){return null;}
        try{return Sprite.loadAtlas(url,48,8,108,108);}catch(IOException | RuntimeException error){return null;}
    }
    private static java.net.URL resource(String name){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        return BowlingArt.class.getResource("/graphics/Bowling/"+name);
    }
}

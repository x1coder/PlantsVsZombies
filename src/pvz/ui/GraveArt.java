package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;
import pvz.model.*;

/** 绘制原版墓碑图集、吞噬者和土屑。 */
final class GraveArt {
    private final BufferedImage stones,mounds;
    private final BufferedImage[] rockChips,dirtChips;
    private final int[] stoneCrests=new int[20];
    private final Sprite landing,chewing;

    GraveArt(BufferedImage stones,BufferedImage mounds,BufferedImage rocks,BufferedImage dirt){
        this.stones=stones;
        this.mounds=mounds;
        rockChips=chips(rocks,0);
        dirtChips=chips(dirt,1);
        if(stones!=null){
            int w=stones.getWidth()/5,h=stones.getHeight()/4;
            int[] edges=new int[25];
            for(int tile=0;tile<stoneCrests.length;tile++){
                int center=tile%5*w+w/2, top=tile/5*h;
                for(int i=0;i<edges.length;i++){
                    int y=0;
                    while(y<h && (stones.getRGB(center+i-12,top+y)>>>24)<96){y++;}
                    edges[i]=y;
                }
                Arrays.sort(edges);
                stoneCrests[tile]=Math.min(h-44,edges[edges.length/2]);
            }
        }
        landing=load("land");
        chewing=load("idle");
    }
    private static BufferedImage[] chips(BufferedImage sheet,int row){
        if(sheet==null){return new BufferedImage[0];}
        int w=sheet.getWidth()/8,h=sheet.getHeight()/2;
        BufferedImage[] frames=new BufferedImage[8];
        for(int i=0;i<frames.length;i++){frames[i]=sheet.getSubimage(i*w,row*h,w,h);}
        return frames;
    }
    private static Sprite load(String action){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var file=GraveArt.class.getResource("/graphics/Graves/buster-"+action+".png");
        try{return file==null?null:Sprite.loadAtlas(file,32,8,128,144);}
        catch(IOException error){return null;}
    }
    void stone(Graphics2D g,Graveyard.Grave grave,Plant plant,double rise,boolean preview){
        if(rise<=0){return;}
        int x=grave.col()*GameConfig.CELL_WIDTH+GameConfig.CELL_WIDTH/2+grave.offsetX();
        int foot=grave.row()*GameConfig.CELL_HEIGHT+GameConfig.CELL_HEIGHT-2+grave.offsetY();
        if(rise<1){
            Graphics2D emerging=(Graphics2D)g.create();
            emerging.clipRect(x-45,foot-90,90,90);
            double ease=rise*rise*(3-2*rise);
            emerging.translate(0,88*(1-ease));
            drawStone(emerging,grave,x,foot,0);
            emerging.dispose();
        }else{
            double age=plant instanceof GraveBuster buster && !plant.isTransforming()?buster.getAnimationTime():-1;
            double eaten=plant instanceof GraveBuster buster?buster.getEatingProgress():0;
            int crest=stones==null?18:stoneCrests[tile(grave)];
            int biteEdge=crest+(int)Math.round(32*eaten);
            drawStone(g,grave,x,foot,eaten==0?0:biteEdge);
            // 裁切面和牙齿共用墓碑坐标，短碑、高碑及随机偏移都贴在同一处。
            int contact=foot-88+biteEdge;
            if(age>=0){
                if(eaten>0){chewChips(g,x,contact,age-GraveBuster.LAND_SECONDS);}
                Graphics2D body=(Graphics2D)g.create();if(plant!=null && plant.isImitated()){body.setRenderingHint(SpriteBlitter.IMITATED,Boolean.TRUE);}drawBuster(body,x,contact+9,age);body.dispose();
            }else if(preview){
                Graphics2D ghost=(Graphics2D)g.create();
                ghost.setComposite(AlphaComposite.SrcOver.derive(.42f));
                drawBuster(ghost,x,contact+9,-1);
                ghost.dispose();
            }
        }
    }
    private static int tile(Graveyard.Grave grave){
        int row=grave.row()==0?1:2+grave.style()%2;
        return row*5+grave.style()%5;
    }
    private void drawStone(Graphics2D g,Graveyard.Grave grave,int x,int foot,int lost){
        if(stones!=null && mounds!=null){
            int w=stones.getWidth()/5,h=stones.getHeight()/4;
            int tile=tile(grave);
            int sourceX=tile%5*w, sourceY=tile/5*h;
            g.drawImage(stones,x-43,foot-88+lost,x+43,foot-9,sourceX,sourceY+lost,sourceX+w,sourceY+h-9,null);
            g.drawImage(mounds,x-43,foot-88,x+43,foot,sourceX,sourceY,sourceX+w,sourceY+h,null);
        }else{
            g.setColor(new Color(54,39,28));
            g.fillOval(x-35,foot-15,70,15);
            g.setColor(new Color(54,61,64));
            int top=foot-88+Math.max(18,lost);
            g.fillRoundRect(x-28,top,56,foot-12-top,22,22);
            g.setColor(new Color(111,123,122));
            g.fillRoundRect(x-24,top+3,48,foot-16-top-3,18,18);
            g.setColor(new Color(66,74,74));
            g.drawLine(x+13,top+8,x+2,Math.min(foot-17,top+30));
        }
    }
    void buster(Graphics2D g,int x,int y,double age){
        drawBuster(g,x,y+9,age);
    }
    private void drawBuster(Graphics2D graphics,int x,int bottom,double age){
        Graphics2D g=(Graphics2D)graphics.create();double size=ActorGeometry.plantSize(PlantType.GRAVE_BUSTER);g.translate(x,bottom);g.scale(size,size);g.translate(-x,-bottom);
        try{
        boolean dropping=age>=0 && age<GraveBuster.LAND_SECONDS;
        Sprite sprite=dropping?landing:chewing;
        if(sprite!=null){
            Graphics2D body=(Graphics2D)g.create();
            body.translate(x-64,bottom-116);
            double phase=dropping?age/GraveBuster.LAND_SECONDS:Math.max(0,age-GraveBuster.LAND_SECONDS)/(27.0/12);
            sprite.drawPhase(body,phase,false);
            body.dispose();
        }else{
            int biteY=bottom-9;
            int fall=dropping?(int)(40*(1-age/GraveBuster.LAND_SECONDS)):0;
            g.setColor(new Color(53,80,32));
            g.fillRoundRect(x-34,biteY-44-fall,68,51,16,16);
            g.setColor(new Color(119,161,68));
            g.fillOval(x-27,biteY-40-fall,54,22);
            g.setColor(new Color(41,44,32));
            g.fillOval(x-25,biteY-20-fall,50,20);
            g.setColor(new Color(232,224,174));
            for(int i=0;i<5;i++){g.fillRoundRect(x-21+i*9,biteY-19-fall,6,10,3,3);}
        }
    }finally{g.dispose();}
    }
    private record Chip(double side,double speed,double lift,double spin,double life,double size,int frame) { }
    private static final Chip[] CHEW_CHIPS=makeChips(80,false);
    private static final Chip[] FINISH_CHIPS=makeChips(20,true);
    private static Chip[] makeChips(int count,boolean finish){
        Random rng=new Random(finish?515:286);
        Chip[] chips=new Chip[count];
        for(int i=0;i<count;i++){
            double angle=Math.toRadians(rng.nextDouble()*80-40);
            double speed=finish?50+rng.nextDouble()*350:100+rng.nextDouble()*100;
            chips[i]=new Chip((rng.nextDouble()*2-1)*(finish?35:25),Math.sin(angle)*speed,
                    Math.cos(angle)*speed,(rng.nextDouble()*2-1)*Math.PI*4,
                    (finish?.30:.40)+rng.nextDouble()*.1,(finish?.7:.3)+rng.nextDouble()*(finish?.2:.5),i%8);
        }
        return chips;
    }
    private void chewChips(Graphics2D g,int x,int y,double age){
        // 原版每秒吐 20 片碎石，离开切口后受重力向下落。
        int newest=Math.min(CHEW_CHIPS.length-1,(int)(age*20));
        for(int i=Math.max(0,newest-10);i<=newest;i++){
            double time=age-i*.05;
            Chip chip=CHEW_CHIPS[i];
            paintChip(g,rockChips,chip,x,y-7-30*time/GraveBuster.EAT_SECONDS,time);
        }
    }
    private void paintChip(Graphics2D g,BufferedImage[] tiles,Chip chip,int x,double y,double time){
        if(time<0 || time>=chip.life()){return;}
        double dampedTravel=(1-Math.exp(-2*time))/2;
        double px=x+chip.side()+chip.speed()*dampedTravel;
        double py=y-chip.lift()*dampedTravel+230*time*time;
        float alpha=(float)Math.min(1,(chip.life()-time)/(chip.life()*.30));
        Graphics2D part=(Graphics2D)g.create();
        part.setComposite(AlphaComposite.SrcOver.derive(alpha));
        part.translate(px,py);
        part.rotate(chip.spin()*time);
        if(tiles.length>0){
            int size=(int)Math.round(40*chip.size());
            part.drawImage(tiles[chip.frame()],-size/2,-size/2,size,size,null);
        }else{
            part.setColor(new Color(119,112,94));
            part.fillPolygon(new int[]{-3,2,4,0},new int[]{1,-3,1,3},4);
        }
        part.dispose();
    }
    void dust(Graphics2D g,int x,int y,VisualEffect effect){
        double age=effect.getAge();
        if(effect.getKind()==VisualEffect.Kind.GRAVE_CRUMBLE){
            for(Chip chip:FINISH_CHIPS){paintChip(g,dirtChips,chip,x,y+22,age);}
            return;
        }
        for(int i=0;i<16;i++){
            double time=age-i*.06;
            if(time<0 || time>.42){continue;}
            int px=x+(int)((i*47%61-30)*(1+time)),py=y+35-(int)((50+i%4*45)*time-310*time*time);
            int opacity=(int)(210*(1-time/.42));
            g.setColor(new Color(92+i%3*17,73+i%3*11,48,opacity));
            g.fillOval(px,py,4+i%4,3+i%3);
        }
    }
}

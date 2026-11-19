package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Properties;
import pvz.model.MagnetShroom;
import pvz.model.ColumnChallenge;
import pvz.model.PlantPlacement;
import pvz.model.PlantType;

/** 原版屋顶画布。同一套斜屋面坐标同时用于绘图和鼠标命中。 */
final class ColumnArt {
    static final int WIDTH=800, HEIGHT=600;
    private static final BufferedImage POT_SHADOW=shadow(59,15,new Color(46,19,14,85));
    private static final BufferedImage ZOMBIE_SHADOW=shadow(57,13,new Color(51,23,18,85));
    private final GameAssets assets;
    private final BowlingArt conveyor;
    private final BufferedImage roof,chimneyMask,pot,roofCleaner,shovel,shovelBank,packetPlants;
    private final Sprite potIdle=loadPotIdle();
    private final BufferedImage coffeePortrait;
    private final EnumMap<MagnetShroom.Metal,BufferedImage> metals=new EnumMap<>(MagnetShroom.Metal.class);
    private final EnumMap<PlantType,BufferedImage> cards=new EnumMap<>(PlantType.class);
    private BufferedImage stationaryRoof;

    ColumnArt(GameAssets assets,BowlingArt conveyor){
        this.assets=assets;this.conveyor=conveyor;
        roof=assets.image(GameAssets.Key.ROOF_BACKGROUND);
        chimneyMask=load("background5_gameover_mask.png");
        pot=bakePot();roofCleaner=bakeCleaner();
        shovel=load("Shovel.png");shovelBank=load("ShovelBank.png");
        packetPlants=load("packet_plants.png");
        coffeePortrait=assets.trimmedImage(GameAssets.Key.COFFEE_BEAN);
        metals.put(MagnetShroom.Metal.BUCKET,assets.image(GameAssets.Key.BUCKET1));
        metals.put(MagnetShroom.Metal.HELMET,load("Zombie_football_helmet.png"));
        metals.put(MagnetShroom.Metal.LADDER,load("Zombie_ladder_1.png"));
        metals.put(MagnetShroom.Metal.BOX,load("Zombie_jackbox_box.png"));
        metals.put(MagnetShroom.Metal.POGO,RoofRig.image("zombie_pogo_stick.png"));
    }

    static BufferedImage load(String name){return loadResource("/graphics/Column/"+name);}
    private static BufferedImage loadResource(String path){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var url=ColumnArt.class.getResource(path);
        if(url==null){return null;}
        try{return Sprite.readImage(url);}catch(java.io.IOException ex){return null;}
    }
    static void quality(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    static int colAt(double x){return (int)Math.floor((x-PlantPlacement.ROOF_LEFT)/PlantPlacement.ROOF_CELL_WIDTH);}
    static int rowAt(double y,int col){return (int)Math.floor((y-PlantPlacement.roofTileTop(0,col))/PlantPlacement.ROOF_ROW_HEIGHT);}
    static void centered(Graphics2D g,String text,int x,int y,int size,Color color){
        g.setFont(new Font("Microsoft YaHei",Font.BOLD,size));
        int left=x-g.getFontMetrics().stringWidth(text)/2;
        g.setColor(new Color(30,18,16));g.drawString(text,left+2,y+2);
        g.setColor(color);g.drawString(text,left,y);
    }
    void backdrop(Graphics2D g,int scroll){
        if(scroll!=0){drawBackdrop(g,scroll);return;}
        // 战斗镜头固定。将屋顶先合成一张完整画面，全屏时复用已缩放像素。
        if(stationaryRoof==null){
            stationaryRoof=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
            Graphics2D image=stationaryRoof.createGraphics();
            quality(image);drawBackdrop(image,0);image.dispose();
        }
        SpriteBlitter.drawAt(g,stationaryRoof,0,0);
    }
    private void drawBackdrop(Graphics2D g,int scroll){
        if(roof!=null){g.drawImage(roof,0,0,WIDTH,HEIGHT,220+scroll,0,1020+scroll,600,null);return;}
        g.setPaint(new GradientPaint(0,0,new Color(75,146,242),0,300,new Color(204,233,233)));
        g.fillRect(0,0,WIDTH,HEIGHT);
        for(int row=0;row<5;row++){
            for(int col=0;col<10;col++){
                int x=PlantPlacement.ROOF_LEFT+col*PlantPlacement.ROOF_CELL_WIDTH-scroll;
                int y=PlantPlacement.roofTileTop(row,col),dy=col<5?-20:0;
                g.setColor((row+col)%2==0?new Color(183,83,65):new Color(163,67,57));
                int[] xs={x,x+80,x+80,x};
                int[] ys={y,y+dy,y+85+dy,y+85};
                g.fillPolygon(xs,ys,4);g.setColor(new Color(110,49,43));g.drawPolygon(xs,ys,4);
            }
        }
        if(scroll<0){
            int x=-220-scroll;
            g.setColor(new Color(153,72,52));
            g.fillPolygon(new int[]{x+33,x+177,x+211,x+117},new int[]{165,123,397,449},4);
            g.setColor(new Color(77,35,29));
            g.fillPolygon(new int[]{x+16,x+83,x+178,x+197},new int[]{158,105,87,111},4);
            chimneyCap(g,x);
        }
    }
    void chimneyForeground(Graphics2D g,int x){
        if(chimneyMask!=null){g.drawImage(chimneyMask,x,81,null);}
        else if(roof==null){chimneyCap(g,x);}
    }
    private static void chimneyCap(Graphics2D g,int x){
        g.setColor(new Color(177,89,56));
        g.fillPolygon(new int[]{x+16,x+126,x+197,x+185,x+32},new int[]{158,141,111,150,190},5);
        g.setColor(new Color(215,132,76));
        g.drawLine(x+17,158,x+126,141);
    }
    void pot(Graphics2D g,int x,int bottom,boolean empty,double idleFrame){
        SpriteBlitter.drawAt(g,POT_SHADOW,x-29,bottom-9);
        if(potIdle!=null){
            potIdle.drawIndexAt(g,(int)idleFrame%potIdle.frameCount(),x-48,bottom-80);
            return;
        }
        if(pot!=null){g.drawImage(pot,x-34,bottom-56,null);}
        else{
            g.setColor(new Color(168,81,37));g.fillRoundRect(x-30,bottom-40,60,40,26,26);
            g.setColor(new Color(222,126,51));g.fillOval(x-34,bottom-53,68,36);
            g.setColor(new Color(102,54,29));g.fillOval(x-27,bottom-47,54,24);
        }
        if(empty){
            int sway=(int)Math.round(2*Math.sin(idleFrame*.19));
            if(potStem!=null){g.drawImage(potStem,x-22,bottom-58,null);g.drawImage(leaf1,x-31+sway,bottom-64,null);g.drawImage(leaf2,x-12+sway,bottom-66,null);}
            else{g.setColor(new Color(64,126,42));g.drawLine(x-16,bottom-50,x-23+sway,bottom-60);g.fillOval(x-28+sway,bottom-63,9,5);}
        }
    }
    static void zombieShadow(Graphics2D g,int x,int y){
        SpriteBlitter.drawAt(g,ZOMBIE_SHADOW,x-27,y-8);
    }
    private static BufferedImage shadow(int width,int height,Color color){
        // 多留一个像素，让椭圆边缘的抗锯齿与直接画在屋面上时一致。
        var result=new BufferedImage(width+1,height+1,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();
        quality(g);g.setColor(color);g.fillOval(0,0,width,height);g.dispose();
        return result;
    }
    private static Sprite loadPotIdle(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try(var input=ColumnArt.class.getResourceAsStream("/graphics/Column/pot.properties")){
            var url=ColumnArt.class.getResource("/graphics/Column/pot-idle.png");
            if(input==null || url==null){return null;}
            var data=new Properties();data.load(input);
            return Sprite.loadAtlas(url,Integer.parseInt(data.getProperty("pot-idle.frames")),8,96,96);
        }catch(java.io.IOException | NumberFormatException ex){return null;}
    }
    private final BufferedImage potStem=load("Pot_stem.png"),leaf1=load("Pot_leaf1.png"),leaf2=load("Pot_leaf2.png");
    private BufferedImage bakePot(){
        BufferedImage top=assets.image(GameAssets.Key.ROOF_POT),base=load("Pot_bottom.png");
        if(top==null){return null;}
        var result=new BufferedImage(68,58,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();quality(g);
        g.drawImage(base,8,42,54,15,null);g.drawImage(top,0,0,68,53,null);g.dispose();
        return result;
    }
    private static BufferedImage bakeCleaner(){
        BufferedImage body=load("RoofCleaner_body1.png"), wheel=load("RoofCleaner_wheel.png"),brush=load("RoofCleaner_brush1.png");
        if(body==null){return null;}
        var result=new BufferedImage(67,51,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=result.createGraphics();quality(g);
        g.drawImage(brush,7,17,58,30,null);g.drawImage(wheel,-1,31,24,20,null);
        g.drawImage(body,5,0,60,51,null);g.dispose();
        return result;
    }
    void cleaner(Graphics2D g,int x,int y,double t){
        if(roofCleaner!=null){SpriteBlitter.drawAt(g,roofCleaner,x-34,y-37+(int)(Math.sin(t*30)*1.3));}
        else{
            g.setColor(new Color(171,145,99));g.fillOval(x-32,y-24,61,35);
            g.setColor(new Color(157,157,151));g.fillOval(x-28,y-35,55,30);
            g.setColor(new Color(56,48,45));g.fillOval(x-28,y-6,15,15);
        }
    }
    void metal(Graphics2D g,MagnetShroom mushroom,int x,int y){
        MagnetShroom.Metal kind=mushroom.getMetal();
        if(kind==null){return;}
        double p=Math.min(1,mushroom.getPullAge()/.7),fromX=PlantPlacement.roofX(mushroom.getSourceX());
        int height=switch(kind){case BUCKET,HELMET -> 105;case LADDER,POGO -> 60;case BOX -> 58;};
        double fromY=PlantPlacement.roofGroundY(mushroom.getSourceRow(),fromX)-height;
        Graphics2D item=(Graphics2D)g.create();
        double easing=1-Math.pow(1-p,3);
        item.translate(fromX+(x+9-fromX)*easing,fromY+(y-14-fromY)*easing);
        item.rotate(-Math.sin(Math.PI*p)*.6);
        BufferedImage image=metals.get(kind);
        if(image!=null){
            double scale=Math.min(36.0/image.getWidth(),40.0/image.getHeight())*(1-.24*easing);
            int w=(int)Math.round(scale*image.getWidth()),h=(int)Math.round(scale*image.getHeight());
            item.drawImage(image,-w/2,-h/2,w,h,null);
        }
        else{item.setColor(new Color(182,179,166));item.fillRoundRect(-12,-12,24,24,4,4);}
        item.dispose();
    }
    void shovelSlot(Graphics2D g,boolean picked){
        if(shovelBank!=null){g.drawImage(shovelBank,609,0,null);}
        else{g.setColor(new Color(119,64,30));g.fillRoundRect(609,0,70,72,8,8);}
        if(!picked){shovel(g,610,0);}
    }
    void shovel(Graphics2D g,int x,int y){
        if(shovel!=null){g.drawImage(shovel,x,y,65,70,null);return;}
        g.setColor(new Color(112,55,33));g.drawLine(x+14,y+53,x+48,y+14);
        g.setColor(new Color(200,204,208));g.fillOval(x+2,y+41,24,25);
        g.setColor(new Color(174,49,34));g.drawOval(x+41,y+4,17,15);
    }
    BufferedImage card(PlantType type,GamePanel painter){
        return cards.computeIfAbsent(type,key->{
            BufferedImage image=new BufferedImage(ColumnChallenge.CARD_WIDTH,ColumnChallenge.CARD_HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=image.createGraphics();quality(g);g.scale(ColumnChallenge.CARD_WIDTH/50.0,1);
            g.drawImage(conveyor.blankPacket(),0,0,null);
            int cell=switch(key){
                case POTATO_MINE -> 0;
                case CHOMPER -> 1;
                case TALL_NUT -> 3;
                case PUMPKIN -> 5;
                case MELON_PULT -> 10;
                default -> -1;
            };
            BufferedImage supplied=assets.characterPortrait(GamePanel.pictureKey(key));
            if(supplied!=null){
                double scale=Math.min(39.0/supplied.getWidth(),45.0/supplied.getHeight());
                int width=(int)Math.round(supplied.getWidth()*scale),height=(int)Math.round(supplied.getHeight()*scale);
                g.drawImage(supplied,25-width/2,34-height/2,width,height,null);
            }else if(cell>=0 && packetPlants!=null){
                g.drawImage(packetPlants,0,0,50,70,50*cell,0,50*(cell+1),70,null);
            }else if(key==PlantType.COFFEE_BEAN && coffeePortrait!=null){
                double scale=Math.min(32.0/coffeePortrait.getWidth(),30.0/coffeePortrait.getHeight());
                int width=(int)Math.round(coffeePortrait.getWidth()*scale),height=(int)Math.round(coffeePortrait.getHeight()*scale);
                g.drawImage(coffeePortrait,25-width/2,32-height/2,width,height,null);
            }else{
                Graphics2D icon=(Graphics2D)g.create();icon.translate(25,31);icon.scale(.53,.53);
                plantPreview(icon,key,0,0,painter);icon.dispose();
            }
            g.dispose();
            return image;
        });
    }
    void plantPreview(Graphics2D g,PlantType type,int x,int y,GamePanel painter){
        if(type==PlantType.FLOWER_POT){pot(g,x,y+41,true,0);}
        else if(type==PlantType.COFFEE_BEAN){painter.drawCoffee(g,x,y+34,.67,false);}
        else{painter.drawPlantAtTime(g,type,x,y,0);}
    }
}

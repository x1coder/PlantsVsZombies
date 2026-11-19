package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import pvz.model.*;

/** 原素材种子袋保持比例，分别缓存可用、阳光不足与冷却外观；每帧只画冷却遮罩。 */
final class SeedBankArt {
    private static final boolean DIRECT=Boolean.getBoolean("pvz.ui.cache.disabled");
    private static void image(Graphics2D g,BufferedImage image,int x,int y){
        if(DIRECT){g.drawImage(image,x,y,null);}else{SpriteBlitter.draw(g,image,x,y,false);}
    }
    private final BufferedImage bank;
    private PlantType copiedTarget;
    private final EnumMap<PlantType,BufferedImage[]> packets=new EnumMap<>(PlantType.class);
    private final java.util.EnumSet<PlantType> suppliedPackets=java.util.EnumSet.noneOf(PlantType.class);
    private final java.util.EnumSet<PlantType> inFlight=java.util.EnumSet.noneOf(PlantType.class);
    void setInFlight(PlantType type,boolean moving){if(moving){inFlight.add(type);}else{inFlight.remove(type);}}
    SeedBankArt(GameAssets assets){
        bank=new BufferedImage(674,GamePanel.BANK_HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=bank.createGraphics();quality(g);
        BufferedImage source=assets.image(GameAssets.Key.SEED_BANK);
        if(source!=null){
            // 左侧太阳圆框保持原比例，右侧木槽单独延长，避免把太阳和纸牌一起横向拉宽。
            int left=(int)Math.round(73*GamePanel.BANK_HEIGHT/(double)source.getHeight());
            g.drawImage(source,0,0,left,GamePanel.BANK_HEIGHT,0,0,73,source.getHeight(),null);
            g.drawImage(source,left,0,674,GamePanel.BANK_HEIGHT,73,0,source.getWidth(),source.getHeight(),null);
        }else{g.setColor(new Color(122,64,28));g.fillRoundRect(0,0,674,GamePanel.BANK_HEIGHT,9,9);g.setColor(new Color(249,215,72));g.fillOval(12,8,48,48);}
        g.dispose();
        for(PlantType type:PlantType.values()){
            BufferedImage supplied=providedPacket(assets,type);
            if(supplied!=null){
                packets.put(type,new BufferedImage[]{supplied,shade(supplied,.58),shade(supplied,.35)});
                suppliedPackets.add(type);
                continue;
            }
            BufferedImage ready=new BufferedImage(GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D card=ready.createGraphics();quality(card);
            if(!drawSurvivalPacket(assets,card,type,ready.getWidth(),ready.getHeight())
                    && !drawRoofPacket(assets,card,type,ready.getWidth(),ready.getHeight())
                    && !assets.draw(GamePanel.cardKey(type),card,0,0,ready.getWidth(),ready.getHeight(),0)){
                card.setColor(new Color(224,226,170));card.fillRect(0,0,ready.getWidth(),ready.getHeight());card.setColor(new Color(42,72,35));card.setFont(new Font("Microsoft YaHei",Font.BOLD,11));
                String title=type.getName();card.drawString(title,Math.max(1,(ready.getWidth()-card.getFontMetrics().stringWidth(title))/2),34);card.drawString(Integer.toString(type.getCost()),16,72);
            }card.dispose();packets.put(type,new BufferedImage[]{ready,shade(ready,.58),shade(ready,.35)});
        }
    }

    /** 完整卡片保留原分辨率；只有头像时，放进现有素材卡框，原图保持宽高比。 */
    private static BufferedImage providedPacket(GameAssets assets,PlantType type){
        BufferedImage card=assets.localCharacters.card(type);
        if(card!=null){return card;}
        BufferedImage portrait=assets.localCharacters.plantPortrait(type);
        if(portrait==null || assets.image(GameAssets.Key.ROOF_SEED_PACKET)==null){return null;}
        card=new BufferedImage(64,89,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=card.createGraphics();
        quality(g);
        drawStockFrame(assets,g,64,89,type.upgradeBase()!=null);
        double scale=Math.min(50.0/portrait.getWidth(),54.0/portrait.getHeight());
        int width=(int)Math.round(portrait.getWidth()*scale),height=(int)Math.round(portrait.getHeight()*scale);
        g.drawImage(portrait,(64-width)/2,13+(54-height)/2,width,height,null);
        g.setFont(new Font("Dialog",Font.BOLD,16));
        g.setColor(new Color(43,43,27));
        String cost=Integer.toString(type.getCost());
        g.drawString(cost,(64-g.getFontMetrics().stringWidth(cost))/2,83);
        g.dispose();
        return card;
    }
    private static boolean drawSurvivalPacket(GameAssets assets,Graphics2D g,PlantType type,int width,int height){
        if(type!=PlantType.GARLIC && type!=PlantType.SPIKEWEED && type!=PlantType.TWIN_SUNFLOWER){return false;}
        if(type==PlantType.SPIKEWEED && assets.draw(GameAssets.Key.SPIKEWEED_CARD,g,0,0,width,height,0)){return true;}
        boolean purple=type.upgradeBase()!=null;
        if(!drawStockFrame(assets,g,width,height,purple)){
            g.setColor(purple?new Color(110,76,135):new Color(94,110,63));
            g.fillRoundRect(0,0,width,height,8,8);
            g.setColor(new Color(232,227,184));
            g.fillRoundRect(3,3,width-6,height-6,6,6);
        }
        BufferedImage portrait=assets.localCharacters.portrait(type==PlantType.SPIKEWEED
                ?GameAssets.Key.SPIKEWEED:GamePanel.cardKey(type));
        if(portrait!=null){
            double scale=Math.min((width-9.0)/portrait.getWidth(),(height-26.0)/portrait.getHeight());
            int w=(int)Math.round(portrait.getWidth()*scale),h=(int)Math.round(portrait.getHeight()*scale);
            g.drawImage(portrait,(width-w)/2,7+(height-26-h)/2,w,h,null);
        }else{
            Graphics2D art=(Graphics2D)g.create();
            art.translate(width/2.0,type==PlantType.SPIKEWEED?16:30);art.scale(.49,.49);
            SurvivalCharacterArt.plant(art,type,0,0,0,type==PlantType.GARLIC?1:0);
            art.dispose();
        }
        g.setColor(new Color(68,60,39));g.setFont(new Font("Dialog",Font.BOLD,13));
        String cost=Integer.toString(type.getCost());
        g.drawString(cost,(width-g.getFontMetrics().stringWidth(cost))/2,height-6);
        return true;
    }
    private static boolean drawRoofPacket(GameAssets assets,Graphics2D g,PlantType type,int width,int height){
        BufferedImage portrait=switch(type){
            case CABBAGE_PULT -> assets.bossArt.cabbageIcon();
            case FLOWER_POT -> assets.trimmedImage(GameAssets.Key.ROOF_POT);
            case MAGNET_SHROOM -> assets.trimmedImage(GameAssets.Key.ROOF_MAGNET);
            default -> null;
        };
        if(portrait==null || !drawStockFrame(assets,g,width,height,false)){return false;}
        double scale=Math.min(width*.83/portrait.getWidth(),height*.63/portrait.getHeight());
        int w=(int)Math.round(portrait.getWidth()*scale),h=(int)Math.round(portrait.getHeight()*scale);
        g.drawImage(portrait,(width-w)/2,(int)(height*.38)-h/2,w,h,null);
        g.setColor(new Color(43,43,27));g.setFont(new Font("Dialog",Font.BOLD,14));
        String cost=Integer.toString(type.getCost());g.drawString(cost,(width-g.getFontMetrics().stringWidth(cost))/2,height-9);
        return true;
    }
    private static boolean drawStockFrame(GameAssets assets,Graphics2D g,int width,int height,boolean purple){
        BufferedImage stock=assets.image(GameAssets.Key.ROOF_SEED_PACKET);
        if(stock==null){return false;}
        int left=purple?50:100;
        g.drawImage(stock,0,0,width,height,left,0,left+50,70,null);
        return true;
    }
    void draw(Graphics2D g,GameModel model,PlantType selected){
        refreshImitater(model);
        image(g,bank,7,0);
        g.setColor(new Color(249,242,195));g.fillRect(17,65,58,19);g.setFont(new Font("Serif",Font.BOLD,21));g.setColor(new Color(28,29,16));
        String value=Integer.toString(model.getSunshine());g.drawString(value,46-g.getFontMetrics().stringWidth(value)/2,82);
        for(int i=0;i<model.getBankPlants().size();i++){
            PlantType type=model.getBankPlants().get(i);int x=GamePanel.CARD_X+i*GamePanel.CARD_SPACING,y=GamePanel.CARD_Y;
            if(model.isChoosingSeeds() && inFlight.contains(type)){continue;}
            double cooldown=model.getPlantCooldown(type);BufferedImage[] images=packets.get(type);boolean affordable=model.getSunshine()>=model.getPlantCost(type);
            boolean choosing=model.isChoosingSeeds();drawCardImage(g,images[choosing || affordable?0:1],x,y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);
            if(cooldown>0 && !choosing){
                // 冷却条从上方逐渐退去，卡片保留原种子袋底色和价格，不用数字盖住植物。
                int h=(int)Math.ceil(GamePanel.CARD_HEIGHT*Math.min(1,cooldown/model.getSeedRecharge(type)));
                Graphics2D mask=(Graphics2D)g.create();mask.clipRect(x,y,GamePanel.CARD_WIDTH,h);
                drawCardImage(mask,images[2],x,y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);mask.dispose();
            }
            if(selected==type){g.setColor(new Color(245,239,153));g.setStroke(new BasicStroke(1.3f));g.drawRect(x-1,y-1,GamePanel.CARD_WIDTH+1,GamePanel.CARD_HEIGHT+1);}
        }
    }
    void drawPacket(Graphics2D g,PlantType type,int x,int y,int width,int height,boolean dim){
        BufferedImage card=packets.get(type)[dim?1:0];
        if(suppliedPackets.contains(type)){drawCardImage(g,card,x,y,width,height);}
        else{g.drawImage(card,x,y,width,height,null);}
    }
    boolean drawProvidedPacket(Graphics2D g,PlantType type,int x,int y,int width,int height){
        if(!suppliedPackets.contains(type)){return false;}
        drawPacket(g,type,x,y,width,height,false);
        return true;
    }
    private static void drawCardImage(Graphics2D g,BufferedImage card,int x,int y,int width,int height){
        double scale=Math.min(width/(double)card.getWidth(),height/(double)card.getHeight());
        int w=Math.max(1,(int)Math.round(card.getWidth()*scale)),h=Math.max(1,(int)Math.round(card.getHeight()*scale));
        Graphics2D cardGraphics=(Graphics2D)g.create();
        cardGraphics.translate(x+(width-w)/2,y+(height-h)/2);
        cardGraphics.scale(w/(double)card.getWidth(),h/(double)card.getHeight());
        image(cardGraphics,card,0,0);
        cardGraphics.dispose();
    }
    void refreshImitater(GameModel model){
        PlantType target=model.getImitaterTarget();if(target==null || target==copiedTarget){return;}copiedTarget=target;
        BufferedImage ready=SpriteBlitter.washed(packets.get(target)[0]);
        BufferedImage card=new BufferedImage(ready.getWidth(),ready.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=card.createGraphics();g.drawImage(ready,0,0,null);
        g.setColor(new Color(59,55,52));g.fillOval(2,2,20,20);g.setColor(new Color(250,247,231));g.setFont(new Font("Microsoft YaHei",Font.BOLD,13));g.drawString("仿",5,17);g.dispose();
        packets.put(PlantType.IMITATER,new BufferedImage[]{card,shade(card,.58),shade(card,.35)});
    }
    private static BufferedImage shade(BufferedImage source,double strength){
        BufferedImage output=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);int w=source.getWidth(),h=source.getHeight();int[] pixels=source.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;int gray=(r*3+g*6+b)/10;
            pixels[i]=(p&0xff000000)|((int)((r*.42+gray*.58)*strength)<<16)|((int)((g*.42+gray*.58)*strength)<<8)|(int)((b*.42+gray*.58)*strength);
        }output.setRGB(0,0,w,h,pixels,0,w);return output;
    }
    private static void quality(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);}
}

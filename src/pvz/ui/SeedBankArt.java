package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import pvz.model.*;

/** 原素材种子袋保持比例，分别缓存可用、阳光不足与冷却外观；每帧只画冷却遮罩。 */
final class SeedBankArt {
    private record PacketRaster(BufferedImage source,int width,int height){ }
    private static final java.util.LinkedHashMap<PacketRaster,BufferedImage> RASTERS=new java.util.LinkedHashMap<>(128,.75f,true);
    private static long rasterPixels;
    private static final long RASTER_PIXEL_LIMIT=3_000_000;
    private static long rasterBuilds;
    private static final boolean DIRECT=Boolean.getBoolean("pvz.ui.cache.disabled");
    private static void image(Graphics2D g,BufferedImage image,int x,int y){
        if(DIRECT){g.drawImage(image,x,y,null);}else{SpriteBlitter.draw(g,image,x,y,false);}
    }
    static final int BANK_LEFT=7,SLOT_LEFT=GamePanel.CARD_X-12,BANK_RIGHT=SLOT_LEFT+GameModel.SEED_CAPACITY*GamePanel.CARD_SPACING+8;
    private final BufferedImage bank;
    private final BufferedImage originalBank;
    private record BankScale(double x,double y){ }
    private final java.util.LinkedHashMap<BankScale,BufferedImage> bankRasters=new java.util.LinkedHashMap<>(4,.75f,true);
    private long bankRasterBuilds;
    long bankRasterBuilds(){return bankRasterBuilds;}
    private PlantType copiedTarget;
    private final EnumMap<PlantType,BufferedImage[]> packets=new EnumMap<>(PlantType.class);
    private final EnumMap<PlantType,BufferedImage> usablePackets=new EnumMap<>(PlantType.class);
    private final java.util.EnumSet<PlantType> suppliedPackets=java.util.EnumSet.noneOf(PlantType.class);
    private final java.util.EnumSet<PlantType> inFlight=java.util.EnumSet.noneOf(PlantType.class);
    void setInFlight(PlantType type,boolean moving){if(moving){inFlight.add(type);}else{inFlight.remove(type);}}
    SeedBankArt(GameAssets assets){
        originalBank=assets.image(GameAssets.Key.SEED_BANK);
        bank=new BufferedImage(BANK_RIGHT-BANK_LEFT,GamePanel.BANK_HEIGHT,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=bank.createGraphics();g.translate(-BANK_LEFT,0);drawOriginalBank(g);g.dispose();
        for(PlantType type:PlantType.values()){
            BufferedImage supplied=providedPacket(assets,type);
            if(supplied!=null){
                packets.put(type,new BufferedImage[]{supplied,shade(supplied,.58),shade(supplied,.35)});
                suppliedPackets.add(type);
                continue;
            }
            BufferedImage ready=new BufferedImage(128,178,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D card=ready.createGraphics();quality(card);card.scale(2,2);
            if(!drawSurvivalPacket(assets,card,type,64,89)
                    && !drawRoofPacket(assets,card,type,64,89)
                    && !assets.draw(GamePanel.cardKey(type),card,0,0,64,89,0)){
                card.setColor(new Color(224,226,170));card.fillRect(0,0,64,89);card.setColor(new Color(42,72,35));card.setFont(new Font("Microsoft YaHei",Font.BOLD,11));
                String title=type.getName();card.drawString(title,Math.max(1,(64-card.getFontMetrics().stringWidth(title))/2),34);card.drawString(Integer.toString(type.getCost()),16,80);
            }card.dispose();packets.put(type,new BufferedImage[]{ready,shade(ready,.58),shade(ready,.35)});
        }
        // 原版可用种子袋不显示阳光价格。复用原种子袋底图和同一份角色头像，不涂白遮价格。
        for(PlantType type:PlantType.values()){
            BufferedImage portrait=assets.characterPortrait(GamePanel.pictureKey(type));if(portrait==null){continue;}
            BufferedImage packet=new BufferedImage(128,178,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D card=packet.createGraphics();quality(card);card.scale(2,2);
            if(drawStockFrame(assets,card,64,89,false)){
                double scale=Math.min(50.0/portrait.getWidth(),54.0/portrait.getHeight());int w=(int)Math.round(portrait.getWidth()*scale),h=(int)Math.round(portrait.getHeight()*scale);
                card.drawImage(portrait,(64-w)/2,13+(54-h)/2,w,h,null);usablePackets.put(type,packet);
            }card.dispose();
        }
    }

    /** 完整卡片保留原分辨率；只有头像时，放进现有素材卡框，原图保持宽高比。 */
    private static BufferedImage providedPacket(GameAssets assets,PlantType type){
        BufferedImage card=assets.localCharacters.card(type);
        if(card!=null){return card;}
        BufferedImage portrait=assets.characterPortrait(GamePanel.pictureKey(type));
        if(portrait==null || assets.image(GameAssets.Key.ROOF_SEED_PACKET)==null){return null;}
        card=new BufferedImage(128,178,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=card.createGraphics();
        quality(g);g.scale(2,2);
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
        drawBank(g);
        drawSunshine(g, model.getSunshine());
        var bankPlants = model.getBankPlants();
        for(int i=0;i<bankPlants.size();i++){
            PlantType type=bankPlants.get(i);int x=GamePanel.CARD_X+i*GamePanel.CARD_SPACING,y=GamePanel.CARD_Y;
            if(model.isChoosingSeeds() && inFlight.contains(type)){continue;}
            double cooldown=model.getPlantCooldown(type);BufferedImage[] images=packets.get(type);boolean affordable=model.getSunshine()>=model.getPlantCost(type);
            boolean choosing=model.isChoosingSeeds();drawCardImage(g,images[choosing || affordable?0:1],x,y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);
            if(cooldown>0 && !choosing){
                // 冷却条从上方逐渐退去，卡片保留原种子袋底色和价格，不用数字盖住植物。
                int h=(int)Math.ceil(GamePanel.CARD_HEIGHT*Math.min(1,cooldown/model.getSeedRecharge(type)));
                Graphics2D mask=(Graphics2D)g.create();mask.clipRect(x,y,GamePanel.CARD_WIDTH,h);
                drawCardImage(mask,images[2],x,y,GamePanel.CARD_WIDTH,GamePanel.CARD_HEIGHT);mask.dispose();
            }
            if (model.getState() == GameState.RUNNING || choosing && BattleKeys.ACTIVE == BattleKeys.SLOTS) {
                BattleHud.badge(g, BattleKeys.ACTIVE.label(model, i), x - 7, y + 1, selected == type);
            }
            if(selected==type){g.setColor(new Color(245,239,153));g.setStroke(new BasicStroke(1.3f));g.drawRect(x-1,y-1,GamePanel.CARD_WIDTH+1,GamePanel.CARD_HEIGHT+1);}
        }
    }
    private static final Font SUN_FONT = new Font("Serif", Font.BOLD, 21);

    /** 长局累计阳光可超过五位，数字始终留在计数框内。 */
    private static void drawSunshine(Graphics2D g, int sunshine) {
        g.setColor(new Color(249, 242, 195));
        g.fillRect(17, 65, 58, 19);
        g.setFont(SUN_FONT);
        String value = Integer.toString(sunshine);
        int width = g.getFontMetrics().stringWidth(value);
        if (width > 56) {
            g.setFont(SUN_FONT.deriveFont((float) Math.floor(21.0 * 56 / width)));
            width = g.getFontMetrics().stringWidth(value);
        }
        g.setColor(new Color(28, 29, 16));
        g.drawString(value, 46 - width / 2, 82 - (21 - g.getFont().getSize()) / 3);
    }
    private void drawBank(Graphics2D g){
        var transform=g.getTransform();double sx=transform.getScaleX(),sy=transform.getScaleY();
        if(originalBank==null){image(g,bank,7,0);return;}
        if(DIRECT || sx<=0 || sy<=0 || sx>4 || sy>4 || Math.abs(transform.getShearX())>1e-7 || Math.abs(transform.getShearY())>1e-7){drawOriginalBank(g);return;}
        if(sx==1 && sy==1){g.drawImage(bank,7,0,null);return;}
        BankScale scale=new BankScale(sx,sy);BufferedImage raster=bankRasters.get(scale);
        if(raster==null){
            raster=new BufferedImage((int)Math.ceil(BANK_RIGHT*sx),(int)Math.ceil(GamePanel.BANK_HEIGHT*sy),BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D wood=raster.createGraphics();quality(wood);wood.scale(sx,sy);
            // 每种比例直接采样原木槽；十个分隔使用同一块原纹理，不拉胖卡片。
            drawOriginalBank(wood);wood.dispose();
            bankRasters.put(scale,raster);bankRasterBuilds++;
            if(bankRasters.size()>2){var oldest=bankRasters.keySet().iterator();oldest.next();oldest.remove();}
        }
        Graphics2D screen=(Graphics2D)g.create();screen.setTransform(new java.awt.geom.AffineTransform());
        screen.drawImage(raster,(int)Math.round(transform.getTranslateX()),(int)Math.round(transform.getTranslateY()),null);screen.dispose();
    }
    private void drawOriginalBank(Graphics2D g){
        Graphics2D wood=(Graphics2D)g.create();quality(wood);
        if(originalBank==null){wood.setColor(new Color(122,64,28));wood.fillRoundRect(BANK_LEFT,0,BANK_RIGHT-BANK_LEFT,GamePanel.BANK_HEIGHT,9,9);wood.setColor(new Color(249,215,72));wood.fillOval(19,8,48,48);wood.dispose();return;}
        int height=GamePanel.BANK_HEIGHT,sourceHeight=originalBank.getHeight();
        int left=(int)Math.round(73*height/(double)sourceHeight);
        wood.drawImage(originalBank,BANK_LEFT,0,BANK_LEFT+left,height,0,0,73,sourceHeight,null);
        wood.drawImage(originalBank,BANK_LEFT+left,0,SLOT_LEFT,height,73,0,75,sourceHeight,null);
        // 原版中段木槽重复十次，右端另接圆角；卡片均在自己的分隔内。
        for(int i=0;i<GameModel.SEED_CAPACITY;i++){int x=SLOT_LEFT+i*GamePanel.CARD_SPACING;wood.drawImage(originalBank,x,0,x+GamePanel.CARD_SPACING,height,244,0,299,sourceHeight,null);}
        wood.drawImage(originalBank,BANK_RIGHT-8,0,BANK_RIGHT,height,516,0,originalBank.getWidth(),sourceHeight,null);wood.dispose();
    }
    void drawPacket(Graphics2D g,PlantType type,int x,int y,int width,int height,boolean dim){
        BufferedImage card=packets.get(type)[dim?1:0];
        drawCardImage(g,card,x,y,width,height);
    }
    void drawUsablePacket(Graphics2D g,PlantType type,int x,int y,int width,int height){
        BufferedImage card=usablePackets.get(type);if(card==null){drawPacket(g,type,x,y,width,height,false);}else{drawCardImage(g,card,x,y,width,height);}
    }
    boolean drawConveyorPacket(Graphics2D g,PlantType type,int x,int y,int width,int height){
        BufferedImage card=usablePackets.get(type);if(card==null){return false;}drawCardImage(g,card,x,y,width,height);return true;
    }
    boolean drawProvidedPacket(Graphics2D g,PlantType type,int x,int y,int width,int height){
        if(!suppliedPackets.contains(type)){return false;}
        drawPacket(g,type,x,y,width,height,false);
        return true;
    }
    static void drawCardImage(Graphics2D g,BufferedImage card,int x,int y,int width,int height){
        double scale=Math.min(width/(double)card.getWidth(),height/(double)card.getHeight());
        int w=Math.max(1,(int)Math.round(card.getWidth()*scale)),h=Math.max(1,(int)Math.round(card.getHeight()*scale));
        Graphics2D cardGraphics=(Graphics2D)g.create();
        var transform=g.getTransform();double sx=transform.getScaleX(),sy=transform.getScaleY();
        if(!DIRECT && sx>0 && sy>0 && sx<=4 && sy<=4 && Math.abs(transform.getShearX())<1e-7 && Math.abs(transform.getShearY())<1e-7){
            // 固定格子的图标只在窗口尺寸变化时采样一次，飞牌移动不再让45张卡反复双三次缩放。
            int dw=Math.max(1,(int)Math.round(w*sx)),dh=Math.max(1,(int)Math.round(h*sy));BufferedImage raster=packetRaster(card,dw,dh);
            int dx=(int)Math.round(transform.getTranslateX()+(x+(width-w)/2)*sx),dy=(int)Math.round(transform.getTranslateY()+(y+(height-h)/2)*sy);
            cardGraphics.setTransform(new java.awt.geom.AffineTransform());cardGraphics.drawImage(raster,dx,dy,null);
        }else{quality(cardGraphics);cardGraphics.drawImage(card,x+(width-w)/2,y+(height-h)/2,w,h,null);}
        cardGraphics.dispose();
    }
    private static synchronized BufferedImage packetRaster(BufferedImage source,int width,int height){
        PacketRaster key=new PacketRaster(source,width,height);BufferedImage known=RASTERS.get(key);if(known!=null){return known;}
        BufferedImage result=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=result.createGraphics();quality(g);g.drawImage(source,0,0,width,height,null);g.dispose();
        RASTERS.put(key,result);rasterPixels+=(long)width*height;rasterBuilds++;
        var iterator=RASTERS.entrySet().iterator();while((rasterPixels>RASTER_PIXEL_LIMIT || RASTERS.size()>640) && iterator.hasNext()){
            BufferedImage old=iterator.next().getValue();rasterPixels-=(long)old.getWidth()*old.getHeight();iterator.remove();
        }return result;
    }
    static long packetRasterBuilds(){return rasterBuilds;}
    static long packetRasterPixels(){return rasterPixels;}
    void refreshImitater(GameModel model){
        PlantType target=model.getImitaterTarget();if(target==null || target==copiedTarget){return;}copiedTarget=target;
        BufferedImage ready=packets.get(target)[0];
        BufferedImage card=new BufferedImage(ready.getWidth(),ready.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=card.createGraphics();g.drawImage(ready,0,0,null);
        int top=ready.getHeight()*15/100,bottom=ready.getHeight()*77/100;
        g.drawImage(SpriteBlitter.washed(ready.getSubimage(0,top,ready.getWidth(),bottom-top)),0,top,null);g.dispose();
        packets.put(PlantType.IMITATER,new BufferedImage[]{card,shade(card,.58),shade(card,.35)});
    }
    private static BufferedImage shade(BufferedImage source,double strength){
        BufferedImage output=new BufferedImage(source.getWidth(),source.getHeight(),BufferedImage.TYPE_INT_ARGB_PRE);int w=source.getWidth(),h=source.getHeight();int[] pixels=source.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;int gray=(r*3+g*6+b)/10;
            pixels[i]=(p&0xff000000)|((int)((r*.42+gray*.58)*strength)<<16)|((int)((g*.42+gray*.58)*strength)<<8)|(int)((b*.42+gray*.58)*strength);
        }output.setRGB(0,0,w,h,pixels,0,w);return output;
    }
    private static void quality(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);}
}

package pvz.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import pvz.garden.Garden;
import pvz.garden.Garden.Crop;
import static pvz.ui.GameAssets.Key;

/** 花房只引用项目已有的背景、控件和物件。没有素材包时仍可按文字操作。 */
final class GardenSkin {
    static final Color CREAM = new Color(255,240,192), WHITE = new Color(255,250,225);
    static final Color GOLD = new Color(255,210,93), GREEN = new Color(183,241,115);
    static final Color MUTED = new Color(218,198,162), BLUE = new Color(145,232,255);
    static final Color INK = new Color(58,34,17);
    private static final Font FONT = new Font("Microsoft YaHei",Font.BOLD,17);
    final GameAssets assets;
    private final BufferedImage wood, bar, pot, bottom, shadow, sprout, flower, coin, diamond, window, highlight;
    private final BufferedImage water, leaves;

    GardenSkin(GameAssets assets) {
        this.assets = assets;
        wood = assets.image(Key.SEED_CHOOSER);
        bar = assets.image(Key.SEED_BANK);
        pot = assets.image(Key.ROOF_POT);
        bottom = ColumnArt.load("Pot_bottom.png");
        shadow = ColumnArt.loadResource("/graphics/Credits/plantshadow.png");
        leaves = ColumnArt.loadResource("/graphics/Credits/peashooter_frontleaf.png");
        sprout = ColumnArt.loadResource("/graphics/Title/sprout.png");
        flower = ColumnArt.loadResource("/graphics/MenuSelector/flower2.png");
        coin = ColumnArt.loadResource("/graphics/PuzzleAwards/coin-gold.png");
        diamond = ColumnArt.loadResource("/graphics/PuzzleAwards/Diamond.png");
        window = ColumnArt.load("Challenge_Window.png");
        highlight = ColumnArt.load("Challenge_Window_Highlight.png");
        water = assets.image(Key.PLANTING_WATER);
    }

    static void quality(Graphics2D g) {
        ColumnArt.quality(g);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    static void text(Graphics2D g, String s, int x, int baseline, int size, Color color) {
        MenuSelectorArt.center(g,s,x,baseline,FONT.deriveFont((float)size),color,1200,true);
    }

    static void fit(Graphics2D g, String s, int x, int baseline, int size, Color color, int w) {
        MenuSelectorArt.center(g,s,x,baseline,FONT.deriveFont((float)size),color,w,true);
    }

    void background(Graphics2D g, int page) {
        g.setColor(new Color(45,76,42));
        g.fillRect(0,0,1160,680);
        if (page == GardenPanel.WATER) {
            BufferedImage pond = assets.pool.backdrop();
            if (pond != null) { g.drawImage(pond,0,0,1160,680,122,0,1146,600,null); }
        } else {
            assets.drawRegion(Key.LAWN,g,0,0,1160,680,0,0,1024,600);
        }
        if (page != GardenPanel.HOME) {
            g.setColor(new Color(10,24,13,128)); g.fillRect(0,0,1160,680);
        }
        plank(g,0,78);
        plank(g,627,53);
        if (page == GardenPanel.HOME || page == GardenPanel.WATER) {
            panel(g,20,94,368,516);
        }
        coin(g,41,38,38);
        text(g,"四季花房",235,49,28,CREAM);
    }

    /** 从原卡槽木板取左右边和空白槽段，保留原纹理密度。 */
    private void plank(Graphics2D g, int y, int height) {
        if (bar == null) { g.setColor(INK);g.fillRect(0,y,1160,height);return; }
        int w = bar.getWidth(), h = bar.getHeight();
        g.drawImage(bar,0,y,10,y+height,w,0,w-10,h,null);
        for (int x=10;x<1150;x+=240) {
            int span = Math.min(240,1150-x);
            g.drawImage(bar,x,y,x+span,y+height,83,0,83+span,h,null);
        }
        g.drawImage(bar,1150,y,1160,y+height,w-10,0,w,h,null);
    }

    void panel(Graphics2D g, int x, int y, int w, int h) {
        if (wood == null) { g.setColor(INK); g.fillRect(x,y,w,h); return; }
        int iw=wood.getWidth(), ih=wood.getHeight();
        int[] sx={0,80,iw-80,iw}, sy={0,34,ih-14,ih};
        int[] dx={x,x+70,x+w-70,x+w}, dy={y,y+34,y+h-14,y+h};
        for (int row=0;row<3;row++) {
            for (int col=0;col<3;col++) {
                g.drawImage(wood,dx[col],dy[row],dx[col+1],dy[row+1],
                        sx[col],sy[row],sx[col+1],sy[row+1],null);
            }
        }
    }

    void button(Graphics2D g, String s, int x, int y, int w, int h, boolean active, boolean hover) {
        Key key=active?Key.SEED_CHOOSER_BUTTON:Key.CHOOSER_DISABLED;
        if (!assets.drawStretch(key,g,x,y,w,h)) {
            g.setColor(active?new Color(130,64,27):INK);g.fillRect(x,y,w,h);
        }
        if (hover) {
            Graphics2D glow=(Graphics2D)g.create();
            glow.setComposite(java.awt.AlphaComposite.SrcOver.derive(.32f));
            assets.drawStretch(Key.CHOOSER_GLOW,glow,x,y,w,h);
            glow.dispose();
        }
        fit(g,s,x+w/2,y+h/2+7,18,hover?GOLD:active?WHITE:MUTED,w-12);
    }

    void coin(Graphics2D g,int x,int y,int size) {
        if (coin != null) { g.drawImage(coin,x-size/2,y-size/2,size,size,null); }
        else { text(g,"金",x,y+6,16,GOLD); }
    }

    void gem(Graphics2D g,int x,int y,int size) {
        if (diamond != null) { g.drawImage(diamond,x-size/2,y-size*3/8,size,size*3/4,null); }
        else { text(g,"◆",x,y+6,20,BLUE); }
    }

    void seed(Graphics2D g, Crop crop, boolean selected, boolean hover, boolean owned) {
        if (window != null) { g.drawImage(window,0,0,102,100,null); }
        else { g.setColor(new Color(84,83,93)); g.fillRect(3,4,96,94); }
        if (selected || hover) { g.drawImage(highlight,0,0,102,100,null); }
        if (!owned) { g.setComposite(java.awt.AlphaComposite.SrcOver.derive(.55f)); }
        produce(g,crop,51,32,48);
        g.setComposite(java.awt.AlphaComposite.SrcOver);
        fit(g,crop.label,51,82,16,selected?GREEN:hover?GOLD:CREAM,82);
        if (!owned) {
            coin(g,28,48,18);
            text(g,""+crop.cost,54,55,15,GOLD);
        } else if (selected) { text(g,"✓",24,24,19,GREEN); }
    }

    /** 使用加载页原有 6 × 3 帧表，按生长进度选帧，所有帧共用盆口锚点。 */
    private void shoot(Graphics2D g, int index, int x, int ground, int height) {
        if (sprout == null) { return; }
        int u=index%6*120+48, v=index/6*104+40;
        int half=Math.max(1,height/2);
        g.drawImage(sprout,x-half,ground-height,x+half,ground,u,v,u+38,v+38,null);
    }

    void produce(Graphics2D g, Crop crop, int x, int y, int size) {
        switch (crop) {
            case DAISY -> shoot(g,17,x,y+size/2,size);
            case BELL -> g.drawImage(flower,x-size/2,y-size/2,size,size,null);
            case CABBAGE -> assets.draw(Key.CABBAGE_BALL,g,x-size/2,y-size/2,size,size,0);
            case MELON -> assets.draw(Key.MELON_BALL,g,x-size/2,y-size/2,size,size,0);
            case CORN -> assets.draw(Key.COB_BALL,g,x-size*5/8,y-size/2,size*5/4,size,0);
            case ICE_MELON -> assets.draw(Key.WINTER_BALL,g,x-size/2,y-size/2,size,size,0);
        }
    }

    void pot(Graphics2D g, int x, int floor, int width) {
        if (pot == null) { return; }
        int h=width*74/100;
        g.drawImage(shadow,x-width*3/5,floor-width/8,width*6/5,width/4,null);
        g.drawImage(bottom,x-width*2/5,floor-width/5,width*4/5,width/4,null);
        g.drawImage(pot,x-width/2,floor-h,width,width*52/68,null);
    }

    void plot(Graphics2D g, Garden.Plot current, int x, int floor, boolean hover) {
        int size=hover?115:109;
        pot(g,x,floor,size);
        if (current.empty()) { return; }
        int soil=floor-size*45/100;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        if (!current.ripe()) {
            int progress=6+current.growth()*5/current.crop().steps;
            shoot(g,progress,x,soil,53+current.growth()*27/current.crop().steps);
        } else if (current.crop()==Crop.DAISY) {
            shoot(g,17,x,soil,79);
        } else if (current.crop()==Crop.BELL) {
            shoot(g,10,x,soil,76);
            produce(g,current.crop(),x-4,soil-51,56);
        } else {
            int height = current.crop()==Crop.CORN ? 22 : 29;
            int diameter = current.crop()==Crop.CABBAGE ? 63 : 81;
            produce(g,current.crop(),x,soil-height,diameter);
        }
        if (current.growth()>0) {
            int w = current.ripe() ? 57 : 32;
            g.drawImage(leaves,x-w/2,soil-w/3,w,w*40/67,null);
        }
    }

    void water(Graphics2D g, int x,int y,int size) {
        if (water == null) { return; }
        g.drawImage(water,x-size/2,y-size/2,x+size/2,y+size/2,11,12,30,29,null);
    }
}

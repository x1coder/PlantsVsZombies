package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import pvz.model.BucketheadZombie;
import pvz.model.ConeheadZombie;
import pvz.model.FlagZombie;
import pvz.model.GameConfig;
import pvz.model.Zombie;
import pvz.model.VisualEffect;

/** 泳池使用自己的视口。模型仍用同一套格子坐标，角色保持原比例。 */
final class PoolArt {
    static final int FIELD_LEFT = 112, FIELD_TOP = 111;
    static final double FIELD_SCALE = 1.09;
    static final int SWIM_DEPTH = pvz.model.ActorGeometry.SWIM_DEPTH;
    private static final int DUCK_WIDTH = 144, DUCK_HEIGHT = 146;
    private final BufferedImage backdrop;
    private final Sprite walk = atlas("duck-walk.png",160), swim = atlas("duck-swim.png",320), eat = atlas("duck-eat.png",160);
    private final Sprite death = atlas("duck-waterdeath.png",64);
    private final BufferedImage pad = load("lily-idle.png"), cleanerIdle = load("cleaner-idle.png"), cleanerWater = load("cleaner-water.png");
    private final GameAssets assets;

    PoolArt(GameAssets assets) {
        this.assets = assets;
        BufferedImage yard = assets.image(GameAssets.Key.POOL_BACKGROUND);
        BufferedImage water = assets.image(GameAssets.Key.POOL_WATER);
        if (yard == null || water == null) { backdrop = null; return; }
        backdrop = new BufferedImage(yard.getWidth(), yard.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = backdrop.createGraphics();
        g.drawImage(yard, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(water, 249, 275, 978, 443, 8, 6, water.getWidth()-7, water.getHeight(), null);
        g.dispose();
    }

    private static BufferedImage load(String file) {
        if (Boolean.getBoolean("pvz.assets.disabled")) { return null; }
        var source = PoolArt.class.getResource("/graphics/Pool/" + file);
        if (source == null) { return null; }
        try { return ImageIO.read(source); }
        catch (IOException ex) { return null; }
    }

    private static Sprite atlas(String file,int frames) {
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        var source=PoolArt.class.getResource("/graphics/Pool/"+file);
        if(source==null){return null;}
        try{return Sprite.loadAtlas(source,frames,8,DUCK_WIDTH,DUCK_HEIGHT);}
        catch(IOException ex){return null;}
    }

    boolean hasBackground() { return backdrop != null; }
    boolean hasSwimmers() { return walk != null && swim != null && eat != null; }

    boolean background(Graphics2D g, int width, int height, int pan) {
        if (backdrop == null) { return false; }
        int left = 162 - (int)Math.round(pan * 910.0 / GamePanel.WIDTH);
        int right = left + 910;
        int top = bank(0) * height / GamePanel.HEIGHT;
        int nearBank = bank(2) * height / GamePanel.HEIGHT;
        int farBank = bank(4) * height / GamePanel.HEIGHT;
        int end = bank(6) * height / GamePanel.HEIGHT;
        // 草地起点、两侧池岸和末排边缘都对齐到同一套格子。
        g.drawImage(backdrop, 0, 0, width, top, left, 0, right, 85, null);
        g.drawImage(backdrop, 0, top, width, nearBank, left, 85, right, 263, null);
        g.drawImage(backdrop, 0, nearBank, width, farBank, left, 263, right, 448, null);
        g.drawImage(backdrop, 0, farBank, width, end, left, 448, right, 600, null);
        g.setPaint(new GradientPaint(0,end,new Color(55,65,40),0,height,new Color(29,42,28)));
        g.fillRect(0,end,width,height-end);
        return true;
    }

    static int bank(int row) {
        return FIELD_TOP + (int)Math.round(row * GameConfig.CELL_HEIGHT * FIELD_SCALE);
    }

    void lily(Graphics2D g, int x, int plantY, double time) {
        int surface = plantY + 35;
        if (pad != null) {
            int frame=(int)(time*12)%12, sx=frame%6*112, sy=frame/6*112;
            // 原叶片的有效像素中心是(40,43)，把接触点压在水面透视的中心。
            BufferedImage image=Boolean.TRUE.equals(g.getRenderingHint(SpriteBlitter.IMITATED))?SpriteBlitter.washed(pad):pad;
            // 原图集等比显示，保持(40,43)连接点在同一水面位置，不把叶片压扁。
            g.drawImage(image,x-37,surface-40,x+66,surface+63,sx,sy,sx+112,sy+112,null);
            return;
        }
        if (assets.draw(GameAssets.Key.LILY_PAD, g, x-36, surface-21, 72, 43, time)) { return; }
        g.setColor(new Color(46,112,49)); g.fillOval(x-35,surface-12,70,25);
        g.setColor(new Color(100,184,66)); g.fillArc(x-33,surface-17,66,27,26,314);
    }

    boolean duck(Graphics2D g, Zombie zombie, int baseline, boolean inWater) {
        double depth = zombie.getWaterDepth(inWater);
        boolean entering = inWater && depth < 1;
        boolean eating = zombie.isEating() && inWater && !entering;
        Sprite sheet = eating ? eat : inWater && !entering ? swim : walk;
        if (sheet == null) { return false; }
        int frames=sheet==swim?32:16;
        double phase = sheet==swim?zombie.getSwimPhase():zombie.getAnimationPhase();
        int frame = (int)((phase - Math.floor(phase))*frames);
        int state = zombie.isArmLost() ? 1 : 0;
        if (zombie instanceof ConeheadZombie cone && cone.hasCone()) { state = 2 + cone.getConeStage(); }
        else if (zombie instanceof BucketheadZombie bucket && bucket.getBucketStage() < 3) { state = 5 + bucket.getBucketStage(); }
        else if (zombie instanceof FlagZombie) { state = zombie.isArmLost() ? 9 : 8; }
        int x = (int)Math.round(zombie.getX())-95, y = baseline-DUCK_HEIGHT+(int)Math.round(SWIM_DEPTH*depth);
        int height = sheet==walk && depth>0 ? Math.min(DUCK_HEIGHT, baseline+4-y) : DUCK_HEIGHT;
        duckFrame(g,sheet,state*frames+frame,x,y,height);
        if (entering) {
            double age = zombie.getWaterEntryAge()/.4;
            int rx = x+89, ry = baseline+1, radius = 14+(int)(age*22);
            g.setColor(new Color(223,251,255,(int)(160*(1-age))));
            g.drawOval(rx-radius, ry-4, radius*2, 9);
            g.drawOval(rx-radius/2, ry-3, radius, 6);
            for (int i=0; i<3; i++) {
                int dx = (i-1)*(9+(int)(13*age)), dy=(int)(Math.sin(age*Math.PI)*(12+i*5));
                g.fillOval(rx+dx,ry-dy-3,3,4);
            }
        }
        return true;
    }

    boolean duckDeath(Graphics2D g, VisualEffect effect, int x, int baseline) {
        if(death==null){return false;}
        int state=(effect.wasFlag()?2:0)+(effect.wasArmLost()?1:0);
        int frame=Math.min(15,(int)(effect.getAge()*13));
        int height=DUCK_HEIGHT-SWIM_DEPTH+7;
        duckFrame(g,death,state*16+frame,x-95,baseline-DUCK_HEIGHT+SWIM_DEPTH,height);
        return true;
    }

    private static void duckFrame(Graphics2D g, Sprite sheet, int index, int x, int y, int height) {
        if(height==DUCK_HEIGHT){sheet.drawIndexAt(g,index,x,y);return;}
        Graphics2D clipped=(Graphics2D)g.create();
        clipped.clipRect(x,y,DUCK_WIDTH,height);sheet.drawIndexAt(clipped,index,x,y);clipped.dispose();
    }

    void cleaner(Graphics2D g, int x, int y, boolean moving, double time) {
        BufferedImage sheet = moving ? cleanerWater : cleanerIdle;
        if (sheet != null) {
            propFrame(g, sheet, moving ? (int)(time*18)%12 : 0, moving ? 6 : 1, x-31, y-34, .78);
            return;
        }
        g.setColor(new Color(40,97,132));g.fillRoundRect(x-26,y+21,54,20,12,12);
        g.setColor(new Color(232,248,249));g.fillRoundRect(x-11,y+14,28,13,7,7);
    }

    private static void propFrame(Graphics2D g, BufferedImage sheet, int frame, int columns, int x, int y, double scale) {
        int source = 112, size = (int)Math.round(source*scale);
        int sx=frame%columns*source, sy=frame/columns*source;
        g.drawImage(sheet,x,y,x+size,y+size,sx,sy,sx+source,sy+source,null);
    }
}

package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import pvz.model.DoomShroom;
import pvz.model.PlantPlacement;

/** 毁灭菇的膨胀、紫色蘑菇云和弹坑使用独立素材。 */
final class DoomShroomArt {
    private DoomShroomArt() { }

    static void plant(GameAssets assets, Graphics2D g, int x, int y, double time, double fuse, boolean asleep) {
        boolean swelling = !asleep && fuse > 0;
        GameAssets.Key key = asleep ? GameAssets.Key.DOOM_SLEEP
                : swelling ? GameAssets.Key.DOOM_FUSE : GameAssets.Key.DOOM_SHROOM;
        if (swelling ? assets.drawPhase(key, g, x-51, y-55, 102, 91, fuse / DoomShroom.FUSE_SECONDS)
                : assets.draw(key, g, x-51, y-55, 102, 91, time)) { return; }
        int cap = 37 + (int)(fuse * 15);
        g.setColor(new Color(121, 83, 153));
        g.fillRoundRect(x-17, y-3, 34, 38, 15, 15);
        g.setColor(new Color(45, 35, 64));
        g.fillOval(x-cap, y-43, cap*2, 57);
        g.setColor(new Color(200, 57, 144));
        if (asleep) {
            g.drawLine(x-17,y-13,x-9,y-13);
            g.drawLine(x+9,y-13,x+17,y-13);
        } else {
            g.fillOval(x-18,y-19,9,11);
            g.fillOval(x+9,y-19,9,11);
        }
    }

    static void cloud(GameAssets assets, Graphics2D graphics, int x, int y, double age) {
        Graphics2D g = (Graphics2D) graphics.create();
        float opacity = (float)Math.max(0, Math.min(1, (1.35-age)/.42));
        g.setComposite(AlphaComposite.SrcOver.derive(opacity));
        int frame = Math.min(9, (int)(age * 11));
        if (!assets.drawRegion(GameAssets.Key.DOOM_CLOUD, g, x-142, y-292, 284, 324, frame*283, 0, 283, 324)) {
            int spread = Math.min(125, 45 + (int)(age*120));
            g.setColor(new Color(131, 60, 168, 180));
            g.fillOval(x-38,y-206,76,233);
            g.setColor(new Color(67, 32, 89, 220));
            g.fillOval(x-spread,y-236,spread*2,130);
            g.setColor(new Color(169, 105, 184, 210));
            g.fillOval(x-spread/2,y-253,spread,100);
        }
        g.dispose();
    }

    static void crater(GameAssets assets, Graphics2D graphics, int row, int col, double remaining,
                       double time, boolean night, boolean pool, boolean water) {
        Graphics2D g = (Graphics2D)graphics.create();
        boolean fading = remaining < 90;
        GameAssets.Key key = water ? (night ? GameAssets.Key.CRATER_WATER_NIGHT : GameAssets.Key.CRATER_WATER_DAY)
                : (fading ? GameAssets.Key.CRATER_FADING : GameAssets.Key.CRATER_GROUND);
        // 原图每张有两帧。陆地按昼夜选择帧，水面按弹坑阶段选择帧。
        int frame = (water ? fading : night) ? 1 : 0;
        int celWidth = water ? 85 : 90;
        int celHeight = water ? 53 : 61;
        double offsetY = 40 + (water ? 2 * Math.sin(Math.PI * (row + col * .25 + time)) : 0);
        double x = PlantPlacement.projectX(pool,col,-8);
        double y = PlantPlacement.projectRowY(pool,row,offsetY);
        double width = PlantPlacement.projectX(pool,col,celWidth-8) - x;
        double height = PlantPlacement.projectRowY(pool,row,offsetY + celHeight) - y;
        g.translate(x,y);
        g.scale(width/celWidth,height/celHeight);
        g.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1, remaining/.25)));
        if (!assets.drawRegion(key,g,0,0,celWidth,celHeight,frame*celWidth,0,celWidth,celHeight)) {
            g.setColor(water ? new Color(58,109,124,130) : night ? new Color(68,63,52) : new Color(123,90,51));
            g.fillOval(4,8,celWidth-8,celHeight-13);
            g.setColor(water ? new Color(16,49,72,140) : new Color(50,37,28));
            g.fillOval(11,13,celWidth-22,celHeight-(fading ? 31 : 25));
        }
        g.dispose();
    }
}

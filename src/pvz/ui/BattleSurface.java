package pvz.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import pvz.model.GameModel;
import pvz.model.GargantuarZombie;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** 大窗口下先画战场，再整体放大。前景文字、提示和鼠标仍按窗口分辨率绘制。 */
final class BattleSurface {
    private final int width;
    private final int height;
    private BufferedImage image;
    private boolean buffered;
    private boolean logicalBuffer;

    BattleSurface(int width,int height){
        this.width=width;
        this.height=height;
    }
    boolean isBuffered(){return buffered;}
    boolean usesLogicalBuffer(){return logicalBuffer;}

    /** 包括四种巨人的活体、开场候场及死亡特效；所有地图使用同一个选择规则。 */
    static boolean needsOpaqueCompositing(GameModel game){
        for(var zombie:game.getZombies()){if(zombie instanceof GargantuarZombie){return true;}}
        if(game.isIntroPhase()){for(var zombie:game.getPreviewZombies()){if(zombie instanceof GargantuarZombie){return true;}}}
        for(var effect:game.getEffects()){if("garg".equals(effect.getMonsterKind())){return true;}}
        return false;
    }
    Graphics2D begin(Graphics2D screen){return begin(screen,false);}
    Graphics2D begin(Graphics2D screen,boolean opaqueCompositing){
        var transform=screen.getTransform();
        double sx = transform.getScaleX(), sy = transform.getScaleY();
        logicalBuffer = Math.max(sx, sy) >= 1.25;
        buffered = opaqueCompositing || logicalBuffer;
        Graphics2D field;
        if(buffered){
            // 小窗口按设备像素合成。大型角色出入画面时，背景与阵地不会来回切换采样精度。
            int w = logicalBuffer ? width : Math.max(1, (int) Math.round(width * sx));
            int h = logicalBuffer ? height : Math.max(1, (int) Math.round(height * sy));
            if (image == null || image.getWidth() != w || image.getHeight() != h) {
                image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            }
            field=image.createGraphics();
            field.setRenderingHints(screen.getRenderingHints());
            if (!logicalBuffer) { field.scale(sx, sy); }
            // 每帧重画完整不透明底图，动作帧的矩形空白不直接参与窗口透明纹理合成。
            if(opaqueCompositing){field.setColor(Color.BLACK);field.fillRect(0,0,width,height);}
        }else{
            field=(Graphics2D)screen.create();
        }
        field.clipRect(0,0,width,height);
        return field;
    }

    void finish(Graphics2D screen,Graphics2D field){
        field.dispose();
        if(buffered){
            screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            screen.drawImage(image,0,0,width,height,null);
            screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
    }
}

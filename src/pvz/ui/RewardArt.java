package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import pvz.model.PotatoMine;
import pvz.model.Zombie;

/** 完整原版地雷动作与撑杆待机，固定画布和脚底，部件不会各自漂移。 */
final class RewardArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    RewardArt() {
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        for(String name:new String[]{"mine-buried","mine-rise","mine-armed","mine-flash","pole-idle"}) {
            var url=RewardArt.class.getResource("/graphics/Reward/"+name+".png");if(url==null){continue;}
            try {sprites.put(name,Sprite.loadAtlas(url,name.equals("mine-buried")?1:48,8,name.equals("pole-idle")?348:96,name.equals("pole-idle")?218:96));}
            catch(java.io.IOException error){System.err.println("原版领奖/待机素材不可用："+name);}
        }
    }
    int stateCount(){return sprites.size();}
    boolean drawMine(Graphics2D g,PotatoMine mine,int x,int y) {
        String name=mine.getRiseProgress()==0?"mine-buried":!mine.isArmed()?"mine-rise":mine.isLampLit()?"mine-flash":"mine-armed";
        Sprite sprite=sprites.get(name);if(sprite==null){return false;}
        double phase=name.equals("mine-rise")?Math.min(.999999,mine.getRiseProgress()):mine.isArmed()?(mine.getAnimationTime()/1.15)%1:0;
        g.drawImage(SpriteBlitter.plantColor(g,sprite.canvasPhase(phase)),x-48,y+36-88,null);return true;
    }
    boolean drawPoleIdle(Graphics2D graphics,Zombie zombie,double baseline,double time,int index) {
        Sprite sprite=sprites.get("pole-idle");if(sprite==null){return false;}
        BufferedImage frame=sprite.canvasPhase((time+index*.37)/2.1);
        var pose=new java.awt.geom.AffineTransform();pose.translate(zombie.getX()-236*.92,baseline-170*.92);pose.scale(.92,.92);
        SpriteBlitter.draw(graphics,frame,pose);return true;
    }
}

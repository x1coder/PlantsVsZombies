package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;
/** 铁桶与身体共用原版骨骼，破损换完整帧，脱落才单独画桶。 */
final class BucketArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    BucketArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        for(String name:new String[]{"bucket0-walk","bucket1-walk","bucket2-walk","bucket0-eat","bucket1-eat","bucket2-eat","bucket-idle","bucket-drop-walk","bucket-drop-eat"}){
            var url=getClass().getResource("/graphics/Zombies/Bucket/"+name+".png");if(url==null){continue;}
            try{Sprite s=Sprite.loadAtlas(url,name.endsWith("walk")?64:48,8,166,160);if(name.startsWith("bucket-drop")){s.preparePieces();}sprites.put(name,s);}catch(java.io.IOException error){System.err.println("铁桶动作无法加载："+name);}
        }
    }
    boolean draw(Graphics2D graphics,BucketheadZombie zombie,double baseline,double time,boolean idle){
        Sprite sprite=sprites.get(idle?"bucket-idle":"bucket"+zombie.getBucketStage()+(zombie.isEating()?"-eat":"-walk"));if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(zombie.getX()-107*.92,baseline-155*.92);g.scale(.92,.92);
        sprite.drawPhase(g,idle?time/2.2:zombie.getAnimationPhase(),zombie.isChilled());g.dispose();return true;
    }
    void drop(Graphics2D graphics,VisualEffect effect,double baseline){
        Sprite s=sprites.get(effect.wasEating()?"bucket-drop-eat":"bucket-drop-walk");if(s==null){return;}
        Sprite.Piece p=s.piecePhase(effect.getPosePhase());double t=Math.max(0,effect.getAge()-.08);
        double px=effect.getX()+(p.centerX()-107)*.92-30*t;
        double py=Math.min(baseline-10,baseline+(p.centerY()-155)*.92-65*t+180*t*t);
        Graphics2D g=(Graphics2D)graphics.create();g.translate(px,py);g.rotate(Math.min(1,t)*2);g.scale(.92,.92);g.drawImage(p.image(),-p.image().getWidth()/2,-p.image().getHeight()/2,null);g.dispose();
    }
}

package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;

/** 身体、握门的两只手和门共用原版骨骼，受损时替换整帧。 */
final class ScreenDoorArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    ScreenDoorArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        for(String name:new String[]{"door0-walk","door1-walk","door2-walk","door0-eat","door1-eat","door2-eat","door-idle","door-drop-walk","door-drop-eat"}){
            var url=getClass().getResource("/graphics/Zombies/ScreenDoor/"+name+".png");if(url==null){continue;}
            try{Sprite s=Sprite.loadAtlas(url,name.endsWith("walk")?64:48,8,166,160);if(name.startsWith("door-drop")){s.preparePieces();}sprites.put(name,s);}
            catch(java.io.IOException error){System.err.println("铁门动作无法加载："+name);}
        }
    }
    boolean draw(Graphics2D graphics,ScreenDoorZombie zombie,double baseline,double time,boolean idle){
        Sprite sprite=sprites.get(idle?"door-idle":"door"+zombie.getDoorStage()+(zombie.isEating()?"-eat":"-walk"));if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(zombie.getX()-107*.92,baseline-155*.92);g.scale(.92,.92);
        sprite.drawPhase(g,idle?time/2.2:zombie.getAnimationPhase(),!idle && zombie.isChilled());g.dispose();return true;
    }
    void drop(Graphics2D graphics,VisualEffect effect,double baseline){
        Sprite sprite=sprites.get(effect.wasEating()?"door-drop-eat":"door-drop-walk");if(sprite==null){return;}
        Sprite.Piece piece=sprite.piecePhase(effect.getPosePhase());double t=effect.getAge();
        double x=effect.getX()+(piece.centerX()-107)*.92-24*t;
        double y=Math.min(baseline-7,baseline+(piece.centerY()-155)*.92-35*t+150*t*t);
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);g.rotate(Math.min(1,t)*-1.4);g.scale(.92,.92);
        g.drawImage(piece.image(),-piece.image().getWidth()/2,-piece.image().getHeight()/2,null);g.dispose();
    }
}

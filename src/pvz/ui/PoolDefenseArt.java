package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;

/** 高坚果和海豚使用自己的原骨骼图集；水中不套普通僵尸的救生圈。 */
final class PoolDefenseArt {
    private record Sheet(Sprite sprite,int x,int y) { }
    private final Map<String,Sheet> states=new HashMap<>();
    private BufferedImage arm,hand;
    PoolDefenseArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/PoolDefense/pool-defense.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                var url=getClass().getResource("/graphics/PoolDefense/"+name+".png");if(url==null){continue;}
                states.put(name,new Sheet(Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY"))));
            }
            arm=javax.imageio.ImageIO.read(getClass().getResource("/graphics/PoolDefense/dolphin-arm.png"));
            hand=javax.imageio.ImageIO.read(getClass().getResource("/graphics/PoolDefense/dolphin-hand.png"));
        }catch(java.io.IOException|RuntimeException error){System.err.println("泳池防御素材不可用："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    void tallNut(Graphics2D g,int x,int y,double time,int damage){
        if(paint(g,"tallnut-"+damage,x,y+35,time/2,false)){return;}
        g.setColor(new Color(184,127,66));g.fillRoundRect(x-25,y-69,50,104,24,24);
        g.setColor(new Color(221,169,99));g.fillRoundRect(x-21,y-66,42,97,21,21);
        g.setColor(new Color(47,37,22));g.fillOval(x-12,y-41,6,9);g.fillOval(x+6,y-41,6,9);g.drawArc(x-10,y-23,22,12,10,160);
        if(damage>0){g.setStroke(new BasicStroke(2));g.drawPolyline(new int[]{x+18,x+4,x+13,x-5},new int[]{y+12,y+3,y-6,y-14},4);}
        if(damage>1){g.drawPolyline(new int[]{x-20,x-8,x-16,x-1},new int[]{y-38,y-30,y-20,y-10},4);}
    }
    static int surfaceShift(DolphinRiderZombie zombie){
        return ActorGeometry.dolphinSurfaceShift(zombie);
    }
    boolean zombie(Graphics2D g,Zombie zombie,double baseline,double time,boolean idle){
        if(!(zombie instanceof DolphinRiderZombie dolphin)){return false;}
        String action=idle?"idle":dolphin.getPoseAction();double phase=idle?time/2:dolphin.getPosePhase();
        int shift=idle?0:surfaceShift(dolphin);
        Graphics2D body=(Graphics2D)g.create();
        // 水面只裁去潜在水下的像素，不能把整个人压扁。
        if(!idle && dolphin.getDolphinState()==DolphinRiderZombie.State.SWIMMING){body.clip(new Rectangle((int)dolphin.getX()-170,(int)baseline-280,340,263));}
        boolean painted=paint(body,"dolphin-"+action+"-"+(dolphin.isArmLost()?1:0),dolphin.getX(),baseline+shift,phase,dolphin.isChilled());
        if(!painted){fallback(body,dolphin.getX(),baseline+shift,dolphin.hasDolphin());}
        body.dispose();return true;
    }
    boolean effect(Graphics2D g,VisualEffect effect,double x,double baseline,boolean death){
        if(!"dolphin".equals(effect.getMonsterKind())){return false;}
        if(effect.getKind()==VisualEffect.Kind.CHARRED){return false;}
        if(death && !"swim".equals(effect.getMonsterAction()) && !"eat".equals(effect.getMonsterAction()) && !"walk".equals(effect.getMonsterAction())){return true;}
        Graphics2D body=(Graphics2D)g.create();double shift=effect.getMonsterAltitude();
        if(!"walk".equals(effect.getMonsterAction())){body.clip(new Rectangle((int)x-170,(int)baseline-280,340,263));}
        boolean painted=paint(body,"dolphin-"+(death?"death":effect.getMonsterAction())+"-"+effect.getMonsterDamage(),x,baseline+shift,death?Math.min(.999999,effect.getProgress()):effect.getPosePhase(),false);
        if(!painted){fallback(body,x,baseline+shift,false);}body.dispose();return true;
    }
    boolean arm(Graphics2D g,VisualEffect effect,double baseline){
        if(!"dolphin".equals(effect.getMonsterKind())){return false;}
        double t=effect.getAge();Graphics2D part=(Graphics2D)g.create();part.translate(effect.getX()-18-15*t,baseline-59+110*t*t);part.rotate(-1-t*3);part.scale(.76,.76);
        if(arm!=null){part.drawImage(arm,-4,-3,null);if(hand!=null){part.drawImage(hand,-5,arm.getHeight()-9,null);}}else{part.setColor(new Color(128,156,105));part.fillRoundRect(0,0,12,33,7,7);}part.dispose();return true;
    }
    private static void fallback(Graphics2D g,double x,double baseline,boolean dolphin){
        int cx=(int)x,cy=(int)baseline;g.setColor(new Color(117,152,102));g.fillOval(cx-16,cy-87,32,37);g.setColor(new Color(163,92,48));g.fillRoundRect(cx-15,cy-51,30,42,12,12);g.setColor(new Color(56,63,90));g.fillRect(cx-15,cy-12,12,24);g.fillRect(cx+3,cy-12,12,24);
        if(dolphin){g.setColor(new Color(117,159,166));g.fillOval(cx-56,cy-8,100,24);g.fillPolygon(new int[]{cx-43,cx-25,cx-22},new int[]{cy-1,cy-26,cy},3);g.fillPolygon(new int[]{cx+34,cx+54,cx+47},new int[]{cy+5,cy-8,cy+17},3);g.setColor(Color.BLACK);g.fillOval(cx-44,cy,4,4);}
    }
    private boolean paint(Graphics2D graphics,String name,double x,double y,double phase,boolean chilled){
        Sheet sheet=states.get(name);if(sheet==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-sheet.x(),y-sheet.y());sheet.sprite().drawPhase(g,phase,chilled);g.dispose();return true;
    }
}

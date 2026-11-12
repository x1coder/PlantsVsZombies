package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;

/** 紫卡植物使用离线采样的原骨骼，普通游戏只读取完整PNG帧。 */
final class UpgradeArt {
    private final Map<String,Sprite> states=new HashMap<>();
    UpgradeArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/Purple/purple.properties")){
            if(in==null){return;}Properties data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){
                if(!key.endsWith(".frames") || !(key.startsWith("winter-") || key.startsWith("cob-"))){continue;}String name=key.substring(0,key.length()-7);
                states.put(name,Sprite.loadAtlas(getClass().getResource("/graphics/Purple/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))));
            }
        }catch(java.io.IOException error){System.err.println("紫卡植物图集不可用："+error.getMessage());}
    }
    boolean winter(Graphics2D graphics,int x,int y,double idle,double action){return paint(graphics,"winter-"+(action<0?"idle":"shooting"),x,y,action<0?idle/2.4:Math.min(.999999,action/PultPlant.ACTION_SECONDS));}
    boolean cannon(Graphics2D graphics,CobCannon cannon,int x,int y){
        String state=switch(cannon.getCannonState()){case ARMING->"unarmed_idle";case LOADING->"charge";case READY->"idle";case FIRING->"shooting";};
        double phase=switch(cannon.getCannonState()){case ARMING,READY->cannon.getAnimationTime()/1.6;case LOADING->Math.min(.999999,cannon.getActionAge()/CobCannon.CHARGE_SECONDS);case FIRING->Math.min(.999999,cannon.getActionAge()/CobCannon.FIRE_SECONDS);};
        return paint(graphics,"cob-"+state,x,y,phase);
    }
    boolean cannonPreview(Graphics2D g,int x,int y,double time){return paint(g,"cob-idle",x,y,time/1.6);}
    private boolean paint(Graphics2D graphics,String name,int x,int y,double phase){
        Sprite sprite=states.get(name);if(sprite==null){return false;}boolean cob=name.startsWith("cob-");Graphics2D g=(Graphics2D)graphics.create();
        g.translate(x+(cob?GameConfig.CELL_WIDTH*.5:0)-(cob?140:110),y+35-(cob?335:165));
        sprite.drawPhase(g,phase,false);
        g.dispose();return true;
    }
}

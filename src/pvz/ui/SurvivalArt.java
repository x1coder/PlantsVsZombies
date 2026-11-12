package pvz.ui;
import java.awt.*;
import java.util.*;
import pvz.model.*;
/** 新投手、冰车使用离线生成的完整原骨骼图集；游戏中不解析骨骼文件。 */
final class SurvivalArt {
    private final Map<String,Sprite> states=new HashMap<>();
    SurvivalArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/Actors10/survival10.properties")){
            if(input==null){return;}Properties data=new Properties();data.load(input);
            for(String key:data.stringPropertyNames()){if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                var url=getClass().getResource("/graphics/Actors10/"+name+".png");states.put(name,Sprite.loadAtlas(url,Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))));
            }
        }catch(java.io.IOException error){System.err.println("投手/冰车图集不可用："+error.getMessage());}
    }
    int stateCount(){return states.size();}
    boolean pult(Graphics2D graphics,PlantType type,int x,int y,double time,double action,boolean butter){
        boolean corn=type==PlantType.KERNEL_PULT;String name=(corn?"corn":"melon")+(action<0?"-idle":"-shooting")+(corn && butter && action>=0?"-butter":"");
        Sprite sprite=states.get(name);if(sprite==null){return false;}double scale=ActorGeometry.pultScale(type);
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-110*scale,y+35-165*scale);g.scale(scale,scale);
        sprite.drawPhase(g,action<0?time/2.4:Math.min(.99999,action/PultPlant.ACTION_SECONDS),false);g.dispose();return true;
    }
    boolean car(Graphics2D graphics,Zomboni car,double baseline,double time,boolean idle){
        return carPose(graphics,car.getX(),baseline,car.getDamageStage(),idle?time/5:car.getDriveTime()/1.5);
    }
    private boolean carPose(Graphics2D graphics,double x,double baseline,int stage,double phase){
        Sprite sprite=states.get("zamboni-drive"+stage);if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();double scale=.9;g.translate(x-150*scale,baseline-185*scale);g.scale(scale,scale);sprite.drawPhase(g,phase,false);g.dispose();return true;
    }
}

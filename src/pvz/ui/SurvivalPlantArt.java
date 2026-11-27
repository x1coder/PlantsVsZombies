package pvz.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import pvz.model.*;

/** 三种生存植物共用原骨骼，根部固定，两个头部独立吐射并跟随身体摇摆。 */
final class SurvivalPlantArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    SurvivalPlantArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        for(String key:new String[]{"scaredy-idle","scaredy-sleep","scaredy-scared","scaredy-scaredidle","scaredy-grow","scaredy-shooting","plantern-idle","plantern-glow","split-body-idle","split-front-idle","split-front-shooting","split-rear-idle","split-rear-shooting","split-rear-burst"}){
            var url=getClass().getResource("/graphics/SurvivalPlants/"+key+".png");if(url!=null){try{sprites.put(key,Sprite.loadAtlas(url,64,8,180,220));}catch(java.io.IOException e){System.err.println("生存植物动作不可用："+key);}}
        }
    }
    boolean plant(Graphics2D g,Plant plant,int x,int y){
        if(plant instanceof ScaredyShroom scared){String action=scared.getPoseAction();double age=action.equals("shooting")?scared.getActionAge():scared.getStateAge();boolean once=action.equals("shooting") || action.equals("scared") || action.equals("grow");
            return draw(g,"scaredy-"+action,x,y,once?Math.min(.999999,age/SurvivalPlantGeometry.seconds("scaredy-"+action,1)):plant.getAnimationTime()/SurvivalPlantGeometry.seconds("scaredy-"+action,1));}
        if(plant instanceof SplitPea split){return split(g,x,y,plant.getAnimationTime(),split.getFrontAge(),split.getRearAge(),split.isRearBurst());}
        if(plant instanceof Plantern){glow(g,x,y,plant.getAnimationTime());return preview(g,plant.getType(),x,y,plant.getAnimationTime());}return false;
    }
    boolean preview(Graphics2D g,PlantType type,int x,int y,double time){if(type==PlantType.SPLIT_PEA){return split(g,x,y,time,-1,-1,false);}String key=type==PlantType.SCAREDY_SHROOM?"scaredy-idle":type==PlantType.PLANTERN?"plantern-idle":null;return key!=null && draw(g,key,x,y,time/SurvivalPlantGeometry.seconds(key,1.5));}
    private boolean split(Graphics2D g,int x,int y,double time,double frontAge,double rearAge,boolean burst){
        if(!draw(g,"split-body-idle",x,y,time/SurvivalPlantGeometry.seconds("split-body-idle",1.5))){return false;}
        for(int h=0;h<2;h++){double age=h==0?frontAge:rearAge;String key="split-"+(h==0?"front":"rear")+(age<0?"-idle":h==1 && burst?"-burst":"-shooting");
            Graphics2D head=(Graphics2D)g.create();head.translate(x-40,y+35-76);head.transform(new AffineTransform(SurvivalPlantGeometry.attachment(time)));head.translate(40,76-35);
            draw(head,key,0,0,age<0?time/SurvivalPlantGeometry.seconds(key,1.5):Math.min(.999999,age/SurvivalPlantGeometry.seconds(key,1)));head.dispose();}return true;
    }
    private boolean draw(Graphics2D graphics,String key,int x,int y,double phase){Sprite sprite=sprites.get(key);if(sprite==null){return false;}Graphics2D g=(Graphics2D)graphics.create();g.translate(x-90,y+35-175);sprite.drawPhase(g,phase,false);g.dispose();return true;}
    private void glow(Graphics2D g,int x,int y,double time){draw(g,"plantern-glow",x,y,time/SurvivalPlantGeometry.seconds("plantern-glow",6));}
}

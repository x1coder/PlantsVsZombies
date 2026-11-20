package pvz.ui;

import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import pvz.model.*;

/** 原版水生植物动作；抓取部件分前后两层包住目标，水线与植物原点始终固定。 */
final class AquaticPlantArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    private final Properties motion=new Properties();
    AquaticPlantArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/AquaticPlants/motion.properties")){
            if(input!=null){motion.load(input);}
            for(String key:new String[]{"kelp-idle","kelp-grab-back","kelp-grab-front","sea-idle","sea-shooting","sea-sleep","splash-splash"}){
                var url=getClass().getResource("/graphics/AquaticPlants/"+key+".png");
                if(url!=null){sprites.put(key,Sprite.loadAtlas(url,64,8,180,180));}
            }
        }catch(java.io.IOException error){System.err.println("原版水生植物动作无法读取，将使用已有素材。");}
    }
    boolean plant(Graphics2D g,Plant plant,int x,int y){
        if(plant instanceof SeaShroom sea){return draw(g,sea.isAsleep()?"sea-sleep":sea.getActionAge()>=0?"sea-shooting":"sea-idle",x,y+35,
                sea.getActionAge()>=0?Math.min(.999999,sea.getActionAge()/SeaShroom.ACTION_SECONDS):sea.getAnimationTime()/seconds(sea.isAsleep()?"sea-sleep":"sea-idle"));}
        if(plant instanceof TangleKelp kelp){
            // 原版本体保持水面待机直到消耗，抓取藤蔓作为目标的前后附件另画。
            return draw(g,"kelp-idle",x,y+35,kelp.getAnimationTime()/seconds("kelp-idle"));
        }return false;
    }
    boolean preview(Graphics2D g,PlantType type,int x,int y,double time){
        if(type!=PlantType.SEA_SHROOM && type!=PlantType.TANGLE_KELP){return false;}
        String key=type==PlantType.SEA_SHROOM?"sea-idle":"kelp-idle";return draw(g,key,x,y+35,time/seconds(key));
    }
    void grab(Graphics2D graphics,Zombie zombie,int baseline,boolean front){
        TangleKelp kelp=zombie.getKelp();if(kelp==null || !zombie.isEntangled()){return;}
        String key=front?"kelp-grab-front":"kelp-grab-back";
        Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(SpriteBlitter.IMITATED,kelp.isImitated()?PlantType.TANGLE_KELP:Boolean.FALSE);
        int dx=zombie instanceof SnorkelZombie?-30:zombie instanceof DolphinRiderZombie dolphin && dolphin.hasDolphin()?-7:0;
        int dy=zombie instanceof SnorkelZombie?40:zombie instanceof DolphinRiderZombie dolphin && dolphin.hasDolphin()?22:0;
        draw(g,key,(int)zombie.getX()+dx,baseline+dy,Math.min(.999999,kelp.getGrabAge()/seconds(key)));g.dispose();
    }
    void splash(Graphics2D g,int x,int y,double age){draw(g,"splash-splash",x,y,Math.min(.999999,age/seconds("splash-splash")));}
    private double seconds(String key){return Double.parseDouble(motion.getProperty(key+".seconds","1.8"));}
    private boolean draw(Graphics2D graphics,String key,int x,int rootY,double phase){
        Sprite sprite=sprites.get(key);if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-90,rootY-150);sprite.drawPhase(g,phase,false);g.dispose();return true;
    }
}

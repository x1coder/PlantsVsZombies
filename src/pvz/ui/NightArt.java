package pvz.ui;

import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import pvz.model.*;

/** 新角色只选骨骼动作和帧，成长、护甲与阳光数值由模型管理。 */
final class NightArt {
    private record Sheet(Sprite sprite,int x,int y) { }
    private final Map<String,Sheet> sheets=new HashMap<>();
    NightArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/Night/night.properties")){
            if(in==null){return;}Properties p=new Properties();p.load(in);
            for(String key:p.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                sheets.put(name,new Sheet(Sprite.loadAtlas(getClass().getResource("/graphics/Night/"+name+".png"),Integer.parseInt(p.getProperty(key)),8,Integer.parseInt(p.getProperty(name+".width")),Integer.parseInt(p.getProperty(name+".height"))),Integer.parseInt(p.getProperty(name+".anchorX")),Integer.parseInt(p.getProperty(name+".anchorY"))));
            }
        }catch(java.io.IOException error){System.err.println("夜间角色素材不可用："+error.getMessage());}
        try(var in=getClass().getResourceAsStream("/graphics/TallNutZombie/tall-zombie.properties")){
            if(in!=null){Properties p=new Properties();p.load(in);for(String key:p.stringPropertyNames()){
                if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);
                sheets.put(name,new Sheet(Sprite.loadAtlas(getClass().getResource("/graphics/TallNutZombie/"+name+".png"),Integer.parseInt(p.getProperty(key)),8,Integer.parseInt(p.getProperty(name+".width")),Integer.parseInt(p.getProperty(name+".height"))),Integer.parseInt(p.getProperty(name+".anchorX")),Integer.parseInt(p.getProperty(name+".anchorY"))));
            }}
        }catch(java.io.IOException|RuntimeException error){System.err.println("高坚果僵尸素材不可用，将使用回退绘图。");}
    }
    boolean mushroom(Graphics2D g,SunShroom plant,int x,int y){
        String action=plant.isGrowing()?"grow":plant.isMature()?plant.isAsleep()?"bigsleep":"bigidle":plant.isAsleep()?"sleep":"idle";
        return paint(g,"shroom-"+action,x,y+35,plant.isGrowing()?plant.getGrowthProgress():plant.getAnimationTime()/1.8,false,1);
    }
    boolean mushroomPreview(Graphics2D g,int x,int y,double time){return paint(g,"shroom-bigidle",x,y+35,time/1.8,false,1);}
    boolean zombie(Graphics2D g,Zombie zombie,double baseline,double time,boolean idle){
        if(!(zombie instanceof WallNutZombie nut) || nut.getArmor()<=0){return false;}
        return paint(g,(nut instanceof TallNutZombie?"tallnut":"nut")+nut.getNutStage()+(idle?"-idle":zombie.isEating()?"-eat":"-walk"),zombie.getX(),baseline,idle?time/2:zombie.getAnimationPhase(),zombie.isChilled(),1);
    }
    boolean shellDrop(Graphics2D graphics,VisualEffect effect,double baseline){
        boolean tall=effect.getPlantType()==PlantType.TALL_NUT;
        String name=(tall?"tallnut":"nut")+"-drop-"+(effect.wasEating()?"eat":"walk");
        if(!sheets.containsKey(name)){return false;}
        double age=effect.getAge(), x=effect.getX();
        double fall=Math.min(tall?65:79,-26*age+145*age*age);
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(26*age,fall);
        g.rotate(age*2.15,x-19,baseline-(tall?86:76));
        paint(g,name,x,baseline,effect.getPosePhase(),false,1);
        g.dispose();
        return true;
    }
    private boolean paint(Graphics2D graphics,String name,double x,double baseline,double phase,boolean chilled,double scale){
        Sheet sheet=sheets.get(name);if(sheet==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x,baseline);g.scale(scale,scale);g.translate(-sheet.x,-sheet.y);sheet.sprite.drawPhase(g,phase,chilled);g.dispose();return true;
    }
}

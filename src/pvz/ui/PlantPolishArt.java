package pvz.ui;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.HashMap;
import java.util.Map;
import pvz.model.PlantType;
import pvz.model.ThreepeaterGeometry;

/** 原樱桃膨胀、三线射手身体和三个独立头部；运行时只取帧，不解析或重新合成像素。 */
final class PlantPolishArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    PlantPolishArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        load("cherry-idle",160);load("cherry-explode",160);
        load("three-0-idle",180);
        for(int h=1;h<=3;h++){load("three-"+h+"-idle",180);load("three-"+h+"-shooting",180);}
    }
    private void load(String key,int height){
        var url=getClass().getResource("/graphics/PlantPolish/"+key+".png");if(url==null){return;}
        try{sprites.put(key,Sprite.loadAtlas(url,64,8,160,height));}
        catch(java.io.IOException error){System.err.println("植物原动作不可用："+key);}
    }
    boolean draw(Graphics2D g,PlantType type,int x,int y,double time,double age){
        if(type==PlantType.CHERRY_BOMB){
            Sprite sprite=sprites.get(age<0?"cherry-idle":"cherry-explode");if(sprite==null){return false;}
            Graphics2D plant=(Graphics2D)g.create();plant.translate(x-80,y+35-140);
            sprite.drawPhase(plant,age<0?time/2%1:Math.min(.999,age/pvz.model.CherryBomb.FUSE_SECONDS),false);plant.dispose();return true;
        }
        if(type!=PlantType.THREEPEATER || sprites.size()<9){return false;}
        double phase=time/ThreepeaterGeometry.IDLE_SECONDS%1;
        Graphics2D body=(Graphics2D)g.create();body.translate(x-80,y+35-165);
        sprites.get("three-0-idle").drawPhase(body,phase,false);body.dispose();
        // 原素材叠放顺序：下方头、上方头，最后是中间头；每个嘴都有自己的吐射轨迹。
        for(int h:new int[]{1,3,2}){
            Graphics2D head=(Graphics2D)g.create();head.translate(x-40,y+35-76);
            head.transform(new AffineTransform(ThreepeaterGeometry.attachment(h,time)));head.translate(40-80,76-165);
            sprites.get("three-"+h+(age<0?"-idle":"-shooting")).drawPhase(head,
                    age<0?phase:Math.min(.999,age/ThreepeaterGeometry.SHOOT_SECONDS),false);head.dispose();
        }
        return true;
    }
}

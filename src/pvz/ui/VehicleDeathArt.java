package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import pvz.model.*;

/** 扎胎先播放原wheelie/bounce并冒烟，280个原版计时后再爆散，死亡位置固定。 */
final class VehicleDeathArt {
    private record Pose(Sprite sprite,int x,int y,double seconds){ }
    private final Map<String,Pose> poses=new HashMap<>();
    private final CatapultExplosionArt catapult=new CatapultExplosionArt();
    private BufferedImage smoke;
    VehicleDeathArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var in=getClass().getResourceAsStream("/graphics/VehicleDeaths/vehicles.properties")){
            if(in==null){return;}var data=new Properties();data.load(in);
            for(String key:data.stringPropertyNames()){if(!key.endsWith(".frames")){continue;}String name=key.substring(0,key.length()-7);poses.put(name,new Pose(Sprite.loadAtlas(getClass().getResource("/graphics/VehicleDeaths/"+name+".png"),Integer.parseInt(data.getProperty(key)),8,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height"))),Integer.parseInt(data.getProperty(name+".anchorX")),Integer.parseInt(data.getProperty(name+".anchorY")),Double.parseDouble(data.getProperty(name+".duration"))));}
            try(var image=getClass().getResourceAsStream("/graphics/VehicleDeaths/smoke.png")){if(image!=null){smoke=javax.imageio.ImageIO.read(image);}}
        }catch(java.io.IOException|RuntimeException e){System.err.println("车辆爆胎动作不可用");}
    }
    void draw(GameAssets assets,Graphics2D g,VisualEffect effect,double baseline){
        String kind=effect.getMonsterKind();boolean isCatapult="catapult".equals(kind);double age=effect.getAge(),x=effect.getX();
        if(effect.wasTirePopped() && age<VehicleGeometry.TIRE_DELAY){
            String key=isCatapult?"catapult-bounce":effect.wasTireFlipped()?"zamboni-wheelie2":"zamboni-wheelie1";Pose pose=poses.get(key);
            if(pose!=null){Graphics2D body=(Graphics2D)g.create();body.translate(x-pose.x,baseline-pose.y);pose.sprite.drawPhase(body,Math.min(.999999,age/pose.seconds),false);body.dispose();}
            if(smoke!=null && !effect.wasTireFlipped()){for(int i=0;i<7;i++){double t=(age+i*.17)%1.1;int frame=Math.min(2,(int)(t*3));Graphics2D puff=(Graphics2D)g.create();puff.setComposite(AlphaComposite.SrcOver.derive((float)(.5*(1-t/1.1))));int size=(int)(27+35*t);puff.drawImage(smoke,(int)x+8-size/2,(int)(baseline-68-t*47)-size/2,(int)x+8+size/2,(int)(baseline-68-t*47)+size/2,frame*smoke.getWidth()/3,0,(frame+1)*smoke.getWidth()/3,smoke.getHeight(),null);puff.dispose();}}
            return;
        }
        if(isCatapult){catapult.draw(g,effect,x,baseline);}else{VehicleExplosionArt.draw(assets,g,effect,baseline);}
    }
}

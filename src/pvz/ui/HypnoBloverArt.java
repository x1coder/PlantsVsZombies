package pvz.ui;

import java.awt.Graphics2D;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import pvz.model.PlantType;

/** 原版部件和动作离线合成为图集，游戏运行时只取帧；动作切换不改变根部坐标。 */
final class HypnoBloverArt {
    private final Map<String,Sprite> sprites=new HashMap<>();
    private final Properties timing=new Properties();
    HypnoBloverArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/HypnoBlover/motion.properties")){
            if(input!=null){timing.load(input);}
            for(String key:new String[]{"hypno-idle","hypno-sleep","blover-idle","blover-blow","blover-loop"}){
                var url=getClass().getResource("/graphics/HypnoBlover/"+key+".png");
                if(url!=null){sprites.put(key,Sprite.loadAtlas(url,64,8,144,160));}
            }
        }catch(IOException error){System.err.println("魅惑菇和三叶草原版动作无法读取，将使用已有素材。");}
    }
    boolean draw(Graphics2D graphics,PlantType type,int x,int y,double time,boolean asleep,boolean inPlay){
        String key;double phase;
        if(type==PlantType.HYPNO_SHROOM){
            key=asleep?"hypno-sleep":"hypno-idle";phase=time/seconds(key);
        }else if(type==PlantType.BLOVER){
            // 选卡/图鉴是待机；种下后先完整播放起吹，之后才循环吹风，不能重播蓄气。
            if(!inPlay){key="blover-idle";phase=time/seconds(key);}
            else if(time<seconds("blover-blow")){key="blover-blow";phase=Math.min(.999999,time/seconds(key));}
            else{key="blover-loop";phase=(time-seconds("blover-blow"))/seconds(key);}
        }else{return false;}
        Sprite sprite=sprites.get(key);if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();g.translate(x-72,y+35-140);
        sprite.drawPhase(g,phase,false);g.dispose();return true;
    }
    private double seconds(String key){return Double.parseDouble(timing.getProperty(key+".seconds","1.6"));}
}

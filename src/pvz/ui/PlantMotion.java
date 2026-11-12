package pvz.ui;
import java.awt.image.BufferedImage;
import java.util.*;

/** 只读取离线补好的现有植物帧，运行时不做补帧或分析图片。 */
final class PlantMotion {
    private final EnumMap<GameAssets.Key,Sprite> sprites=new EnumMap<>(GameAssets.Key.class);
    private final EnumMap<GameAssets.Key,Double> periods=new EnumMap<>(GameAssets.Key.class);
    PlantMotion(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        try(var input=getClass().getResourceAsStream("/graphics/Plants/SmoothMotion/motion.properties")){
            if(input==null){return;}Properties data=new Properties();data.load(input);
            for(GameAssets.Key key:GameAssets.Key.values()){
                String name=key.name();if(!data.containsKey(name+".frames")){continue;}
                sprites.put(key,Sprite.loadAtlas(getClass().getResource("/graphics/Plants/SmoothMotion/"+name+".png"),Integer.parseInt(data.getProperty(name+".frames")),12,Integer.parseInt(data.getProperty(name+".width")),Integer.parseInt(data.getProperty(name+".height")),false));periods.put(key,Double.parseDouble(data.getProperty(name+".seconds")));
            }
        }catch(java.io.IOException error){sprites.clear();System.err.println("植物平滑帧不可用，将沿用原素材："+error.getMessage());}
    }
    BufferedImage frame(GameAssets.Key key,double time){Sprite sprite=sprites.get(key);return sprite==null?null:sprite.canvasPhase(time/periods.get(key));}
    java.util.List<BufferedImage> frames(GameAssets.Key key){Sprite sprite=sprites.get(key);return sprite==null?java.util.List.of():sprite.preparationFrames();}
    int count(){return sprites.size();}
}

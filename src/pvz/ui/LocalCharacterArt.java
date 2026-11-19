package pvz.ui;

import java.awt.Graphics2D;
import java.awt.AlphaComposite;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import pvz.model.PlantType;
import pvz.model.Plant;
import pvz.model.Spikeweed;
import pvz.model.TwinSunflower;
import pvz.model.SnorkelZombie;
import pvz.persistence.GameSaveStore;

/** 从玩家指定的目录读取现成动画与头像，坐标仍由游戏模型决定。 */
final class LocalCharacterArt {
    private static final String SNORKEL="Zombies/SnorkelZombie/";
    private static final double DIVER_SCALE=.85;
    private static final Map<GameAssets.Key,String> CARDS=Map.ofEntries(
            Map.entry(GameAssets.Key.CARD,"card_peashooter.png"),
            Map.entry(GameAssets.Key.SUNFLOWER_CARD,"card_sunflower.png"),
            Map.entry(GameAssets.Key.CHERRY_CARD,"card_cherrybomb.png"),
            Map.entry(GameAssets.Key.POTATO_CARD,"card_potatomine.png"),
            Map.entry(GameAssets.Key.WALL_CARD,"card_wallnut.png"),
            Map.entry(GameAssets.Key.SNOW_CARD,"card_snowpea.png"),
            Map.entry(GameAssets.Key.CHOMPER_CARD,"card_chomper.png"),
            Map.entry(GameAssets.Key.REPEATER_CARD,"card_repeaterpea.png"),
            Map.entry(GameAssets.Key.PUFF_CARD,"card_puffshroom.png"),
            Map.entry(GameAssets.Key.SHROOM_CARD,"card_sunshroom.png"),
            Map.entry(GameAssets.Key.ICE_SHROOM_CARD,"card_iceshroom.png"),
            Map.entry(GameAssets.Key.JALAPENO_CARD,"card_jalapeno.png"),
            Map.entry(GameAssets.Key.SQUASH_CARD,"card_squash.png"),
            Map.entry(GameAssets.Key.SPIKEWEED_CARD,"card_spikeweed.png"));
    private static final Map<GameAssets.Key,String> PORTRAITS=Map.ofEntries(
            plant(GameAssets.Key.PEASHOOTER,"Peashooter"),plant(GameAssets.Key.SUNFLOWER,"SunFlower"),
            plant(GameAssets.Key.CHERRY,"CherryBomb"),plant(GameAssets.Key.POTATO,"PotatoMine"),
            plant(GameAssets.Key.WALL_NUT,"WallNut"),plant(GameAssets.Key.TALL_NUT,"TallNut"),
            plant(GameAssets.Key.SNOW_PEA,"SnowPea"),plant(GameAssets.Key.CHOMPER,"Chomper"),
            plant(GameAssets.Key.REPEATER,"Repeater"),plant(GameAssets.Key.GATLING,"GatlingPea"),
            plant(GameAssets.Key.TORCHWOOD,"Torchwood"),plant(GameAssets.Key.LILY_PAD,"LilyPad"),
            plant(GameAssets.Key.PUMPKIN,"PumpkinHead"),plant(GameAssets.Key.SQUASH,"Squash"),
            plant(GameAssets.Key.PUFF_SHROOM,"PuffShroom"),plant(GameAssets.Key.SUN_SHROOM,"SunShroom"),
            plant(GameAssets.Key.FUME_SHROOM,"FumeShroom"),plant(GameAssets.Key.GLOOM_SHROOM,"GloomShroom"),
            plant(GameAssets.Key.COFFEE_BEAN,"CoffeeBean"),plant(GameAssets.Key.GRAVE_BUSTER,"GraveBuster"),
            plant(GameAssets.Key.ICE_SHROOM,"IceShroom"),plant(GameAssets.Key.DOOM_SHROOM,"DoomShroom"),
            plant(GameAssets.Key.JALAPENO,"Jalapeno"),plant(GameAssets.Key.ROOF_POT,"FlowerPot"),
            plant(GameAssets.Key.GARLIC,"Garlic"),plant(GameAssets.Key.SPIKEWEED,"Spikeweed"),
            plant(GameAssets.Key.TWIN_SUNFLOWER,"TwinSunflower"),
            zombie(GameAssets.Key.ZOMBIE_WALK,"Zombie"),zombie(GameAssets.Key.CONE_WALK,"ConeheadZombie"),
            zombie(GameAssets.Key.BUCKET1,"BucketheadZombie"),zombie(GameAssets.Key.FLAG_WALK,"FlagZombie"),
            zombie(GameAssets.Key.POLE_RUN,"PoleVaultingZombie"),zombie(GameAssets.Key.DOOR1,"ScreenDoorZombie"),
            zombie(GameAssets.Key.FOOTBALL_HELMET,"FootballZombie"),zombie(GameAssets.Key.PAPER_ICON,"NewspaperZombie"),
            zombie(GameAssets.Key.DANCER,"DancingZombie"),zombie(GameAssets.Key.BACKUP,"BackupDancer"),
            zombie(GameAssets.Key.JACK,"JackinTheBoxZombie"),zombie(GameAssets.Key.IMP,"Imp"),
            zombie(GameAssets.Key.ZAMBONI,"Zomboni"),zombie(GameAssets.Key.DOLPHIN,"DolphinRiderZombie"),
            zombie(GameAssets.Key.SNORKEL,"SnorkelZombie"));

    private final Path root=readRoot();
    private final Map<String,Sprite> sprites=new HashMap<>();
    private final Map<BufferedImage,BufferedImage> twinGlowFrames=new java.util.IdentityHashMap<>();

    LocalCharacterArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        PORTRAITS.values().forEach(this::load);
        CARDS.values().forEach(file->load("Cards/"+file));
        for(String source:new String[]{
                "Plants/Garlic/Garlic.gif","Plants/Garlic/Garlic_body2.gif","Plants/Garlic/Garlic_body3.gif",
                "Plants/Spikeweed/Spikeweed.gif","Plants/TwinSunflower/TwinSunflower1.gif",
                "Plants/TwinSunflower/TwinSunflower.gif"}){
            load(source);
        }
        for(String action:new String[]{"1.gif","Walk1.gif","Walk2.gif","Attack.gif","Jump.gif","Risk.gif","Sink.gif","Die.gif"}){
            load(SNORKEL+action);
        }
    }

    private static Map.Entry<GameAssets.Key,String> plant(GameAssets.Key key,String folder){
        return Map.entry(key,"Plants/"+folder+"/0.gif");
    }

    private static Map.Entry<GameAssets.Key,String> zombie(GameAssets.Key key,String folder){
        return Map.entry(key,"Zombies/"+folder+"/0.gif");
    }

    private static Path readRoot(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return null;}
        try{
            String directory=System.getProperty("pvz.graphics.dir","").strip();
            Path config=Path.of("save","graphics-folder.txt");
            if(!Files.isRegularFile(config)){config=GameSaveStore.defaultDirectory().resolve("graphics-folder.txt");}
            if(directory.isEmpty() && Files.isRegularFile(config)){
                directory=Files.readString(config).strip();
            }
            if(directory.isEmpty()){return null;}
            Path path=Path.of(directory);
            return Files.isDirectory(path)?path:null;
        }catch(IOException | InvalidPathException error){
            System.err.println("本机角色素材目录配置无法读取，将使用项目内素材。");
            return null;
        }
    }

    Sprite load(String relative){
        if(Boolean.getBoolean("pvz.assets.disabled") || relative==null){return null;}
        return sprites.computeIfAbsent(relative,this::readSprite);
    }

    Sprite card(GameAssets.Key key){
        String filename=CARDS.get(key);
        return filename==null?null:sprites.get("Cards/"+filename);
    }

    BufferedImage card(PlantType type){
        Sprite sprite=card(GamePanel.cardKey(type));
        return sprite==null?null:sprite.canvasAt(0,false);
    }

    BufferedImage plantPortrait(PlantType type){
        return portrait(GamePanel.pictureKey(type));
    }

    private Sprite readSprite(String relative){
        try{
            Path path=root==null?null:root.resolve(relative);
            var source=path!=null && Files.isRegularFile(path)?path.toUri().toURL():
                    LocalCharacterArt.class.getResource("/graphics/ProvidedCharacters/"+relative);
            return source==null?null:Sprite.load(source);
        }
        catch(IOException | RuntimeException error){
            System.err.println("本机素材无法加载："+relative);
            return null;
        }
    }

    BufferedImage portrait(GameAssets.Key key){
        Sprite sprite=sprites.get(PORTRAITS.get(key));
        return sprite==null?null:sprite.frameAt(0);
    }

    boolean plant(Graphics2D g,Plant plant,int x,int y){
        double condition=plant instanceof TwinSunflower twin?twin.getGlow():plant.getHealth()/plant.getMaxHealth();
        double attackAge=plant instanceof Spikeweed spikes?spikes.getActionAge():-1;
        return plant(g,plant.getType(),x,y,plant.getAnimationTime(),condition,attackAge);
    }

    boolean plant(Graphics2D g,PlantType type,int x,int y,double time,double condition){
        return plant(g,type,x,y,time,condition,-1);
    }

    private boolean plant(Graphics2D g,PlantType type,int x,int y,double time,double condition,double attackAge){
        String path=switch(type){
            case GARLIC -> condition<1.0/3?"Plants/Garlic/Garlic_body3.gif":
                    condition<2.0/3?"Plants/Garlic/Garlic_body2.gif":"Plants/Garlic/Garlic.gif";
            case SPIKEWEED -> attackAge>=0?"Plants/Spikeweed/Spikeweed.gif":"Plants/Spikeweed/0.gif";
            case TWIN_SUNFLOWER -> "Plants/TwinSunflower/TwinSunflower1.gif";
            default -> null;
        };
        if(path==null){return false;}
        Sprite sprite=sprites.get(path);
        if(sprite==null){return false;}
        double frameTime=type==PlantType.SPIKEWEED?Math.max(0,attackAge)*sprite.cycleSeconds():time;
        // 受损状态保留原画布的脚底、中心；不能分别裁边、缩放而使植物跳动。
        BufferedImage frame=SpriteBlitter.plantColor(g,sprite.canvasAt(frameTime,type==PlantType.SPIKEWEED));
        int height=switch(type){
            case SPIKEWEED -> 35;
            case GARLIC -> 61;
            default -> 79;
        };
        double scale=Math.min(83.0/frame.getWidth(),height/(double)frame.getHeight());
        int w=(int)Math.round(frame.getWidth()*scale),h=(int)Math.round(frame.getHeight()*scale);
        int left=x-w/2,top=y+35-h;
        g.drawImage(frame,left,top,w,h,null);
        if(type==PlantType.TWIN_SUNFLOWER && condition>0){drawTwinGlow(g,time,condition,frame,left,top,w,h);}
        return true;
    }

    private void drawTwinGlow(Graphics2D g,double time,double glow,BufferedImage base,int x,int y,int w,int h){
        Sprite both=sprites.get("Plants/TwinSunflower/TwinSunflower.gif");
        if(both==null){return;}
        BufferedImage atlas=both.canvasAt(time,false);
        if(atlas.getWidth()!=base.getWidth() || atlas.getHeight()!=base.getHeight()*2){return;}
        BufferedImage light=twinGlowFrames.computeIfAbsent(atlas,
                layer->layer.getSubimage(0,base.getHeight(),base.getWidth(),base.getHeight()));
        Graphics2D overlay=(Graphics2D)g.create();
        overlay.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,glow)));
        overlay.drawImage(light,x,y,w,h,null);
        overlay.dispose();
    }

    boolean snorkel(Graphics2D g,SnorkelZombie zombie,int baseline,boolean swimming,boolean preview){
        double entry=zombie.getWaterEntryAge()/.4;
        double phase;
        String action;
        if(preview){action="1.gif";phase=0;}
        else if(!swimming){action="Walk1.gif";phase=zombie.getAnimationPhase();}
        else if(entry<1){action="Jump.gif";phase=entry;}
        else if(zombie.isEating()){action="Attack.gif";phase=zombie.getAnimationPhase();}
        else if(zombie.getSurfaceProgress()>0){
            action=zombie.isRisingToBite()?"Risk.gif":"Sink.gif";
            phase=zombie.isRisingToBite()?zombie.getSurfaceProgress():1-zombie.getSurfaceProgress();
            phase=Math.min(.999,phase);
        }else{action="Walk2.gif";phase=zombie.getSwimPhase();}
        double anchorY=preview || !swimming?185:185+16*Math.min(1,entry);
        return diverFrame(g,action,phase,zombie.getX(),baseline,anchorY,zombie.isChilled());
    }

    boolean snorkelDeath(Graphics2D g,int x,int baseline,double progress){
        return diverFrame(g,"Die.gif",Math.min(.999,progress),x,baseline,201,false);
    }

    private boolean diverFrame(Graphics2D graphics,String action,double phase,double x,int baseline,double anchorY,boolean chilled){
        Sprite sprite=sprites.get(SNORKEL+action);
        if(sprite==null){return false;}
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(x,baseline);g.scale(DIVER_SCALE,DIVER_SCALE);g.translate(-74,-anchorY);
        SpriteBlitter.draw(g,sprite.canvasPhase(phase),chilled);
        g.dispose();
        return true;
    }
}

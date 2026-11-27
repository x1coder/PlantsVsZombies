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
            Map.entry(GameAssets.Key.SCAREDY_CARD,"card_scaredyshroom.png"),Map.entry(GameAssets.Key.PLANTERN_CARD,"card_plantern.png"),Map.entry(GameAssets.Key.SPLIT_CARD,"card_splitpea.png"),
            Map.entry(GameAssets.Key.CARD,"card_peashooter.png"),
            Map.entry(GameAssets.Key.SUNFLOWER_CARD,"card_sunflower.png"),
            Map.entry(GameAssets.Key.CHERRY_CARD,"card_cherrybomb.png"),
            Map.entry(GameAssets.Key.POTATO_CARD,"card_potatomine.png"),
            Map.entry(GameAssets.Key.WALL_CARD,"card_wallnut.png"),
            Map.entry(GameAssets.Key.SNOW_CARD,"card_snowpea.png"),
            Map.entry(GameAssets.Key.CHOMPER_CARD,"card_chomper.png"),
            Map.entry(GameAssets.Key.REPEATER_CARD,"card_repeaterpea.png"),
            Map.entry(GameAssets.Key.THREEPEATER,"card_threepeashooter.png"),
            Map.entry(GameAssets.Key.HYPNO_CARD,"card_hypnoshroom.png"),
            Map.entry(GameAssets.Key.PUFF_CARD,"card_puffshroom.png"),
            Map.entry(GameAssets.Key.SHROOM_CARD,"card_sunshroom.png"),
            Map.entry(GameAssets.Key.ICE_SHROOM_CARD,"card_iceshroom.png"),
            Map.entry(GameAssets.Key.JALAPENO_CARD,"card_jalapeno.png"),
            Map.entry(GameAssets.Key.SQUASH_CARD,"card_squash.png"),
            Map.entry(GameAssets.Key.SPIKEWEED_CARD,"card_spikeweed.png"));
    private static final Map<GameAssets.Key,String> PORTRAITS=Map.ofEntries(
            plant(GameAssets.Key.SCAREDY_SHROOM,"ScaredyShroom"),plant(GameAssets.Key.PLANTERN,"Plantern"),plant(GameAssets.Key.SPLIT_PEA,"SplitPea"),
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
            plant(GameAssets.Key.SPIKEROCK,"Spikerock"),plant(GameAssets.Key.CACTUS,"Cactus"),
            plant(GameAssets.Key.THREEPEATER,"Threepeater"),plant(GameAssets.Key.STARFRUIT,"Starfruit"),
            plant(GameAssets.Key.HYPNO,"HypnoShroom"),plant(GameAssets.Key.BLOVER,"Blover"),
            plant(GameAssets.Key.TANGLE_KELP,"TangleKlep"),plant(GameAssets.Key.SEA_SHROOM,"SeaShroom"),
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
    private final Map<String,Sprite> cactusRig=new HashMap<>();
    private final Map<String,Sprite> rockRig=new HashMap<>();
    private final PlantPolishArt polished=new PlantPolishArt();
    private final HypnoBloverArt hypnoBlover=new HypnoBloverArt();
    final AquaticPlantArt aquatic=new AquaticPlantArt();
    private final SurvivalPlantArt survivalPlants=new SurvivalPlantArt();
    private final Map<BufferedImage,BufferedImage> twinGlowFrames=new java.util.IdentityHashMap<>();

    LocalCharacterArt(){
        if(Boolean.getBoolean("pvz.assets.disabled")){return;}
        for(int stage=0;stage<3;stage++){for(String action:new String[]{"idle","attack"}){
            String key=stage+"-"+action;var url=getClass().getResource("/graphics/GroundTraps/"+key+".png");
            if(url!=null){try{rockRig.put(key,Sprite.loadAtlas(url,32,8,120,100));}catch(IOException error){System.err.println("地刺王动作无法读取："+key);}}
        }}
        for(String action:new String[]{"idle","shooting","rise","idlehigh","shootinghigh","lower"}){
            var url=getClass().getResource("/graphics/Cactus/"+action+".png");
            if(url!=null){try{cactusRig.put(action,Sprite.loadAtlas(url,48,8,160,220));}catch(IOException error){System.err.println("仙人掌动作无法读取："+action);}}
        }
        PORTRAITS.values().forEach(this::load);
        CARDS.values().forEach(file->load("Cards/"+file));
        for(String source:new String[]{
                "Plants/Garlic/Garlic.gif","Plants/Garlic/Garlic_body2.gif","Plants/Garlic/Garlic_body3.gif",
                "Plants/Spikeweed/Spikeweed.gif","Plants/TwinSunflower/TwinSunflower1.gif",
                "Plants/TwinSunflower/TwinSunflower.gif"}){
            load(source);
        }
        for(String source:new String[]{"Plants/Spikerock/Spikerock.gif","Plants/Spikerock/2.gif",
                "Plants/Spikerock/3.gif","Plants/Cactus/Cactus.gif"}){load(source);}
        for(String action:new String[]{"1.gif","Walk1.gif","Walk2.gif","Attack.gif","Jump.gif","Risk.gif","Sink.gif","Die.gif"}){
            load(SNORKEL+action);
        }
        load("Plants/Threepeater/Threepeater.gif");load("Plants/Starfruit/Starfruit.gif");
        load("Plants/HypnoShroom/HypnoShroom.gif");load("Plants/HypnoShroom/HypnoShroomSleep.gif");load("Plants/Blover/Blover.gif");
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
        if(survivalPlants.plant(g,plant,x,y)){return true;}
        if(aquatic.plant(g,plant,x,y)){return true;}
        if(plant instanceof pvz.model.HypnoShroom){return newPlant(g,plant.getType(),x,y,plant.getAnimationTime(),plant.isAsleep(),true);}
        if(plant instanceof pvz.model.Blover blover){return newPlant(g,plant.getType(),x,y,blover.getAge(),false,true);}
        double poseAge=plant instanceof pvz.model.CherryBomb cherry?cherry.getAge():
                plant instanceof pvz.model.Threepeater triple?triple.getActionAge():-1;
        if(polished.draw(g,plant.getType(),x,y,plant.getAnimationTime(),poseAge)){return true;}
        if(plant instanceof pvz.model.Spikerock rock && !rockRig.isEmpty()){
            double age=rock.getActionAge();Sprite sprite=rockRig.get(rock.getDamageStage()+"-"+(age>=0?"attack":"idle"));
            if(sprite!=null){Graphics2D body=(Graphics2D)g.create();body.translate(x-60,y+35-90);sprite.drawPhase(body,age>=0?Math.min(.999,age):plant.getAnimationTime()/1.5,false);body.dispose();return true;}
        }
        if(plant instanceof pvz.model.Cactus cactus){return cactus(g,cactus,x,y);}
        double condition=plant instanceof TwinSunflower twin?twin.getGlow():plant.getHealth()/plant.getMaxHealth();
        double attackAge=plant instanceof Spikeweed spikes?spikes.getActionAge():
                plant instanceof pvz.model.Threepeater triple?triple.getActionAge():
                plant instanceof pvz.model.Starfruit star?star.getActionAge():-1;
        return plant(g,plant.getType(),x,y,plant.getAnimationTime(),condition,attackAge);
    }

    boolean plant(Graphics2D g,PlantType type,int x,int y,double time,double condition){
        if(survivalPlants.preview(g,type,x,y,time)){return true;}
        if(aquatic.preview(g,type,x,y,time)){return true;}
        if(type==PlantType.HYPNO_SHROOM || type==PlantType.BLOVER){return newPlant(g,type,x,y,time,false,false);}
        if(polished.draw(g,type,x,y,time,-1)){return true;}
        return plant(g,type,x,y,time,condition,-1);
    }

    private boolean plant(Graphics2D g,PlantType type,int x,int y,double time,double condition,double attackAge){
        String path=switch(type){
            case GARLIC -> condition<1.0/3?"Plants/Garlic/Garlic_body3.gif":
                    condition<2.0/3?"Plants/Garlic/Garlic_body2.gif":"Plants/Garlic/Garlic.gif";
            case SPIKEWEED -> "Plants/Spikeweed/Spikeweed.gif";
            case SPIKEROCK -> condition<=1.0/3?"Plants/Spikerock/3.gif":condition<=2.0/3?"Plants/Spikerock/2.gif":
                    attackAge>=0?"Plants/Spikerock/Spikerock.gif":"Plants/Spikerock/0.gif";
            case CACTUS -> "Plants/Cactus/Cactus.gif";
            case THREEPEATER -> "Plants/Threepeater/Threepeater.gif";
            case STARFRUIT -> "Plants/Starfruit/Starfruit.gif";
            case TWIN_SUNFLOWER -> "Plants/TwinSunflower/TwinSunflower1.gif";
            default -> null;
        };
        if(path==null){return false;}
        Sprite sprite=sprites.get(path);
        if(sprite==null){return false;}
        boolean spikes=type==PlantType.SPIKEWEED || type==PlantType.SPIKEROCK;
        double frameTime=spikes && attackAge>=0?attackAge*sprite.cycleSeconds():time;
        // 受损状态保留原画布的脚底、中心；不能分别裁边、缩放而使植物跳动。
        BufferedImage frame=SpriteBlitter.plantColor(g,sprite.canvasAt(frameTime,spikes && attackAge>=0));
        int height=switch(type){
            case SPIKEWEED -> 35;
            case SPIKEROCK -> 43;
            case CACTUS -> 78;
            case THREEPEATER -> 79;
            case STARFRUIT -> 58;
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

    private boolean newPlant(Graphics2D g,PlantType type,int x,int y,double time,boolean asleep,boolean inPlay){
        if(hypnoBlover.draw(g,type,x,y,time,asleep,inPlay)){return true;}
        String key=type==PlantType.HYPNO_SHROOM?"Plants/HypnoShroom/"+(asleep?"HypnoShroomSleep.gif":"HypnoShroom.gif"):"Plants/Blover/Blover.gif";
        Sprite sprite=sprites.get(key);if(sprite==null){return false;}
        BufferedImage frame=SpriteBlitter.plantColor(g,sprite.canvasAt(time,false));
        double scale=Math.min(79.0/frame.getWidth(),(type==PlantType.HYPNO_SHROOM?62.0:76.0)/frame.getHeight());
        int w=(int)Math.round(frame.getWidth()*scale),h=(int)Math.round(frame.getHeight()*scale);
        g.drawImage(frame,x-w/2,y+35-h,w,h,null);return true;
    }
    private boolean cactus(Graphics2D g,pvz.model.Cactus cactus,int x,int y){
        double extension=cactus.getExtension(),age=cactus.getActionAge(),phase;
        String action;
        if(extension>0 && extension<1){action=cactus.isRising()?"rise":"lower";phase=cactus.isRising()?extension:1-extension;}
        else if(age>=0){action=extension==1?"shootinghigh":"shooting";phase=Math.min(.999,age/.4);}
        else{action=extension==1?"idlehigh":"idle";phase=cactus.getAnimationTime()/1.25%1;}
        Sprite sprite=cactusRig.get(action);
        if(sprite==null){return plant(g,PlantType.CACTUS,x,y,cactus.getAnimationTime(),1);}
        Graphics2D body=(Graphics2D)g.create();body.translate(x-80,y+35-205);
        sprite.drawPhase(body,phase,false);body.dispose();return true;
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

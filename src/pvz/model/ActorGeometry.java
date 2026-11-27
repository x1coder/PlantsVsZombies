package pvz.model;

import java.util.*;
/** 美术生成工具导出的连接点，模型和绘图共用，避免篮子与弹道各写一套坐标。 */
public final class ActorGeometry {
    public record Offset(double x,double y){ }
    private static final Properties DATA=new Properties();
    private static final Map<String,Offset[]> HEADS=new HashMap<>();
    public static final double PLANT_SCALE=.9, ZOMBIE_SCALE=.92;
    public static final double ROOF_ZOMBIE_SCALE=.95;
    /** 原版骨骼按当前82像素行高换算；不再把不同体型全部塞进同样大的方框。 */
    public static double plantSize(PlantType type){return switch(type){
        // 这几种GIF先适配72像素画布，不能再沿用早期过小的二次缩放。
        case PEASHOOTER -> .96;case SUNFLOWER -> .98;case CHERRY_BOMB -> 1;
        case WALL_NUT -> .91;case TALL_NUT -> 1;case SNOW_PEA -> .98;case CHOMPER -> .94;
        case UMBRELLA_LEAF -> 1.14;case SQUASH -> 1.16;
        case REPEATER -> 1;case GATLING_PEA -> 1.08;case TORCHWOOD -> 1.14;
        case MELON_PULT -> .95;case WINTER_MELON -> .92;case COB_CANNON -> 1.19;
        case MARIGOLD -> .83;case SUN_SHROOM -> .75;case PUFF_SHROOM -> .74;
        case FUME_SHROOM -> 1.07;case GLOOM_SHROOM -> .92;case GRAVE_BUSTER -> 1.20;
        case ICE_SHROOM -> .88;case CATTAIL -> 1.03;case IMITATER -> 1/PLANT_SCALE;
        default -> 1;
    };}
    public static double plantX(PlantType type,double offset){return offset*plantSize(type);}
    public static double plantY(PlantType type,double offset){return 35+(offset-35)*plantSize(type);}
    public static double zombieSize(Zombie z){
        // 还原各图集在烘焙时的缩放，再对齐普通僵尸所用的 .92 原图单位。
        if (z instanceof DolphinRiderZombie || z instanceof CatapultZombie || z instanceof BungeeZombie) { return .92 / .76; }
        if (z instanceof DiggerZombie) { return .92 * 149.46 / 116; }
        if (z instanceof BalloonZombie) { return .92 * 112.35 / 116; }
        if (z instanceof LadderZombie) { return .92 * 130.52 / 116; }
        if (z instanceof ImpZombie) { return .92 * 86.28 / 65; }
        if (z instanceof GargantuarZombie) { return .92 * 182.10 / 160; }
        if (z instanceof JackInTheBoxZombie) { return .92 * 132.85 / 118; }
        if (z instanceof Zomboni) { return 1.05 * .92 / .90; }
        if (z instanceof BobsledZombie) { return .92 * 123.13 / 116; }
        if (z instanceof FootballZombie) { return 1; }
        // 舞王按完整骨骼比例显示，伴舞保留各自的倍率。
        if (z instanceof DancingZombie) { return .92 * 145.15 / 116; }
        if (z instanceof BackupDancerZombie) { return .92 * .8 * 153.55 / 116; }
        return 1;
    }
    public static final int SWIM_DEPTH=29;
    /** 投掷和追踪沿用原有战斗坐标，显示比例只用于把弹丸和附着物画到身体上。 */
    static double aimScale(Zombie zombie) {
        if (zombie instanceof DolphinRiderZombie) { return 1.15; }
        if (zombie instanceof CatapultZombie) { return 1.12; }
        if (zombie instanceof DiggerZombie) { return 1.15; }
        if (zombie instanceof BalloonZombie) { return .86; }
        if (zombie instanceof LadderZombie) { return 1.03; }
        if (zombie instanceof ImpZombie) { return 1.22; }
        if (zombie instanceof GargantuarZombie) { return 1.03; }
        if (zombie instanceof JackInTheBoxZombie) { return 1.04; }
        if (zombie instanceof BobsledZombie) { return .96; }
        if (zombie instanceof FootballZombie) { return .90; }
        if (zombie instanceof NewspaperZombie) { return .99; }
        if (zombie instanceof PoleVaultingZombie) { return .94; }
        if (zombie instanceof DancingZombie) { return 1.10; }
        if (zombie instanceof BackupDancerZombie) { return 1.25; }
        return 1;
    }
    static{
        try(var input=ActorGeometry.class.getResourceAsStream("/graphics/AquaticPlants/motion.properties")){if(input!=null){DATA.load(input);}}
        catch(java.io.IOException error){System.err.println("海蘑菇发射点无法读取，将使用备用位置");}
        try(var input=ActorGeometry.class.getResourceAsStream("/graphics/Actors10/attachments.properties")){
            if(input!=null){DATA.load(input);}
            try(var upgrades=ActorGeometry.class.getResourceAsStream("/graphics/Purple/purple.properties")){if(upgrades!=null){Properties purple=new Properties();purple.load(upgrades);for(String key:purple.stringPropertyNames()){if(key.startsWith("winter.") || key.startsWith("cob.")){DATA.setProperty(key,purple.getProperty(key));}}}}
            try(var monsters=ActorGeometry.class.getResourceAsStream("/graphics/Actors15/fifteen.properties")){if(monsters!=null){Properties heavy=new Properties();heavy.load(monsters);for(String key:heavy.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),heavy.getProperty(key));}else if(key.startsWith("imp.release.")){DATA.setProperty(key,heavy.getProperty(key));}}}}
            try(var garden=ActorGeometry.class.getResourceAsStream("/graphics/Garden/garden.properties")){if(garden!=null){Properties tracks=new Properties();tracks.load(garden);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}}}}
            try(var night=ActorGeometry.class.getResourceAsStream("/graphics/Night2/night2.properties")){if(night!=null){Properties tracks=new Properties();tracks.load(night);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}else if(key.startsWith("puff.launch.")){DATA.setProperty(key,tracks.getProperty(key));}}}}
            try(var thirty=ActorGeometry.class.getResourceAsStream("/graphics/Survival30/survival30.properties")){if(thirty!=null){Properties tracks=new Properties();tracks.load(thirty);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}}}}
            try(var ladder=ActorGeometry.class.getResourceAsStream("/graphics/Ladder/ladder.properties")){if(ladder!=null){Properties tracks=new Properties();tracks.load(ladder);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}}}}
            try(var roof=ActorGeometry.class.getResourceAsStream("/graphics/RoofThreats/roof-threats.properties")){if(roof!=null){Properties tracks=new Properties();tracks.load(roof);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}else if(key.startsWith("catapult.launch.")){DATA.setProperty(key,tracks.getProperty(key));}}}}
            try(var pool=ActorGeometry.class.getResourceAsStream("/graphics/PoolDefense/pool-defense.properties")){if(pool!=null){Properties tracks=new Properties();tracks.load(pool);for(String key:tracks.stringPropertyNames()){if(key.startsWith("head.")){DATA.setProperty(key.substring(5),tracks.getProperty(key));}}}}
            for(String key:DATA.stringPropertyNames()){
                if(!key.endsWith(".count")){continue;}String name=key.substring(0,key.length()-6);int count=Integer.parseInt(DATA.getProperty(key));Offset[] points=new Offset[count];
                for(int i=0;i<count;i++){String[] pair=DATA.getProperty(name+"."+i).split(",");points[i]=new Offset(Double.parseDouble(pair[0]),Double.parseDouble(pair[1]));}HEADS.put(name,points);
            }
        }catch(java.io.IOException|RuntimeException error){System.err.println("连接点数据不可用，将使用备用位置");}
    }
    private ActorGeometry(){ }
    public static Offset cactusLaunch(boolean high){
        return CactusMouth.point(high);
    }
    private static final class CactusMouth {
        private static final Properties POINTS=load();
        private static Properties load(){var p=new Properties();try(var in=ActorGeometry.class.getResourceAsStream("/graphics/Cactus/cactus.properties")){if(in!=null){p.load(in);}}catch(java.io.IOException e){System.err.println("仙人掌嘴部连接点不可用");}return p;}
        private static Offset point(boolean high){String key=high?"cactus.high":"cactus.low";return new Offset(plantX(PlantType.CACTUS,Double.parseDouble(POINTS.getProperty(key+".x",high?"31.21":"15.13"))),plantY(PlantType.CACTUS,Double.parseDouble(POINTS.getProperty(key+".y",high?"-68.91":"-3.79"))));}
    }
    public static Offset cattailLaunch(){return CattailMuzzle.VALUE;}
    public static Offset catapultLaunch(){return new Offset(number("catapult.launch.x",30),number("catapult.launch.y",-114));}
    private static final class CattailMuzzle {
        static final Offset VALUE=load();
        private static Offset load(){try(var in=ActorGeometry.class.getResourceAsStream("/graphics/Survival30/survival30.properties")){
            if(in!=null){Properties p=new Properties();p.load(in);return new Offset(Double.parseDouble(p.getProperty("cattail.launch.x","-17")),Double.parseDouble(p.getProperty("cattail.launch.y","-67")));}
        }catch(java.io.IOException error){System.err.println("猫尾草连接点不可用");}return new Offset(-17,-67);}
    }
    public static double impReleaseX(){return number("imp.release.x",-65);}
    public static Offset puffLaunch(){return new Offset(plantX(PlantType.PUFF_SHROOM,number("puff.launch.x",15)),plantY(PlantType.PUFF_SHROOM,number("puff.launch.y",25)));}
    public static Offset sporeLaunch(PlantType type){return type==PlantType.SEA_SHROOM?
            new Offset(plantX(type,number("sea.launch.x",20)),plantY(type,number("sea.launch.y",27))):puffLaunch();}
    public static double impReleaseAltitude(){return number("imp.release.altitude",88);}
    public static Offset cobLaunch(){return new Offset(plantX(PlantType.COB_CANNON,number("cob.launch.x",-28)),plantY(PlantType.COB_CANNON,number("cob.launch.y",-95)));}
    public static double cobWidth(){return number("cob.launch.width",124)*plantSize(PlantType.COB_CANNON);}
    public static double cobHeight(){return number("cob.launch.height",54)*plantSize(PlantType.COB_CANNON);}
    public static double cobAngle(){return number("cob.launch.angle",-Math.PI/2);}
    public static double pultScale(PlantType type){return number(type==PlantType.KERNEL_PULT?"corn.scale":type==PlantType.WINTER_MELON?"winter.scale":"melon.scale",type==PlantType.KERNEL_PULT?.92:type==PlantType.WINTER_MELON?1:.96);}
    private static String projectileKey(LobbedProjectile.Kind kind){return kind==LobbedProjectile.Kind.KERNEL?"kernel":kind==LobbedProjectile.Kind.BUTTER?"butter":kind==LobbedProjectile.Kind.WINTER_MELON?"winter":"melon";}
    public static Offset launch(LobbedProjectile.Kind kind){if(kind==LobbedProjectile.Kind.CABBAGE){return new Offset(-28,-48);}String key=projectileKey(kind);PlantType type=kind==LobbedProjectile.Kind.WINTER_MELON?PlantType.WINTER_MELON:kind==LobbedProjectile.Kind.MELON?PlantType.MELON_PULT:PlantType.KERNEL_PULT;return new Offset(plantX(type,number(key+".launch.x",-30)),plantY(type,number(key+".launch.y",-66)));}
    public static double launchAngle(LobbedProjectile.Kind kind){return Math.toRadians(number(projectileKey(kind)+".launch.angle",-40));}
    public static Offset head(Zombie zombie){
        Offset p=unscaledHead(zombie);double scale=zombieSize(zombie);return new Offset(p.x()*scale,p.y()*scale);
    }
    public static Offset unscaledHead(Zombie zombie){
        if(zombie instanceof DolphinRiderZombie dolphin){Offset p=actorHead("dolphin-"+dolphin.getPoseAction(),dolphin.getPosePhase());return new Offset(p.x(),p.y()+dolphinSurfaceShift(dolphin));}
        if(zombie instanceof CatapultZombie car){return actorHead("catapult-"+car.getPoseAction(),car.getPosePhase());}
        if(zombie instanceof BungeeZombie bungee){Offset p=actorHead("bungee-"+bungee.getPoseAction(),bungee.getPosePhase());return new Offset(p.x(),p.y()-bungee.getAltitude());}
        if(zombie instanceof LadderZombie ladder){return actorHead("ladder-"+ladder.getPoseAction(),ladder.getPosePhase());}
        if(zombie instanceof BalloonZombie balloon){Offset p=actorHead("balloon-"+balloon.getPoseAction(),balloon.getPosePhase());return new Offset(p.x(),p.y()-balloon.getAltitude());}
        if(zombie instanceof DiggerZombie miner){Offset p=actorHead("digger-"+miner.getPoseAction(),miner.getPosePhase());return new Offset(miner.isFacingRight()?-p.x():p.x(),p.y());}
        String heavyKey=null;double heavyPhase=zombie.getAnimationPhase();
        if(zombie instanceof DancingZombie dancer){String action=dancer.isEating()?"eat":switch(dancer.getDanceState()){case ENTERING->"moonwalk";case POINTING,HOLDING->"point";case DANCING->dancer.isRaisingArms()?"armraise":"walk";};double phase=dancer.isEating()?dancer.getAnimationPhase():dancer.getDanceState()==DancingZombie.State.ENTERING?dancer.getActionAge()/(27.0/24):dancer.getPoseProgress();Offset[] points=HEADS.get("dancer-"+action);if(points!=null){return points[Math.min(points.length-1,(int)((Math.max(0,phase)%1)*points.length))];}}
        if(zombie instanceof BackupDancerZombie dancer){String action=dancer.isEating()?"eat":dancer.isRaisingArms()?"armraise":"walk";double phase=dancer.isRaisingArms()?((dancer.getDanceClock()%DancingZombie.CYCLE_SECONDS-2.4)/.6)%1:dancer.getAnimationPhase();Offset[] points=HEADS.get("backup-"+action);if(points!=null){Offset p=points[Math.min(points.length-1,(int)((Math.max(0,phase)%1)*points.length))];return new Offset(p.x(),p.y()+(dancer.isRising()?72*(1-dancer.getRiseProgress()):0));}}
        if(zombie instanceof GargantuarZombie giant){heavyKey="garg-"+(giant.getGargantuarState()==GargantuarZombie.State.SMASHING?"smash":giant.getGargantuarState()==GargantuarZombie.State.THROWING?"throw":"walk");if(giant.getGargantuarState()!=GargantuarZombie.State.WALKING){heavyPhase=giant.getActionProgress();}}
        else if(zombie instanceof JackInTheBoxZombie jack){heavyKey="jack-"+(jack.isOpening()?"pop":jack.isEating()?"eat":"walk");if(jack.isOpening()){heavyPhase=jack.getOpeningProgress();}}
        else if(zombie instanceof ImpZombie imp){heavyKey="imp-"+(imp.isAirborne()?"thrown":imp.isLanding()?"land":imp.isEating()?"eat":"walk");if(imp.isAirborne()){heavyPhase=imp.getFlightProgress();}else if(imp.isLanding()){heavyPhase=imp.getLandProgress();}}
        if(heavyKey!=null){Offset[] points=HEADS.get(heavyKey);Offset p=points==null?new Offset(-6,zombie instanceof GargantuarZombie?-145:zombie instanceof ImpZombie?-60:-110):points[Math.min(points.length-1,(int)((Math.max(0,heavyPhase)%1)*points.length))];return zombie instanceof ImpZombie imp && imp.isAirborne()?new Offset(p.x(),p.y()-imp.getAltitude()):p;}
        String key=zombie instanceof BobsledZombie?"bobsled-":zombie instanceof FootballZombie?"football-":zombie instanceof NewspaperZombie?"paper-":"normal-";double phase=zombie.getAnimationPhase();
        if(zombie instanceof NewspaperZombie paper && paper.isRaging()){key+="gasp";phase=Math.min(.999999,paper.getRageProgress());}
        else{key+=zombie.isEating()?"eat":"walk";if(zombie instanceof NewspaperZombie paper && paper.isMad()){key+="_nopaper";}}
        if(zombie instanceof PoleVaultingZombie pole){
            key="pole-"+(pole.isEating()?"eat":pole.hasPole()?"run":"walk");
            if(pole.isJumping()){double jump=pole.getJumpProgress();key="pole-"+(jump<.42?"jump":"land");phase=Math.min(.99999,jump<.42?jump/.42:(jump-.42)/.58);}
        }
        Offset[] points=HEADS.get(key);Offset point=points==null?new Offset(-6,-115):points[Math.min(points.length-1,(int)((Math.max(0,phase)%1)*points.length))];
        // 角色面朝左。原来的头顶中点偏向后脑：黄油应盖在前额上方。
        // 球员的盔顶连接点已经合适，保留它；其它体型分别向前校准，弹道也共用此点。
        double forward=zombie instanceof FootballZombie?0:zombie instanceof NewspaperZombie?11:zombie instanceof PoleVaultingZombie?8:9;
        return new Offset(point.x()-forward,point.y());
    }
    private static Offset actorHead(String name,double phase){Offset[] points=HEADS.get(name);return points==null?new Offset(-9,-105):points[Math.min(points.length-1,(int)((Math.max(0,phase)%1)*points.length))];}
    public static int dolphinSurfaceShift(DolphinRiderZombie zombie){return switch(zombie.getDolphinState()){
        case ENTERING->(int)Math.round(-18*Math.min(1,zombie.getStateAge()/DolphinRiderZombie.ENTRY_SECONDS));
        case RIDING,JUMPING->-18;case SWIMMING->20;default->0;
    };}
    private static double number(String key,double fallback){return Double.parseDouble(DATA.getProperty(key,Double.toString(fallback)));}
}

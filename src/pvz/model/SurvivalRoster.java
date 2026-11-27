package pvz.model;
import java.util.*;
/** 生存自己的解锁表，不再借用冒险第八关的全种类阵容。 */
public final class SurvivalRoster {
    public enum Kind { NORMAL,CONE,BUCKET,POLE,PAPER,DOOR,FOOTBALL,DANCER,JACK,ZOMBONI,GARGANTUAR,RED_PAPER,BLACK_FOOTBALL,WALL_NUT,BOBSLED,RED_GARGANTUAR,BALLOON,DIGGER,LADDER,CATAPULT,BUNGEE,DOLPHIN,TALL_NUT,POGO,SNORKEL,SIGN_GARGANTUAR,RED_SIGN_GARGANTUAR }
    private static final List<Kind> BASE=List.of(Kind.NORMAL,Kind.CONE,Kind.BUCKET);
    private static final List<Kind> ORDER=List.of(Kind.POLE,Kind.PAPER,Kind.DOOR,Kind.FOOTBALL,Kind.DANCER,Kind.JACK,Kind.ZOMBONI,Kind.GARGANTUAR,Kind.RED_PAPER,Kind.BLACK_FOOTBALL,Kind.WALL_NUT,Kind.BOBSLED,Kind.RED_GARGANTUAR,Kind.BALLOON,Kind.DIGGER,Kind.LADDER,Kind.CATAPULT,Kind.BUNGEE,Kind.DOLPHIN);
    private SurvivalRoster(){ }
    public static List<Kind> unlocked(int day){return unlocked(day,false);}
    public static List<Kind> unlocked(int day,boolean pool){
        List<Kind> result=new ArrayList<>(BASE);
        result.addAll(ORDER.subList(0,Math.min(ORDER.size(),Math.max(0,day-1))));
        if(!pool){result.remove(Kind.DOLPHIN);}
        if(day>=unlockDay(Kind.POGO)){result.add(Kind.POGO);}
        if(day>=unlockDay(Kind.TALL_NUT)){result.add(Kind.TALL_NUT);}
        if(pool && day>=unlockDay(Kind.SNORKEL)){result.add(Kind.SNORKEL);}
        if(day>=unlockDay(Kind.SIGN_GARGANTUAR)){result.add(Kind.SIGN_GARGANTUAR);}
        if(day>=unlockDay(Kind.RED_SIGN_GARGANTUAR)){result.add(Kind.RED_SIGN_GARGANTUAR);}
        return Collections.unmodifiableList(result);
    }
    public static Kind newest(int day){return day>=2 && day<=ORDER.size()+1?ORDER.get(day-2):null;}
    public static int unlockDay(Kind kind){
        return switch(kind){
            case TALL_NUT -> 20;
            case POGO -> 18;
            case SNORKEL -> 21;
            case SIGN_GARGANTUAR -> 13;
            case RED_SIGN_GARGANTUAR -> 16;
            default -> {int index=ORDER.indexOf(kind);yield index<0?1:index+2;}
        };
    }
    public static String name(Kind kind){return create(kind,2,900,new Random(42)).getName();}
    public static Zombie spawn(int day,int wave,int index,int row,double x,Random random){
        return spawn(day,wave,index,row,x,random,false);
    }
    static boolean canSwim(Kind kind){return kind==Kind.NORMAL || kind==Kind.CONE || kind==Kind.BUCKET || kind==Kind.BALLOON || kind==Kind.BUNGEE || waterOnly(kind);}
    static boolean waterOnly(Kind kind){return kind==Kind.DOLPHIN || kind==Kind.SNORKEL;}
    static int landLane(Random random){int lane=random.nextInt(4);return lane<2?lane:lane+2;}
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water){
        return spawn(day,wave,index,row,x,random,water,water);
    }
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water,boolean poolMap){
        return spawn(day,wave,index,row,x,random,water,poolMap,true);
    }
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water,boolean poolMap,boolean iceReady){
        return spawn(day,wave,index,row,x,random,water,poolMap,iceReady,null);
    }
    /** 大群的开头优先混入不同类型；后续继续有放回抽取，仍允许同类成群。 */
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water,boolean poolMap,boolean iceReady,EnumSet<Kind> varied){
        List<Kind> pool=unlocked(day,poolMap);Kind chosen;
        Kind debut=newest(day);
        if(debut==Kind.DOLPHIN && !poolMap){debut=Kind.TALL_NUT;}
        if(wave==0 && index<3){chosen=BASE.get(index);}
        else if(wave==0 && index==3 && debut!=null && debut!=Kind.RED_GARGANTUAR){chosen=debut;}
        else if(wave==0 && index==4 && day==20 && poolMap){chosen=Kind.TALL_NUT;}
        else if(wave==0 && index==4 && day==unlockDay(Kind.POGO)){chosen=Kind.POGO;}
        else if(wave==0 && index==4 && poolMap && day==unlockDay(Kind.SNORKEL)){chosen=Kind.SNORKEL;}
        else{
            int total=0;
            boolean waterGroup=water && day>=WaveManager.CONTINUOUS_HORDE_DAY;
            boolean preferNew=varied!=null && varied.size()<8 && pool.stream().anyMatch(kind->eligible(kind,iceReady,waterGroup) && !varied.contains(kind));
            for(Kind kind:pool){if(eligible(kind,iceReady,waterGroup) && (!preferNew || !varied.contains(kind))){total+=weight(kind,day);}}
            int ticket=random.nextInt(total);
            chosen=Kind.NORMAL;
            for(Kind kind:pool){
                if(!eligible(kind,iceReady,waterGroup) || preferNew && varied.contains(kind)){continue;}
                ticket-=weight(kind,day);
                if(ticket<0){chosen=kind;break;}
            }
        }
        if(varied!=null){varied.add(chosen);}
        // 混入不同类型后继续有放回抽取，同一种可多次出现，不按图鉴轮流点名。
        return create(chosen,waterOnly(chosen)?water?row:2+random.nextInt(2):water && !canSwim(chosen)?landLane(random):row,x,random);
    }
    private static boolean eligible(Kind kind,boolean iceReady,boolean waterGroup){
        return (iceReady || kind!=Kind.BOBSLED) && (!waterGroup || canSwim(kind));
    }
    static Zombie reinforcement(int day,int row,double x,Random random,boolean water,boolean pool,
                                EnumSet<Kind> used){
        // 预警前优先让不同类型同行。按所在路挑选，避免几个陆地单位被改道到同一格。
        List<Kind> available=unlocked(day,pool).stream()
                .filter(kind->switch(kind){
                    case NORMAL, CONE, BUCKET, BALLOON -> true;
                    case POLE, PAPER, DOOR, FOOTBALL, LADDER -> !water;
                    case DOLPHIN, SNORKEL -> water;
                    default -> false;
                }).toList();
        int weightLeft=0;
        for(Kind kind:available){if(!used.contains(kind)){weightLeft+=weight(kind);}}
        boolean canVary=weightLeft>0;
        int total=canVary?weightLeft:available.stream().mapToInt(SurvivalRoster::weight).sum();
        int ticket=random.nextInt(total);
        for(Kind kind:available){
            if(canVary && used.contains(kind)){continue;}
            ticket-=weight(kind);
            if(ticket<0){used.add(kind);return create(kind,row,x,random);}
        }
        throw new IllegalStateException("生存援兵没有可用类型");
    }
    // 红眼巨人仍较少见，权重比原先提高四倍，同一波可以抽中多次。
    private static int weight(Kind kind,int day){
        int progress=Math.max(0,Math.min(69,day-1));
        // 基础单位逐渐降低权重，重甲、快速单位和巨人随天数提高，不改变地图适用性。
        return switch(kind){
            case NORMAL -> Math.max(5,65-progress);
            case CONE -> Math.max(9,40-progress/2);
            case BUCKET -> 20+progress/4;
            case GARGANTUAR,SIGN_GARGANTUAR,RED_GARGANTUAR,RED_SIGN_GARGANTUAR,BLACK_FOOTBALL,RED_PAPER,TALL_NUT -> 5+progress;
            case FOOTBALL,ZOMBONI,LADDER,DIGGER,CATAPULT,POGO -> 18+progress/2;
            default -> 18+progress/4;
        };
    }
    private static int weight(Kind kind){
        return switch(kind){
            case NORMAL -> 85;
            case CONE -> 40;
            case RED_GARGANTUAR -> 4;
            case GARGANTUAR,SIGN_GARGANTUAR,RED_SIGN_GARGANTUAR,RED_PAPER,BLACK_FOOTBALL,TALL_NUT -> 5;
            case DANCER,ZOMBONI,BOBSLED -> 6;
            case BUCKET -> 12;
            default -> 20;
        };
    }
    public static Zombie create(Kind kind,int row,double x,Random random){return switch(kind){
        case SIGN_GARGANTUAR->new SignGargantuarZombie(row,x+30);
        case RED_SIGN_GARGANTUAR->new RedEyeSignGargantuarZombie(row,x+30);
        case TALL_NUT->new TallNutZombie(row,x);
        case DOLPHIN->new DolphinRiderZombie(row,x);
        case SNORKEL->new SnorkelZombie(row,x);
        case POGO->new PogoZombie(row,x);
        case CATAPULT->new CatapultZombie(row,x+30);case BUNGEE->new BungeeZombie(row,x);
        case LADDER->new LadderZombie(row,x);
        case BALLOON->new BalloonZombie(row,x);case DIGGER->new DiggerZombie(row,x);
        case BOBSLED->new BobsledZombie(row,x);
        case WALL_NUT->new WallNutZombie(row,x);
        case RED_GARGANTUAR->new RedEyeGargantuarZombie(row,x+30);
        case NORMAL->new NormalZombie(row,x);case CONE->new ConeheadZombie(row,x);case BUCKET->new BucketheadZombie(row,x);case POLE->new PoleVaultingZombie(row,x);case PAPER->new NewspaperZombie(row,x);case DOOR->new ScreenDoorZombie(row,x);case FOOTBALL->new FootballZombie(row,x);case DANCER->new DancingZombie(row,x);case JACK->new JackInTheBoxZombie(row,x,(450+random.nextDouble()*300)/JackInTheBoxZombie.SPEED*(random.nextInt(20)==0?1.0/3:1));case ZOMBONI->new Zomboni(row,x+30);case GARGANTUAR->new GargantuarZombie(row,x+30);case RED_PAPER->new RedEyeNewspaperZombie(row,x);case BLACK_FOOTBALL->new BlackFootballZombie(row,x);
    };}
}

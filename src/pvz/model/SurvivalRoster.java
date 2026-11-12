package pvz.model;
import java.util.*;
/** 生存自己的解锁表，不再借用冒险第八关的全种类阵容。 */
public final class SurvivalRoster {
    public enum Kind { NORMAL,CONE,BUCKET,POLE,PAPER,DOOR,FOOTBALL,DANCER,JACK,ZOMBONI,GARGANTUAR,RED_PAPER,BLACK_FOOTBALL,WALL_NUT,BOBSLED,RED_GARGANTUAR,BALLOON,DIGGER,LADDER,CATAPULT,BUNGEE,DOLPHIN,TALL_NUT }
    private static final List<Kind> BASE=List.of(Kind.NORMAL,Kind.CONE,Kind.BUCKET);
    private static final List<Kind> ORDER=List.of(Kind.POLE,Kind.PAPER,Kind.DOOR,Kind.FOOTBALL,Kind.DANCER,Kind.JACK,Kind.ZOMBONI,Kind.GARGANTUAR,Kind.RED_PAPER,Kind.BLACK_FOOTBALL,Kind.WALL_NUT,Kind.BOBSLED,Kind.RED_GARGANTUAR,Kind.BALLOON,Kind.DIGGER,Kind.LADDER,Kind.CATAPULT,Kind.BUNGEE,Kind.DOLPHIN);
    private SurvivalRoster(){ }
    public static List<Kind> unlocked(int day){return unlocked(day,false);}
    public static List<Kind> unlocked(int day,boolean pool){List<Kind> result=new ArrayList<>(BASE);result.addAll(ORDER.subList(0,Math.min(ORDER.size(),Math.max(0,day-1))));if(!pool){result.remove(Kind.DOLPHIN);}if(day>=20){result.add(Kind.TALL_NUT);}return Collections.unmodifiableList(result);}
    public static Kind newest(int day){return day>=2 && day<=ORDER.size()+1?ORDER.get(day-2):null;}
    public static int unlockDay(Kind kind){if(kind==Kind.TALL_NUT){return 20;}int index=ORDER.indexOf(kind);return index<0?1:index+2;}
    public static String name(Kind kind){return create(kind,2,900,new Random(42)).getName();}
    public static Zombie spawn(int day,int wave,int index,int row,double x,Random random){
        return spawn(day,wave,index,row,x,random,false);
    }
    static boolean canSwim(Kind kind){return kind==Kind.NORMAL || kind==Kind.CONE || kind==Kind.BUCKET || kind==Kind.BALLOON || kind==Kind.BUNGEE || kind==Kind.DOLPHIN;}
    static int landLane(Random random){int lane=random.nextInt(4);return lane<2?lane:lane+2;}
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water){
        return spawn(day,wave,index,row,x,random,water,water);
    }
    static Zombie spawn(int day,int wave,int index,int row,double x,Random random,boolean water,boolean poolMap){
        List<Kind> pool=unlocked(day,poolMap);Kind chosen;
        Kind debut=newest(day);
        if(debut==Kind.DOLPHIN && !poolMap){debut=Kind.TALL_NUT;}
        if(wave==0 && index<3){chosen=BASE.get(index);}
        else if(wave==0 && index==3 && debut!=null && debut!=Kind.RED_GARGANTUAR){chosen=debut;}
        else if(wave==0 && index==4 && day==20 && poolMap){chosen=Kind.TALL_NUT;}
        else{int total=0;for(Kind kind:pool){total+=weight(kind);}int ticket=random.nextInt(total);chosen=Kind.NORMAL;for(Kind kind:pool){ticket-=weight(kind);if(ticket<0){chosen=kind;break;}}}
        // 大波除领旗者外全部有放回抽取。同一种可以连续、多次出现，不按图鉴轮流点名。
        return create(chosen,chosen==Kind.DOLPHIN?2+random.nextInt(2):water && !canSwim(chosen)?landLane(random):row,x,random);
    }
    // 保留常见与稀有的区别；红眼巨人也可重复抽到，但不让四倍血量单位占满全场。
    private static int weight(Kind kind){return kind==Kind.RED_GARGANTUAR?1:kind==Kind.NORMAL?50:kind==Kind.CONE?30:kind==Kind.BUCKET || kind==Kind.GARGANTUAR || kind==Kind.RED_PAPER || kind==Kind.BLACK_FOOTBALL || kind==Kind.TALL_NUT?10:20;}
    public static Zombie create(Kind kind,int row,double x,Random random){return switch(kind){
        case TALL_NUT->new TallNutZombie(row,x);
        case DOLPHIN->new DolphinRiderZombie(row,x);
        case CATAPULT->new CatapultZombie(row,x+30);case BUNGEE->new BungeeZombie(row,x);
        case LADDER->new LadderZombie(row,x);
        case BALLOON->new BalloonZombie(row,x);case DIGGER->new DiggerZombie(row,x);
        case BOBSLED->new BobsledZombie(row,x);
        case WALL_NUT->new WallNutZombie(row,x);
        case RED_GARGANTUAR->new RedEyeGargantuarZombie(row,x+30);
        case NORMAL->new NormalZombie(row,x);case CONE->new ConeheadZombie(row,x);case BUCKET->new BucketheadZombie(row,x);case POLE->new PoleVaultingZombie(row,x);case PAPER->new NewspaperZombie(row,x);case DOOR->new ScreenDoorZombie(row,x);case FOOTBALL->new FootballZombie(row,x);case DANCER->new DancingZombie(row,x);case JACK->new JackInTheBoxZombie(row,x,(450+random.nextDouble()*300)/JackInTheBoxZombie.SPEED*(random.nextInt(20)==0?1.0/3:1));case ZOMBONI->new Zomboni(row,x+30);case GARGANTUAR->new GargantuarZombie(row,x+30);case RED_PAPER->new RedEyeNewspaperZombie(row,x);case BLACK_FOOTBALL->new BlackFootballZombie(row,x);
    };}
}

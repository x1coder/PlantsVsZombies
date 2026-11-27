package pvz.model;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** 检查实际WaveManager群发而非只检查抽样函数；记录两张图的后期强敌占比。 */
public final class SurvivalMixedProgressionTest {
    private record Stats(int planned,int largest,int varieties,int elites,int normals,int reds,int total){ }
    private SurvivalMixedProgressionTest(){ }
    public static void main(String[] args)throws Exception{
        progression();mixed();resume();order();
        System.out.println("PASS: 70-day growing armies/15-flag cap, actual mixed simultaneous batches/elite share/multiple red giants, continued saved random sequence and original normal-then-purple seed order");
    }
    private static void progression(){
        int previous=0,flags=0;
        for(int day=1;day<=70;day++){
            int[] counts=GameModel.survivalWaveCounts(day);int total=Arrays.stream(counts).sum();
            check(total>previous && counts.length-1>=flags && counts.length-1<=15,"数量逐日增加，大波数不倒退且上限15");
            for(int wave=1;wave<counts.length;wave++){check(counts[wave]>=counts[1],"后续大波不能缩水");}
            previous=total;flags=counts.length-1;
        }
        check(flags==15 && GameModel.survivalHugeWaves(200)==15,"后期达到15波，超过70天仍不超上限");
    }
    private static Stats exercise(int day,int seed,boolean pool)throws Exception{
        GameModel game=pool?GameModel.poolSurvival(seed):GameModel.survival(seed);set(game,"survivalRound",day);game.layIce(0,300);
        int horde=GameModel.survivalWaveCounts(day)[1];WaveManager wave=new WaveManager(LevelConfig.EIGHTH,seed,new int[]{6,horde});
        int largest=0,varieties=0,elites=0,normals=0,reds=0,total=0;
        for(int tick=0;tick<30000 && !wave.isFinished();tick++){
            int before=wave.getSpawned(),start=game.getZombies().size();wave.update(.02,game);int added=wave.getSpawned()-before;
            if(added<=0 || wave.getCurrentWave()!=2){continue;}
            Set<Class<?>> types=new HashSet<>();
            for(Zombie z:game.getZombies().subList(start,game.getZombies().size())){
                types.add(z.getClass());total++;
                if(z instanceof NormalZombie){normals++;}
                if(z instanceof GargantuarZombie || z instanceof BlackFootballZombie || z instanceof RedEyeNewspaperZombie || z instanceof TallNutZombie){elites++;}
                if(z instanceof RedEyeGargantuarZombie){reds++;}
                if(pool && game.isWaterRow(z.getRow())){check(SurvivalRoster.canSwim(kind(z)),"陆地巨人/车辆不能刷到水路");}
            }
            if(added>largest){largest=added;varieties=types.size();}
        }
        check(wave.isFinished() && wave.getSpawned()==6+horde,"批量生成保留准确预算");return new Stats(horde,largest,varieties,elites,normals,reds,total);
    }
    private static SurvivalRoster.Kind kind(Zombie z){
        if(z instanceof FlagZombie || z instanceof NormalZombie){return SurvivalRoster.Kind.NORMAL;}
        if(z instanceof ConeheadZombie){return SurvivalRoster.Kind.CONE;}
        if(z instanceof BucketheadZombie){return SurvivalRoster.Kind.BUCKET;}
        if(z instanceof BalloonZombie){return SurvivalRoster.Kind.BALLOON;}
        if(z instanceof BungeeZombie){return SurvivalRoster.Kind.BUNGEE;}
        if(z instanceof DolphinRiderZombie){return SurvivalRoster.Kind.DOLPHIN;}
        if(z instanceof SnorkelZombie){return SurvivalRoster.Kind.SNORKEL;}
        throw new AssertionError("不适合水路的类型："+z.getName());
    }
    private static void mixed()throws Exception{
        StringBuilder report=new StringBuilder("map,day,planned,largest_batch,varieties,elites,normals,red_giants,total\n");
        for(boolean pool:new boolean[]{false,true}){
            double earlyShare=0,lateShare=0;int earlyElite=0,lateElite=0,earlyBatch=0,lateBatch=0;boolean multiRed=false;
            for(int seed=0;seed<20;seed++){
                Stats early=exercise(25,seed,pool),late=exercise(70,seed,pool);
                earlyShare+=early.elites/(double)early.total;lateShare+=late.elites/(double)late.total;
                earlyElite+=early.elites;lateElite+=late.elites;earlyBatch+=early.largest;lateBatch+=late.largest;multiRed|=late.reds>1;
                check(late.varieties>=8 && late.largest>=late.planned*.6,"后期大波同时包含多种类型和大部分预算");
                check(late.normals<late.total*.18,"大波不能用大多数普通僵尸凑数");
                for(int day:new int[]{25,70}){Stats s=day==25?early:late;report.append(pool?"pool":"lawn").append(',').append(day).append(',').append(s.planned).append(',').append(s.largest).append(',').append(s.varieties).append(',').append(s.elites).append(',').append(s.normals).append(',').append(s.reds).append(',').append(s.total).append('\n');}
            }
            check(lateShare>earlyShare+.7 && lateElite>earlyElite && lateBatch>earlyBatch,"后期强敌占比、数量和同批规模一起增加");
            check(multiRed,"同场可以有多只红眼巨人，不能暗中替换成普通巨人");
            System.out.printf(java.util.Locale.ROOT,"%s: elite share day25 %.1f%% -> day70 %.1f%%; average first batch %d -> %d%n",pool?"pool":"lawn",earlyShare*5,lateShare*5,earlyBatch/20,lateBatch/20);
        }
        Files.writeString(Path.of("out/survival-mixed-progression.csv"),report);
    }
    private static void resume()throws Exception{
        GameModel game=GameModel.survival(71);set(game,"survivalRound",70);WaveManager wave=new WaveManager(LevelConfig.EIGHTH,71,new int[]{6,170,170});set(game,"waves",wave);
        while(wave.getCurrentWave()<2 || wave.getSpawned()<60){wave.update(.02,game);}
        GameModel restored=copy(game);for(int i=0;i<5000;i++){wave.update(.02,game);restored.getWaves().update(.02,restored);}
        check(wave.getSpawned()==restored.getWaves().getSpawned() && signature(game).equals(signature(restored)),"中途存档恢复同一随机阵容和批次");
        set(restored,"survivalRevision",26);int before=restored.getWaves().getSpawned(),total=restored.getWaves().getTotalZombies();restored.prepareToResume();
        check(restored.getWaves().getSpawned()==before && restored.getWaves().getTotalZombies()==total,"升级规则不重置旧对局预算");
    }
    private static void order(){
        List<PlantType> deck=GameModel.survival(42).getSelectablePlants();
        check(deck.size()==PlantType.values().length && EnumSet.copyOf(deck).equals(EnumSet.allOf(PlantType.class)),"卡片无遗漏无重复");
        check(deck.subList(0,8).equals(List.of(PlantType.PEASHOOTER,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.POTATO_MINE,PlantType.SNOW_PEA,PlantType.CHOMPER,PlantType.REPEATER)),"原版白天前八张的先后顺序");
        check(deck.subList(8,16).equals(List.of(PlantType.PUFF_SHROOM,PlantType.SUN_SHROOM,PlantType.FUME_SHROOM,PlantType.GRAVE_BUSTER,PlantType.HYPNO_SHROOM,PlantType.SCAREDY_SHROOM,PlantType.ICE_SHROOM,PlantType.DOOM_SHROOM)),"夜间植物按原版顺序，胆小菇位于魅惑菇与寒冰菇之间");
        check(deck.subList(deck.size()-7,deck.size()).equals(List.of(PlantType.GATLING_PEA,PlantType.TWIN_SUNFLOWER,PlantType.GLOOM_SHROOM,PlantType.CATTAIL,PlantType.WINTER_MELON,PlantType.SPIKEROCK,PlantType.COB_CANNON)),"七张紫卡按原版顺序集中在最末尾");
        check(deck.get(deck.size()-8)==PlantType.IMITATER && deck.equals(GameModel.poolSurvival(42).getSelectablePlants()),"模仿者在普通植物之后，两张地图顺序一致");
        check(PlantType.POTATO_MINE.ordinal()==3,"只改变显示顺序，不重排原枚举");
    }
    private static String signature(GameModel game){return game.getZombies().stream().map(z->z.getClass().getName()+":"+z.getRow()+":"+z.getX()).toList().toString();}
    private static void set(Object object,String key,Object value)throws Exception{var field=object.getClass().getDeclaredField(key);field.setAccessible(true);field.set(object,value);}
    @SuppressWarnings("unchecked") private static <T>T copy(T object)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(object);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (T)in.readObject();}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

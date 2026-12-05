package pvz.model;
import java.util.*;

public final class MixedWavesAndShootersTest {
    public static void main(String[] args)throws Exception{
        mixed();threepeater();stars();migration();bungee();
        System.out.println("PASS: max fifteen flags, growing mixed/strong armies, simultaneous mixed batch, three-lane peas, five-way stars, saved wave cap and slower bungee");
    }
    private static void mixed()throws Exception{
        double earlier=share(25),later=share(70);check(later>earlier+.08,"强敌占比随天数增加");
        GameModel game=GameModel.survival(9);set(game,"survivalRound",70);
        WaveManager waves=new WaveManager(LevelConfig.EIGHTH,7,GameModel.survivalWaveCounts(70));
        int largest=0;Set<Class<?>> types=new HashSet<>();
        for(int i=0;i<15000 && largest<40;i++){
            int prior=game.getZombies().size(),before=waves.getSpawned();waves.update(.02,game);
            if(waves.getCurrentWave()>1 && waves.getSpawned()-before>largest){
                largest=waves.getSpawned()-before;types.clear();
                game.getZombies().subList(prior,game.getZombies().size()).forEach(z->types.add(z.getClass()));
            }
        }
        check(largest>=40 && types.size()>=10,"一大波同时进入多种类型，而非普通僵尸填充");
        int previous=0;for(int day=1;day<=70;day++){
            int[] counts=GameModel.survivalWaveCounts(day);int total=Arrays.stream(counts).sum();
            check(counts.length<=16 && total>previous,"最多15波，总数量逐日增加");previous=total;
        }
    }
    private static double share(int day){
        Random random=new Random(81);int strong=0,normal=0;Set<Class<?>> classes=new HashSet<>();
        for(int i=0;i<12000;i++){
            Zombie z=SurvivalRoster.spawn(day,1,i+5,2,900,random);classes.add(z.getClass());
            if(z instanceof NormalZombie){normal++;}
            if(z instanceof GargantuarZombie || z instanceof BlackFootballZombie || z instanceof RedEyeNewspaperZombie || z instanceof TallNutZombie){strong++;}
        }
        check(normal<1200 && classes.size()>=20,"后期普通僵尸占比低于10%，各类型保留抽取机会");return strong/12000.0;
    }
    private static void threepeater()throws Exception{
        GameModel game=selected();check(game.plant(PlantType.THREEPEATER,2,1),"三线射手可以选择种植");
        game.addZombie(new NormalZombie(1,700));step(game,.3);
        check(game.getProjectiles().size()==3 && game.getProjectiles().stream().map(Projectile::getRow).distinct().count()==3,"仅相邻一行有目标，也发射三行");
        Projectile side=game.getProjectiles().stream().filter(p->p.getRow()==1).findFirst().orElseThrow();
        double start=side.threepeaterY();side.move(.4);check(side.threepeaterY()<start,"上侧弹向上偏转");
        GameModel edge=selected();edge.plant(PlantType.THREEPEATER,0,1);edge.addZombie(new NormalZombie(1,700));step(edge,.3);
        check(edge.getProjectiles().size()==2,"边界只发射有效两行");
    }
    private static void stars()throws Exception{
        GameModel game=selected();game.plant(PlantType.STARFRUIT,2,4);Starfruit plant=(Starfruit)game.getPlant(2,4);
        game.addZombie(new NormalZombie(2,plant.getX()-180));step(game,.3);
        check(game.getStars().size()==5,"后方目标触发五颗星星");
        double x=game.plantVisualX(PlantType.STARFRUIT,plant.getCol());
        double y=(plant.getRow()+.5)*GameConfig.CELL_HEIGHT+game.plantVisualOffset(PlantType.STARFRUIT,plant.getRow(),plant.getCol())+4;
        step(game,.1);long left=game.getStars().stream().filter(s->s.getX()<x).count();
        long vertical=game.getStars().stream().filter(s->Math.abs(s.getX()-x)<1).count();
        check(left==1 && vertical==2 && game.getStars().stream().filter(s->s.getX()>x).count()==2,"左、上下、右上右下五方向");
        check(game.getStars().stream().anyMatch(s->s.getY()<y) && game.getStars().stream().anyMatch(s->s.getY()>y),"星星能跨行飞行");
        step(game,.7);check(game.getZombies().get(0).getHealth()==80,"向后星星造成20伤害");
        GameModel shield=selected();Starfruit source=new Starfruit(2,5);
        ScreenDoorZombie door=new ScreenDoorZombie(2,source.getX()-80);shield.addZombie(door);
        StarProjectile backwards=new StarProjectile(source,0,shield);double health=door.getHealth(),armor=door.getShield();
        for(int i=0;i<60 && !backwards.isFinished();i++){backwards.update(.02,shield);}
        check(door.getHealth()==health-20 && door.getShield()==armor,"背击星星绕过正面铁门");
    }
    private static void migration()throws Exception{
        int[] old=new int[21];Arrays.fill(old,10);WaveManager waves=new WaveManager(LevelConfig.EIGHTH,5,old);
        set(waves,"wave",15);set(waves,"spawned",153);set(waves,"inWave",3);set(waves,"currentWave",16);set(waves,"warnedWave",15);
        waves.capHugeWaves(15);check(waves.getHugeWaveCount()==15 && waves.getSpawned()==153 && waves.getTotalZombies()==210,"旧20波存档保留生成数和总数");
    }
    private static void bungee()throws Exception{
        GameModel game=selected();game.plant(PlantType.WALL_NUT,2,3);BungeeZombie b=new BungeeZombie(2,900);game.addZombie(b);
        step(game,2.55);check(b.getBungeeState()==BungeeZombie.State.DESCENDING && b.getAltitude()>0,"下降延长而非原先1.5秒瞬间落定");
        step(game,.5);check(b.getBungeeState()==BungeeZombie.State.HOVERING,"放慢后仍正常悬停");
    }
    private static GameModel selected()throws Exception{
        GameModel game=GameModel.survival(19);game.startIntro();step(game,3.6);
        for(PlantType t:new PlantType[]{PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.WALL_NUT,PlantType.LILY_PAD,
                PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.TORCHWOOD,PlantType.CACTUS}){game.toggleSeed(t);}
        check(pvz.SeedTestSupport.confirm(game),"新卡在八槽生存选卡中可用");step(game,3.4);set(game,"sunshine",10000);set(game.getWaves(),"timer",999.0);return game;
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object value,String name,Object data)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.set(value,data);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

package pvz.model;

import java.io.*;
import java.util.*;

/** 原4-10阵容与卡片、自然防守、天气和存档时序；不增加另一套植物/僵尸实现。 */
public final class StormConveyorTest {
    private StormConveyorTest(){ }
    public static void main(String[] args)throws Exception{
        roster();weather();snapshot();
        for(long seed:new long[]{17,42,91}){natural(seed);}
        System.out.println("PASS: storm 4-10 eight native plants, seven enemy types plus flag, 20 batches/two flags/final water ambush/trophy; awake mushrooms; deterministic flashing/rain/pause/save/reset; three natural defenses");
    }
    private static void roster(){
        GameModel g=GameModel.stormChallenge(42);LawnChallenge c=g.getLawnChallenge();
        check(g.isPool() && g.isNight() && g.getBoardRows()==6 && !g.isSurvival() && !g.isRoof(),"独立六路夜间泳池");
        check(g.getGraves().isEmpty() && g.getMowers().size()==6 && g.getSunshine()==0,"无墓碑、六路清扫车、无阳光经济");
        check(g.getSelectablePlants().equals(List.of(PlantType.LILY_PAD,PlantType.SEA_SHROOM,PlantType.MAGNET_SHROOM,PlantType.BLOVER,PlantType.CACTUS,PlantType.STARFRUIT,PlantType.SPLIT_PEA,PlantType.PUMPKIN)),"原4-10八张卡，不加入路灯花或生存特有植物");
        g.startIntro();check(DaveDialogue.levelScene(g)==DaveDialogue.Scene.STORM,"4-10原戴夫对话");
        g.beginDaveDialogue(DaveDialogue.Scene.STORM);g.update(.1);check(g.getIntroTime()==0,"对话冻结开场");g.skipDaveDialogue();step(g,8);
        check(g.getState()==GameState.RUNNING,"巡视后无需选卡进入战斗");
        Set<Class<?>> types=new HashSet<>();Set<PlantType> planted=EnumSet.noneOf(PlantType.class);int huge=0,last=0,thunder=0;
        for(int i=0;i<60000 && g.getState()==GameState.RUNNING;i++){
            for(var p:List.copyOf(c.packets())){
                if(p.x()>=600){continue;}
                int[] cell=defense(g,p.type());
                if(p.type()==PlantType.BLOVER){for(int col=8;col>=0;col--){if(g.canPlantAt(p.type(),0,col)){cell=new int[]{0,col};break;}}}
                if(cell!=null && c.pick(p.x()+1,20) && g.plant(p.type(),cell[0],cell[1])){
                    planted.add(p.type());Plant plant=p.type()==PlantType.LILY_PAD?g.getLilyPad(cell[0],cell[1]):p.type()==PlantType.PUMPKIN?g.getPumpkin(cell[0],cell[1]):g.getPlant(cell[0],cell[1]);
                    check(plant!=null && plant.getClass()==p.type().create(cell[0],cell[1]).getClass(),"共用原植物类");
                    check(!plant.isAsleep() && c.selected()==null && g.getPlantCooldown(p.type())==0,"夜间蘑菇醒着，种一次消耗一张、不加冷却");
                }
            }
            g.update(.02);
            for(Zombie z:g.getZombies()){
                types.add(z.getClass());
                if(z instanceof DiggerZombie || z instanceof PogoZombie || z instanceof JackInTheBoxZombie){check(!g.isWaterRow(z.getRow()) && c.wave()>=10,"特殊陆地僵尸第十批后只出陆路");}
                if(c.wave()<5){check(!g.isWaterRow(z.getRow()),"前四批只有陆路");}
            }
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){huge++;}if(e==GameEvent.FINAL_WAVE){last++;}if(e==GameEvent.STORM_THUNDER){thunder++;}}
            kill(g);
        }
        check(g.getState()==GameState.WON && c.wave()==20 && huge==2 && last==1 && thunder>10,"二十批两旗，一次最后一波，多次雷声");
        check(types.equals(Set.of(NormalZombie.class,ConeheadZombie.class,BucketheadZombie.class,JackInTheBoxZombie.class,BalloonZombie.class,DiggerZombie.class,PogoZombie.class,FlagZombie.class)),"只使用原4-10首轮阵容");
        check(planted.size()==8 && c.ambushSpawned()==3,"实际八卡种植与末波三只水中伏兵");
        check(g.getPuzzleReward()!=null && g.getPuzzleReward().kind()==PuzzleReward.Kind.TROPHY,"统一小游戏奖杯");
        check(g.collectPuzzleReward(),"可拿起奖杯");step(g,8);check(g.isPuzzleRewardInteractive(),"白光后打开领奖页");
        g.reset();check(g.isNight() && g.isPool() && g.getLawnChallenge().wave()==0 && g.getGraves().isEmpty(),"重玩保留夜池与阵容");
    }
    private static void weather(){
        GameModel g=GameModel.stormChallenge(17);g.start();StormWeather w=g.getLawnChallenge().storm();
        Set<Integer> patterns=new HashSet<>();boolean black=false,lit=false,white=false;int thunders=0;
        for(int i=0;i<15000;i++){
            w.update(.02,false,true,g);patterns.add(w.pattern());black|=w.darkness()==255;lit|=w.darkness()<80;white|=w.whiteness()>170;
            check(w.darkness()>=0 && w.darkness()<=255 && w.whiteness()>=0 && w.whiteness()<=255,"透明度有效");
            if(g.drainEvents().contains(GameEvent.STORM_THUNDER)){thunders++;}
        }
        check(patterns.size()==3 && black && lit && white && thunders>20,"三种雷闪、全黑、照亮和白闪");
        g.update(.02);g.togglePause();double elapsed=g.getElapsed(),time=w.elapsed();step(g,2);
        check(g.getElapsed()==elapsed && w.elapsed()>time,"暂停时天气单独推进，战斗和传送带停住");
    }
    private static void snapshot()throws Exception{
        GameModel g=GameModel.stormChallenge(91);g.start();step(g,9);
        ByteArrayOutputStream data=new ByteArrayOutputStream();try(var o=new ObjectOutputStream(data)){o.writeObject(g);}
        GameModel copy;try(var in=new ObjectInputStream(new ByteArrayInputStream(data.toByteArray()))){copy=(GameModel)in.readObject();}
        for(int i=0;i<500;i++){kill(g);kill(copy);g.update(.02);copy.update(.02);
            check(g.getLawnChallenge().storm().darkness()==copy.getLawnChallenge().storm().darkness(),"快照保持天气随机时序");}
        check(g.getLawnChallenge().wave()==copy.getLawnChallenge().wave() && copy.isNight(),"快照保持场景和发怪");
    }
    private static void natural(long seed){
        GameModel g=GameModel.stormChallenge(seed);g.start();int planted=0;
        for(int i=0;i<60000 && g.getState()==GameState.RUNNING;i++){
            if(i%5==0){for(var p:List.copyOf(g.getLawnChallenge().packets())){
                if(p.x()>=600){continue;}int[] cell=defense(g,p.type());
                if(cell!=null && g.getLawnChallenge().pick(p.x()+1,20) && g.plant(p.type(),cell[0],cell[1])){planted++;}
            }}g.update(.02);g.drainEvents();
        }
        check(g.getState()==GameState.WON,"实际卡流合法防守，不能清怪/加钱：seed="+seed+" state="+g.getState()+" wave="+g.getLawnChallenge().wave());
        System.out.println("Natural storm seed="+seed+" time="+g.getElapsed()+" planted="+planted);
    }
    public static int[] defense(GameModel g,PlantType type){
        if(type==PlantType.SEA_SHROOM || type==PlantType.LILY_PAD){
            for(int c=0;c<9;c++){for(int r=2;r<=3;r++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        if(type==PlantType.MAGNET_SHROOM){
            for(int c:new int[]{4,3,5,2,1,0,6,7,8}){for(int r:new int[]{1,4,2,3,0,5}){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        if(type==PlantType.PUMPKIN){
            for(int c=8;c>=0;c--){for(int r=0;r<6;r++){if(g.getPlant(r,c)!=null && g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        if(type==PlantType.BLOVER){
            if(g.getZombies().stream().noneMatch(z->z instanceof BalloonZombie && z.isAlive())){return null;}
            for(int r=0;r<6;r++){for(int c=8;c>=0;c--){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        int[] order=type==PlantType.SPLIT_PEA?new int[]{2,1,3,0,4,5,6,7,8}:new int[]{0,1,2,3,4,5,6,7,8};
        for(int c:order){for(int r:new int[]{0,5,1,4,2,3}){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}
        return null;
    }
    private static void kill(GameModel g){for(Zombie z:List.copyOf(g.getZombies())){z.takeDamage(100000);}}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

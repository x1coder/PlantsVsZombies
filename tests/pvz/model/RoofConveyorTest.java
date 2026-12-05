package pvz.model;

import java.io.*;
import java.util.*;

/** 白天屋顶单格传送带、全部屋顶类型、三旗、共用角色与整局自然卡流。 */
public final class RoofConveyorTest {
    private RoofConveyorTest(){ }
    public static void main(String[] args)throws Exception{
        placement();waves();snapshot();
        for(long seed:new long[]{17,42,91}){natural(seed);}
        System.out.println("PASS: daytime roof eight native cards/single-cell planting/pots, all original roof enemies including thrown imp, thirty batches/three flags, original roof letter pickup/black fade/page, pause/reset/deterministic save and three natural defenses");
    }
    private static void placement(){
        GameModel g=GameModel.roofConveyor(17);ColumnChallenge c=g.getColumnChallenge();
        check(g.isRoof() && !g.isPool() && !g.isNight() && !g.isSurvival() && g.getBossBattle()==null && c.isRoofDefense(),"独立白天屋顶，无Boss或生存进度");
        check(c.wave()==0 && c.singlePlant() && g.getSeedDeck().equals(RoofConveyorRules.PLANTS) && g.getSunshine()==0,"新局从第一批开始，八种卡免费种植");
        for(int r=0;r<5;r++){for(int col=0;col<9;col++){check((g.getFlowerPot(r,col)!=null)==(col<5),"每行左五格预置公共花盆");}}
        g.startIntro();check(DaveDialogue.levelScene(g)==null,"不杜撰新的屋顶终战戴夫对话");step(g,8);check(g.getState()==GameState.RUNNING,"正常巡视、无选卡");
        step(g,1);var p=c.packets().get(0);check(p.type()==PlantType.CABBAGE_PULT && c.pick(p.x()+2,20),"拿到实际卡");
        check(!c.plant(g,2,8) && c.selected()==p,"没有花盆不能种，卡不消失");
        check(c.plant(g,2,0) && c.selected()==null && g.getPlant(2,0) instanceof CabbagePult,"同一公共卷心菜投手");
        for(int r=0;r<5;r++){check((g.getPlant(r,0)!=null)==(r==2),"只种一格，不能整列复制");}
        check(g.getPlantCooldown(PlantType.CABBAGE_PULT)==0 && g.getSunshine()==0,"不产生费用或冷却");
        Set<PlantType> planted=EnumSet.of(PlantType.CABBAGE_PULT);
        for(int i=0;i<20000 && planted.size()<8;i++){
            for(Zombie z:List.copyOf(g.getZombies())){z.takeDamage(100000);}
            for(var packet:List.copyOf(c.packets())){
                if(packet.x()>590){continue;}int[] cell=defense(g,packet.type());
                if(packet.type()==PlantType.JALAPENO || packet.type()==PlantType.SQUASH){
                    for(int r=0;r<5;r++){for(int col=0;col<9;col++){if(g.canPlantAt(packet.type(),r,col)){cell=new int[]{r,col};break;}}if(cell!=null){break;}}
                }
                if(cell!=null && c.pick(packet.x()+2,20) && c.plant(g,cell[0],cell[1])){planted.add(packet.type());}
            }g.update(.02);g.drainEvents();
        }
        check(planted.size()==8,"八种实际卡均可使用");
        g.reset();check(g.getColumnChallenge().isRoofDefense() && g.getColumnChallenge().wave()==0 && g.getFlowerPot(4,4)!=null && g.getFlowerPot(4,5)==null,"重玩保持模式与花盆布局");
    }
    private static void waves(){
        GameModel g=GameModel.roofConveyor(42);g.start();Set<Class<?>> types=new HashSet<>();int huge=0,last=0;
        for(int i=0;i<60000 && g.getState()==GameState.RUNNING;i++){
            g.update(.02);
            for(Zombie z:List.copyOf(g.getZombies())){
                types.add(z.getClass());
                if(z instanceof GargantuarZombie garg){
                    if(garg.getHealth()>1500){garg.takeDamage(1600);}
                    if(!garg.carriesImp()){garg.takeDamage(100000);}
                }else{z.takeDamage(100000);}
            }
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){huge++;}if(e==GameEvent.FINAL_WAVE){last++;}}
        }
        check(types.equals(Set.of(NormalZombie.class,ConeheadZombie.class,PoleVaultingZombie.class,BucketheadZombie.class,FootballZombie.class,
                JackInTheBoxZombie.class,PogoZombie.class,BungeeZombie.class,LadderZombie.class,CatapultZombie.class,GargantuarZombie.class,ImpZombie.class,FlagZombie.class)),"覆盖全部屋顶类型，小鬼由巨人抛出");
        check(g.getState()==GameState.WON && g.getColumnChallenge().wave()==30 && huge==3 && last==1,"三十批、三次大波、最后一波一次");
        check(g.getPuzzleReward().kind()==PuzzleReward.Kind.NOTE_ROOF && g.getAwardPlants().isEmpty(),"白天屋顶5-9结尾为原警告纸条，不发植物");
        check(g.collectPuzzleReward(),"点击纸条");step(g,3.1);check(!g.drainEvents().contains(GameEvent.PUZZLE_LIGHT),"纸条黑场不混入奖杯白光声音");step(g,4);
        check(g.isPuzzleRewardInteractive(),"完整纸条页，可重玩或返回");
    }
    private static void snapshot()throws Exception{
        GameModel g=GameModel.roofConveyor(91);g.start();step(g,9);g.togglePause();double t=g.getElapsed(),x=g.getColumnChallenge().packets().get(0).x();step(g,2);
        check(g.getElapsed()==t && x==g.getColumnChallenge().packets().get(0).x(),"暂停停止战斗与传送带");g.togglePause();
        ByteArrayOutputStream data=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(data)){out.writeObject(g);}
        GameModel copy;try(var in=new ObjectInputStream(new ByteArrayInputStream(data.toByteArray()))){copy=(GameModel)in.readObject();}
        for(int i=0;i<300;i++){for(Zombie z:g.getZombies()){z.takeDamage(100000);}for(Zombie z:copy.getZombies()){z.takeDamage(100000);}g.update(.02);copy.update(.02);}
        check(copy.getColumnChallenge().isRoofDefense() && copy.getColumnChallenge().wave()==g.getColumnChallenge().wave(),"快照保持白天屋顶和批次");
        for(int i=0;i<g.getColumnChallenge().packets().size();i++){
            var a=g.getColumnChallenge().packets().get(i);var b=copy.getColumnChallenge().packets().get(i);check(a.type()==b.type() && a.x()==b.x(),"快照继续相同卡流");
        }
    }
    private static void natural(long seed){
        GameModel g=GameModel.roofConveyor(seed);g.start();int plants=0;
        for(int i=0;i<60000 && g.getState()==GameState.RUNNING;i++){
            if(i%5==0){for(var p:List.copyOf(g.getColumnChallenge().packets())){
                if(p.x()>590){continue;}int[] cell=defense(g,p.type());if(cell!=null && g.getColumnChallenge().pick(p.x()+2,20) && g.getColumnChallenge().plant(g,cell[0],cell[1])){plants++;}
            }}g.update(.02);g.drainEvents();
        }
        check(g.getState()==GameState.WON,"自然发卡正常防守：seed="+seed+" state="+g.getState()+" wave="+g.getColumnChallenge().wave());
        System.out.println("Natural roof seed="+seed+" time="+g.getElapsed()+" plants="+plants);
    }
    public static int[] defense(GameModel g,PlantType type){
        if(type==PlantType.FLOWER_POT){for(int c=0;c<9;c++){for(int r=0;r<5;r++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;}
        if(type==PlantType.UMBRELLA_LEAF){
            for(int c:new int[]{1,4,7}){for(int r:new int[]{1,3}){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}return null;
        }
        if(type==PlantType.JALAPENO || type==PlantType.SQUASH){
            Zombie target=null;double score=0;
            for(Zombie z:g.getZombies()){
                if(!z.isEnemy() || z.getX()>800 || z instanceof BungeeZombie){continue;}
                double priority=(z instanceof GargantuarZombie?800:z instanceof CatapultZombie?500:z instanceof FootballZombie?350:0)+900-z.getX();
                if(priority>score){score=priority;target=z;}
            }
            if(target==null || score<450){return null;}int row=target.getRow();
            if(type==PlantType.SQUASH){for(int c=7;c>=0;c--){if((c+.5)*94<target.getX()+20 && g.canPlantAt(type,row,c)){return new int[]{row,c};}}}
            else{for(int c=8;c>=0;c--){if(g.canPlantAt(type,row,c)){return new int[]{row,c};}}}return null;
        }
        int[] cols=type==PlantType.TALL_NUT?new int[]{6,5,7,8}:type==PlantType.MELON_PULT?new int[]{3,2,4,1,0,5,7,8}:
                type==PlantType.KERNEL_PULT?new int[]{2,1,3,0,4,5,7,8}:new int[]{0,1,2,3,4,5,7,8};
        for(int c:cols){for(int r=0;r<5;r++){
            if((r==1 || r==3) && (c==1 || c==4 || c==7)){continue;}
            if(g.canPlantAt(type,r,c)){return new int[]{r,c};}
        }}return null;
    }
    private static void step(GameModel g,double s){for(int i=0;i<(int)Math.round(s/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

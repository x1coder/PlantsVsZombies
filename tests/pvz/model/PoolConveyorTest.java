package pvz.model;

import java.io.*;
import java.util.*;

/** 实际发卡、合法种植、三旗阵容和泳池末波伏兵；另用正常卡片防守完整局。 */
public final class PoolConveyorTest {
    private PoolConveyorTest(){ }
    public static void main(String[] args)throws Exception{
        cards();waves();snapshot();oldSnapshotDefaults();
        for(long seed:new long[]{17,42,91}){natural(seed);}
        System.out.println("PASS: pool 3-10 six rows/eight native plants/free exact-card placement; 30 batches/three flags and final water ambush; original enemy gates/land-water separation/ice-only four-rider sled; trophy reward/white fade; pause/reset/save and three natural defenses");
    }
    private static void cards(){
        GameModel g=GameModel.poolChallenge(17);LawnChallenge c=g.getLawnChallenge();
        check(g.isPool() && !g.isSurvival() && !g.isRoof() && !g.isNight() && g.getBoardRows()==6,"独立白天泳池，不进入生存存档");
        check(g.getMowers().size()==6 && g.getGraves().isEmpty(),"六辆清扫车，无墓碑");
        check(g.getSunshine()==0 && g.getSeedDeck().equals(List.of(PlantType.LILY_PAD,PlantType.SQUASH,PlantType.THREEPEATER,PlantType.TANGLE_KELP,PlantType.JALAPENO,PlantType.SPIKEWEED,PlantType.TORCHWOOD,PlantType.TALL_NUT)),"原3-10八张植物，无阳光经济");
        g.startIntro();step(g,7.9);check(g.getState()==GameState.RUNNING && !g.isChoosingSeeds() && DaveDialogue.levelScene(g)==null,"巡视结束直接开战，无选卡或戴夫");
        check(!g.plant(PlantType.THREEPEATER,1,0),"必须拿传送带上的实际卡片");
        Set<PlantType> planted=EnumSet.noneOf(PlantType.class);boolean testedSupport=false;
        for(int tick=0;tick<20000 && g.getState()==GameState.RUNNING && planted.size()<8;tick++){
            kill(g);
            for(var p:List.copyOf(c.packets())){
                if(p.x()>=600){continue;}
                if(p.type()==PlantType.THREEPEATER && !testedSupport){
                    c.pick(p.x()+1,20);check(!g.plant(p.type(),2,8) && c.selected()==p,"水中缺少莲叶不能种陆生植物，不吞卡");c.cancel();testedSupport=true;
                }
                int[] cell=legalCell(g,p.type());if(cell==null){continue;}
                g.drainEvents();
                if(c.pick(p.x()+1,20) && g.plant(p.type(),cell[0],cell[1])){
                    Plant actual=p.type()==PlantType.LILY_PAD?g.getLilyPad(cell[0],cell[1]):g.getPlant(cell[0],cell[1]);
                    check(actual.getClass()==p.type().create(cell[0],cell[1]).getClass(),"使用其他模式的公共植物类");
                    check(c.selected()==null && g.getSunshine()==0 && g.getPlantCooldown(p.type())==0,"消耗单张卡，独立免费、不加冷却");planted.add(p.type());
                    check(g.drainEvents().contains(g.isWaterRow(cell[0])?GameEvent.PLANT_WATER:GameEvent.PLANT),"水格沿用水中种植声，陆路沿用草地种植声");
                }
            }
            g.update(.02);
        }
        check(planted.size()==8 && testedSupport,"八种植物都通过实际传送带种下");
    }
    private static int[] legalCell(GameModel g,PlantType type){
        if(type==PlantType.LILY_PAD || type==PlantType.TANGLE_KELP){for(int r=2;r<=3;r++)for(int c=0;c<8;c++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}
        else{for(int r:new int[]{5,4,1,0,3,2})for(int c=0;c<8;c++){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}}
        return null;
    }
    private static void waves(){
        GameModel g=GameModel.poolChallenge(42);g.start();Set<Class<?>> types=new HashSet<>();Set<String> ambushCells=new HashSet<>();
        int huge=0,last=0,wins=0;boolean pending=false;
        for(int i=0;i<60000 && g.getState()==GameState.RUNNING;i++){
            g.layIce(0,650);g.layIce(5,650);g.update(.02);
            for(Zombie z:g.getZombies()){
                types.add(z.getClass());
                if(z instanceof Zomboni || z instanceof BobsledZombie){check(!g.isWaterRow(z.getRow()),"车辆只能上陆路");}
                if(z instanceof BobsledZombie){check(g.getIceRemaining(z.getRow())>0,"雪橇只在已有冰道生成");}
                if(z instanceof SnorkelZombie || z instanceof DolphinRiderZombie){check(g.isWaterRow(z.getRow()),"潜水、海豚只在水路");}
                if(z instanceof SnorkelZombie || z instanceof DolphinRiderZombie || z instanceof Zomboni || z instanceof BobsledZombie){check(g.getLawnChallenge().wave()>=10,"原特殊敌人第十批起出现");}
                if(z.isRisingFromGrave()){
                    check(g.isWaterRow(z.getRow()) && z.getX()>=5*94 && z.getX()<9*94,"伏兵在水池右四列");
                    ambushCells.add(z.getRow()+":"+(int)(z.getX()/94));
                }
            }
            if(g.getLawnChallenge().wave()==30 && !g.getLawnChallenge().finished()){pending=true;check(g.getState()==GameState.RUNNING,"等待末波伏兵，不能提前结算");}
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){huge++;}if(e==GameEvent.FINAL_WAVE){last++;}if(e==GameEvent.WIN){wins++;}}
            kill(g);
        }
        check(g.getState()==GameState.WON && huge==3 && last==1 && wins==1,"三旗三次预警、一次最后一波和一次胜利");
        check(types.equals(Set.of(NormalZombie.class,ConeheadZombie.class,BucketheadZombie.class,SnorkelZombie.class,Zomboni.class,BobsledZombie.class,DolphinRiderZombie.class,FlagZombie.class)),"只有原3-10阵容，泳圈共用普通/路障/铁桶实体");
        check(pending && ambushCells.size()==3 && g.getLawnChallenge().ambushSpawned()==3,"末波2.1秒后在三个不同水格浮出伏兵");
        PuzzleReward reward=g.getPuzzleReward();check(reward.kind()==PuzzleReward.Kind.TROPHY && !reward.isPlant() && !reward.isNote(),"泳池小游戏与其他小游戏统一奖杯");
        check(g.getAwardPlants().isEmpty() && !g.isCampaignCompleted() && !g.collectRewardPacket(),"不改变冒险解锁或进度");
        check(g.collectPuzzleReward() && !g.collectPuzzleReward(),"卡片只领取一次");step(g,3.2);
        check(g.drainEvents().contains(GameEvent.PUZZLE_LIGHT) && !reward.pageVisible(),"卡片移向中央，播放白光声音，未提前开结果页");
        step(g,4.8);check(g.isPuzzleRewardInteractive(),"完整白场和奖励页淡入后开放重玩");
        g.reset();check(g.getBoardRows()==6 && g.getLawnChallenge().isPool() && g.getLawnChallenge().wave()==0 && g.getPuzzleReward()==null,"重玩保留六路泳池，重置奖励和出怪");
    }
    private static void snapshot()throws Exception{
        GameModel g=GameModel.poolChallenge(91);g.start();step(g,9);g.togglePause();double x=g.getLawnChallenge().packets().get(0).x();step(g,1);
        check(Math.abs(g.getElapsed()-9)<1e-8 && x==g.getLawnChallenge().packets().get(0).x(),"暂停时传送带和战斗一起停");g.togglePause();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}
        GameModel copy;try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){copy=(GameModel)in.readObject();}
        for(int i=0;i<500;i++){kill(g);kill(copy);g.update(.02);copy.update(.02);}
        check(copy.isPool() && copy.getBoardRows()==6 && copy.getLawnChallenge().waveCount()==30,"快照恢复池塘维度和三旗设置");
        var a=g.getLawnChallenge().packets();var b=copy.getLawnChallenge().packets();check(a.size()==b.size(),"随机卡流长度一致");
        for(int i=0;i<a.size();i++){check(a.get(i).type()==b.get(i).type() && a.get(i).x()==b.get(i).x(),"快照延续相同卡流和位置");}
    }
    private static void natural(long seed){
        GameModel g=GameModel.poolChallenge(seed);g.start();
        for(int tick=0;tick<60000 && g.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){for(var p:List.copyOf(g.getLawnChallenge().packets())){
                if(p.x()>=600){continue;}int[] cell=defense(g,p.type());if(cell!=null && g.getLawnChallenge().pick(p.x()+1,20)){g.plant(p.type(),cell[0],cell[1]);}
            }g.getLawnChallenge().cancel();}
            g.update(.02);
        }
        check(g.getState()==GameState.WON,"仅用自然卡流防守，不清怪、不改钱或车：seed="+seed+" state="+g.getState()+" batch="+g.getLawnChallenge().wave());
        System.out.printf(Locale.ROOT,"Pool seed%d natural victory %.2fs, defeated %d%n",seed,g.getElapsed(),g.getDefeated());
    }
    private static void oldSnapshotDefaults()throws Exception{
        // 旧快照中没有泳池伏兵倒计时，Java反序列化会把新字段设为0。
        var clock=LawnChallenge.class.getDeclaredField("ambushClock");clock.setAccessible(true);
        for(boolean night:new boolean[]{false,true}){
            GameModel game=GameModel.lawnChallenge(17,night);game.start();clock.setDouble(game.getLawnChallenge(),0);
            game.update(.02);check(game.getLawnChallenge().ambushSpawned()==0 && game.getZombies().isEmpty(),"旧昼夜草坪快照不能突然出现水中伏兵");
        }
    }
    /** 界面检查也使用同一份合法防守策略，通过真实鼠标放下实际发来的卡。 */
    public static int[] defense(GameModel g,PlantType type){
        if(type==PlantType.JALAPENO || type==PlantType.SQUASH || type==PlantType.TANGLE_KELP){
            Zombie best=null;double danger=0;
            for(Zombie z:g.getZombies()){
                if(!z.isEnemy() || z.getX()>800 || type==PlantType.TANGLE_KELP && !g.isWaterRow(z.getRow())){continue;}
                double score=900-z.getX();if(type==PlantType.JALAPENO){for(Zombie other:g.getZombies()){if(other.isEnemy() && other.getRow()==z.getRow()){score+=80;}}}
                if(score>danger){danger=score;best=z;}
            }
            if(best==null || type==PlantType.JALAPENO && danger<680){return null;}
            int col=Math.max(0,Math.min(8,(int)(best.getX()/94)));
            for(int c: type==PlantType.JALAPENO?new int[]{0,1,2,3,4,5,6,7,8}:new int[]{col,col-1,col+1}){if(g.canPlantAt(type,best.getRow(),c)){return new int[]{best.getRow(),c};}}
            return null;
        }
        if(type==PlantType.LILY_PAD){for(int c:new int[]{6,0,1,2,3,4,5,7,8})for(int r:new int[]{2,3}){if(g.canPlantAt(type,r,c)){return new int[]{r,c};}}return null;}
        int[] cols=type==PlantType.THREEPEATER?new int[]{0,1,2,3,4,5}:type==PlantType.TORCHWOOD?new int[]{5,4,6}:type==PlantType.TALL_NUT?new int[]{6,7}:new int[]{7,8,6};
        int[] rows=type==PlantType.THREEPEATER?new int[]{1,4,2,3,0,5}:new int[]{2,3,0,5,1,4};int[] chosen=null;double lowest=1e9;
        for(int r:rows){double strength=0;
            for(int c=0;c<9;c++){Plant p=g.getPlant(r,c);if(p!=null && p.getType()==type){strength++;}}
            if(type==PlantType.THREEPEATER){strength+=(r==1 || r==4)?0:r==2 || r==3?3:6;}
            for(int c:cols){if(g.canPlantAt(type,r,c) && strength<lowest){lowest=strength;chosen=new int[]{r,c};break;}}
        }return chosen;
    }
    private static void kill(GameModel game){for(Zombie z:game.getZombies()){z.takeDamage(1_000_000);}}
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

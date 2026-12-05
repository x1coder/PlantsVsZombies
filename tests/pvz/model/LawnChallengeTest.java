package pvz.model;

import java.io.*;
import java.util.*;

/** 检查真实传送带操作和整局出怪，不用另一套角色模拟战斗。 */
public final class LawnChallengeTest {
    private LawnChallengeTest(){ }
    public static void main(String[] args)throws Exception{
        cards();pauseAndSave();waves();loss();
        for(long seed:new long[]{17,42,91}){naturalDefense(seed);}
        System.out.println("PASS: lawn 1-10 seven-card conveyor, zero sun/cooldowns, exact-card spending, invalid-cell retention, five mowers, frozen intro/pause, deterministic snapshot, all five zombie kinds, twenty batches/two warnings/final cue, corpse cleanup and independent trophy/loss");
    }
    private static void cards(){
        GameModel g=GameModel.lawnChallenge(17);LawnChallenge c=g.getLawnChallenge();
        check(!g.isRoof() && !g.isPool() && !g.isNight() && g.getBoardRows()==5 && g.getMowers().size()==5,"标准五路白天草坪和五辆车");
        check(g.getSunshine()==0 && g.getSeedDeck().equals(LawnChallenge.PLANTS) && c.packets().isEmpty(),"七种植物，开局空传送带，无阳光");
        g.startIntro();step(g,7.9);check(g.getState()==GameState.RUNNING && !g.isChoosingSeeds() && c.wave()==0,"巡视结束直接开战，开场不推进出怪");
        check(!g.plant(PlantType.PEASHOOTER,2,0),"不能绕过传送带直接种植");
        step(g,4.8);check(c.packets().size()==2,"每四秒一张，前两张已进入传送带");
        var p=c.packets().get(0);check(c.pick(p.x()+4,20),"拿起实际卡片");int count=c.packets().size();
        check(!g.plant(p.type(),-1,0) && c.selected()==p && c.packets().size()==count,"非法格保留手牌");
        check(!g.plant(PlantType.SUNFLOWER,1,0) && c.selected()==p,"不能换成传送带外植物");
        check(g.plant(p.type(),2,0) && g.getPlant(2,0).getClass()==p.type().create(2,0).getClass(),"真实公共植物类");
        check(c.packets().size()==count-1 && c.selected()==null && g.getSunshine()==0 && g.getPlantCooldown(p.type())==0,"只消耗选中的一张，不扣阳光或加冷却");
        var second=c.packets().get(0);check(c.pick(second.x()+4,20),"换取第二张");
        check(!g.plant(second.type(),2,0) && c.selected()==second,"占用格不吞卡");
        c.cancel();check(c.selected()==null && c.packets().contains(second),"右键放回");
        check(g.shovel(2,0) && g.getPlant(2,0)==null,"公共铲除规则");
        GameModel full=GameModel.lawnChallenge(3);full.start();for(int i=0;i<6000;i++){kill(full);full.update(.02);}
        check(full.getLawnChallenge().packets().size()==10 && full.getSuns().isEmpty(),"十张满带停止新增，不自动掉阳光");
        var packets=full.getLawnChallenge().packets();for(int i=1;i<packets.size();i++){check(packets.get(i).x()-packets.get(i-1).x()>=50,"卡片不相互重叠");}
        check(packets.get(9).x()+LawnChallenge.CARD_WIDTH<=LawnChallenge.BELT_RIGHT,"十张满带全部装进卡槽");
    }
    private static void pauseAndSave()throws Exception{
        GameModel g=GameModel.lawnChallenge(41);g.start();step(g,13);g.togglePause();
        double x=g.getLawnChallenge().packets().get(0).x(),elapsed=g.getElapsed();step(g,3);
        check(g.getElapsed()==elapsed && g.getLawnChallenge().packets().get(0).x()==x,"暂停传送带、战斗和出怪时间");g.togglePause();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(ObjectOutputStream o=new ObjectOutputStream(bytes)){o.writeObject(g);}
        GameModel copy;try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){copy=(GameModel)in.readObject();}
        for(int i=0;i<500;i++){kill(g);kill(copy);g.update(.02);copy.update(.02);}
        check(g.getLawnChallenge().wave()==copy.getLawnChallenge().wave() && g.getZombies().size()==copy.getZombies().size(),"快照恢复相同出怪");
        var a=g.getLawnChallenge().packets();var b=copy.getLawnChallenge().packets();check(a.size()==b.size(),"相同传送带长度");
        for(int i=0;i<a.size();i++){check(a.get(i).type()==b.get(i).type() && a.get(i).x()==b.get(i).x(),"相同卡片与位置");}
        GameModel other=GameModel.lawnChallenge(42);other.start();step(other,13);
        check(!a.stream().map(LawnChallenge.Packet::type).toList().equals(other.getLawnChallenge().packets().stream().map(LawnChallenge.Packet::type).toList()),"不同新局独立随机");
    }
    private static void waves(){
        GameModel g=GameModel.lawnChallenge(2);g.start();Set<Class<?>> kinds=new HashSet<>();
        int warnings=0,finals=0,wins=0,max=0;boolean waitedForDeath=false;
        for(int i=0;i<60000 && g.getState()!=GameState.WON;i++){
            g.update(.02);max=Math.max(max,g.getZombies().size());
            for(Zombie z:g.getZombies()){kinds.add(z.getClass());}
            if(g.getLawnChallenge().finished() && g.getState()==GameState.RUNNING){waitedForDeath=true;}
            kill(g);
            for(GameEvent e:g.drainEvents()){if(e==GameEvent.HUGE_WAVE){warnings++;}if(e==GameEvent.FINAL_WAVE){finals++;}if(e==GameEvent.WIN){wins++;}}
        }
        check(g.getState()==GameState.WON && g.getLawnChallenge().wave()==20,"完整二十批终战可清场结算");
        check(warnings==2 && finals==1 && wins==1 && max>=8 && waitedForDeath,"两次大波、一声末波、一声胜利，等死亡结束");
        check(kinds.equals(Set.of(NormalZombie.class,ConeheadZombie.class,PoleVaultingZombie.class,BucketheadZombie.class,FlagZombie.class)),"全部草坪敌人，不能混入夜间或生存特有敌人");
        check(!g.isCampaignCompleted() && g.getAwardPlants().isEmpty() && !g.collectRewardPacket(),"不篡改冒险解锁");
        check(g.getLawnChallenge().claim(g) && !g.getLawnChallenge().claim(g),"小游戏奖杯只能领一次");
        step(g,2);check(g.getLawnChallenge().wave()==20,"结算后不再出怪");
    }
    private static void loss(){
        GameModel g=GameModel.lawnChallenge(1);g.start();g.addZombie(new NormalZombie(2,GameConfig.HOUSE_ENTRY_X-1));step(g,.04);
        check(g.getState()==GameState.LOST && !g.isLossInteractive(),"进房屋进入失败演出");step(g,11);
        check(g.isLossInteractive() && g.drainEvents().contains(GameEvent.LOSE),"失败叫声和重玩时机沿用公共规则");
    }
    /** 只用实际发到的卡与正常小推车守完整局，避免只测“清空全部敌人”的假通关。 */
    private static void naturalDefense(long seed){
        GameModel g=GameModel.lawnChallenge(seed);g.start();
        for(int tick=0;tick<60000 && g.getState()==GameState.RUNNING;tick++){
            if(tick%5==0){
                for(var packet:List.copyOf(g.getLawnChallenge().packets())){
                    if(packet.x()>=LawnChallenge.BELT_RIGHT-2){continue;}
                    int[] cell=defenseCell(g,packet.type());if(cell==null){continue;}
                    if(g.getLawnChallenge().pick(packet.x()+1,20)){g.plant(packet.type(),cell[0],cell[1]);}
                }
                g.getLawnChallenge().cancel();
            }
            g.update(.02);
        }
        check(g.getState()==GameState.WON,"真实七卡防守可通关 seed="+seed+"，当前状态="+g.getState()+"，批次="+g.getLawnChallenge().wave());
        System.out.printf(Locale.ROOT,"Lawn seed%d: natural conveyor victory at %.2fs, %d suns%n",seed,g.getElapsed(),g.getSunshine());
    }
    private static int[] defenseCell(GameModel g,PlantType type){
        if(type==PlantType.CHERRY_BOMB){
            Zombie best=null;int most=0;for(Zombie z:g.getZombies()){
                if(!z.isEnemy() || z.getX()>780){continue;}int n=0;
                for(Zombie other:g.getZombies()){if(other.isEnemy() && Math.abs(other.getRow()-z.getRow())<=1 && Math.abs(other.getX()-z.getX())<135){n++;}}
                if(n>most){best=z;most=n;}
            }
            if(best==null || most<3 && best.getX()>300){return null;}
            int col=Math.max(0,Math.min(8,(int)(best.getX()/GameConfig.CELL_WIDTH)));
            for(int offset:new int[]{0,-1,1}){int c=col+offset;if(g.canPlantAt(type,best.getRow(),c)){return new int[]{best.getRow(),c};}}return null;
        }
        boolean shooter=type==PlantType.PEASHOOTER || type==PlantType.REPEATER || type==PlantType.SNOW_PEA;
        int[] cols=shooter?new int[]{0,1,2,3,4}:type==PlantType.WALL_NUT?new int[]{6,5,7}:
                type==PlantType.CHOMPER?new int[]{7,8,5}:new int[]{5,7,8,4};
        int[] chosen=null;double lowest=Double.POSITIVE_INFINITY;
        for(int row=0;row<5;row++){
            double strength=0;for(int col=0;col<9;col++){
                Plant p=g.getPlant(row,col);if(p==null){continue;}
                if(shooter){if(p instanceof Peashooter){strength+=p instanceof Repeater?2:1;if(type==PlantType.SNOW_PEA && p instanceof SnowPea){strength+=4;}}}
                else if(p.getType()==type){strength+=3;}
            }
            double nearest=900;for(Zombie z:g.getZombies()){if(z.isEnemy() && z.getRow()==row){nearest=Math.min(nearest,z.getX());}}
            double score=strength+nearest/1800;
            for(int col:cols){if(g.canPlantAt(type,row,col) && score<lowest){lowest=score;chosen=new int[]{row,col};break;}}
        }
        return chosen;
    }
    private static void kill(GameModel g){for(Zombie z:g.getZombies()){z.takeDamage(1_000_000);}}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

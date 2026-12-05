package pvz.model;

import java.util.*;

public final class NightConveyorTest {
    private NightConveyorTest(){ }
    public static void main(String[] args){
        setup();clear();timeline();
        System.out.println("PASS: night 2-10 seven mushroom cards/weights, thirteen unique graves/right six columns, awake shared plants/free exact-card placement, no newspaper/bucket/pole, twenty waves/two flags/final thirteen grave ambushes, shared trophy pickup/six-second white/lightfill timeline");
    }
    private static void setup(){
        GameModel game=GameModel.lawnChallenge(17,true);LawnChallenge mode=game.getLawnChallenge();
        check(game.isNight() && !game.isPool() && !game.isRoof() && game.getMowers().size()==5,"夜间五路五辆车");
        check(mode.plants().equals(LawnChallenge.NIGHT_PLANTS) && game.getGraves().size()==13,"七卡十三墓碑");
        Set<Integer> cells=new HashSet<>();for(var grave:game.getGraves()){check(grave.col()>=3 && grave.col()<9 && cells.add(grave.row()*9+grave.col()),"墓碑在右六列且不重叠");}
        game.startIntro();step(game,7.9);check(game.getState()==GameState.RUNNING && !game.isChoosingSeeds(),"预览后直接传送带");
        Set<PlantType> cards=new HashSet<>();
        for(int tick=0;tick<15000 && cards.size()<7;tick++){
            for(Zombie z:game.getZombies()){z.takeDamage(1_000_000);}
            for(var packet:List.copyOf(mode.packets())){
                if(packet.x()>599){continue;}int row=0,col=0;
                if(packet.type()==PlantType.GRAVE_BUSTER){if(game.getGraves().isEmpty()){continue;}var g=game.getGraves().get(0);row=g.row();col=g.col();}
                else{for(int r=0;r<5;r++){if(game.canPlantAt(packet.type(),r,0)){row=r;break;}}}
                if(mode.pick(packet.x()+1,20) && game.plant(packet.type(),row,col)){
                    cards.add(packet.type());Plant p=game.getPlant(row,col);check(p.getClass()==packet.type().create(row,col).getClass() && !p.isAsleep(),"同一植物类，夜间直接工作");
                    if(packet.type()!=PlantType.GRAVE_BUSTER){game.shovel(row,col);}
                    check(game.getSunshine()==0 && game.getPlantCooldown(packet.type())==0,"免费且不改冷却");
                }
            }
            mode.cancel();game.update(.02);
        }
        check(cards.containsAll(LawnChallenge.NIGHT_PLANTS),"七种卡都能实际发出并种植");
    }
    private static void clear(){
        GameModel game=GameModel.lawnChallenge(91,true);game.start();Set<Class<?>> enemies=new HashSet<>();int huge=0,last=0;
        for(int i=0;i<60000 && game.getState()==GameState.RUNNING;i++){
            game.update(.02);for(Zombie z:game.getZombies()){enemies.add(z.getClass());z.takeDamage(1_000_000);}
            for(GameEvent e:game.drainEvents()){if(e==GameEvent.HUGE_WAVE){huge++;}if(e==GameEvent.FINAL_WAVE){last++;}}
        }
        check(game.getState()==GameState.WON && game.getLawnChallenge().wave()==20 && huge==2 && last==1,"完整二十批两面旗帜");
        check(enemies.containsAll(Set.of(NormalZombie.class,ConeheadZombie.class,ScreenDoorZombie.class,FootballZombie.class,DancingZombie.class,FlagZombie.class)),"原夜间终战阵容全部出现");
        check(!enemies.contains(NewspaperZombie.class) && !enemies.contains(BucketheadZombie.class) && !enemies.contains(PoleVaultingZombie.class),"不加入原2-10排除的敌人");
        check(game.getGraveSpawned()==13 && game.getGraves().size()==13,"末波每块剩余墓碑出伏兵，不额外乱长墓碑");
        check(game.getPuzzleReward().kind()==PuzzleReward.Kind.TROPHY && game.collectPuzzleReward(),"夜间终战改为同一座奖杯");
        step(game,3.5);check(!game.isPuzzleRewardInteractive() && game.getPuzzleReward().travel()==1,"奖杯移向中央，未提前开结果页");
        step(game,4.4);check(game.isPuzzleRewardInteractive() && !game.isCampaignCompleted(),"白光与奖杯奖励页完成，独立小游戏不解锁冒险");
    }
    private static void timeline(){
        PuzzleReward cup=new PuzzleReward(PuzzleReward.Kind.TROPHY,false);check(cup.collect() && !cup.collect(),"奖杯只收一次");
        check(!cup.update(2.99) && cup.update(.02) && !cup.update(.01),"3秒lightfill只触发一次");
        cup.update(1.98);check(Math.abs(cup.fade()-.5)<.001 && cup.travel()==1 && cup.scale()==2,"5秒位置居中、双倍大小和半透明白场");
        cup.update(1);check(cup.pageVisible() && cup.revealFade()>.99 && !cup.interactive(),"6秒切换奖励页，白色淡入");
        cup.update(1.81);check(cup.interactive() && cup.revealFade()==0,"完整显示后开放结果按钮");
    }
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

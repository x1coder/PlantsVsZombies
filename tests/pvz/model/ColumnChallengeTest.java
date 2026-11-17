package pvz.model;

import java.util.List;

public final class ColumnChallengeTest {
    private ColumnChallengeTest(){}
    public static void main(String[] args){
        placementAndMagnet();
        conveyorRefill();
        gargantuarSmash();
        roofEntranceAndDefeat();
        waves();
        System.out.println("PASS: roof conveyor refill, planting, pot squash, offscreen entry, chimney defeat and three flag waves");
    }

    private static void conveyorRefill(){
        GameModel game=GameModel.columnChallenge(17);game.start();
        ColumnChallenge mode=game.getColumnChallenge();
        step(game,7);check(mode.packets().size()==6,"保留固定的六张开局卡");
        step(game,.8);check(mode.packets().size()==7,"开局约7.5秒就开始补卡");
        step(game,12.3);check(mode.packets().size()==8,"后续持续补卡");
        PlantType[] spend={PlantType.POTATO_MINE,PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.MAGNET_SHROOM};
        for(int col=0;col<spend.length;col++){
            pick(mode,spend[col]);check(mode.plant(game,0,col),"可以种掉开局卡");
        }
        pick(mode,PlantType.COFFEE_BEAN);check(mode.plant(game,0,3),"咖啡豆立即从传送带扣除");
        check(mode.packets().size()==3,"用掉五张后传送带剩三张");
        step(game,7.7);check(mode.packets().size()==4,"卡少后不沿用库存多时的长间隔");
    }

    private static void gargantuarSmash(){
        GameModel game=GameModel.columnChallenge(21);game.start();
        check(game.plant(PlantType.TALL_NUT,1,7) && game.plant(PlantType.PUMPKIN,1,7),"准备花盆上的两层植物");
        double x=7.5*GameConfig.CELL_WIDTH+45;
        game.addZombie(new GargantuarZombie(1,x));
        game.addZombie(new GargantuarZombie(2,x));
        step(game,1.5);
        check(game.getFlowerPot(1,7)==null && game.getPlant(1,7)==null && game.getPumpkin(1,7)==null
                && game.getFlowerPot(2,7)==null,"同时砸掉花盆、植物和南瓜，空花盆也能砸");
        check(game.getEffects().stream().filter(e->e.getKind()==VisualEffect.Kind.CRUSHED_PLANT).count()==4,
                "每个砸扁的层都留下独立残影");
        check(game.drainEvents().contains(GameEvent.GARG_THUMP),"实际砸击触发重击声");
        for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}
        check(game.plant(PlantType.FLOWER_POT,1,7) && game.plant(PlantType.TALL_NUT,1,7),"残影期间能补盆重种");
        step(game,5.1);
        check(game.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.CRUSHED_PLANT)
                && game.getFlowerPot(1,7)!=null,"五秒后只清掉残影");
    }

    private static void roofEntranceAndDefeat(){
        GameModel game=GameModel.columnChallenge(9);game.start();
        step(game,31.55);
        check(!game.getZombies().isEmpty() && game.getZombies().stream().noneMatch(ColumnChallenge::hasEnteredRoof),
                "第一批在画面右侧外创建，逐步走进屋顶");
        for(int row=0;row<5;row++){check(game.findLobTarget(row,700)==null,"投手不追踪画外的僵尸");}
        step(game,5);
        check(game.getZombies().stream().anyMatch(ColumnChallenge::hasEnteredRoof),"行走后僵尸进入镜头");
        Zombie breach=new NormalZombie(3,GameConfig.HOUSE_ENTRY_X-1);game.addZombie(breach);
        step(game,.04);
        check(game.getState()==GameState.LOST && game.getColumnChallenge().getBreachingZombie()==breach
                && !game.isLossInteractive(),"进入烟囱使用首先突破的实际僵尸");
        step(game,11);
        check(game.isLossInteractive() && game.drainEvents().stream().filter(e->e==GameEvent.BRAIN_BITE).count()==2,
                "过场结束后才显示失败操作，并播放两次吃脑音效");
    }

    private static void placementAndMagnet(){
        GameModel game=GameModel.columnChallenge(220);
        ColumnChallenge mode=game.getColumnChallenge();
        check(GameModel.survival(220).getSelectablePlants().contains(PlantType.FLOWER_POT)
                && game.getSelectablePlants().contains(PlantType.FLOWER_POT),"花盆可用于屋顶和生存模式");
        check(mode.packets().stream().map(ColumnChallenge.Packet::type).toList().equals(List.of(PlantType.POTATO_MINE,
                PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.MAGNET_SHROOM,PlantType.COFFEE_BEAN,PlantType.MELON_PULT)),"原版开局六张卡的顺序");
        for(int row=0;row<5;row++){
            for(int col=0;col<9;col++){check((game.getFlowerPot(row,col)!=null)==(col<8),"前八列各有花盆");}
        }
        game.startIntro();step(game,8);
        check(game.getState()==GameState.RUNNING && !game.isChoosingSeeds(),"屋顶预览之后直接进入传送带");
        step(game,17);
        var first=mode.packets().get(0);
        check(!mode.pick(first.x()+ColumnChallenge.CARD_WIDTH+.5,30),"传送带卡片之间的空隙不能选中卡片");
        pick(mode,PlantType.TALL_NUT);
        check(!mode.plant(game,0,8) && mode.selected()!=null,"没有花盆时保留卡片");
        game.drainEvents();
        check(game.shovel(2,6) && mode.plant(game,0,6),"铲掉一个花盆后仍能种其余有效格");
        check(game.drainEvents().stream().filter(e->e==GameEvent.PLANT).count()==1,"一张卡只播放一次种植声");
        check(game.getPlant(0,6) instanceof TallNut && game.getPlant(2,6)==null && game.getPlant(4,6) instanceof TallNut,"同列只填可种格");
        check(game.getSunshine()==0 && game.getSuns().isEmpty() && game.getPlantCooldown(PlantType.TALL_NUT)==0,"传送带不用阳光或冷却");
        pick(mode,PlantType.MAGNET_SHROOM);
        check(mode.plant(game,0,4),"一张磁力菇放五株");
        var magnet=(MagnetShroom)game.getPlant(0,4);
        var bucket=new BucketheadZombie(0,magnet.getX()+138);
        var jack=new JackInTheBoxZombie(1,magnet.getX()+136,5);
        game.addZombie(bucket);game.addZombie(jack);
        FlowerPot occupied=game.getFlowerPot(0,4),empty=game.getFlowerPot(0,3);
        double occupiedTime=occupied.getAnimationTime(),emptyTime=empty.getAnimationTime();
        step(game,.2);
        check(empty.getAnimationTime()>emptyTime && occupied.getAnimationTime()==occupiedTime,"空盆摆动，托住植物的花盆保持稳定");
        check(magnet.isAsleep() && bucket.getArmor()>0 && jack.hasBox(),"白天必须用咖啡豆");
        pick(mode,PlantType.COFFEE_BEAN);
        check(mode.plant(game,0,4),"咖啡豆也按整列种植");
        step(game,2.7);
        check(!magnet.isAsleep() && bucket.getArmor()==0 && bucket.getHealth()==bucket.getMaxHealth(),"磁力菇仅吸铁桶");
        check(!jack.hasBox() && !jack.isOpening(),"磁力菇吸走小丑盒子");
        check(game.shovel(0,4) && game.getFlowerPot(0,4)!=null,"先铲上层植物，花盆保留");
        step(game,.2);
        check(occupied.getAnimationTime()>occupiedTime,"铲掉植物后原花盆继续摆动");
    }

    private static void waves(){
        GameModel game=GameModel.columnChallenge(9);game.start();
        ColumnChallenge mode=game.getColumnChallenge();
        step(game,24.2);
        check(mode.wave()==9 && mode.warning() && game.getZombies().isEmpty(),"开局准备约24秒，随后进入大波预警");
        int flags=0,huge=0,sirens=0,finalWarning=0,previous=9;
        boolean packed=false;
        for(int frame=0;frame<14000 && game.getState()==GameState.RUNNING;frame++){
            game.update(GameConfig.TICK_SECONDS);
            var packets=mode.packets();
            for(int i=1;i<packets.size();i++){
                check(packets.get(i).x()-packets.get(i-1).x()>=ColumnChallenge.CARD_WIDTH+.99,"进带和靠岸后卡片不重叠");
            }
            if(packets.size()==BowlingModel.CAPACITY && packets.get(packets.size()-1).x()+ColumnChallenge.CARD_WIDTH<BowlingModel.BELT_RIGHT){packed=true;}
            int wave=mode.wave();
            if(wave!=previous){
                check(wave==previous+1,"一次推进一批");
                flags+=count(game,FlagZombie.class);
                if(wave==16 || wave==26){check(count(game,LadderZombie.class)==10,"第16/26批扶梯突袭");}
                if(wave==19 || wave==29){check(count(game,JackInTheBoxZombie.class)==10,"第19/29批小丑突袭");}
                if(wave==20 || wave==30){check(count(game,GargantuarZombie.class)==(wave==20?3:5),"第20/30批巨人");}
                previous=wave;
            }
            for(GameEvent event:game.drainEvents()){
                if(event==GameEvent.HUGE_WAVE){huge++;}
                if(event==GameEvent.COLUMN_SIREN){sirens++;}
                if(event==GameEvent.FINAL_WAVE){finalWarning++;}
            }
            for(Zombie zombie:game.getZombies()){zombie.takeDamage(Double.MAX_VALUE);}
        }
        check(mode.finished() && game.getState()==GameState.WON && flags==3 && huge==3 && sirens==3 && finalWarning==1,"三次预警和警报，最后一批清完且尸体收尾后胜利");
        check(packed,"满十张时最后一张仍完整落在传送带里");
    }

    private static int count(GameModel game,Class<? extends Zombie> type){
        return (int)game.getZombies().stream().filter(Zombie::isAlive).filter(type::isInstance).count();
    }
    private static void pick(ColumnChallenge mode,PlantType type){
        var packet=mode.packets().stream().filter(p->p.type()==type).findFirst().orElseThrow();
        check(mode.pick(packet.x()+3,30),"可选中传送带上的"+type.getName());
    }
    private static void step(GameModel game,double seconds){
        for(int i=0;i<Math.round(seconds/GameConfig.TICK_SECONDS);i++){game.update(GameConfig.TICK_SECONDS);}
    }
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

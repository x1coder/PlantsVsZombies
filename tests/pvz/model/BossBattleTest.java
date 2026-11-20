package pvz.model;

import java.util.List;

public final class BossBattleTest {
    private BossBattleTest(){}
    public static void main(String[] args)throws Exception{
        openingAndSurvivalCards();
        entranceFootsteps();
        specialAttacks();
        rollingAndFreeze();
        pogo();
        combat();
        System.out.println("PASS: boss admission, footsteps, randomized bungee lanes, orb timing and counters, freeze, pogo and victory");
    }
    private static void entranceFootsteps(){
        GameModel game=GameModel.bossChallenge(21);
        game.startIntro();
        step(game,4.2);
        check(!game.drainEvents().contains(GameEvent.BOSS_ENTRY_STEP),"机甲未着地时无脚步");
        step(game,.2);
        check(game.drainEvents().equals(List.of(GameEvent.BOSS_ENTRY_STEP)),"第一只脚落下");
        game.togglePause();step(game,2);
        check(game.drainEvents().isEmpty(),"暂停时不触发第二次落地");
        game.togglePause();step(game,1.9);
        var events=game.drainEvents();
        check(events.equals(List.of(GameEvent.READY,GameEvent.BOSS_ENTRY_STEP)),"准备提示后第二只脚落下");
        step(game,2);
        check(game.getState()==GameState.RUNNING && !game.drainEvents().contains(GameEvent.BOSS_ENTRY_STEP),
                "两个入场脚步各播放一次");
    }
    private static void specialAttacks()throws Exception{
        GameModel game=GameModel.bossChallenge(117);game.start();
        BossBattle boss=game.getBossBattle();
        set(boss,"phase",BossBattle.Phase.RV);set(boss,"row",2);set(boss,"rvCol",1);
        set(boss,"phaseAge",2.04);
        step(game,.04);
        check(game.drainEvents().contains(GameEvent.BOSS_RV)
                && game.getFlowerPot(2,1)==null && game.getFlowerPot(3,2)==null
                && game.getFlowerPot(1,1)!=null && game.getFlowerPot(2,0)!=null,"房车砸中两行三列，范围外的花盆保留");
        set(boss,"phase",BossBattle.Phase.BUNGEE_IN);set(boss,"rvCol",0);
        set(boss,"phaseAge",.79);set(boss,"contact",false);
        step(game,.04);
        var bungees=game.getZombies().stream().filter(BungeeZombie.class::isInstance)
                .map(BungeeZombie.class::cast).toList();
        check(bungees.size()==3 && bungees.stream().map(BungeeZombie::getTargetCol).distinct().count()==3,
                "博士一次放出三个带独立目标的蹦极僵尸");
        check(bungees.stream().allMatch(zombie->zombie.getBungeeState()==BungeeZombie.State.WARNING),
                "机甲先标记三个落点，身体还没有下降");
        step(game,.4);
        check(bungees.stream().allMatch(zombie->zombie.getBungeeState()==BungeeZombie.State.WARNING),
                "箭靶落定后留出可见的预警时间");
        step(game,.22);
        for(BungeeZombie zombie:bungees){
            double scale=ActorGeometry.zombieSize(zombie)*ActorGeometry.ROOF_ZOMBIE_SCALE;
            double y=PlantPlacement.roofBungeeY(zombie.getRow(),zombie.getTargetCol())-zombie.getAltitude()*scale;
            check(zombie.isBossDrop() && zombie.getBungeeState()==BungeeZombie.State.DESCENDING
                    && y>=29 && y<90,"不同目标行由同一个画面上沿下降");
            check(zombie.getX()==(zombie.getTargetCol()+.5)*GameConfig.CELL_WIDTH,
                    "下降的绳索始终对准目标格中央");
        }
        step(game,1);
        check(bungees.stream().allMatch(zombie->zombie.getBungeeState()==BungeeZombie.State.HOVERING
                && zombie.hangsBehindPlants() && zombie.getAltitude()==0),"沿绳下降后在目标格的植株后停住");
        var layouts=new java.util.HashSet<List<Integer>>();
        for(int seed=0;seed<8;seed++){
            game=GameModel.bossChallenge(seed);game.start();boss=game.getBossBattle();
            set(boss,"phase",BossBattle.Phase.BUNGEE_IN);set(boss,"phaseAge",.79);step(game,.04);
            layouts.add(game.getZombies().stream().filter(BungeeZombie.class::isInstance).map(Zombie::getRow).toList());
        }
        check(layouts.size()>=4,"不同对局的蹦极落点不会固定在相同行");
    }
    private static void rollingAndFreeze()throws Exception{
        GameModel game=GameModel.bossChallenge(71);game.start();
        BossBattle boss=game.getBossBattle();
        game.freezeLawn(new IceShroom(0,0));
        check(!boss.frozen() && boss.health()==BossBattle.MAX_HEALTH,"抬头时即使全场闪冰也保持免疫");
        set(boss,"phase",BossBattle.Phase.VULNERABLE);
        game.freezeLawn(new IceShroom(0,0));
        check(boss.frozen() && boss.chilled() && boss.health()==BossBattle.MAX_HEALTH-20,"低头时冻结并扣20点");
        set(boss,"ball",BossBattle.Ball.ICE);set(boss,"ballRow",1);set(boss,"ballX",530.0);
        step(game,.8);
        check(boss.ballX()==530 && boss.phaseAge()==0,"冰球先成形，低头机甲的动作停住");
        step(game,1.2);
        check(Math.abs(boss.ballX()-494.2)<.01 && boss.phaseAge()==0,"即使博士冻结，已经吐出的冰球也以原轨道速度滚动");
        game.burnLane(new Jalapeno(1,0));
        check(boss.ball()==null && boss.burst()==BossBattle.Ball.ICE && !boss.frozen(),"同路辣椒击碎冰球并清除机甲寒冷");
        step(game,.42);
        check(boss.burst()==null,"冰球雪花在约四成秒后结束");
        set(boss,"ball",BossBattle.Ball.FIRE);set(boss,"ballX",530.0);set(boss,"ballAge",1.0);
        step(game,1);
        check(Math.abs(boss.ballX()-493)<.01,"火球每秒约滚动37像素");
        game.freezeLawn(new IceShroom(0,0));
        check(boss.ball()==null && boss.burst()==BossBattle.Ball.FIRE,"灭火球产生独立的火焰爆散");
    }
    private static void pogo(){
        GameModel game=GameModel.columnChallenge(11);game.start();
        check(game.plant(PlantType.MELON_PULT,0,2) && game.plant(PlantType.TALL_NUT,1,2),"屋顶能放普通和高大障碍");
        double obstacle=game.getPlant(0,2).getX();
        PogoZombie runner=new PogoZombie(0,obstacle+48),blocked=new PogoZombie(1,obstacle+48);
        game.addZombie(runner);game.addZombie(blocked);
        step(game,.4);
        check(runner.getAltitude()>30 && game.drainEvents().stream().noneMatch(e->e==GameEvent.POGO_BOUNCE),"普通弹跳有实际高度");
        step(game,2);
        check(runner.hasPogo() && runner.getX()<obstacle-47 && !blocked.hasPogo(),"越过普通植物，高坚果撞掉跳杆");
        var events=game.drainEvents();
        check(events.contains(GameEvent.POGO_BOUNCE) && events.contains(GameEvent.VAULT_BLOCK),"分别发出弹跳与碰撞声");
        GameModel night=GameModel.bossChallenge(91);night.start();
        PogoZombie target=new PogoZombie(2,obstacle);night.addZombie(target);
        target.hitByIceShroom(.5);
        check(target.isChilled() && !target.isFrozen() && !target.canBeButtered(),"跳杆在手时只受减速");
        MagnetShroom magnet=new MagnetShroom(2,1);magnet.update(.02,night);
        check(magnet.getMetal()==MagnetShroom.Metal.POGO && !target.hasPogo() && target.canBeButtered(),"磁力菇可吸走跳杆");
    }
    private static void openingAndSurvivalCards()throws Exception{
        GameModel game=GameModel.bossChallenge(21);
        ColumnChallenge belt=game.getColumnChallenge();
        check(game.isNight() && game.getGraves().isEmpty(),"夜间屋顶没有墓碑");
        check(game.getSelectablePlants().size()==6 && belt.packets().stream().map(ColumnChallenge.Packet::type).toList().equals(
                List.of(PlantType.CABBAGE_PULT,PlantType.JALAPENO,PlantType.CABBAGE_PULT,PlantType.ICE_SHROOM)),"初代开局卡顺序");
        check(game.getFlowerPot(4,2)!=null && game.getFlowerPot(4,3)==null && !game.canPlantAt(PlantType.FLOWER_POT,0,8),"前三列带盆，第九列留给博士");
        game.start();step(game,2);
        var packet=belt.packets().get(0);
        check(belt.pick(packet.x()+6,30) && belt.plant(game,0,2),"传送带种下一株卷心菜");
        check(game.getPlant(0,2) instanceof CabbagePult && game.getPlant(1,2)==null && game.getSunshine()==0,"单格落子且不消耗阳光");
        for(int col:new int[]{2,6}){
            double x=PlantPlacement.roofX(game.plantVisualX(PlantType.CABBAGE_PULT,col));
            int plantY=PlantPlacement.roofGroundY(0,x)-40+game.plantVisualOffset(PlantType.CABBAGE_PULT,0,col);
            check(plantY==PlantPlacement.roofPottedPlantY(PlantType.CABBAGE_PULT,0,col)
                    && plantY<PlantPlacement.roofPlantY(0,col),"斜坡和平屋面都以花盆土面为投手发射基准");
        }
        step(game,5);
        check(game.getZombies().stream().anyMatch(z->z instanceof NormalZombie),"博士早期召唤普通僵尸");

        for(GameModel survival:List.of(GameModel.survival(7),GameModel.poolSurvival(7))){
            survival.start();
            check(survival.getSelectablePlants().size()==PlantType.values().length && java.util.EnumSet.copyOf(survival.getSelectablePlants()).equals(java.util.EnumSet.allOf(PlantType.class)),"两张生存图按显示顺序提供全部植物且不重复");
            set(survival,"seedDeck",new java.util.ArrayList<>(survival.getSelectablePlants()));
            set(survival,"sunshine",2000);
            check(survival.plant(PlantType.FLOWER_POT,0,2) && survival.plant(PlantType.CABBAGE_PULT,0,2),"陆地上花盆能承托卷心菜");
            check(survival.plant(PlantType.MAGNET_SHROOM,0,1) && survival.getPlant(0,1).isAsleep(),"白天磁力菇正常休眠");
            if(survival.isPool()){check(!survival.canPlantAt(PlantType.FLOWER_POT,2,2),"花盆不能种在泳池水路");}
            check(survival.shovel(0,2) && survival.getFlowerPot(0,2)!=null,"铲掉卷心菜保留花盆");
        }
    }
    private static void combat()throws Exception{
        GameModel game=GameModel.bossChallenge(14);game.start();
        BossBattle boss=game.getBossBattle();
        boss.hit(1800,game);
        check(boss.health()==BossBattle.MAX_HEALTH && game.findLobTarget(0,100)==null
                && !game.drainEvents().contains(GameEvent.VEHICLE_HIT),"抬头时机甲免疫，也无命中音");
        set(boss,"phase",BossBattle.Phase.VULNERABLE);
        check(game.plant(PlantType.CABBAGE_PULT,0,2),"能放卷心菜");
        step(game,2);
        check(boss.health()==BossBattle.MAX_HEALTH-CabbagePult.DAMAGE,"不同排的卷心菜也能击中低下的机甲头");
        var impact=game.drainEvents();
        check(impact.contains(GameEvent.HIT) && impact.contains(GameEvent.VEHICLE_HIT),"卷心菜碰撞声和装甲声同时触发");
        verifyImpact(game,boss,LobbedProjectile.Kind.KERNEL,GameEvent.KERNEL_HIT);
        verifyImpact(game,boss,LobbedProjectile.Kind.BUTTER,GameEvent.BUTTER_HIT);
        verifyImpact(game,boss,LobbedProjectile.Kind.MELON,GameEvent.MELON_HIT);

        set(boss,"ball",BossBattle.Ball.FIRE);set(boss,"ballRow",2);set(boss,"ballX",500.0);
        game.burnLane(new Jalapeno(2,0));
        check(boss.ball()==BossBattle.Ball.FIRE,"火爆辣椒无法熄灭火球");
        game.freezeLawn(new IceShroom(0,0));
        check(boss.ball()==null && boss.frozen(),"寒冰菇全场熄灭火球并冻结博士");
        set(boss,"ball",BossBattle.Ball.ICE);set(boss,"ballRow",2);set(boss,"ballX",490.0);
        game.burnLane(new Jalapeno(1,0));
        check(boss.ball()==BossBattle.Ball.ICE,"隔行辣椒碰不到冰球");
        game.burnLane(new Jalapeno(2,0));
        check(boss.ball()==null,"同一行辣椒破冰球");

        check(game.plant(PlantType.FLOWER_POT,2,5) && game.plant(PlantType.MELON_PULT,2,5),"布置跺脚范围内的花盆和西瓜");
        set(boss,"phase",BossBattle.Phase.STOMP);set(boss,"row",2);set(boss,"phaseAge",1.3);
        set(boss,"freeze",0.0);set(boss,"contact",false);
        step(game,.1);
        check(game.getFlowerPot(2,5)==null && game.getPlant(2,5)==null,"跺脚会砸掉对应两行的盆栽");

        set(boss,"phase",BossBattle.Phase.VULNERABLE);
        boss.hit(BossBattle.MAX_HEALTH,game);
        game.addZombie(new BucketheadZombie(4,750));
        step(game,6.3);
        check(game.getState()==GameState.WON && game.getZombies().isEmpty() && boss.finished(),"机甲爆炸和敌人清除后胜利");
        check(game.drainEvents().contains(GameEvent.BOSS_DEATH),"爆炸有独立音效事件");
    }
    private static void verifyImpact(GameModel game,BossBattle boss,LobbedProjectile.Kind kind,GameEvent sound)throws Exception{
        set(boss,"phaseAge",0.0);
        var shot=new LobbedProjectile(new CabbagePult(0,2),boss.target(),kind,0,0,0,true);
        shot.update(1.45);
        game.addLobbedProjectile(shot);
        game.update(GameConfig.TICK_SECONDS);
        var impact=game.drainEvents();
        check(impact.contains(sound) && impact.contains(GameEvent.VEHICLE_HIT),"保留投掷物的专用声音 "+kind);
    }
    private static void set(Object owner,String name,Object value)throws Exception{
        var field=owner.getClass().getDeclaredField(name);field.setAccessible(true);field.set(owner,value);
    }
    private static void step(GameModel game,double seconds){
        for(int i=0;i<Math.round(seconds/GameConfig.TICK_SECONDS);i++){game.update(GameConfig.TICK_SECONDS);}
    }
    private static void check(boolean good,String message){if(!good){throw new AssertionError(message);}}
}

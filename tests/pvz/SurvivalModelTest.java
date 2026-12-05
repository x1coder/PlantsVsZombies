package pvz;

import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 检查真实升级、四连发、冰火转换、二十轮保留阵地和选卡中途存档。 */
public final class SurvivalModelTest {
    private static final List<PlantType> DECK=List.of(PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.REPEATER,PlantType.WALL_NUT,
            PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.TORCHWOOD,PlantType.GATLING_PEA);
    private SurvivalModelTest(){ }
    public static void main(String[] args)throws Exception{
        selections();upgradeAndBurst();fireRules();roundsAndSave();naturalMatch(args.length==0?42L:Long.parseLong(args[0]));
        System.out.println("PASS: fixed eight slots, twenty choices, upgrade prerequisites/cost/cooldown, four real shots, fire/splash/ice/shields, twenty carried-board days and separate saved seed selection");
    }
    private static void selections(){
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);
        check(game.isChoosingSeeds() && game.getSeedDeck().size()==8 && game.getBankPlants().isEmpty(),"生存停在右侧选卡，不误带十张");
        double elapsed=game.getElapsed(),pan=game.getIntroPan();step(game,10);
        check(game.getElapsed()==elapsed && game.getIntroPan()==pan && game.getWaves().getSpawned()==0 && game.getSuns().isEmpty(),"选卡冻结出怪、阳光与战斗时间");
        check(!game.confirmSeeds() && !game.plantPeashooter(2,0),"少选不能开战也不能种植");
        for(PlantType type:DECK){check(game.toggleSeed(type),"选卡");}
        check(!game.toggleSeed(PlantType.SNOW_PEA),"不能超八张");
        game.toggleSeed(PlantType.REPEATER);game.toggleSeed(PlantType.SNOW_PEA);check(game.canConfirmSeeds() && game.getSeedSelectionProblem().contains("双发"),"升级牌依赖只作提示");
        game.toggleSeed(PlantType.SNOW_PEA);game.toggleSeed(PlantType.REPEATER);check(pvz.SeedTestSupport.confirm(game),"合法八张可确认");
        CampaignModelTest.finishIntro(game);check(game.getState()==GameState.RUNNING && !game.isPlantAvailable(PlantType.SNOW_PEA),"战斗只允许携带牌组");
        GameModel adventure=new GameModel(LevelConfig.EIGHTH,42L);adventure.start();check(!adventure.isPlantAvailable(PlantType.GATLING_PEA),"新增两卡不改变冒险解锁");
    }
    private static void upgradeAndBurst()throws Exception{
        GameModel game=GameModel.survival(42L);game.start();set(game,"sunshine",2000);
        check(!game.plant(PlantType.GATLING_PEA,2,1) && game.getSunshine()==2000,"空地升级失败不扣款");
        check(game.plant(PlantType.REPEATER,2,1),"先放双发");Plant old=game.getPlant(2,1);old.takeDamage(30);
        check(game.plant(PlantType.GATLING_PEA,2,1) && game.getPlant(2,1) instanceof GatlingPea && game.getSunshine()==1550,"原地升级，200+250成本");
        check(!game.plant(PlantType.GATLING_PEA,2,1) && game.getSunshine()==1550,"不重复升级");
        check(game.getPlantCooldown(PlantType.GATLING_PEA)==50,"紫卡50秒冷却");
        GatlingPea pea=new GatlingPea(2,2);GameModel isolated=new GameModel(LevelConfig.EIGHTH,42L);isolated.start();isolated.addZombie(new BucketheadZombie(2,800));
        int last=0;ArrayList<Double> shotTimes=new ArrayList<>();
        for(int i=0;i<125;i++){pea.advanceAnimation(.01);pea.update(.01,isolated);if(isolated.getProjectiles().size()>last){shotTimes.add(i*.01);last=isolated.getProjectiles().size();}}
        check(last==4,"同一轮确实四颗，不是提高一颗伤害");
        for(int i=1;i<4;i++){check(Math.abs(shotTimes.get(i)-shotTimes.get(i-1)-.17)<.011,"四发约0.17秒节拍");}
    }
    private static void fireRules()throws Exception{
        Projectile ice=Projectile.fromPeashooter(new SnowPea(2,0));check(ice.passTorch(1) && !ice.isIce() && !ice.isFire(),"第一棵只融冰");
        check(!ice.passTorch(1) && !ice.isFire(),"同棵不重复转换");check(ice.passTorch(2) && ice.isFire() && ice.getDamage()==40,"第二棵点火");
        check(!ice.passTorch(3) && ice.getDamage()==40,"不无限翻倍");
        GameModel game=GameModel.survival(42L);game.start();set(game,"sunshine",2000);game.plant(PlantType.TORCHWOOD,2,2);
        NormalZombie front=new NormalZombie(2,330),back=new NormalZombie(2,360),other=new NormalZombie(1,360);front.hitByProjectile(0,true);
        game.addZombie(front);game.addZombie(back);game.addZombie(other);game.addProjectile(new Projectile(2,200));step(game,.4);
        check(front.getHealth()==60 && !front.isChilled() && back.getHealth()==87 && other.getHealth()==100,"火球40主目标、13同行溅射、解冻、不跨行");
        GameModel blocked=GameModel.survival(42L);blocked.start();ScreenDoorZombie door=new ScreenDoorZombie(2,300);NormalZombie behind=new NormalZombie(2,330);
        blocked.addZombie(door);blocked.addZombie(behind);Projectile fire=new Projectile(2,280);fire.passTorch(1);blocked.addProjectile(fire);blocked.update(.02);
        check(door.getShield()==1060 && behind.getHealth()==100,"铁门受40，但阻止火球溅射到后排");
        NewspaperZombie paper=new NewspaperZombie(2,300);paper.hitByFireball(40);check(paper.getPaper()==110 && paper.getHealth()==230,"报纸承受溅射时本体也受伤");
        GameModel order=GameModel.survival(42L);order.start();set(order,"sunshine",1000);order.plant(PlantType.TORCHWOOD,2,4);
        NormalZombie before=new NormalZombie(2,350);order.addZombie(before);order.addProjectile(new Projectile(2,330));order.update(.02);check(before.getHealth()==80,"僵尸挡在树桩前，不能先点火");
    }
    private static void roundsAndSave()throws Exception{
        GameModel game=GameModel.survival(42L);game.start();game.plantSunflower(0,0);Plant flower=game.getPlant(0,0);flower.takeDamage(9);
        game.getMowers().get(4).activate();step(game,3);int sunshine=game.getSunshine();
        for(int round=1;round<=GameModel.SURVIVAL_ROUNDS;round++){
            check(game.getSurvivalRound()==round,"旗帜顺序");
            if(game.getState()==GameState.INTRO){finishSelection(game);}
            int expected=game.getWaves().getTotalZombies();
            for(int i=0;i<90000 && game.getState()==GameState.RUNNING;i++){
                for(Zombie z:game.getZombies()){z.takeDamage(100000);}game.update(.02);
            }
            check(expected>0 && (round==GameModel.SURVIVAL_ROUNDS?game.getState()==GameState.WON:game.getState()==GameState.INTRO),"清完死亡动画才换轮/胜利");
            check(game.getPlant(0,0)==flower && flower.getHealth()==flower.getMaxHealth()-9 && game.getSunshine()>=sunshine,"阵地、受损生命和阳光保留");
            check(!game.getMowers().get(4).isReady(),"已用小推车不补发");
            if(round==1){
                while(!game.isChoosingSeeds()){game.update(.02);}game.toggleSeed(PlantType.POTATO_MINE);game.toggleSeed(PlantType.SNOW_PEA);
                Path path=Path.of("out/survival-check.dat");
                try(GameSaveStore save=new GameSaveStore(path,true)){save.save(game,true);}
                try(GameSaveStore save=new GameSaveStore(path,true)){
                    GameModel loaded=save.load().orElseThrow().model();check(loaded.isSurvival() && loaded.getState()==GameState.PAUSED,"读取生存暂停不偷跑");
                    loaded.togglePause();check(loaded.isChoosingSeeds() && loaded.getBankPlants().contains(PlantType.SNOW_PEA) && !loaded.getBankPlants().contains(PlantType.POTATO_MINE),"保存未确认的选牌");
                    check(loaded.getPlant(0,0).getHealth()==flower.getHealth() && loaded.getSurvivalRound()==2,"保存阵地和第二轮");
                }
                game.toggleSeed(PlantType.SNOW_PEA);game.toggleSeed(PlantType.POTATO_MINE);
            }
        }
        check(game.isRewardPacketVisible() && game.getAwardPlants().isEmpty(),"第二十天后只有生存奖杯");game.collectRewardPacket();check(!game.isCampaignCompleted(),"生存奖杯不解锁冒险选关");
    }
    private static void naturalMatch(long seed)throws Exception{
        GameModel game=GameModel.survival(seed);int flags=0,finals=0,highest=1;double lastFire=-100;game.startIntro();
        for(int tick=0;tick<1300000 && game.getState()!=GameState.WON && game.getState()!=GameState.LOST;tick++){
            if(game.getState()==GameState.INTRO){
                if(game.getSurvivalRound()==8){step(game,3.6);game.toggleSeed(PlantType.POTATO_MINE);game.toggleSeed(PlantType.KERNEL_PULT);game.toggleSeed(PlantType.PEASHOOTER);game.toggleSeed(PlantType.COB_CANNON);}
                if(game.getSurvivalRound()==14){
                    step(game,3.6);game.toggleSeed(PlantType.SUNFLOWER);game.toggleSeed(PlantType.GATLING_PEA);
                    game.toggleSeed(PlantType.DOOM_SHROOM);game.toggleSeed(PlantType.COFFEE_BEAN);
                }
                if(game.getSurvivalRound()==15){
                    step(game,3.6);game.toggleSeed(PlantType.TORCHWOOD);game.toggleSeed(PlantType.ICE_SHROOM);
                }
                if(game.getSurvivalRound()==18){
                    step(game,3.6);game.toggleSeed(PlantType.REPEATER);game.toggleSeed(PlantType.UMBRELLA_LEAF);
                }
                finishSelection(game);highest=Math.max(highest,game.getSurvivalRound());continue;
            }
            for(Sun sun:game.getSuns().toArray(new Sun[0])){game.collectSun(sun.getX(),sun.getY());}
            for(PlacedLadder ladder:game.getLadders().toArray(new PlacedLadder[0])){
                if(ladder.getCol()==0 && game.getPlantCooldown(PlantType.WALL_NUT)==0 && game.getSunshine()>=WallNut.COST && !game.isIced(ladder.getRow(),0)){
                    game.shovel(ladder.getRow(),0);game.plant(PlantType.WALL_NUT,ladder.getRow(),0);
                }
            }
            deployDoom(game);
            if(game.getSurvivalRound()>=15 && game.getPlantCooldown(PlantType.ICE_SHROOM)==0
                    && game.getPlantCooldown(PlantType.COFFEE_BEAN)==0 && game.getSunshine()>=150
                    && game.getZombies().stream().anyMatch(z->z.isAlive() && !z.isUnderground()
                    && (z instanceof BalloonZombie && z.isAirborne() && z.getX()<400
                    || z instanceof RedEyeGargantuarZombie && z.getX()<370 && z.getHealth()>1800
                    || z.getX()<170 && (z instanceof FootballZombie || z instanceof GargantuarZombie)))){
                for(int row=0;row<5;row++){
                    if(game.plant(PlantType.ICE_SHROOM,row,8)){game.plant(PlantType.COFFEE_BEAN,row,8);break;}
                }
            }
            Zombie urgent=game.getZombies().stream().filter(z->z.isAlive() && !z.isUnderground()
                    && z.getX()<(z instanceof BalloonZombie?270:game.getSurvivalRound()>=14?380:620))
                    .min(Comparator.comparingDouble(Zombie::getX)).orElse(null);
            if(urgent!=null && game.getPlantCooldown(PlantType.CHERRY_BOMB)==0){
                int col=urgent.getX()<200?0:Math.min(8,(int)(urgent.getX()/GameConfig.CELL_WIDTH));
                if(col==0 && game.getSunshine()>=CherryBomb.COST && game.getPlant(urgent.getRow(),0)!=null){game.shovel(urgent.getRow(),0);}
                for(int c=col;c<=Math.min(8,col+1);c++){if(game.plant(PlantType.CHERRY_BOMB,urgent.getRow(),c)){break;}}
            }
            for(int row=0;row<5;row++){
                if(game.getSurvivalRound()<14){if(game.getPlant(row,0)==null){game.plantSunflower(row,0);}}
                else{
                    if(game.getPlant(row,0) instanceof Sunflower){game.shovel(row,0);}
                    if(game.getSurvivalRound()>=18 && row%2==1){
                        if(game.getPlant(row,0) instanceof WallNut && game.getPlantCooldown(PlantType.UMBRELLA_LEAF)==0
                                && game.getSunshine()>=UmbrellaLeaf.COST){game.shovel(row,0);}
                        if(game.getPlant(row,0)==null){game.plant(PlantType.UMBRELLA_LEAF,row,0);}
                    }else if(game.getPlant(row,0)==null){game.plant(PlantType.WALL_NUT,row,0);}
                }
                if(game.getSurvivalRound()>=8){
                    // 群发时交错齐射；后期全场冻结与后排樱桃处理绕后敌人。
                    for(int base:new int[]{1,3}){
                        for(int col=base;col<=base+1;col++){
                            Plant old=game.getPlant(row,col);if(old instanceof Peashooter || old instanceof Torchwood){game.shovel(row,col);}
                            if(game.getPlant(row,col)==null){game.plant(PlantType.KERNEL_PULT,row,col);}
                        }
                        if(game.getPlant(row,base) instanceof KernelPult && game.getPlant(row,base+1) instanceof KernelPult){game.plant(PlantType.COB_CANNON,row,base);}
                        if(game.getPlant(row,base) instanceof CobCannon cannon && cannon.isReady() && game.getElapsed()-lastFire>.24){
                            Zombie target=game.getZombies().stream().filter(z->z.isAlive() && !z.isUnderground() && z.getX()>-120
                                        && z.getX()<930)
                                .filter(z->1800*game.getCobProjectiles().stream().filter(shot->Math.abs(shot.getTargetX()-(z.getX()+(z.isWalkingRight()?1:-1)*z.getMovementSpeed()*Math.max(0,2-shot.getAge())))<138 && Math.abs(shot.getTargetY()-(z.getRow()+.5)*GameConfig.CELL_HEIGHT)<GameConfig.CELL_HEIGHT*1.5).count()<durability(z))
                                .min(Comparator.comparingDouble(z->z.getX()<90?-5000+z.getX()
                                        :(z.getX()+150)/Math.max(10,z.getMovementSpeed())*20
                                        -(z instanceof BalloonZombie?4500:z instanceof RedEyeGargantuarZombie?2600:z instanceof BlackFootballZombie?500:0))).orElse(null);
                            if(target!=null && game.fireCobCannon(cannon,Math.max(0,target.getX()-(target.isEating() || target instanceof LadderZombie ladder && ladder.isPlacingLadder()?0:target.getMovementSpeed()*(CobCannon.RELEASE_AT+CobProjectile.FLIGHT_SECONDS))),(target.getRow()+.5)*GameConfig.CELL_HEIGHT)){lastFire=game.getElapsed();}

                        }
                    }
                }else{
                    if(game.getPlant(row,1)==null){game.plantPeashooter(row,1);}
                    if(game.getPlant(row,2)==null){game.plant(PlantType.REPEATER,row,2);}
                    if(game.getPlant(row,2) instanceof Repeater && game.getSunshine()>350){game.plant(PlantType.GATLING_PEA,row,2);}
                    if(game.getPlant(row,3)==null){game.plant(PlantType.TORCHWOOD,row,3);}
                    if(game.getPlant(row,4)==null && game.getSunshine()>400){game.plant(PlantType.REPEATER,row,4);}
                }
                if(game.getSurvivalRound()>=5 && game.getSunshine()>350){
                    if(game.getPlant(row,5) instanceof WallNut){game.shovel(row,5);}
                    if(game.getPlant(row,5)==null){game.plant(PlantType.REPEATER,row,5);}
                    if(game.getPlant(row,5) instanceof Repeater){game.plant(PlantType.GATLING_PEA,row,5);}
                    if(game.getPlant(row,6)==null){game.plant(PlantType.TORCHWOOD,row,6);}
                    if(game.getPlant(row,7)==null){game.plant(PlantType.WALL_NUT,row,7);}
                }
            }
            game.update(.02);for(GameEvent event:game.drainEvents()){if(event==GameEvent.HUGE_WAVE){flags++;}if(event==GameEvent.FINAL_WAVE){finals++;}}
        }
        check(game.getState()==GameState.WON && highest==20 && flags==50 && finals==1,"正常资源20天：state="+game.getState()+",day="+game.getSurvivalRound()+",flags="+flags+",time="+game.getElapsed()+",spawns="+game.getWaves().getSpawned()+"/"+game.getWaves().getTotalZombies()+",remaining="+game.getZombies().stream().filter(Zombie::isAlive).map(z->z.getName()+":"+z.getRow()+"@"+z.getX()+"/"+z.getHealth()).toList());
        System.out.println("PASS: natural-resource survival, twenty days/fifty randomized hordes with adaptive artillery and rear nuts");
    }
    public static void deployDoom(GameModel game){
        if(!game.isPlantAvailable(PlantType.DOOM_SHROOM) || !game.isPlantAvailable(PlantType.COFFEE_BEAN)
                || game.getPlantCooldown(PlantType.DOOM_SHROOM)>0 || game.getPlantCooldown(PlantType.COFFEE_BEAN)>0
                || game.getSunshine()<DoomShroom.COST+75){return;}
        List<Zombie> threats=game.getZombies().stream().filter(z->z.isAlive() && !z.isUnderground() && z.getX()<720).toList();
        if(threats.size()<7 && threats.stream().noneMatch(z->z.getX()<300)){return;}
        int bestRow=-1,bestCol=-1,bestScore=0;
        for(int row=0;row<game.getBoardRows();row++){
            for(int col=0;col<9;col++){
                if(!game.canPlantAt(PlantType.DOOM_SHROOM,row,col)){continue;}
                int score=0;
                for(Zombie zombie:threats){
                    double x=zombie.getX()-(zombie.isEating()?0:zombie.getMovementSpeed()*3);
                    double dx=(x-(col+.5)*GameConfig.CELL_WIDTH)*80/GameConfig.CELL_WIDTH;
                    int rows=Math.abs(zombie.getRow()-row);
                    double dy=rows*(game.isPool()?85:100);
                    if(rows<=3 && dx*dx+dy*dy<225*225){score+=zombie.getX()<220?4:2;}
                }
                if(score>bestScore){bestRow=row;bestCol=col;bestScore=score;}
            }
        }
        if(bestScore>=4 && game.plant(PlantType.DOOM_SHROOM,bestRow,bestCol)){
            game.plant(PlantType.COFFEE_BEAN,bestRow,bestCol);
        }
    }
    private static double durability(Zombie z){return z.getHealth()+(z instanceof WallNutZombie nut?nut.getArmor():z instanceof FootballZombie f?f.getArmor():z instanceof BucketheadZombie b?b.getArmor():z instanceof ConeheadZombie c?c.getArmor():z instanceof ScreenDoorZombie d?d.getShield():z instanceof LadderZombie l?l.getShield():z instanceof NewspaperZombie p?p.getPaper():0);}
    public static void finishSelection(GameModel game){
        for(int i=0;i<1000 && game.getState()==GameState.INTRO;i++){
            if(game.isChoosingSeeds()){
                if(game.getBankPlants().isEmpty()){for(PlantType type:DECK){game.toggleSeed(type);}}
                check(pvz.SeedTestSupport.confirm(game),"生存确认八张");
            }game.update(.02);
        }check(game.getState()==GameState.RUNNING,"生存预览结束");
    }
    private static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void step(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean condition,String message){if(!condition){throw new AssertionError(message);}}
}

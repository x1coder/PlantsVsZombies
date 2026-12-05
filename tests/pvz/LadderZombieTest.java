package pvz;

import java.nio.file.Path;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 啃咬增强、梯子盾牌、架设/共用/拆除及存档，全部通过模型推进验证。 */
public final class LadderZombieTest {
    private LadderZombieTest(){ }
    public static void main(String[] args)throws Exception{
        bites();shield();placing();crossing();interruptions();removal();save();roster();
        System.out.println("PASS: 30-point bites including legacy entities; ladder 500 shield/500 body/stages/ice/fire/fume/lob; real placement on nuts and pumpkins/shared climbing/pole retained; broken or missing support cancels; shovel/fall/cherry/cannon cleanup; saved placement/climb/layer identities; survival day-17 land-only debut");
    }
    private static GameModel game()throws Exception{
        GameModel g=GameModel.survival(42);g.startIntro();step(g,3.6);
        for(PlantType type:new PlantType[]{PlantType.WALL_NUT,PlantType.PUMPKIN,PlantType.PEASHOOTER,PlantType.CHERRY_BOMB,PlantType.KERNEL_PULT,PlantType.COB_CANNON,PlantType.SUNFLOWER,PlantType.POTATO_MINE}){g.toggleSeed(type);}
        check(pvz.SeedTestSupport.confirm(g),"完整牌组");CampaignModelTest.finishIntro(g);set(GameModel.class,g,"sunshine",10000);set(WaveManager.class,g.getWaves(),"timer",100000.0);return g;
    }
    private static void bites()throws Exception{
        for(double oldDamage:new double[]{24,27,28,30}){
            GameModel g=game();g.plant(PlantType.WALL_NUT,2,2);Plant wall=g.getPlant(2,2);NormalZombie z=new NormalZombie(2,wall.getX()+47);set(Zombie.class,z,"biteDamage",oldDamage);g.addZombie(z);step(g,.02);
            near(wall.getHealth(),3970,"新旧存档每口30");step(g,.4);near(wall.getHealth(),3970,"没有提高咬击频率");step(g,.62);near(wall.getHealth(),3940,"约一秒第二口");
        }
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,2);Plant wall=g.getPlant(2,2);NormalZombie cold=new NormalZombie(2,wall.getX()+47);cold.hitByProjectile(0,true);g.addZombie(cold);step(g,1.2);near(wall.getHealth(),3970,"寒冷仍降低啃咬频率");g.togglePause();step(g,2);near(wall.getHealth(),3970,"暂停不啃食");
    }
    private static void shield(){
        LadderZombie z=new LadderZombie(2,600);check(z.getHealth()==500 && z.getShield()==500 && z.getSpeed()==38,"原版500本体与500梯子");
        check(!z.hitByProjectile(180,true) && !z.isChilled() && z.getLadderStage()==1 && z.getHealth()==500,"正面冰弹损梯不减速");
        z.hitByProjectile(180,false);check(z.getLadderStage()==2 && z.getHealth()==500,"重度破梯");
        check(z.hitByProjectile(160,true) && z.getLadderStage()==3 && z.getHealth()==480 && z.getSpeed()==13,"破梯溢出打到身体后减速");
        LadderZombie exact=new LadderZombie(2,600);check(!exact.hitByProjectile(500,true) && !exact.isChilled(),"仅打碎梯子不误减速");
        LadderZombie fume=new LadderZombie(2,600);fume.hitByFumes(200);check(fume.getShield()==500 && fume.getHealth()==300 && fume.isArmLost(),"喷雾绕盾并断左臂");
        LadderZombie kernel=new LadderZombie(2,600);kernel.hitByLobbed(40,false);kernel.applyButter();check(kernel.getShield()==500 && kernel.getHealth()==460 && kernel.isButtered(),"抛投黄油绕盾定身");
        LadderZombie melon=new LadderZombie(2,600);melon.hitByLobbed(80,true);check(melon.getShield()==420 && melon.getHealth()==420,"西瓜同时溅伤盾牌");
        LadderZombie fire=new LadderZombie(2,600);fire.hitByFireball(40);check(fire.getShield()==460 && fire.getHealth()==500 && fire.isFireResistant(),"梯子保护正面火球");
    }
    private static void placing()throws Exception{
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,3);Plant wall=g.getPlant(2,3);LadderZombie z=new LadderZombie(2,wall.getX()+47);g.addZombie(z);step(g,.02);
        check(z.isPlacingLadder() && !z.isEating() && wall.getHealth()==4000,"先架梯而不是咬坚果");
        step(g,.52);check(g.getLadderAt(2,3)!=null && !z.hasLadder() && z.getSpeed()==13 && wall.getHealth()==4000,"原动作完成后留下梯子，不消耗植物生命");
        check(g.drainEvents().stream().filter(e->e==GameEvent.LADDER_PLACE).count()==1,"只播放一次原版架梯音效");
        step(g,3);check(z.getX()<wall.getX()-47 && !z.isEating() && g.getLadders().size()==1,"架设者翻过自己的梯子");
        GameModel approach=game();approach.plant(PlantType.WALL_NUT,2,3);approach.addZombie(new LadderZombie(2,560));step(approach,10);
        check(approach.getLadders().size()==1 && approach.getPlant(2,3).getHealth()==4000,"从远处走来，换脚快进的接触帧也先架梯、不偷咬一口");
        GameModel wrapped=game();wrapped.plant(PlantType.PEASHOOTER,1,3);wrapped.plant(PlantType.PUMPKIN,1,3);LadderZombie p=new LadderZombie(1,wrapped.getPlant(1,3).getX()+47);wrapped.addZombie(p);step(wrapped,.6);
        check(wrapped.getLadderAt(1,3)!=null && wrapped.getLadderAt(1,3).getSupport()==wrapped.getPumpkin(1,3) && wrapped.getPumpkin(1,3).getHealth()==4000,"优先给南瓜外壳搭梯");
        GameModel ordinary=game();ordinary.plant(PlantType.PEASHOOTER,1,3);LadderZombie eat=new LadderZombie(1,ordinary.getPlant(1,3).getX()+47);ordinary.addZombie(eat);step(ordinary,.1);
        check(eat.isEating() && ordinary.getLadders().isEmpty(),"普通植物照常啃食，不给每种植物架梯");
    }
    private static void crossing()throws Exception{
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,3);Plant wall=g.getPlant(2,3);g.placeLadder(wall);g.drainEvents();
        NormalZombie a=new NormalZombie(2,wall.getX()+47);PoleVaultingZombie b=new PoleVaultingZombie(2,wall.getX()+49);g.addZombie(a);g.addZombie(b);step(g,.8);
        check(a.isClimbingLadder() && a.getLadderAltitude()>40 && b.isClimbingLadder() && b.hasPole() && !b.isJumping(),"后来者共享梯子，撑杆不误消耗杆");
        double x=a.getX(),height=a.getLadderAltitude();g.togglePause();step(g,1);near(a.getX(),x,"暂停横坐标");near(a.getLadderAltitude(),height,"暂停攀爬高度");g.togglePause();step(g,2.5);
        check(a.getX()<wall.getX()-47 && b.getX()<wall.getX()-47 && wall.getHealth()==4000,"连续跨格，坚果不会被偷偷咬掉: a="+a.getX()+",b="+b.getX()+",hp="+wall.getHealth()+",climb="+a.isClimbingLadder()+"/"+b.isClimbingLadder());
        DiggerZombie miner=new DiggerZombie(2,30);check(!miner.canClimbLadders(),"矿工忽略梯子");check(!new GargantuarZombie(2,500).canClimbLadders() && !new Zomboni(2,500).canClimbLadders(),"车辆和巨人保留自身碾压/砸击");
        GameModel vault=game();vault.plant(PlantType.WALL_NUT,2,3);PoleVaultingZombie jumping=new PoleVaultingZombie(2,vault.getPlant(2,3).getX()+47);vault.addZombie(jumping);step(vault,.02);vault.placeLadder(vault.getPlant(2,3));step(vault,.1);
        check(jumping.isJumping() && !jumping.isClimbingLadder(),"已经起跳后出现梯子，不嵌套攀爬或瞬移");
        GameModel opening=game();opening.plant(PlantType.WALL_NUT,2,3);JackInTheBoxZombie jack=new JackInTheBoxZombie(2,opening.getPlant(2,3).getX()+47,.02);opening.addZombie(jack);step(opening,.04);opening.placeLadder(opening.getPlant(2,3));step(opening,.1);
        check(jack.isOpening() && !jack.isClimbingLadder(),"小丑已经开盒时不被梯子延后爆炸");
    }
    private static void interruptions()throws Exception{
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,3);LadderZombie z=new LadderZombie(2,g.getPlant(2,3).getX()+47);g.addZombie(z);step(g,.2);z.takeDamage(500);step(g,.6);
        check(!z.isPlacingLadder() && g.getLadders().isEmpty() && z.isEating(),"架梯期间打断梯子，改为普通啃咬");
        check(g.getEffects().stream().filter(e->e.getKind()==VisualEffect.Kind.LADDER_DROP).count()==1,"梯子单独掉落，不把身体抠空");step(g,.1);check(g.getEffects().stream().filter(e->e.getKind()==VisualEffect.Kind.LADDER_DROP).count()==1,"掉落只生成一次");
        GameModel removed=game();removed.plant(PlantType.WALL_NUT,2,3);LadderZombie p=new LadderZombie(2,removed.getPlant(2,3).getX()+47);removed.addZombie(p);step(removed,.2);removed.shovel(2,3);step(removed,.7);check(removed.getLadders().isEmpty() && p.hasLadder(),"中途铲除目标，不凭空生成梯子");
        GameModel frozen=game();frozen.plant(PlantType.WALL_NUT,2,3);LadderZombie paused=new LadderZombie(2,frozen.getPlant(2,3).getX()+47);frozen.addZombie(paused);step(frozen,.2);paused.applyButter();double progress=paused.getPlacementProgress();step(frozen,1);near(paused.getPlacementProgress(),progress,"黄油暂停架设动作");step(frozen,3.5);check(frozen.getLadders().size()==1,"定身结束后继续架梯");
    }
    private static void removal()throws Exception{
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,3);Plant support=g.getPlant(2,3);g.placeLadder(support);NormalZombie z=new NormalZombie(2,support.getX()+47);g.addZombie(z);step(g,1);
        double height=z.getLadderAltitude(),x=z.getX();g.shovel(2,3);step(g,.02);check(g.getLadders().isEmpty() && z.getLadderAltitude()>0 && z.getLadderAltitude()<height && Math.abs(z.getX()-x)<1,"拆梯后先下落，不瞬移到植物背后");step(g,.5);check(!z.isClimbingLadder() && z.getLadderAltitude()==0,"下落结束回到地面");
        GameModel bomb=game();bomb.plant(PlantType.WALL_NUT,2,3);bomb.placeLadder(bomb.getPlant(2,3));bomb.explode(new CherryBomb(2,3));check(bomb.getLadders().isEmpty() && bomb.getPlant(2,3)!=null,"樱桃炸掉梯子，己方坚果仍保留");
        GameModel cob=game();cob.plant(PlantType.KERNEL_PULT,0,0);step(cob,7.6);cob.plant(PlantType.KERNEL_PULT,0,1);check(cob.plant(PlantType.COB_CANNON,0,0),"实际升级玉米炮");cob.plant(PlantType.WALL_NUT,2,3);cob.placeLadder(cob.getPlant(2,3));step(cob,6.5);
        check(cob.fireCobCannon((CobCannon)cob.getPlant(0,0),cob.getPlant(2,3).getX(),2.5*GameConfig.CELL_HEIGHT),"实际瞄准");step(cob,4.4);check(cob.getLadders().isEmpty(),"炮弹落下清除区域梯子");
        GameModel layer=game();layer.plant(PlantType.PEASHOOTER,2,3);layer.plant(PlantType.PUMPKIN,2,3);layer.placeLadder(layer.getPumpkin(2,3));layer.shovel(2,3,false);check(layer.getLadders().isEmpty() && layer.getPumpkin(2,3)!=null,"移走南瓜内的植物也会撤梯");
    }
    private static void save()throws Exception{
        GameModel g=game();g.plant(PlantType.WALL_NUT,2,3);LadderZombie z=new LadderZombie(2,g.getPlant(2,3).getX()+47);g.addZombie(z);step(g,.2);GameModel copy=roundTrip(g);check(copy.getState()==GameState.PAUSED && ((LadderZombie)copy.getZombies().get(0)).isPlacingLadder(),"保存架设中间状态");copy.togglePause();step(copy,.6);check(copy.getLadders().size()==1 && copy.getZombies().get(0).isClimbingLadder(),"恢复后只架一副并开始攀爬");
        GameModel climb=roundTrip(copy);check(climb.getLadderAt(2,3).getSupport()==climb.getPlant(2,3),"支撑植物引用一致");climb.togglePause();step(climb,2.6);check(climb.getLadders().size()==1 && climb.getZombies().get(0).getX()<climb.getPlant(2,3).getX()-47,"恢复攀爬持续前进，不重复架梯");
        GameModel old=game();NormalZombie legacy=new NormalZombie(2,600);set(Zombie.class,legacy,"biteDamage",28.0);old.addZombie(legacy);set(GameModel.class,old,"ladders",null);old=roundTrip(old);check(old.getLadders().isEmpty() && old.getZombies().get(0).getBiteDamage()==30,"旧存档无梯子字段可继续，旧伤害同步更新");
    }
    private static void roster()throws Exception{
        check(!SurvivalRoster.unlocked(16).contains(SurvivalRoster.Kind.LADDER) && SurvivalRoster.newest(17)==SurvivalRoster.Kind.LADDER,"第17天起逐步加入");
        for(int day:new int[]{17,20,30}){check(SurvivalRoster.unlocked(day).contains(SurvivalRoster.Kind.LADDER),"后期持续可刷");}
        check(SurvivalRoster.create(SurvivalRoster.Kind.LADDER,2,900,new java.util.Random(42)) instanceof LadderZombie,"实际类型不是普通僵尸改名");
        GameModel pool=GameModel.poolSurvival(42);pool.start();set(GameModel.class,pool,"survivalRound",17);
        WaveManager wave=new WaveManager(LevelConfig.EIGHTH,42,GameModel.survivalWaveCounts(17));
        for(int i=0;i<60000 && !wave.isFinished();i++){wave.update(.02,pool);}
        check(wave.isFinished() && pool.getZombies().stream().anyMatch(z->z instanceof LadderZombie),"真实出怪表会生成扶梯僵尸");
        check(pool.getZombies().stream().filter(z->z instanceof LadderZombie).noneMatch(z->pool.isWaterRow(z.getRow())),"泳池仅走四条陆路");
    }
    private static GameModel roundTrip(GameModel game)throws Exception{Path file=Path.of("out/ladder-check.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}try(GameSaveStore store=new GameSaveStore(file,true)){return store.load().orElseThrow().model();}}
    private static void set(Class<?> type,Object object,String name,Object value)throws Exception{var f=type.getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void near(double actual,double expected,String message){check(Math.abs(actual-expected)<1e-7,message+": "+actual+" / "+expected);}
    private static void check(boolean good,String message){if(!good){throw new AssertionError(message);}}
}

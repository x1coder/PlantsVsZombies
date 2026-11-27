package pvz;

import java.nio.file.*;
import java.util.*;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 新角色用真实时间推进和对象身份检查，额外资源仅隔离专项场景。 */
public final class RoofDefenseTest {
    private RoofDefenseTest(){}
    public static void main(String[] args)throws Exception{
        plants();catapult();bungee();squash();roster();
        System.out.println("PASS: umbrella 3x3/multiple balls/bungee bounce/late plant; squash windup/jump/multi-target 2700/no-body/pause/save; catapult 850hp/20x75/left target/layers/control/crush; bungee marker/450hp/steal/rescue/layers/cannon guard/shared saved cargo; day18/19 gates");
    }
    private static GameModel game(boolean pool)throws Exception{
        GameModel g=pool?GameModel.poolSurvival(41):GameModel.survival(41);g.start();set(g,"seedDeck",new ArrayList<>(List.of(PlantType.values())));set(g,"sunshine",20000);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static void plants()throws Exception{
        GameModel g=game(false);int sun=g.getSunshine();check(g.plant(PlantType.UMBRELLA_LEAF,1,1),"种伞");UmbrellaLeaf leaf=(UmbrellaLeaf)g.getPlant(1,1);
        check(sun-g.getSunshine()==100 && g.getPlantCooldown(PlantType.UMBRELLA_LEAF)==7.5,"原价格与冷却");
        check(leaf.covers(0,0) && leaf.covers(2,2) && !leaf.covers(1,3) && !leaf.covers(3,1),"3x3范围边界");
        check(g.plant(PlantType.SQUASH,2,2) && g.getPlantCooldown(PlantType.SQUASH)==30,"窝瓜30秒独立冷却");
        GameModel water=game(true);check(!water.plant(PlantType.SQUASH,2,2) && !water.plant(PlantType.UMBRELLA_LEAF,2,2),"水格都要莲叶");check(water.plant(PlantType.LILY_PAD,2,2) && water.plant(PlantType.SQUASH,2,2),"窝瓜可以站在莲叶上");
        check(PlantType.UMBRELLA_LEAF.canBeImitated() && PlantType.SQUASH.canBeImitated(),"都是可复制的普通卡");
    }
    private static void catapult()throws Exception{
        GameModel g=game(false);g.plant(PlantType.SUNFLOWER,2,0);g.plant(PlantType.WALL_NUT,2,4);CatapultZombie car=new CatapultZombie(2,CatapultZombie.STOP_X);g.addZombie(car);Plant first=g.getPlant(2,0);
        check(car.getHealth()==850 && g.findCatapultTarget(car)==first && !car.canBeDevoured(),"850生命，最左目标，不能被吞车");step(g,2);
        check(car.getBalls()==19 && first.getHealth()==25 && g.getPlant(2,4).getHealth()==4000,"每球75，越过前排坚果");
        car.applyButter();int ammo=car.getBalls();double action=car.getActionAge();step(g,2);check(car.getBalls()==ammo && car.getActionAge()==action,"黄油暂停投球");
        GameModel shield=game(false);shield.plant(PlantType.PUMPKIN,2,0);shield.plant(PlantType.PEASHOOTER,2,0);CatapultZombie c=new CatapultZombie(2,700);shield.launchBasketball(c,shield.getPlant(2,0));step(shield,1.3);
        check(shield.getPlant(2,0).getHealth()==Peashooter.HEALTH-75 && shield.getPumpkin(2,0).getHealth()==4000,"篮球先打上层，不先打壳");
        GameModel protectedGame=game(false);protectedGame.plant(PlantType.SUNFLOWER,2,0);protectedGame.plant(PlantType.UMBRELLA_LEAF,1,1);CatapultZombie shooter=new CatapultZombie(2,700);
        for(int i=0;i<6;i++){protectedGame.launchBasketball(shooter,protectedGame.getPlant(2,0));}step(protectedGame,2);
        check(protectedGame.getPlant(2,0).getHealth()==Sunflower.HEALTH && protectedGame.getBasketballs().isEmpty(),"同时6个篮球都被保护伞挡开");
        GameModel ammoGame=game(false);ammoGame.plant(PlantType.WALL_NUT,2,0);CatapultZombie limited=new CatapultZombie(2,CatapultZombie.STOP_X);ammoGame.addZombie(limited);step(ammoGame,62);
        check(limited.getBalls()==0 && limited.getX()<CatapultZombie.STOP_X && ammoGame.getPlant(2,0).getHealth()==2500,"准确20球，耗尽后向左开动");
        GameModel crush=game(false);crush.plant(PlantType.SUNFLOWER,2,4);CatapultZombie vehicle=new CatapultZombie(2,crush.getPlant(2,4).getX()+48);set(vehicle,"balls",0);crush.addZombie(vehicle);step(crush,.2);
        check(crush.getPlant(2,4)==null && crush.getIceRemaining(2)==0,"无弹车碾压，不铺冰");vehicle.burn(1800);step(crush,.1);
        check(crush.getEffects().stream().anyMatch(e->"catapult".equals(e.getMonsterKind())) && crush.drainEvents().contains(GameEvent.VEHICLE_EXPLOSION),"车辆死亡有自己的画面和爆炸声");
    }
    private static void bungee()throws Exception{
        GameModel g=game(false);g.plant(PlantType.SUNFLOWER,2,2);Plant flower=g.getPlant(2,2);BungeeZombie b=new BungeeZombie(2,900);g.addZombie(b);
        check(b.getTargetCol()==2 && b.getHealth()==450 && b.isAirborne() && !b.canBeMowed(),"落点锁在植物格，450生命，不触发小推车");until(g,b,BungeeZombie.State.RISING);
        check(b.getCargo()==flower && flower.isCarried() && g.getPlant(2,2)==flower,"吊起时保存同一植物引用");g.togglePause();double altitude=b.getAltitude();step(g,.8);check(b.getAltitude()==altitude,"暂停冻结绳索和植物");g.togglePause();
        GameModel saved=copy(g);BungeeZombie resumed=(BungeeZombie)saved.getZombies().get(0);check(resumed.getCargo()==saved.getPlant(2,2) && resumed.getCargo().isCarried(),"读档仍是同一个被抓植物");
        resumed.takeDamage(10000);step(saved,.02);check(saved.getPlant(2,2)!=null && !saved.getPlant(2,2).isCarried() && saved.getPlant(2,2).isAlive(),"上升时击杀，植物留在原格");
        step(g,2);check(g.getPlant(2,2)==null && b.hasEscaped() && g.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.PLANT_DEATH),"成功偷走只移除，不画啃食死亡");
        GameModel umbrella=game(false);umbrella.plant(PlantType.SUNFLOWER,2,2);umbrella.plant(PlantType.UMBRELLA_LEAF,1,3);BungeeZombie bounced=new BungeeZombie(2,900);umbrella.addZombie(bounced);step(umbrella,5);
        check(bounced.wasReflected() && bounced.hasEscaped() && umbrella.getPlant(2,2)!=null && umbrella.drainEvents().contains(GameEvent.BUNGEE_BOUNCE),"相邻伞弹回下降中的蹦极");
        GameModel late=game(false);late.plant(PlantType.SUNFLOWER,2,2);BungeeZombie landed=new BungeeZombie(2,900);late.addZombie(landed);until(late,landed,BungeeZombie.State.HOVERING);late.plant(PlantType.UMBRELLA_LEAF,1,2);step(late,6);
        check(!landed.wasReflected() && late.getPlant(2,2)==null,"落地后再种伞来不及");
        GameModel shell=game(false);shell.plant(PlantType.PUMPKIN,2,2);shell.plant(PlantType.SUNFLOWER,2,2);BungeeZombie thief=new BungeeZombie(2,900);shell.addZombie(thief);step(shell,9);
        check(shell.getPlant(2,2)==null && shell.getPumpkin(2,2)!=null,"优先偷上层，留下南瓜");
        GameModel cannon=game(false);plants(cannon)[2][2]=new CobCannon(2,2);plants(cannon)[1][2]=new GraveBuster(1,2);check(cannon.findBungeePlant(2,2)==null && cannon.findBungeePlant(1,2)==null,"不偷炮和吞噬者");
        GameModel swap=game(false);swap.plant(PlantType.SUNFLOWER,2,2);BungeeZombie locked=new BungeeZombie(2,900);swap.addZombie(locked);until(swap,locked,BungeeZombie.State.GRABBING);
        Plant grabbed=swap.getPlant(2,2);
        check(locked.getHeldPlant()==grabbed && grabbed.isHeldByBungee() && !grabbed.isCarried(),
                "开始抓取时由蹦极绘制植株，但还没有把根吊起来");
        Plant replacement=new Peashooter(2,2);plants(swap)[2][2]=replacement;step(swap,3);
        check(swap.getPlant(2,2)==replacement && !replacement.isHeldByBungee() && !grabbed.isHeldByBungee(),
                "抓取期间换掉旧植物，释放旧引用并留下新植物");
        GameModel upgrade=game(false);upgrade.plant(PlantType.REPEATER,2,2);BungeeZombie carrier=new BungeeZombie(2,900);upgrade.addZombie(carrier);until(upgrade,carrier,BungeeZombie.State.RISING);
        check(!upgrade.canPlantAt(PlantType.GATLING_PEA,2,2),"吊起途中不能升级植物");
    }
    private static void squash()throws Exception{
        RedEyeNewspaperZombie paper=new RedEyeNewspaperZombie(2,500);paper.hitBySquash(1800);check(paper.getHealth()==900 && paper.getPaper()==0,"原版18号伤害标志：同时打报纸和身体");
        GameModel g=game(false);g.plant(PlantType.SQUASH,2,3);Squash s=(Squash)g.getPlant(2,3);NormalZombie a=new NormalZombie(2,s.getX()+70);ConeheadZombie b=new ConeheadZombie(2,s.getX()+75);GargantuarZombie giant=new GargantuarZombie(2,s.getX()+73);g.addZombie(a);g.addZombie(b);g.addZombie(giant);
        check(g.findBlockingPlant(a,a.getX()-1)==null,"成熟窝瓜不让僵尸停步空啃");
        step(g,1.3);check(s.getSquashState()==Squash.State.RISING && s.getAltitude()>0 && a.isAlive(),"先观察、蓄力，再跃起，不提前伤害");
        GameModel saved=copy(g);Squash restored=(Squash)saved.getPlant(2,3);check(restored.getSquashState()==s.getSquashState(),"中途保存跳跃动作");step(saved,.6);
        check(!saved.getZombies().stream().anyMatch(z->z instanceof NormalZombie || z instanceof ConeheadZombie) && saved.getZombies().stream().anyMatch(z->z instanceof GargantuarZombie && z.getHealth()==GargantuarZombie.HEALTH-Squash.DAMAGE),"同落点多目标2700，巨人存活");
        check(saved.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.CHARRED || e.getKind()==VisualEffect.Kind.ZOMBIE_DEATH) && saved.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.SQUASH_DUST),"压击灰尘，无烧焦或普通倒地");
        GameModel airborne=game(false);airborne.plant(PlantType.SQUASH,2,3);Squash guard=(Squash)airborne.getPlant(2,3);airborne.addZombie(new BalloonZombie(2,guard.getX()+30));airborne.addZombie(new DiggerZombie(2,guard.getX()+40));step(airborne,.3);check(guard.getSquashState()==Squash.State.IDLE,"不为气球和地下矿工起跳");
    }
    private static void roster(){
        check(SurvivalRoster.newest(18)==SurvivalRoster.Kind.CATAPULT && SurvivalRoster.newest(19)==SurvivalRoster.Kind.BUNGEE,"18/19天介绍新品种");
        check(!SurvivalRoster.unlocked(17).contains(SurvivalRoster.Kind.CATAPULT) && !SurvivalRoster.unlocked(18).contains(SurvivalRoster.Kind.BUNGEE),"不提前越级");
        check(new NormalZombie(2,500).getHealth()==100 && ActorGeometry.zombieSize(new NormalZombie(2,500))==1,"不改普通僵尸的血量或大小");
    }
    private static void until(GameModel g,BungeeZombie b,BungeeZombie.State state){for(int i=0;i<600 && b.getBungeeState()!=state;i++){g.update(.02);}check(b.getBungeeState()==state,"进入阶段 "+state);}
    private static GameModel copy(GameModel g)throws Exception{Path path=Files.createTempDirectory(Path.of("out"),"roof-save-").resolve("game.dat");try(GameSaveStore store=new GameSaveStore(path,true)){store.save(g,false);}try(GameSaveStore store=new GameSaveStore(path,true)){GameModel loaded=store.load().orElseThrow().model();loaded.togglePause();return loaded;}}
    private static Plant[][] plants(GameModel g)throws Exception{return (Plant[][])get(g,"plants");}
    private static Object get(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    private static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

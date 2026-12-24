package pvz;
import pvz.model.*;
import pvz.persistence.GameSaveStore;
import java.nio.file.*;
import java.util.*;

/** 紫卡规则、两格占位、定点炮击、范围受寒、强化读报与中途保存。 */
public final class PurpleUpgradeTest {
    private PurpleUpgradeTest(){ }
    public static void main(String[] args)throws Exception{selection();upgrades();winter();cannon();red();spawnGate();save();System.out.println("PASS: all plants choose 10 with upgrade bases, 200/500 purple upgrades, single two-cell cannon ownership/contact/shovel, manual aim/load/reload/2700 blast/pause, 80/26 ice splash through shields, red paper 450/body 2700/rage and day-10 gate, saved cannon/flight/red variant");}
    private static GameModel fixture()throws Exception{GameModel g=GameModel.survival(42L);g.start();set(g,"sunshine",20000);set(g,"seedDeck",new ArrayList<>(List.of(PlantType.values())));return g;}
    private static Plant[][] plants(GameModel g)throws Exception{var f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);return (Plant[][])f.get(g);}
    private static void selection(){
        GameModel g=GameModel.survival(42L);g.startIntro();step(g,3.6);check(g.getSelectablePlants().size()==PlantType.values().length && EnumSet.copyOf(g.getSelectablePlants()).equals(EnumSet.allOf(PlantType.class)) && g.getRequiredSeedCount()==10,"生存所有植物选10，显示顺序另由原版选卡顺序测试检查");
        PlantType[] deck={PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.WALL_NUT,PlantType.SNOW_PEA,PlantType.CHERRY_BOMB,PlantType.POTATO_MINE,PlantType.WINTER_MELON,PlantType.COB_CANNON,PlantType.JALAPENO,PlantType.CHOMPER};
        for(PlantType p:deck){check(g.toggleSeed(p),"选卡");}check(g.canConfirmSeeds() && g.getSeedSelectionProblem().contains("提示"),"缺底座只提示");
        check(pvz.SeedTestSupport.confirm(g) && g.getSeedDeck().contains(PlantType.WINTER_MELON) && g.getSeedDeck().contains(PlantType.COB_CANNON),"可以忽略提示带入紫卡");
    }
    private static void upgrades()throws Exception{
        GameModel g=fixture();int sun=g.getSunshine();check(!g.plant(PlantType.WINTER_MELON,2,2) && !g.plant(PlantType.COB_CANNON,2,3) && g.getSunshine()==sun,"空地升级失败不扣款");
        check(g.plant(PlantType.MELON_PULT,2,2) && g.plant(PlantType.WINTER_MELON,2,2),"冰瓜升级");check(g.getSunshine()==sun-500 && g.getPlant(2,2) instanceof WinterMelon && g.getPlantCooldown(PlantType.WINTER_MELON)==50,"300底座+200紫卡");
        check(!g.plant(PlantType.WINTER_MELON,2,2),"不能重复升级");GameModel c=fixture();check(c.plant(PlantType.KERNEL_PULT,1,3),"玉米底座一");step(c,7.52);check(c.plant(PlantType.KERNEL_PULT,1,4),"玉米底座二");
        check(c.plant(PlantType.COB_CANNON,1,4),"可点右格升级同一对");Plant cannon=c.getPlant(1,3);check(cannon instanceof CobCannon && c.getPlant(1,4)==cannon && plants(c)[1][4]==null,"仅存一份两格锚点");
        check(c.getSunshine()==20000-700 && c.getPlantCooldown(PlantType.COB_CANNON)==50,"100+100+500及50秒卡片冷却");
        check(!c.canPlantAt(PlantType.SUNFLOWER,1,4),"右半格不能穿种");step(c,.1);near(((CobCannon)cannon).getActionAge(),.1,"每步只更新一次");
        NormalZombie eater=new NormalZombie(1,cannon.getContactX()+49);c.addZombie(eater);step(c,1);check(eater.isEating() && eater.getX()>=cannon.getContactX()+46,"在右半格前啃食");
        check(c.shovel(1,4) && c.getPlant(1,3)==null && c.getPlant(1,4)==null,"铲右半格整株移除");
        GameModel edge=fixture();plants(edge)[2][8]=new KernelPult(2,8);check(!edge.plant(PlantType.COB_CANNON,2,8),"边界不能缺一个底座");plants(edge)[2][7]=new KernelPult(2,7);edge.layIce(2,GameConfig.CELL_WIDTH*8);check(!edge.plant(PlantType.COB_CANNON,2,7),"任一格有冰道均不可升级");
    }
    private static void winter()throws Exception{
        GameModel g=fixture();ScreenDoorZombie door=new ScreenDoorZombie(2,650);RedEyeNewspaperZombie paper=new RedEyeNewspaperZombie(1,650);Zomboni car=new Zomboni(3,650);NormalZombie far=new NormalZombie(0,650);
        for(Zombie z:List.of(door,paper,car,far)){g.addZombie(z);}g.addLobbedProjectile(new LobbedProjectile(new WinterMelon(2,0),door,LobbedProjectile.Kind.WINTER_MELON));step(g,1.46);
        check(door.getHealth()==190 && door.isChilled(),"80直击越铁门并减速本体");check(paper.getHealth()==2674 && paper.isChilled(),"26溅射越报纸减速");check(car.getHealth()==1324 && !car.isChilled(),"冰车受伤但免疫寒冷");check(far.getHealth()==100 && !far.isChilled(),"不跨两行");
        GameModel actual=fixture();plants(actual)[2][0]=new WinterMelon(2,0);actual.addZombie(new BucketheadZombie(2,700));step(actual,.4);check(actual.getLobbedProjectiles().stream().anyMatch(s->s.getKind()==LobbedProjectile.Kind.WINTER_MELON),"真实投手发射冰瓜，不退化成玉米");check(actual.drainEvents().contains(GameEvent.WINTER_THROW),"冰瓜释放同时播放原冰晶发射声");
    }
    private static void cannon()throws Exception{
        GameModel g=fixture();CobCannon c=new CobCannon(2,0);plants(g)[2][0]=c;step(g,6.3);check(c.isReady(),"初始准备和装填");check(g.getCobProjectiles().isEmpty(),"不自动开炮");
        NormalZombie target=new NormalZombie(2,650),neighbor=new NormalZombie(1,650),far=new NormalZombie(4,650);RedEyeNewspaperZombie red=new RedEyeNewspaperZombie(3,650);for(Zombie z:List.of(target,neighbor,far,red)){g.addZombie(z);}
        check(!g.fireCobCannon(c,Double.NaN,100) && !g.fireCobCannon(c,-1,100),"无效落点拒绝");check(g.fireCobCannon(c,650,205),"手动指定落点");check(!g.fireCobCannon(c,650,205),"不能重复开火");step(g,2.10);check(g.getCobProjectiles().size()==1,"按释放点生成一枚炮弹");
        double flight=g.getCobProjectiles().get(0).getAge(),pose=c.getActionAge();g.togglePause();step(g,1);near(g.getCobProjectiles().get(0).getAge(),flight,"暂停飞行");near(c.getActionAge(),pose,"暂停炮身");g.togglePause();step(g,2.0);
        check(!target.isAlive() && !neighbor.isAlive() && red.getHealth()==450 && far.getHealth()==100,"2700范围爆炸与范围外安全");check(g.drainEvents().contains(GameEvent.COB_EXPLOSION),"独立落地爆炸事件");
        for(int i=0;i<1600;i++){c.update(.02,g);}check(c.isReady(),"发射后30秒再装填");
        GameModel border=fixture();NormalZombie twoRowsUp=new NormalZombie(1,650),up=new NormalZombie(2,650),down=new NormalZombie(4,650);for(Zombie z:List.of(twoRowsUp,up,down)){border.addZombie(z);}
        border.addCobProjectile(new CobProjectile(new CobCannon(3,0),650,GameConfig.CELL_HEIGHT*3));step(border,2.02);
        check(twoRowsUp.getHealth()==100 && !up.isAlive() && !down.isAlive(),"点击行边界也不能扩成四行爆炸");check(border.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.BLAST_MARK && e.getDuration()==1),"原生一秒爆炸地面痕迹");
    }
    private static void red(){
        RedEyeNewspaperZombie red=new RedEyeNewspaperZombie(2,600);check(red.getPaper()==450 && red.getHealth()==2700,"报纸3倍、本体10倍");check(!red.hitByProjectile(160,true) && !red.isChilled() && red.getPaperStage()==1,"大报纸挡正面冰弹并切换破损");red.takeDamage(310);check(red.getPaper()==0 && red.getHealth()==2680,"破报伤害溢出");
        GameModel g=new GameModel();red.update(.02,g);check(red.isRaging(),"破报愤怒");red.applyButter();double rage=red.getRageProgress();for(int i=0;i<50;i++){double acting=red.advanceButter(.02);if(acting>0){red.update(acting,g);}}near(red.getRageProgress(),rage,"黄油冻结惊讶动作");red.takeDamage(900);check(red.isArmLost(),"按强化身体比例断臂");
    }
    private static void spawnGate()throws Exception{
        for(int day:new int[]{9,10,15}){GameModel g=fixture();set(g,"survivalRound",day);WaveManager waves=new WaveManager(LevelConfig.EIGHTH,42L,new int[]{GameModel.survivalPrelude(day),GameModel.survivalHorde(day)});int red=0;Set<Zombie> seen=Collections.newSetFromMap(new IdentityHashMap<>());
            for(int i=0;i<22000 && !waves.isFinished();i++){waves.update(.02,g);for(Zombie z:g.getZombies()){if(seen.add(z) && z instanceof RedEyeNewspaperZombie){red++;}}}check(day<10?red==0:red>0,"红眼从第十天加入，day="+day);}
    }
    private static void save()throws Exception{
        GameModel g=fixture();CobCannon c=new CobCannon(2,1);plants(g)[2][1]=c;step(g,6.3);g.fireCobCannon(c,600,200);step(g,2.2);g.addZombie(new RedEyeNewspaperZombie(1,700));
        Path file=Path.of("out/purple-upgrades-check.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(g,false);}try(GameSaveStore store=new GameSaveStore(file,true)){GameModel restored=store.load().orElseThrow().model();check(restored.getState()==GameState.PAUSED && restored.getPlant(2,1)==restored.getPlant(2,2),"读档两格仍同属一门炮且暂停");check(restored.getCobProjectiles().size()==1 && restored.getZombies().stream().anyMatch(z->z instanceof RedEyeNewspaperZombie),"保存升空炮弹与强化读报");}
    }
    private static void set(Object object,String name,Object value)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private static void step(GameModel g,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){g.update(.02);}}
    private static void near(double a,double b,String text){check(Math.abs(a-b)<1e-6,text);}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

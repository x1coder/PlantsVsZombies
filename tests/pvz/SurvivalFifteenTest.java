package pvz;
import pvz.model.*;
import pvz.persistence.GameSaveStore;
import java.nio.file.*;
import java.util.*;
/** 十五天门槛、提示式紫卡、炮口连接、砸击/投掷/开盒及中途恢复。 */
public final class SurvivalFifteenTest {
    private SurvivalFifteenTest(){ }
    public static void main(String[] args)throws Exception{seeds();muzzle();giant();jack();waves();save();legacy();System.out.println("PASS: 70 days/66195 scheduled spawns, gradual giant/jack gates, optional purple-base warning with real planting guard, native cannon muzzle/angle/size, giant crush/one thrown imp/landing, jack fuse/pop/area blast/early kill/butter pause, saved special actions and legacy day-11 continuation");}
    private static GameModel game(){GameModel g=GameModel.survival(42L);g.start();return g;}
    private static Plant[][] plants(GameModel g)throws Exception{var f=GameModel.class.getDeclaredField("plants");f.setAccessible(true);return (Plant[][])f.get(g);}
    private static void seeds(){
        GameModel g=GameModel.survival(42L);g.startIntro();step(g,3.6);
        for(PlantType type:new PlantType[]{PlantType.GATLING_PEA,PlantType.WINTER_MELON,PlantType.COB_CANNON,PlantType.SUNFLOWER,PlantType.SNOW_PEA,PlantType.WALL_NUT,PlantType.POTATO_MINE,PlantType.CHERRY_BOMB,PlantType.JALAPENO,PlantType.CHOMPER}){g.toggleSeed(type);}
        check(g.canConfirmSeeds() && g.getSeedSelectionProblem().contains("仍可"),"缺少底座仍可开战，但有提示");check(pvz.SeedTestSupport.confirm(g),"忽略升级提示");step(g,3.4);
        int sun=g.getSunshine();for(PlantType type:new PlantType[]{PlantType.GATLING_PEA,PlantType.WINTER_MELON,PlantType.COB_CANNON}){check(g.getSeedDeck().contains(type) && !g.plant(type,2,2),"带入不等于可在空地种植");}check(g.getSunshine()==sun,"错误种植不扣阳光");
    }
    private static void muzzle(){
        CobCannon cannon=new CobCannon(2,1);CobProjectile shot=new CobProjectile(cannon,650,205);ActorGeometry.Offset point=ActorGeometry.cobLaunch();
        near(shot.getX(),cannon.getX()+GameConfig.CELL_WIDTH*.5+point.x(),"炮弹连接原炮口X");near(shot.getY(),205+point.y(),"连接抬炮后真正的出弹高度");check(point.x()<-20 && point.y()<-130,"不再从两格正中央的固定低位置冒出");near(shot.getAngle(),ActorGeometry.cobAngle(),"保持原炮弹角度");near(shot.getWidth(),ActorGeometry.cobWidth(),"原炮弹长度");
        double x=shot.getX(),y=shot.getY();shot.update(.02);near(shot.getX(),x,"出生首帧仍接住炮口");near(shot.getY(),y,"出生首帧不跳离炮口");shot.update(.02);check(shot.getY()<y-15,"下一帧向上离炮");
    }
    private static void giant()throws Exception{
        GameModel g=game();WallNut nut=new WallNut(2,4);plants(g)[2][4]=nut;GargantuarZombie giant=new GargantuarZombie(2,nut.getX()+61);g.addZombie(giant);step(g,.04);check(giant.getGargantuarState()==GargantuarZombie.State.SMASHING,"触碰后抬杆");step(g,1.0);check(nut.isAlive() && g.getPlant(2,4)==nut,"落杆前不能提前伤害");step(g,.4);check(!nut.isAlive() && g.getPlant(2,4)==null,"砸击直接摧毁坚果");check(g.drainEvents().contains(GameEvent.GARG_THUMP),"落杆声时机");
        GameModel f=game();GargantuarZombie thrower=new GargantuarZombie(2,740);thrower.burn(1800);check(thrower.isAlive() && thrower.getHealth()==1200 && !thrower.canBeDevoured(),"3000身体及大嘴花限制");f.addZombie(thrower);step(f,.04);check(thrower.getGargantuarState()==GargantuarZombie.State.THROWING,"半血开始投掷");thrower.applyButter();double age=thrower.getActionAge();step(f,.7);near(thrower.getActionAge(),age,"黄油冻结投掷");step(f,4.45);
        check(f.getZombies().stream().filter(z->z instanceof ImpZombie).count()==1 && !thrower.carriesImp(),"只投出一个小鬼且背上消失");ImpZombie imp=(ImpZombie)f.getZombies().stream().filter(z->z instanceof ImpZombie).findFirst().orElseThrow();check(imp.isAirborne() || imp.isLanding(),"小鬼有独立空中/落地过程");step(f,2.2);check(!imp.isAirborne() && !imp.isLanding() && imp.getX()<400,"落向后排再行动");step(f,.8);check(f.getZombies().stream().filter(z->z instanceof ImpZombie).count()==1,"不能反复投掷");
        GameModel miss=game();plants(miss)[1][4]=new Sunflower(1,4);GargantuarZombie swing=new GargantuarZombie(1,484);miss.addZombie(swing);step(miss,.04);miss.shovel(1,4);step(miss,1.5);check(miss.getPlant(1,4)==null,"铲掉目标时砸空，不伤其它格");
    }
    private static void jack()throws Exception{
        GameModel g=game();JackInTheBoxZombie jack=new JackInTheBoxZombie(2,500,.04);g.addZombie(jack);plants(g)[2][5]=new WallNut(2,5);plants(g)[1][5]=new Sunflower(1,5);plants(g)[3][5]=new CobCannon(3,5);plants(g)[0][5]=new Sunflower(0,5);NormalZombie neighbor=new NormalZombie(2,510);g.addZombie(neighbor);
        step(g,.08);check(jack.isOpening() && g.getPlant(2,5)!=null,"开盒不立即爆炸");jack.applyButter();double p=jack.getOpeningProgress();step(g,1);near(jack.getOpeningProgress(),p,"黄油冻结开盒");g.togglePause();double fuse=jack.getButterSeconds();step(g,.8);near(jack.getButterSeconds(),fuse,"菜单暂停冻结定身");g.togglePause();step(g,4.3);
        check(jack.hasExploded() && !jack.isAlive() && g.getPlant(2,5)==null && g.getPlant(1,5)==null && g.getPlant(3,5)==null && g.getPlant(3,6)==null,"爆炸移除附近植物与整门两格炮");check(g.getPlant(0,5)!=null && neighbor.isAlive(),"范围外植物和其它敌方僵尸不被炸掉");check(g.getEffects().stream().anyMatch(e->e.getKind()==VisualEffect.Kind.JACK_EXPLOSION),"独立紫烟/弹簧爆炸");
        GameModel killed=game();JackInTheBoxZombie early=new JackInTheBoxZombie(2,500,.03);killed.addZombie(early);step(killed,.04);early.takeDamage(500);step(killed,1.5);check(!early.hasExploded() && killed.getEffects().stream().noneMatch(e->e.getKind()==VisualEffect.Kind.JACK_EXPLOSION),"击败可阻止爆炸");
    }
    private static void waves()throws Exception{
        int total=0;for(int day=1;day<=GameModel.SURVIVAL_ROUNDS;day++){total+=java.util.Arrays.stream(GameModel.survivalWaveCounts(day)).sum();}check(total==66195 && GameModel.SURVIVAL_ROUNDS==70,"七十天递增配置");
        for(int day:new int[]{6,9,15}){GameModel g=game();set(g,"survivalRound",day);WaveManager wave=new WaveManager(LevelConfig.EIGHTH,42L,new int[]{GameModel.survivalPrelude(day),GameModel.survivalHorde(day)});for(int n=0;n<26000 && !wave.isFinished();n++){wave.update(.02,g);}check(wave.isFinished(),"完整生成");boolean garg=g.getZombies().stream().anyMatch(z->z instanceof GargantuarZombie),jack=g.getZombies().stream().anyMatch(z->z instanceof JackInTheBoxZombie);check(day==6?!garg && !jack:garg && jack,"舞王之后逐渐解锁小丑与巨人");}
    }
    private static void save()throws Exception{
        GameModel g=game();GargantuarZombie giant=new GargantuarZombie(1,760);giant.takeDamage(1600);g.addZombie(giant);g.addZombie(new JackInTheBoxZombie(3,700,.02));step(g,.4);Path file=Path.of("out/fifteen-check.dat");try(GameSaveStore store=new GameSaveStore(file,true)){store.save(g,false);}try(GameSaveStore store=new GameSaveStore(file,true)){GameModel loaded=store.load().orElseThrow().model();check(loaded.getState()==GameState.PAUSED && ((GargantuarZombie)loaded.getZombies().get(0)).getGargantuarState()==giant.getGargantuarState(),"保存巨人投掷阶段");check(((JackInTheBoxZombie)loaded.getZombies().get(1)).isOpening(),"保存开盒中间状态");loaded.togglePause();step(loaded,1);check(loaded.getZombies().stream().anyMatch(z->z instanceof ImpZombie),"恢复后只按计时投出小鬼");}
    }
    private static void legacy()throws Exception{
        GameModel old=game();set(old,"survivalRound",10);set(old,"survivalRevision",10);set(old,"state",GameState.WON);old.prepareToResume();check(old.getSurvivalRound()==11 && old.getState()==GameState.PAUSED,"旧十天通关存档接第十一天");old.togglePause();step(old,3.6);check(old.isChoosingSeeds() && old.getPreviewZombies().stream().anyMatch(z->z instanceof GargantuarZombie) && old.getPreviewZombies().stream().anyMatch(z->z instanceof JackInTheBoxZombie),"新关预览与选卡");
    }
    private static void set(Object o,String name,Object value)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    private static void step(GameModel g,double t){for(int i=0;i<(int)Math.round(t/.02);i++){g.update(.02);}}
    private static void near(double a,double b,String text){check(Math.abs(a-b)<1e-6,text);}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

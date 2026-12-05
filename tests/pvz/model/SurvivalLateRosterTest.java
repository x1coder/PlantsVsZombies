package pvz.model;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 走真实的选卡、碰撞和出怪入口，验证新增角色和第25天的开关。 */
public final class SurvivalLateRosterTest {
    public static void main(String[] args)throws Exception{
        garlic();
        spikeweed();
        twinsAndGrave();
        snorkel();
        denseWaves();
        System.out.println("PASS: garlic, spikeweed, twin sun, optional grave, snorkel, pogo and dense survival days");
    }

    private static void garlic()throws Exception{
        GameModel game=selected(false);
        check(game.plant(PlantType.GARLIC,0,3),"种下大蒜");
        Plant plant=game.getPlant(0,3);
        NormalZombie zombie=new NormalZombie(0,plant.getX()+31);
        game.addZombie(zombie);
        game.update(.02);
        check(plant.getHealth()<400,"僵尸确实咬到大蒜");
        game.drainEvents();
        step(game,.6);
        check(!game.drainEvents().contains(GameEvent.GARLIC_DISGUST) && zombie.getLaneDrawOffset()==0 && zombie.isEating(),
                "先停顿咀嚼，不在咬到的瞬间换道或播放嫌弃声");
        step(game,.2);
        check(game.drainEvents().stream().filter(e->e==GameEvent.GARLIC_DISGUST).count()==1,
                "咬到后约0.7秒只触发一次大蒜嫌弃声");
        step(game,.8);
        check(zombie.getRow()==0 && zombie.getLaneDrawOffset()==0 && !zombie.isEating(),"嫌弃停顿期间仍留在原排，停止啃咬");
        double phase=zombie.getWalkPhase();
        step(game,.4);
        check(zombie.getRow()==0 && zombie.getLaneDrawOffset()>0 && zombie.getWalkPhase()>phase,
                "1.7秒后迈步斜向换道，动画和位移同步");
        set(game,"state",GameState.PAUSED);
        double offset=zombie.getLaneDrawOffset();
        step(game,.6);
        check(zombie.getLaneDrawOffset()==offset,"暂停不推进换道动作");
        set(game,"state",GameState.RUNNING);
        step(game,.8);
        check(zombie.getRow()==1 && game.zombiesInRow(0).isEmpty() && game.zombiesInRow(1).contains(zombie),"边路换到唯一合法相邻排");
        check(plant.getHealth()==400-NormalZombie.BITE_DAMAGE,"单次啃咬后离开原排");
        check(!game.drainEvents().contains(GameEvent.GARLIC_DISGUST),"换道完成不重复播放声音");

        GameModel lastBite=selected(false);
        check(lastBite.plant(PlantType.GARLIC,0,3),"最后一口测试使用实战大蒜");
        Plant finalClove=lastBite.getPlant(0,3);
        finalClove.takeDamage(Garlic.HEALTH-NormalZombie.BITE_DAMAGE);
        lastBite.addZombie(new NormalZombie(0,finalClove.getX()+31));
        step(lastBite,.1);
        check(!finalClove.isAlive() && lastBite.drainEvents().contains(GameEvent.PLANT_EATEN),"吃完大蒜仍有吞咽事件");
        step(lastBite,.8);
        check(lastBite.drainEvents().contains(GameEvent.GARLIC_DISGUST),"大蒜消失后仍能完成嫌弃声音");
    }

    private static void spikeweed()throws Exception{
        GameModel game=selected(true);
        check(game.plant(PlantType.LILY_PAD,2,3) && !game.plant(PlantType.SPIKEWEED,2,3),"地刺不能放到莲叶上");
        check(game.plant(PlantType.SPIKEWEED,0,4),"地刺可种在草坪");
        Spikeweed spikes=(Spikeweed)game.getPlant(0,4);
        NormalZombie stroller=new NormalZombie(0,spikes.getX()+16);
        game.addZombie(stroller);
        step(game,.12);
        check(stroller.getHealth()==100 && spikes.getActionAge()>=0,"先播放地刺抬刺动作，再结算伤害");
        step(game,.2);
        check(stroller.getHealth()==80 && !stroller.isEating() && spikes.getHealth()==300,"地刺接触伤害，不受普通啃咬");
        step(game,1);
        check(stroller.getHealth()==60,"持续接触时每秒只扎一次，不按动画帧重复扣血");
        Zomboni probe=new Zomboni(0,0);
        Zomboni car=new Zomboni(0,spikes.getX()-VehicleGeometry.tire(probe,game));
        game.addZombie(car);
        step(game,.12);
        check(!car.isAlive() && !spikes.isAlive(),"地刺与冰车同时消耗");
    }

    private static void twinsAndGrave()throws Exception{
        GameModel game=selected(false);
        check(!game.canPlantAt(PlantType.TWIN_SUNFLOWER,0,1),"双子向日葵需要底座");
        check(game.plant(PlantType.SUNFLOWER,0,1) && game.plant(PlantType.TWIN_SUNFLOWER,0,1),"紫卡升级整格植物");
        check(game.getPlant(0,1) instanceof TwinSunflower && game.getPlantCooldown(PlantType.TWIN_SUNFLOWER)>49,
                "替换为双子向日葵并在正确卡片上计冷却");
        TwinSunflower twin=(TwinSunflower)game.getPlant(0,1);
        step(game,5.8);
        check(twin.getGlow()>.6,"双花盘在生产前逐渐亮起");
        step(game,.22);
        check(twin.getGlow()>.6,"产出瞬间不能突然熄灭");
        step(game,.18);
        List<Sun> coins=game.getSuns().stream().filter(Sun::isPlantProduced).toList();
        check(coins.size()==2 && coins.get(0).getX()!=coins.get(1).getX() && coins.stream().allMatch(s->s.getValue()==25),"两份可独立拾取的25阳光");
        step(game,10);
        check(game.getSuns().stream().filter(Sun::isPlantProduced).count()==2,"下一轮沿用普通向日葵的10秒产出节奏");
        step(game,.5);
        check(twin.getGlow()==0,"生产后平滑退光");
        set(game,"sunshine",300);
        var grave=game.getGraves().get(0);
        check(game.plant(PlantType.GRAVE_BUSTER,grave.row(),grave.col()),"带墓碑吞噬者能在生存使用");
        step(game,5);
        check(!game.hasGraveAt(grave.row(),grave.col()),"墓碑已清理");
    }

    private static void snorkel()throws Exception{
        GameModel game=selected(true);
        SnorkelZombie diver=new SnorkelZombie(2,GameConfig.POOL_ENTRY_X+4);
        game.addZombie(diver);
        step(game,1.2);
        check(diver.isSubmerged() && game.findLobTarget(2,100)==diver,"潜水时可被抛投植物选作目标");
        game.addProjectile(new Projectile(2,diver.getX()-10));
        step(game,.1);
        check(diver.getHealth()==SnorkelZombie.HEALTH,"直线子弹越过水下僵尸");
        check(game.plant(PlantType.LILY_PAD,2,7),"投放水路阻挡物");
        Plant pad=game.getLilyPad(2,7);
        for(int i=0;i<450 && !diver.isEating();i++){game.update(.02);}
        step(game,.1);
        check(!diver.isSubmerged() && diver.isEating() && pad.getHealth()<pad.getMaxHealth(),"潜水僵尸浮出后才啃食");
        game.addProjectile(new Projectile(2,diver.getX()-10));
        step(game,.1);
        check(diver.getHealth()==SnorkelZombie.HEALTH-20,"浮出后可被直线子弹命中");
    }

    private static void denseWaves()throws Exception{
        int lastCount=0,lastWaves=0;
        for(int day=1;day<=70;day++){
            int[] counts=GameModel.survivalWaveCounts(day);
            int total=Arrays.stream(counts).sum();
            check(total>lastCount && counts.length>=lastWaves,"每天数量递增，旗帜数不倒退");
            lastCount=total;lastWaves=counts.length;
        }
        check(GameModel.survivalHugeWaves(70)==15 && GameModel.survivalHugeWaves(25)>GameModel.survivalHugeWaves(24),"后期增加旗帜波但最多15波");
        check(SurvivalRoster.unlocked(20,false).contains(SurvivalRoster.Kind.POGO)
                && SurvivalRoster.unlocked(25,true).contains(SurvivalRoster.Kind.SNORKEL)
                && !SurvivalRoster.unlocked(25,false).contains(SurvivalRoster.Kind.SNORKEL),"普通跳跳进两张图，潜水只进泳池");
        GameModel game=GameModel.poolSurvival(117);
        set(game,"survivalRound",25);
        WaveManager waves=new WaveManager(LevelConfig.EIGHTH,512,GameModel.survivalWaveCounts(25));
        Set<Class<?>> duringPrelude=new HashSet<>();
        double lastGroup=0;
        int largestPrelude=0,largestWave=0,warnings=0;
        for(int tick=0;tick<30000 && !waves.isFinished();tick++){
            int before=waves.getSpawned(), prior=game.getZombies().size();
            waves.update(.02,game);
            if(game.drainEvents().contains(GameEvent.HUGE_WAVE)){warnings++;}
            int count=waves.getSpawned()-before;
            if(count==0){continue;}
            double at=tick*.02;
            if(waves.getCurrentWave()==1){
                check(count>=5 && (lastGroup==0 || at-lastGroup>=4.29 && at-lastGroup<=5.31),"普通时段每批至少5只，延长后的混编间隔约4.8秒");
                largestPrelude=Math.max(largestPrelude,count);
                lastGroup=at;
                for(Zombie z:game.getZombies().subList(prior,game.getZombies().size())){duringPrelude.add(z.getClass());}
            }else if(count>1){
                check(count>=5,"正式大波跟进单位也成群");
                largestWave=Math.max(largestWave,count);
            }
        }
        check(waves.isFinished() && warnings==waves.getHugeWaveCount() && duringPrelude.size()>=5
                && largestWave>largestPrelude,"正规旗帜波有预警且明显比随机混编前奏密");
    }

    private static GameModel selected(boolean pool)throws Exception{
        GameModel game=pool?GameModel.poolSurvival(23):GameModel.survival(23);
        game.startIntro();
        step(game,3.6);
        check(game.getSelectablePlants().size()==PlantType.values().length && java.util.EnumSet.copyOf(game.getSelectablePlants()).equals(java.util.EnumSet.allOf(PlantType.class)),"选卡按显示顺序包含全部植物且不重复");
        for(PlantType type:List.of(PlantType.SUNFLOWER,PlantType.TWIN_SUNFLOWER,PlantType.GARLIC,
                PlantType.SPIKEWEED,PlantType.LILY_PAD,PlantType.GRAVE_BUSTER,PlantType.WALL_NUT,PlantType.PEASHOOTER)){
            check(game.toggleSeed(type),"可选 "+type);
        }
        check(pvz.SeedTestSupport.confirm(game),"确认八张卡");
        step(game,3.4);
        set(game.getWaves(),"timer",999.0);
        return game;
    }

    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object object,String field,Object value)throws Exception{
        var property=object.getClass().getDeclaredField(field);
        property.setAccessible(true);
        property.set(object,value);
    }
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

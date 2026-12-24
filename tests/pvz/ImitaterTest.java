package pvz;
import java.io.*;
import pvz.model.*;
/** 真实种植和推进时间，检查复制植物，而不是只数卡片。 */
public final class ImitaterTest {
    private ImitaterTest(){}
    public static void main(String[] args)throws Exception{
        GameModel g=game(PlantType.PEASHOOTER,false);int sun=g.getSunshine();check(g.plant(PlantType.IMITATER,2,1),"种模仿卡");Plant copy=g.getPlant(2,1);
        check(copy.isTransforming() && copy.isImitated() && copy.getHealth()==300 && g.getSunshine()==sun-100,"变身前300生命，扣目标价格");
        check(g.getPlantCooldown(PlantType.IMITATER)==Peashooter.COOLDOWN && g.getPlantCooldown(PlantType.PEASHOOTER)==0 && g.plant(PlantType.PEASHOOTER,2,0),"独立冷却，紧接着用原卡");
        g.addZombie(new NormalZombie(2,650));step(g,1);check(copy.getAnimationTime()==0 && ((Peashooter)copy).getActionAge()<0,"变身时不射击");
        copy.takeDamage(100);check(copy.getHealth()==200,"变身中可被打死");double age=copy.getImitation().getAnimationTime();g.togglePause();step(g,.5);check(copy.getImitation().getAnimationTime()==age,"暂停冻结变身");g.togglePause();
        g=roundTrip(g);copy=g.getPlant(2,1);check(copy.isTransforming() && g.getImitaterTarget()==PlantType.PEASHOOTER,"读档保留目标和变身进度");step(g,2.3);
        check(!copy.isTransforming() && copy.getHealth()==Peashooter.HEALTH && g.drainEvents().contains(GameEvent.IMITATER_MORPH),"3.2秒变身、完整生命与音效");step(g,.5);check(((Peashooter)copy).isShooting(),"变身后目标子类攻击");
        GameModel dead=game(PlantType.WALL_NUT,false);dead.plant(PlantType.IMITATER,2,1);dead.getPlant(2,1).takeDamage(300);step(dead,.1);check(dead.getPlant(2,1)==null,"变身前死亡不会复活");
        GameModel nut=game(PlantType.WALL_NUT,false);nut.plant(PlantType.IMITATER,2,1);step(nut,3.3);check(nut.getPlant(2,1).getMaxHealth()==WallNut.HEALTH,"复制坚果4000生命");
        GameModel water=game(PlantType.LILY_PAD,true);check(water.plant(PlantType.IMITATER,2,1),"复制莲叶");check(!water.canPlantAt(PlantType.PEASHOOTER,2,1),"变身前莲叶不能支撑植物");step(water,3.3);check(water.plant(PlantType.PEASHOOTER,2,1),"完成后才支撑上层");
        GameModel shell=game(PlantType.PUMPKIN,false);shell.plant(PlantType.PEASHOOTER,2,1);check(shell.plant(PlantType.IMITATER,2,1),"复制南瓜");step(shell,3.3);check(shell.getPumpkin(2,1).getMaxHealth()==Pumpkin.HEALTH && shell.getPlant(2,1) instanceof Peashooter,"复制外壳保留宿主");
        GameModel coffee=game(PlantType.COFFEE_BEAN,false);coffee.plant(PlantType.FUME_SHROOM,2,1);check(coffee.plant(PlantType.IMITATER,2,1),"复制咖啡");step(coffee,3.3);check(coffee.getPlant(2,1).isAsleep(),"变身期间不提前唤醒");step(coffee,2.1);check(!coffee.getPlant(2,1).isAsleep(),"变身后才开始咖啡动作");
        GameModel cherry=game(PlantType.CHERRY_BOMB,false);cherry.plant(PlantType.IMITATER,2,1);step(cherry,3);check(cherry.getPlant(2,1).isTransforming(),"复制炸弹不提前点火");step(cherry,1.4);check(cherry.getPlant(2,1)==null,"变身后正常引爆");
        for(PlantType t:PlantType.values()){check(t.canBeImitated()==(t!=PlantType.IMITATER && t.upgradeBase()==null),"排除紫卡和自己");}
        GameModel alone=GameModel.survival(11);alone.startIntro();step(alone,3.6);alone.chooseImitater(PlantType.SUNFLOWER);
        for(PlantType t:new PlantType[]{PlantType.PEASHOOTER,PlantType.WALL_NUT,PlantType.CHERRY_BOMB,PlantType.LILY_PAD,PlantType.PUMPKIN,PlantType.FUME_SHROOM,PlantType.COFFEE_BEAN,PlantType.JALAPENO,PlantType.CHOMPER}){alone.toggleSeed(t);}
        check(pvz.SeedTestSupport.confirm(alone),"可只带模仿卡，不带目标原卡");CampaignModelTest.finishIntro(alone);check(!alone.getSeedDeck().contains(PlantType.SUNFLOWER) && alone.plant(PlantType.IMITATER,2,0),"种植只检查模仿卡的携带资格");
        System.out.println("PASS: Imitater choice/price/separate cooldown/3.2s transform/pause/save/damage; real subclass, lily, pumpkin, coffee, cherry, upgrade exclusions");
    }
    private static GameModel game(PlantType target,boolean pool)throws Exception{
        GameModel g=pool?GameModel.poolSurvival(91):GameModel.survival(91);g.startIntro();step(g,3.6);check(!g.chooseImitater(PlantType.GATLING_PEA) && !g.chooseImitater(PlantType.IMITATER),"拒绝紫卡和自己");check(g.chooseImitater(target),"选择复制目标");
        for(PlantType t:new PlantType[]{target,PlantType.PEASHOOTER,PlantType.LILY_PAD,PlantType.PUMPKIN,PlantType.FUME_SHROOM,PlantType.SUNFLOWER,PlantType.COFFEE_BEAN,PlantType.WALL_NUT,PlantType.POTATO_MINE}){if(g.getBankPlants().size()==g.getRequiredSeedCount()){break;}if(!g.getBankPlants().contains(t)){g.toggleSeed(t);}}
        check(pvz.SeedTestSupport.confirm(g),"确认十卡");CampaignModelTest.finishIntro(g);set(g,"sunshine",10000);set(g.getWaves(),"timer",100000.0);return g;
    }
    private static GameModel roundTrip(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var stream=new ObjectOutputStream(bytes)){stream.writeObject(g);}try(var stream=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)stream.readObject();}}
    private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
    private static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}

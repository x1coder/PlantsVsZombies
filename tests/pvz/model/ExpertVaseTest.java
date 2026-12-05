package pvz.model;

import java.io.*;
import java.util.*;

/** 3.0实际掉落/对战、版本恢复与钢地刺7.5秒冷却；不清怪、不补钱。 */
public final class ExpertVaseTest {
    private ExpertVaseTest(){ }
    public static void main(String[] args)throws Exception{
        cooldown();roster();snapshot();for(long seed:new long[]{42,71,117,2026}){natural(seed);}
        System.out.println("PASS: Spikerock matches Spikeweed 7.5s including old cooldown; v1/v2 unchanged, v3 35 vases/21 cards/16 plants/14 enemies/13 types, six new enemies and eleven new plants, real subclasses, pause/save/reset/old version compatibility and four natural combat wins");
    }
    private static void cooldown()throws Exception{
        check(PlantType.SPIKEROCK.getCooldown()==Spikeweed.COOLDOWN && Spikeweed.COOLDOWN==7.5,"两种地刺冷却相同");
        GameModel g=PlantingEffectsTest.board(0);check(g.plant(PlantType.SPIKEWEED,0,1) && g.plant(PlantType.SPIKEROCK,0,1),"合法升级");
        check(g.getPlantCooldown(PlantType.SPIKEROCK)==7.5,"实际写入7.5秒");step(g,7.48);check(g.getPlantCooldown(PlantType.SPIKEROCK)>0,"不能提前结束");step(g,.04);check(g.getPlantCooldown(PlantType.SPIKEROCK)==0,"7.5秒后完成");
        @SuppressWarnings("unchecked") Map<PlantType,Double> values=(Map<PlantType,Double>)get(g,"plantCooldowns");values.put(PlantType.SPIKEROCK,50.0);
        check(copy(g).getPlantCooldown(PlantType.SPIKEROCK)==7.5,"旧存档50秒立即按新上限显示");g.update(.02);check(g.getPlantCooldown(PlantType.SPIKEROCK)<7.5,"旧计时不再等待50秒");
    }
    private static void roster()throws Exception{
        VaseChallenge a=new VaseChallenge(7),b=new VaseChallenge(7,true),c=new VaseChallenge(7,3);
        check(a.version()==1 && a.vases().size()==25 && b.version()==2 && b.vases().size()==30,"原1.0和2.0内容保持");
        check(c.version()==3 && c.name().equals("砸罐子3.0") && c.vases().size()==35,"3.0七列35罐");
        check(c.vases().stream().filter(VaseChallenge.Vase::green).count()==4 && c.vases().stream().allMatch(v->v.col()>=2 && (!v.green() || v.plant()!=null)),"四绿罐，左两列布防");
        Set<PlantType> oldPlants=new HashSet<>(),newPlants=new HashSet<>();Set<VaseChallenge.Enemy> oldEnemies=new HashSet<>(),newEnemies=new HashSet<>();
        for(var v:b.vases()){if(v.plant()!=null){oldPlants.add(v.plant());}else{oldEnemies.add(v.enemy());}}
        for(var v:c.vases()){if(v.plant()!=null){newPlants.add(v.plant());}else{newEnemies.add(v.enemy());}}
        check(newPlants.size()==16 && c.vases().stream().filter(v->v.plant()!=null).count()==21,"16种共21张可部署植物");
        check(newEnemies.size()==13 && c.vases().stream().filter(v->v.enemy()!=null).count()==14,"13类共14只敌人，巨人还可抛小鬼");
        newPlants.removeAll(oldPlants);newEnemies.removeAll(oldEnemies);check(newPlants.size()==11 && newEnemies.size()==6,"增加11种植物和6种僵尸");
        check(c.vases().equals(new VaseChallenge(7,3).vases()) && !c.vases().equals(new VaseChallenge(8,3).vases()),"内容确定、每局换种子随机");
        for(VaseChallenge.Enemy enemy:VaseChallenge.Enemy.values()){
            GameModel g=GameModel.vasebreaker(7,3);var v=g.getVaseChallenge().vases().stream().filter(x->x.enemy()==enemy).findFirst().orElseThrow();smash(g,v);Zombie z=g.getZombies().get(0);
            boolean own=switch(enemy){case NORMAL->z instanceof NormalZombie;case CONE->z instanceof ConeheadZombie;case BUCKET->z instanceof BucketheadZombie;
                case PAPER->z instanceof NewspaperZombie;case POLE->z instanceof PoleVaultingZombie;case FOOTBALL->z instanceof FootballZombie;case JACK->z instanceof JackInTheBoxZombie;
                case DOOR->z instanceof ScreenDoorZombie;case POGO->z instanceof PogoZombie;case LADDER->z instanceof LadderZombie;case BALLOON->z instanceof BalloonZombie;
                case DIGGER->z instanceof DiggerZombie;case GARGANTUAR->z instanceof GargantuarZombie;};check(own,"复用真正的公共僵尸："+enemy);
        }
    }
    private static void snapshot()throws Exception{
        GameModel g=GameModel.vasebreaker(42,3);var c=g.getVaseChallenge();smash(g,c.vases().stream().filter(v->v.plant()!=null).findFirst().orElseThrow());var p=c.packets().get(0);c.pick(p.x(),p.y());
        g.togglePause();double age=p.age();step(g,2);check(p.age()==age,"暂停不丢卡");GameModel loaded=copy(g);
        check(loaded.getVaseChallenge().version()==3 && loaded.getVaseChallenge().selected()==loaded.getVaseChallenge().packets().get(0),"保存恢复3.0和选中引用");loaded.reset();
        check(loaded.getVaseChallenge().version()==3 && loaded.getVaseChallenge().vases().size()==35,"重玩不降级");
        for(boolean advanced:new boolean[]{false,true}){GameModel old=GameModel.vasebreaker(5,advanced);var f=VaseChallenge.class.getDeclaredField("version");f.setAccessible(true);f.setInt(old.getVaseChallenge(),0);
            check(copy(old).getVaseChallenge().version()==(advanced?2:1),"旧快照按advanced兼容");}
    }
    private static void natural(long seed){
        GameModel g=GameModel.vasebreaker(seed,3);VaseChallenge c=g.getVaseChallenge();
        int balloon=c.vases().stream().filter(v->v.enemy()==VaseChallenge.Enemy.BALLOON).findFirst().orElseThrow().row();
        int miner=c.vases().stream().filter(v->v.enemy()==VaseChallenge.Enemy.DIGGER).findFirst().orElseThrow().row();
        Map<PlantType,Integer> used=new EnumMap<>(PlantType.class);
        List<PlantType> permanent=List.of(PlantType.TALL_NUT,PlantType.CACTUS,PlantType.SPLIT_PEA,PlantType.MELON_PULT,PlantType.THREEPEATER,PlantType.MAGNET_SHROOM,
                PlantType.KERNEL_PULT,PlantType.CABBAGE_PULT,PlantType.FUME_SHROOM);
        for(var vase:List.copyOf(c.vases())){if(vase.plant()!=null && permanent.contains(vase.plant())){smash(g,vase);}}
        for(PlantType type:permanent){for(var p:List.copyOf(c.packets())){
            if(p.type()!=type){continue;}check(c.pick(p.x(),p.y()),"拾取布防卡");int index=used.merge(type,1,Integer::sum)-1;
            int row=switch(type){case CACTUS->balloon;case SPLIT_PEA->miner;case MELON_PULT->index+1;case THREEPEATER->1;case KERNEL_PULT,CABBAGE_PULT->index==0?0:4;case MAGNET_SHROOM,FUME_SHROOM->2;default->c.vases().stream().filter(v->v.enemy()==VaseChallenge.Enemy.POLE).findFirst().orElseThrow().row();};
            int[] cell=free(g,type,row,type==PlantType.TALL_NUT?1:type==PlantType.MAGNET_SHROOM?2:0);
            check(cell!=null && g.plant(type,cell[0],cell[1]),"实际免费布防："+seed+" "+type);
        }}
        List<VaseChallenge.Vase> threats=new ArrayList<>(c.vases().stream().filter(v->v.enemy()!=null).toList());
        threats.sort(Comparator.comparingInt(v->v.enemy()==VaseChallenge.Enemy.GARGANTUAR?0:v.enemy()==VaseChallenge.Enemy.JACK?1:v.enemy()==VaseChallenge.Enemy.FOOTBALL?2:v.enemy()==VaseChallenge.Enemy.DIGGER?3:4));
        for(var vase:threats){
            if(c.at(vase.row(),vase.col())==null){continue;}smash(g,vase);
            if(vase.enemy()==VaseChallenge.Enemy.DIGGER){for(int i=0;i<1600 && g.getZombies().stream().anyMatch(z->z instanceof DiggerZombie d && d.isAlive() && d.isUnderground());i++){g.update(.02);}}
            PlantType aid=switch(vase.enemy()){case GARGANTUAR,DIGGER->PlantType.JALAPENO;case JACK->PlantType.CHERRY_BOMB;case FOOTBALL->PlantType.HYPNO_SHROOM;case BALLOON->PlantType.BLOVER;case PAPER->PlantType.ICE_SHROOM;case BUCKET->c.vases().stream().anyMatch(v->v.plant()==PlantType.SQUASH)?PlantType.SQUASH:PlantType.DOOM_SHROOM;default->null;};
            if(aid!=null){var support=c.vases().stream().filter(v->v.plant()==aid).findFirst().orElseThrow();smash(g,support);var p=c.packets().get(c.packets().size()-1);check(c.pick(p.x(),p.y()) && g.plant(p.type(),vase.row(),vase.col()),"真实救场卡："+aid);}
            for(int i=0;i<3500 && g.getState()==GameState.RUNNING && g.getZombies().stream().anyMatch(Zombie::isEnemy);i++){g.update(.02);}
            if(g.getState()==GameState.LOST){System.out.println("Failed row="+vase.row()+" col="+vase.col()+" enemy="+vase.enemy());for(int r=0;r<5;r++){for(int col=0;col<9;col++){Plant p=g.getPlant(r,col);if(p!=null){System.out.println("Plant "+r+":"+col+" "+p.getType()+" hp="+p.getHealth());}}}}
            check(g.getState()!=GameState.LOST,"正常植物守住强敌：seed="+seed+" enemy="+vase.enemy());
        }
        for(var v:List.copyOf(c.vases())){if(c.at(v.row(),v.col())!=null){smash(g,v);}}
        step(g,16);check(g.getState()==GameState.WON && g.getPuzzleReward().kind()==PuzzleReward.Kind.TROPHY,"自然战斗通关并获得奖杯："+seed);
        System.out.println("Expert vases seed="+seed+" won at "+Math.round(g.getElapsed())+"s");
    }
    private static int[] free(GameModel g,PlantType type,int row,int preferred){
        for(int pass=0;pass<2;pass++){for(int r=0;r<5;r++){if(pass==0 && r!=row || pass==1 && r==row){continue;}
            for(int n=0;n<9;n++){int col=(n+preferred)%9;if(g.canPlantAt(type,r,col)){return new int[]{r,col};}}}}return null;
    }
    private static void smash(GameModel g,VaseChallenge.Vase v){check(g.getVaseChallenge().open(g,v.row(),v.col()),"挥锤");step(g,.22);}
    private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
    private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(b)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)in.readObject();}}
    private static Object get(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
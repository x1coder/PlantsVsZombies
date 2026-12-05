package pvz.model;
import java.io.*;
import java.util.*;
/** 直接验证十槽边界、未解锁卡不出现、旧八卡续战及三张地图后续选卡。 */
public final class TenSlotTest {
 private TenSlotTest(){ }
 public static void main(String[] args)throws Exception{
  check(GameModel.SEED_CAPACITY==10,"十张上限");
  for(int map=0;map<4;map++){
   GameModel g=switch(map){case 1->GameModel.poolSurvival(42);case 2->GameModel.roofSurvival(42);case 3->new GameModel(LevelConfig.FOURTEENTH,42);default->GameModel.survival(42);};g.startIntro();step(g,3.6);
   for(PlantType p:List.copyOf(g.getBankPlants())){g.toggleSeed(p);}check(g.getRequiredSeedCount()==10,"晚期冒险和所有生存地图十张");
   var deck=g.getSelectablePlants().stream().filter(p->p!=PlantType.IMITATER).limit(11).toList();
   for(int i=0;i<10;i++){check(g.toggleSeed(deck.get(i)),"合法选择："+i);if(i<9){check(!g.canConfirmSeeds(),"不足十张不能确认");}}
   check(g.canConfirmSeeds() && !g.toggleSeed(deck.get(10)) && g.getBankPlants().size()==10,"第十一张被拒绝");
   check(g.toggleSeed(deck.get(9)) && g.getBankPlants().size()==9 && !g.canConfirmSeeds(),"可移除第十张");check(g.toggleSeed(deck.get(10)) && g.confirmSeeds(),"替换后确认十张");step(g,3.4);
   check(g.getState()==GameState.RUNNING && g.getSeedDeck().size()==10,"实际十卡进入战斗");
   GameModel loaded=copy(g);loaded.prepareToResume();check(loaded.getSeedDeck().equals(g.getSeedDeck()),"十卡存档恢复");
   var field=GameModel.class.getDeclaredField("seedDeck");field.setAccessible(true);field.set(loaded,new ArrayList<>(g.getSeedDeck().subList(0,8)));loaded.prepareToResume();check(loaded.getSeedDeck().size()==8,"旧八卡战斗保留原牌，不丢进度");
  }
  GameModel first=new GameModel(LevelConfig.FIRST,42);first.startIntro();step(first,3.6);check(first.getRequiredSeedCount()==1 && first.getSelectablePlants().size()==1,"未解锁植物不提前加入");
  check(GameModel.iZombie(42,2).getIZombieChallenge().cards().size()==8 && GameModel.roofConveyor(42).getColumnChallenge().plants().size()==8,"独立小游戏不改卡片种类或数量");
  System.out.println("PASS: exact ten-card pick/remove/replace/reject/confirm on adventure and three survival maps, ten-card saves and retained old eight-card battles, early locks and unchanged special mode rosters");
 }
 private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var o=new ObjectOutputStream(b)){o.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)in.readObject();}}
 private static void step(GameModel g,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){g.update(.02);}}
 private static void check(boolean ok,String text){if(!ok){throw new AssertionError(text);}}
}
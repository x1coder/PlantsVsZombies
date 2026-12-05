package pvz.model;
import java.io.*;
import java.util.*;
/** 第三版的六列阵地、17种公共植物、12种进攻卡及正常资源对战。 */
public final class ExpertIZombieTest {
 private ExpertIZombieTest(){ }
 public static void main(String[] args)throws Exception{
  roster();cards();sharedActions();snapshot();for(long seed:new long[]{42,71,117}){boolean solved=false;for(int policy=0;policy<12 && !solved;policy++){solved=natural(seed,policy);}check(solved,"多种正常策略仍不能通关："+seed);}
  System.out.println("PASS: I-Zombie 3.0 six columns/30 plants/17 types/twelve shared zombie cards; previous versions isolated; costs, boundaries, pause/save/reset and three natural-resource wins");
 }
 private static void roster(){
  GameModel g=GameModel.iZombie(42,3);var c=g.getIZombieChallenge();check(c.version()==3 && c.name().equals("我是僵尸3.0") && c.cards().size()==12 && c.plantColumns()==6,"3.0入口与十二张卡");
  Map<PlantType,Integer> counts=new EnumMap<>(PlantType.class);for(int r=0;r<5;r++){for(int col=0;col<9;col++){Plant p=g.getPlant(r,col);if(col<6){check(p!=null,"六列满阵");counts.merge(p.getType(),1,Integer::sum);check(p.getMaxHealth()==(p instanceof WallNut?4000:p instanceof TallNut?8000:300),"纸板与坚果血量");}else{check(p==null,"右三列部署区");}}}
  check(counts.size()==17 && counts.get(PlantType.SUNFLOWER)==14,"17种30株，十四向日葵经济");
  for(PlantType p:List.of(PlantType.TALL_NUT,PlantType.MELON_PULT,PlantType.WINTER_MELON,PlantType.GATLING_PEA,PlantType.GLOOM_SHROOM,PlantType.THREEPEATER,PlantType.STARFRUIT,PlantType.CHOMPER)){check(counts.containsKey(p),"新防守植物："+p);}
  check(g.getSunshine()==300 && g.isNight() && g.getMowers().isEmpty() && g.getGraves().isEmpty(),"初始资源与夜间规则");step(g,20);check(g.getSuns().isEmpty() && g.getZombies().isEmpty(),"没有自动阳光和自动出怪");
  check(layout(g).equals(layout(GameModel.iZombie(42,3))) && !layout(g).equals(layout(GameModel.iZombie(71,3))),"随机阵地可复核且每局变化");
 }
 private static void cards()throws Exception{
  for(var card:IZombieChallenge.Card.values()){
   GameModel g=GameModel.iZombie(42,3);var c=g.getIZombieChallenge();var funds=GameModel.class.getDeclaredField("sunshine");funds.setAccessible(true);funds.setInt(g,10000);
   check(c.select(card,g) && !c.deploy(g,2,5) && g.getSunshine()==10000,"六列左侧不能放且不扣钱");check(c.deploy(g,2,6) && g.getSunshine()==10000-card.getCost() && c.getSelected()==null,"实际部署扣费并放下卡");
   check(g.getZombies().get(0).getClass()==card.create(0,0).getClass(),"公共僵尸子类");
  }
  for(int v=1;v<=2;v++){GameModel old=GameModel.iZombie(42,v);check(old.getIZombieChallenge().cards().size()==(v==1?3:8),"原有版本阵容不变");for(var card:List.of(IZombieChallenge.Card.PAPER,IZombieChallenge.Card.POGO,IZombieChallenge.Card.DANCER,IZombieChallenge.Card.GARGANTUAR)){check(!old.getIZombieChallenge().select(card,old),"旧模式不能选隐藏新卡");}}
 }
 private static GameModel arena(IZombieChallenge.Card card)throws Exception{
  GameModel game=GameModel.iZombie(42,3);var field=GameModel.class.getDeclaredField("plants");field.setAccessible(true);for(Plant[] row:(Plant[][])field.get(game)){Arrays.fill(row,null);}
  var money=GameModel.class.getDeclaredField("sunshine");money.setAccessible(true);money.setInt(game,10000);check(game.getIZombieChallenge().select(card,game) && game.getIZombieChallenge().deploy(game,2,card==IZombieChallenge.Card.DANCER?8:6),"能力场景实际选择并部署");return game;
 }
 /** 独立能力夹具与自然资源通关分开；这里验证实际公共僵尸行为。 */
 private static void sharedActions()throws Exception{
  GameModel g=arena(IZombieChallenge.Card.DANCER);step(g,3.6);check(g.getZombies().stream().filter(z->z instanceof BackupDancerZombie).count()==4,"舞王实际召出四名伴舞");
  g=arena(IZombieChallenge.Card.PAPER);var paper=(NewspaperZombie)g.getZombies().get(0);paper.takeDamage(paper.getPaper());g.update(.02);check(paper.isRaging(),"读报实际撕报发怒");step(g,2);check(paper.getSpeed()>NormalZombie.SPEED,"撕报后快跑");
  g=arena(IZombieChallenge.Card.POGO);var field=GameModel.class.getDeclaredField("plants");field.setAccessible(true);((Plant[][])field.get(g))[2][4]=PlantType.TALL_NUT.create(2,4);step(g,10);check(!((PogoZombie)g.getZombies().get(0)).hasPogo(),"跳跳遇高坚果被挡下");
  g=arena(IZombieChallenge.Card.GARGANTUAR);((Plant[][])field.get(g))[2][5]=PlantType.TALL_NUT.create(2,5);step(g,2.5);check(g.getPlant(2,5)==null,"伽刚特尔砸毁高坚果");
 }
 private static void snapshot()throws Exception{
  GameModel g=GameModel.iZombie(42,3);g.getIZombieChallenge().select(IZombieChallenge.Card.PAPER,g);GameModel loaded=copy(g);check(loaded.getIZombieChallenge().version()==3 && loaded.getIZombieChallenge().getSelected()==IZombieChallenge.Card.PAPER,"保存版本及选卡");
  loaded.togglePause();double before=loaded.getElapsed();step(loaded,2);check(loaded.getElapsed()==before,"暂停冻结");String field=layout(loaded);loaded.reset();loaded.start();check(loaded.getIZombieChallenge().version()==3 && !layout(loaded).equals(field) && loaded.getSunshine()==300,"重玩保留3.0且重新随机");
 }
 private static boolean natural(long seed,int policy){
  GameModel g=GameModel.iZombie(seed,3);var c=g.getIZombieChallenge();
  for(int tick=0;tick<75000 && g.getState()==GameState.RUNNING;tick++){
   for(Sun sun:g.getSuns().toArray(Sun[]::new)){g.collectSun(sun.getX(),sun.getY());}
   if(tick%25==0 && g.getSunPickups().isEmpty() && (g.liveZombiesUpTo(1)==0 || g.getSunshine()>=(policy>=8?0:300))){Integer[] rows=policy%4>=2?new Integer[]{3,1,0,4,2}:new Integer[]{1,3,2,0,4};Arrays.sort(rows,Comparator.comparingInt(r->front(g,r) instanceof Sunflower?0:1));
    for(int row:rows){
     if(c.getBrainHealth(row)<=0 || g.getZombies().stream().filter(z->z.isEnemy() && z.getRow()==row && z.getX()>IZombieChallenge.BRAIN_X).count()>=(policy>=8?2:g.getSunshine()>=300?2:1)){continue;}
     Plant first=front(g,row);int remaining=0;boolean piercing=false;for(int col=0;col<6;col++){Plant p=g.getPlant(row,col);if(p!=null && p.isAlive()){remaining++;piercing|=p instanceof FumePlant || p instanceof KernelPult || p instanceof MelonPult || p instanceof WinterMelon;}}boolean vaultSafe=true;for(int r=Math.max(0,row-2);r<=Math.min(4,row+2);r++){for(int col=0;col<6;col++){Plant p=g.getPlant(r,col);if(p!=null && p.isAlive() && (policy<8 && p instanceof MagnetShroom || r==row && p instanceof TallNut)){vaultSafe=false;}}}IZombieChallenge.Card card=first instanceof Squash || first instanceof Chomper?IZombieChallenge.Card.NORMAL:g.getSunshine()>=300 && remaining>2 && !(first instanceof Sunflower)?(policy>=6?IZombieChallenge.Card.DANCER:IZombieChallenge.Card.GARGANTUAR):policy>=4 && vaultSafe && g.getSunshine()>=200?IZombieChallenge.Card.POGO:first instanceof TallNut?IZombieChallenge.Card.LADDER:first instanceof WallNut?IZombieChallenge.Card.POLE:piercing?IZombieChallenge.Card.FOOTBALL:IZombieChallenge.Card.DOOR;
     if(g.getSunshine()<card.getCost()){card=policy%2==1 && g.getSunshine()>=100?IZombieChallenge.Card.DOOR:g.getSunshine()>=75?IZombieChallenge.Card.PAPER:IZombieChallenge.Card.NORMAL;}
     if(c.select(card,g)){check(c.deploy(g,row,card==IZombieChallenge.Card.DANCER?8:6),"正常资源部署");break;}
    }
   }g.update(.02);
  }
  if(g.getState()!=GameState.WON){return false;}
  System.out.println("I-Zombie 3.0 seed="+seed+" policy="+policy+" won at "+Math.round(g.getElapsed())+"s, sun="+g.getSunshine());return true;
 }
 private static Plant front(GameModel g,int row){for(int col=5;col>=0;col--){Plant p=g.getPlant(row,col);if(p!=null && p.isAlive()){return p;}}return null;}
 private static String layout(GameModel g){StringBuilder s=new StringBuilder();for(int r=0;r<5;r++){for(int c=0;c<6;c++){Plant p=g.getPlant(r,c);s.append(p==null?"-":p.getType()).append(',');}}return s.toString();}
 private static GameModel copy(GameModel g)throws Exception{var b=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(b)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){return (GameModel)in.readObject();}}
 private static void step(GameModel g,double t){for(int i=0;i<Math.round(t/.02);i++){g.update(.02);}}
 private static void check(boolean ok,String message){if(!ok){throw new AssertionError(message);}}
}
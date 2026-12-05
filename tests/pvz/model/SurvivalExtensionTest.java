package pvz.model;
import java.io.*;
import java.util.*;

/** 新天数边界、旧版终局迁移和实际清场流程；不修改普通出怪公式。 */
public final class SurvivalExtensionTest {
 private SurvivalExtensionTest(){ }
 public static void main(String[] args)throws Exception{
  check(GameModel.survival(42).getSurvivalRounds()==70,"草坪仍为70天");
  check(GameModel.poolSurvival(42).getSurvivalRounds()==100,"泳池100天");
  check(GameModel.roofSurvival(42).getSurvivalRounds()==40,"屋顶40天");
  int previous=0;
  for(int day=1;day<=100;day++){
   int[] counts=GameModel.survivalWaveCounts(day);int total=Arrays.stream(counts).sum();
   check(total>previous && counts.length-1==GameModel.survivalHugeWaves(day) && counts.length<=16,"数量逐日增加，仍最多15面旗");previous=total;
  }
  for(boolean pool:new boolean[]{true,false}){migration(pool);boundary(pool,false);boundary(pool,true);}
  System.out.println("PASS: pool100/roof40/lawn70, daily growth through day100 and 15-flag cap, version27 former-final saves retain field/sun/mowers and advance, mid-battle timers/RNG preserved, penultimate/final clear notices and certifications");
 }
 private static GameModel game(boolean pool){return pool?GameModel.poolSurvival(42):GameModel.roofSurvival(42);}
 private static GameModel board(boolean pool,int day)throws Exception{
  GameModel g=game(pool);g.start();set(g,"survivalRound",day);set(g,"sunshine",1234);check(g.plant(PlantType.SUNFLOWER,0,0),"场上保留植物");return g;
 }
 private static void migration(boolean pool)throws Exception{
  int former=pool?70:20;GameModel old=board(pool,former);Plant kept=old.getPlant(0,0);int sun=old.getSunshine();
  Object support=old.getFlowerPot(0,0);old.getMowers().get(1).activate();Object mower=old.getMowers().get(1);
  set(old,"survivalRevision",27);set(old,"state",GameState.WON);set(old,"rewardCollected",true);old.prepareToResume();
  check(old.getSurvivalRound()==former+1 && old.getState()==GameState.PAUSED && !old.hasEndlessCertification(),"旧终局从下一天续玩，不仍停在旧认证页");
  check(old.getPlant(0,0)==kept && old.getFlowerPot(0,0)==support && old.getSunshine()==sun && old.getMowers().get(1)==mower,"保留植物、支撑、阳光和小车");
  old.prepareToResume();check(old.getSurvivalRound()==former+1,"反复恢复不跳天");
  GameModel current=board(pool,former-1);current.addZombie(new BucketheadZombie(0,700));set(current,"survivalRevision",27);set(current.getWaves(),"timer",17.25);
  WaveManager wave=current.getWaves();int planned=wave.getTotalZombies();current.prepareToResume();
  check(current.getSurvivalRound()==former-1 && current.getWaves()==wave && wave.getTotalZombies()==planned && get(wave,"timer").equals(17.25) && current.getZombies().size()==1,"旧中途档不重抽阵容、不重置时钟");
  GameModel restored=copy(current);restored.prepareToResume();check(restored.getSurvivalRound()==former-1 && restored.getZombies().size()==1 && restored.getPlant(0,0)!=null,"序列化后仍保持原场景");
 }
 private static void boundary(boolean pool,boolean last)throws Exception{
  GameModel g=game(pool);int limit=g.getSurvivalRounds();g=board(pool,last?limit:limit-1);Plant kept=g.getPlant(0,0);
  set(g.getWaves(),"spawned",g.getWaves().getTotalZombies());g.drainEvents();g.update(.02);
  check(g.isSurvivalTransition(),"新增天数清场仍有更多僵尸提示");
  for(int i=0;i<260;i++){g.update(.02);}
  if(last){check(g.getState()==GameState.WON && g.hasEndlessCertification() && g.isRewardPacketVisible(),"新最后一天才生成认证奖杯");}
  else{check(g.getState()==GameState.INTRO && g.getSurvivalRound()==limit && g.getPlant(0,0)==kept && !g.hasEndlessCertification(),"倒数第二天保留阵地进入新最终天");}
 }
 private static GameModel copy(GameModel g)throws Exception{var bytes=new ByteArrayOutputStream();try(var out=new ObjectOutputStream(bytes)){out.writeObject(g);}try(var in=new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))){return (GameModel)in.readObject();}}
 private static void set(Object o,String field,Object value)throws Exception{var f=o.getClass().getDeclaredField(field);f.setAccessible(true);f.set(o,value);}
 private static Object get(Object o,String field)throws Exception{var f=o.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(o);}
 private static void check(boolean ok,String text){if(!ok){throw new AssertionError(text);}}
}
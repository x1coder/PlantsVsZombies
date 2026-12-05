package pvz;
import pvz.model.*;
/** 旧场景的八张核心牌仍保留，补齐新增槽位后再开始；容量边界由TenSlotTest直接验证。 */
public final class SeedTestSupport {
 private SeedTestSupport(){ }
 public static boolean confirm(GameModel game){
  if(game.isChoosingSeeds()){for(PlantType type:game.getSelectablePlants()){if(game.getBankPlants().size()>=game.getRequiredSeedCount()){break;}if(type!=PlantType.IMITATER && !game.getBankPlants().contains(type)){game.toggleSeed(type);}}}
  return game.confirmSeeds();
 }
}
package pvz;

import pvz.model.*;

public final class RewardFlowTest {
    private RewardFlowTest() { }
    public static void main(String[] args) {
        GameModel game=new GameModel(pvz.model.LevelConfig.FIRST,42L);game.start();
        while(!game.getWaves().isFinished()) {
            game.update(.02);if(!game.getWaves().isFinished()){for(Zombie z:game.getZombies()){if(z.isAlive()){z.takeDamage(3000);}}}
        }
        Zombie burned=game.getZombies().stream().filter(Zombie::isAlive).findFirst().orElseThrow();
        double finalX=burned.getX();burned.burn(3000);game.update(.02);tick(game,.3);
        Zombie later=new NormalZombie(2,300);game.addZombie(later);later.takeDamage(3000);game.update(.02);tick(game,2.1);
        check(game.getState()==GameState.RUNNING,"普通尸体先结束，仍等待更慢的烧焦死亡");tick(game,.8);
        check(game.getState()==GameState.WON && game.getRewardX()==finalX,"卡片必须落在最后结束的尸体位置，不能用最后击杀的位置");
        check(game.isRewardPacketVisible() && game.getRewardTravelProgress()==0,"没有点击前，卡片留在尸体旁");
        game.collectRewardPacket();tick(game,1);
        check(game.isRewardOnField() && !game.isRewardPacketVisible() && game.getRewardTravelProgress()>0 && game.getRewardTravelProgress()<1,"领取后仍在画面中，逐渐靠近中央");
        check(game.getRewardScale()>1 && game.getVictoryFlash()==0,"移动放大时还没开始白光");tick(game,2.5);
        check(game.getRewardTravelProgress()==1 && game.getVictoryFlash()==0,"3.5秒抵达中央，再开始白光");tick(game,.6);
        check(game.getVictoryFlash()>0 && game.isRewardOnField(),"抵达后变亮，卡片仍然在白光下面");tick(game,2.8);
        check(game.isAwardVisible() && !game.isRewardOnField(),"介绍页接替草坪卡片");
        GameModel trophy=new GameModel(LevelConfig.THIRTEENTH,42L);trophy.start();CampaignModelTest.playLevel(trophy,true);
        check(trophy.getAwardPlant()==null && !trophy.isCampaignCompleted(),"最后一关先掉奖杯，等待玩家领取");
        trophy.collectRewardPacket();check(trophy.isCampaignCompleted(),"领取银奖杯后记录完成冒险");
        trophy.startNewCampaign();check(trophy.getLevel()==LevelConfig.FIRST && trophy.isCampaignCompleted(),"重新冒险保留已获得的奖杯");
        System.out.println("PASS: reward follows last finished death, 3.5s moving/enlarging card then white flash, persistent silver trophy");
    }
    private static void tick(GameModel game,double seconds){for(int i=0;i<(int)Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

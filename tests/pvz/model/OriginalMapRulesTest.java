package pvz.model;

/** 同一辆车走两张平地地图的完整停车、20球、再推进流程。 */
public final class OriginalMapRulesTest {
    public static void main(String[] args)throws Exception{
        for(boolean pool:new boolean[]{false,true}){
            GameModel game=pool?GameModel.poolSurvival(8):GameModel.survival(8);
            game.startIntro();step(game,3.6);
            for(PlantType type:new PlantType[]{PlantType.WALL_NUT,PlantType.LILY_PAD,PlantType.IMITATER,
                    PlantType.SPIKEWEED,PlantType.SPIKEROCK,PlantType.CACTUS,PlantType.SUNFLOWER,PlantType.UMBRELLA_LEAF}){
                if(type==PlantType.IMITATER){game.chooseImitater(PlantType.LILY_PAD);}else{game.toggleSeed(type);}
            }
            check(pvz.SeedTestSupport.confirm(game),"地图选卡");step(game,3.4);
            set(game,"sunshine",10000);set(game.getWaves(),"timer",999.0);
            int row=pool?5:2;check(game.plant(PlantType.WALL_NUT,row,0),"同路种植投篮目标");
            Plant target=game.getPlant(row,0);CatapultZombie car=new CatapultZombie(row,GameConfig.LAWN_WIDTH+50);game.addZombie(car);
            step(game,6.5);check(car.getBalls()<20 && car.getX()>target.getX()+100,"从地图入口驶入后先在右侧投篮");
            step(game,62);check(car.getBalls()==0 && car.getX()<CatapultZombie.stopX(game) && target.getHealth()==2500,"20球全部投完才继续行驶");
            for(int r=0;r<game.getBoardRows();r++){
                check(game.zombieVisualBaseline(r)==(int)Math.round(PlantPlacement.projectRowY(pool,r,93)),"每排僵尸沿用原版行原点和同一脚线投影");
                int spikes=PlantPlacement.y(PlantType.SPIKEWEED,pool,r,0,0)+35;
                int garlic=PlantPlacement.y(PlantType.GARLIC,pool,r,0,0)+35;
                check(spikes>garlic && PlantPlacement.y(PlantType.SPIKEROCK,pool,r,0,0)>spikes-35,"地刺偏下，地刺王按原版再下沉6像素");
            }
            if(pool){check(game.plant(PlantType.IMITATER,2,1),"模仿莲叶放在水中");game.drainEvents();step(game,3.3);
                check(game.drainEvents().contains(GameEvent.PLANT_WATER),"水中变身完成使用原种植入水声");}
        }
        System.out.println("PASS: lawn/pool catapult entry, twenty balls then drive, original ground offsets and water morph sound");
    }
    private static void step(GameModel model,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){model.update(.02);}}
    private static void set(Object value,String name,Object data)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.set(value,data);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

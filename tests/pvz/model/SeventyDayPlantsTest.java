package pvz.model;

import java.util.Arrays;

/** 验证扩关、升级陷阱、气球克制及旧通关存档续关。 */
public final class SeventyDayPlantsTest {
    public static void main(String[] args)throws Exception{
        int previous=0;
        for(int day=1;day<=100;day++){
            int[] waves=GameModel.survivalWaveCounts(day);int total=Arrays.stream(waves).sum();
            check(total>previous && waves.length-1<=15,"每天总量增加且最多15次大波");previous=total;
        }
        check(GameModel.survivalHugeWaves(70)==15 && GameModel.survivalHugeWaves(200)==15,"15波硬上限");
        for(boolean pool:new boolean[]{false,true}){
            GameModel game=pool?GameModel.poolSurvival(5):GameModel.survival(5);
            check(game.getSurvivalRounds()==(pool?100:70),"草坪70天、泳池100天");
            set(game,"survivalRound",pool?40:20);set(game,"state",GameState.WON);set(game,"survivalRevision",23);
            game.prepareToResume();check(game.getSurvivalRound()==(pool?41:21),"旧通关档保留阵地续关");
            set(game,"survivalRound",game.getSurvivalRounds());set(game,"state",GameState.WON);
            check(game.hasEndlessCertification(),"最后一天获得无尽认证");
        }
        GameModel game=selected();
        check(!game.canPlantAt(PlantType.SPIKEROCK,0,2),"地刺王必须有地刺底座");
        check(game.plant(PlantType.SPIKEWEED,0,2) && game.plant(PlantType.SPIKEROCK,0,2),"地刺升级地刺王");
        Spikerock rock=(Spikerock)game.getPlant(0,2);
        NormalZombie walker=new NormalZombie(0,rock.getX()+15);game.addZombie(walker);step(game,.8);
        check(walker.getHealth()==20,"一轮两次40伤害");
        walker.devour();
        GargantuarZombie giant=new GargantuarZombie(0,rock.getX()+50);
        for(int i=0;i<17;i++){game.smashPlant(giant);check(rock.isAlive(),"前十七次砸击不消失");}
        check(rock.getDamageStage()==2,"重击后使用重损外观");game.smashPlant(giant);check(!rock.isAlive(),"第十八次砸击损毁");
        check(game.plant(PlantType.CACTUS,1,1),"仙人掌可正常种植");
        Cactus cactus=(Cactus)game.getPlant(1,1);
        BalloonZombie balloon=new BalloonZombie(1,cactus.getX()+180);game.addZombie(balloon);
        step(game,1.6);check(!balloon.hasBalloon(),"伸高后直线尖刺扎破气球");
        step(game,.6);check(cactus.getExtension()==0,"气球消失后缩回");
        check(!Projectile.fromCactus(cactus,false).passTorch(4),"尖刺不会被树桩点燃");
        System.out.println("PASS: 100-day scaling, 15 flag cap, old-save migration, certification, spikerock and cactus");
    }
    private static GameModel selected()throws Exception{
        GameModel game=GameModel.survival(5);game.startIntro();step(game,3.6);
        for(PlantType type:new PlantType[]{PlantType.SPIKEWEED,PlantType.SPIKEROCK,PlantType.CACTUS,
                PlantType.SUNFLOWER,PlantType.PEASHOOTER,PlantType.WALL_NUT,PlantType.LILY_PAD,PlantType.IMITATER}){
            if(type==PlantType.IMITATER){game.chooseImitater(PlantType.CACTUS);}else{game.toggleSeed(type);}
        }
        check(pvz.SeedTestSupport.confirm(game),"两种新卡包含在选卡中");step(game,3.4);
        set(game,"sunshine",10000);set(game.getWaves(),"timer",999.0);return game;
    }
    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void set(Object value,String name,Object data)throws Exception{var f=value.getClass().getDeclaredField(name);f.setAccessible(true);f.set(value,data);}
    private static void check(boolean value,String message){if(!value){throw new AssertionError(message);}}
}

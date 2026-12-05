package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 寒冰菇的行为、冻结存档和红眼巨人原生帧。 */
public final class IceShroomAndRedGiantTest {
    private IceShroomAndRedGiantTest() { }

    public static void main(String[] args) throws Exception {
        GameModel frozen = freezeAtNight();
        wakeInDaylight();
        verifyGiant();
        if (!Boolean.getBoolean("pvz.assets.disabled")) { review(frozen); }
        System.out.println("PASS: Ice-shroom fuse, cross-lane freeze, shield bypass, car immunity, pause/save, coffee wake and red giant roster/health/native poses");
    }

    private static GameModel freezeAtNight() throws Exception {
        GameModel game=new GameModel(LevelConfig.THIRTEENTH,42);
        game.start();
        Zombie normal=new NormalZombie(1,550),door=new ScreenDoorZombie(2,540);
        Zombie cold=new NormalZombie(3,550),car=new Zomboni(4,700);
        cold.hitByProjectile(0,true);
        for(Zombie zombie:List.of(normal,door,cold,car)){game.addZombie(zombie);}
        check(game.plant(PlantType.ICE_SHROOM,2,0),"2-5 可种寒冰菇");
        check(game.getSunshine()==225 && game.getPlantCooldown(PlantType.ICE_SHROOM)==50,"费用和冷却");
        step(game,.98);
        check(!normal.isFrozen() && game.getPlant(2,0) instanceof IceShroom,"蓄力时不提前冻结");
        step(game,.02);
        check(game.getPlant(2,0)==null && normal.isFrozen() && door.isFrozen(),"多行同时冻结，寒冰菇消失");
        check(normal.getHealth()==NormalZombie.HEALTH-20 && door.getHealth()==ScreenDoorZombie.HEALTH-20
                && ((ScreenDoorZombie)door).getShield()==ScreenDoorZombie.SHIELD,"20伤害绕过铁门");
        check(normal.getFreezeSeconds()>=3.98 && normal.getFreezeSeconds()<=6 && cold.getFreezeSeconds()>=2.98
                && cold.getFreezeSeconds()<=4,"初次冻结和已受寒时长");
        check(!car.isChilled() && !car.isFrozen() && car.getHealth()==Zomboni.HEALTH,"冰车免疫");
        check(game.drainEvents().stream().filter(e->e==GameEvent.ICE_BURST).count()==1,"冰冻音效只触发一次");

        Path file=Path.of("out/ice-shroom-test.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){
            GameModel restored=store.load().orElseThrow().model();
            Zombie target=restored.getZombies().get(0);
            check(restored.getState()==GameState.PAUSED && target.getFreezeSeconds()==normal.getFreezeSeconds(),"读档保存剩余冻结时间");
            double x=target.getX();
            step(restored,1);
            check(target.getX()==x && target.getFreezeSeconds()==normal.getFreezeSeconds(),"暂停不计时");
            restored.togglePause();
            step(restored,1);
            check(target.getX()==x && target.isFrozen(),"冻结期间步态和位置都停止");
            step(restored,6);
            check(target.getX()<x && !target.isFrozen() && target.getMovementSpeed()==target.getSpeed()*.5,"解冻后继续减速");
        }
        return game;
    }

    private static void wakeInDaylight() {
        GameModel game=GameModel.survival(42);game.startIntro();step(game,3.6);
        for(PlantType type:List.of(PlantType.ICE_SHROOM,PlantType.COFFEE_BEAN,PlantType.SUNFLOWER,PlantType.PEASHOOTER,
                PlantType.REPEATER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.POTATO_MINE)){check(game.toggleSeed(type),"生存选择寒冰菇牌组");}
        check(pvz.SeedTestSupport.confirm(game),"确认八张卡");
        step(game,4);
        check(game.plant(PlantType.ICE_SHROOM,2,0),"白天可先种下寒冰菇");
        Zombie normal=new NormalZombie(2,500);game.addZombie(normal);step(game,1.2);
        check(game.getPlant(2,0).isAsleep() && !normal.isFrozen(),"白天自然睡眠");
        check(game.plant(PlantType.COFFEE_BEAN,2,0),"咖啡豆能种在寒冰菇上");
        step(game,2.8);check(!normal.isFrozen(),"唤醒之后仍要蓄力");
        step(game,.3);check(normal.isFrozen() && game.getPlant(2,0)==null,"咖啡豆唤醒后触发");
    }

    private static void verifyGiant() {
        Random random=new Random(42);
        for(int day=1;day<=20;day++){
            int reds=0;
            for(int i=1;i<5000;i++){
                if(SurvivalRoster.spawn(day,1,i,2,800,random) instanceof RedEyeGargantuarZombie){reds++;}
            }
            check(day>=14?reds>1:reds==0,"红眼巨人第14天起可重复随机抽到，不再固定每波一只");
        }
        RedEyeGargantuarZombie giant=new RedEyeGargantuarZombie(2,650);
        check(giant.getHealth()==4*GargantuarZombie.HEALTH && giant.getDamageStage()==0,"四倍本体生命");
        GameModel game=GameModel.survival(42);game.start();game.addZombie(giant);
        giant.takeDamage(6001);step(game,1.6);
        check(!giant.carriesImp() && game.getZombies().stream().filter(ImpZombie.class::isInstance).count()==1,"半血投掷一次");
        giant.takeDamage(2000);check(giant.getDamageStage()==2,"重伤按红眼本体生命计算");
    }

    private static void review(GameModel frozen) throws Exception {
        GameAssets assets=new GameAssets();
        check(assets.has(GameAssets.Key.ICE_SHROOM_SLEEP) && assets.has(GameAssets.Key.ICE_TRAP_BACK) && assets.has(GameAssets.Key.SNOWFLAKES)
                && assets.has(GameAssets.Key.RED_GARG),"寒冰菇睡眠和原版双层冰块、红眼图鉴均可加载");
        BufferedImage pose=new BufferedImage(480,280,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=pose.createGraphics();
        GargantuarZombie normal=new GargantuarZombie(0,120);
        RedEyeGargantuarZombie red=new RedEyeGargantuarZombie(0,360);
        check(assets.drawZombie(g,normal,250,0) && assets.drawZombie(g,red,250,0),"巨人完整动作");
        g.dispose();
        boolean redEye=false;
        for(int y=0;y<pose.getHeight();y++){
            for(int x=0;x<240;x++){
                int redPixel=pose.getRGB(x+240,y),normalPixel=pose.getRGB(x,y);
                if(redPixel!=normalPixel && (redPixel>>>24)>190 && ((redPixel>>>16)&255)>2*((redPixel>>>8)&255)){redEye=true;}
            }
        }
        check(redEye,"实际行走帧使用红眼部件");
        frozen.addZombie(red);red.takeDamage(8100);
        GamePanel panel=new GamePanel(frozen,assets,()->{});panel.setSize(GamePanel.WIDTH,GamePanel.HEIGHT);
        BufferedImage frame=new BufferedImage(GamePanel.WIDTH,GamePanel.HEIGHT,BufferedImage.TYPE_INT_RGB);
        g=frame.createGraphics();panel.paint(g);g.dispose();
        ImageIO.write(frame,"png",Path.of("out/ice-shroom-battle.png").toFile());
        ImageIO.write(pose,"png",Path.of("out/red-giant-poses.png").toFile());
    }

    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

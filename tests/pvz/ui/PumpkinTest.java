package pvz.ui;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.*;
import pvz.persistence.GameSaveStore;

/** 从十卡牌组实际种下两层植物，检查伤害、换壳、铲除和序列化。 */
public final class PumpkinTest {
    private PumpkinTest() { }

    public static void main(String[] args) throws Exception {
        GameModel game=GameModel.survival(42L);game.startIntro();step(game,3.6);
        for(PlantType type:List.of(PlantType.PUMPKIN,PlantType.PEASHOOTER,PlantType.KERNEL_PULT,
                PlantType.COB_CANNON,PlantType.SUNFLOWER,PlantType.CHERRY_BOMB,PlantType.WALL_NUT,PlantType.ICE_SHROOM)){
            check(game.toggleSeed(type),"生存可以选择南瓜头");
        }
        check(pvz.SeedTestSupport.confirm(game),"确认十张牌");step(game,4);
        check(game.plant(PlantType.PUMPKIN,2,2) && game.plant(PlantType.PEASHOOTER,2,2),"可先放壳再种植物");
        check(game.getSunshine()==75 && game.getPlantCooldown(PlantType.PUMPKIN)==30,"花费125、冷却30秒");
        GameAssets assets=Boolean.getBoolean("pvz.assets.disabled")?null:new GameAssets();
        if(assets!=null){capture(assets,game,"pumpkin-battle");}
        Pumpkin shell=game.getPumpkin(2,2);Plant pea=game.getPlant(2,2);
        check(!game.canPlantAt(PlantType.PUMPKIN,2,2),"完整外壳不能叠加");
        game.addZombie(new NormalZombie(2,shell.getX()+30));step(game,.02);
        check(shell.getHealth()==4000-NormalZombie.BITE_DAMAGE && pea.getHealth()==pea.getMaxHealth(),"先咬外壳");
        check(game.canPlantAt(PlantType.PUMPKIN,2,2),"咬伤后即可补种");
        shell.takeDamage(1500);check(shell.getDamageStage()==1 && game.canPlantAt(PlantType.PUMPKIN,2,2),"轻度破损可换壳");
        shell.takeDamage(1600);check(shell.getDamageStage()==2,"重度破损");

        Path file=Path.of("out/pumpkin-test.dat");
        try(GameSaveStore store=new GameSaveStore(file,true)){store.save(game,false);}
        try(GameSaveStore store=new GameSaveStore(file,true)){game=store.load().orElseThrow().model();}
        check(game.getPumpkin(2,2).getHealth()==shell.getHealth() && game.getPlant(2,2) instanceof Peashooter,"两层单独恢复");
        game.togglePause();
        if(assets!=null){capture(assets,game,"pumpkin-damaged");}
        game.getPumpkin(2,2).takeDamage(game.getPumpkin(2,2).getHealth());step(game,.04);
        check(game.getPumpkin(2,2)==null && game.getPlant(2,2) instanceof Peashooter,"外壳死亡，里面仍活着");

        var cooldown=GameModel.class.getDeclaredField("plantCooldowns");cooldown.setAccessible(true);
        @SuppressWarnings("unchecked") var timers=(java.util.Map<PlantType,Double>)cooldown.get(game);
        var sun=GameModel.class.getDeclaredField("sunshine");sun.setAccessible(true);sun.setInt(game,1500);
        timers.put(PlantType.PUMPKIN,0.0);pea=game.getPlant(2,2);
        check(game.plant(PlantType.PUMPKIN,2,2),"也能给现有植物套壳");
        game.getPumpkin(2,2).takeDamage(1500);timers.put(PlantType.PUMPKIN,0.0);
        check(game.plant(PlantType.PUMPKIN,2,2) && game.getPumpkin(2,2).getHealth()==4000 && game.getPlant(2,2)==pea,"换壳保留原植物");
        if(assets!=null){
            GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(GamePanel.WIDTH,GamePanel.HEIGHT);
            panel.selectShovel();click(panel,pea.getX()-34,2.5*GameConfig.CELL_HEIGHT+21);
        }else{game.shovel(2,2);}
        check(game.getPumpkin(2,2)==null && game.getPlant(2,2)==pea,"点外壳边缘只铲壳");

        check(game.plant(PlantType.KERNEL_PULT,3,3),"左玉米底座");timers.put(PlantType.KERNEL_PULT,0.0);
        check(game.plant(PlantType.KERNEL_PULT,3,4),"右玉米底座");timers.put(PlantType.PUMPKIN,0.0);
        check(game.plant(PlantType.PUMPKIN,3,4) && !game.canPlantAt(PlantType.COB_CANNON,3,3),"有壳的玉米底座不能升级");
        check(game.shovel(3,4) && game.plant(PlantType.COB_CANNON,3,3),"铲去壳后可升级");
        check(!game.canPlantAt(PlantType.PUMPKIN,3,3) && !game.canPlantAt(PlantType.PUMPKIN,3,4),"炮的两格均不能套壳");
        timers.put(PlantType.PUMPKIN,0.0);check(game.plant(PlantType.PUMPKIN,2,2),"重新套壳");
        game.smashPlant(new GargantuarZombie(2,pea.getX()+30));
        check(game.getPumpkin(2,2)==null && game.getPlant(2,2)==null,"巨人砸击摧毁两层");
        check(!new GameModel(LevelConfig.THIRTEENTH,42).getSelectablePlants().contains(PlantType.PUMPKIN),"南瓜头只加入生存");
        System.out.println("PASS: Pumpkin protection, repair, two layers, shovel, giant smash, cannon guard, save and render");
    }

    private static void capture(GameAssets assets,GameModel game,String name) throws Exception {
        check(assets.has(GameAssets.Key.PUMPKIN_CARD) && assets.has(GameAssets.Key.PUMPKIN_FRONT)
                && assets.has(GameAssets.Key.PUMPKIN_BACK) && assets.has(GameAssets.Key.PUMPKIN_DAMAGED)
                && assets.has(GameAssets.Key.PUMPKIN_CRACKED),"双层贴图、损坏图和卡片均加载");
        GamePanel panel=new GamePanel(game,assets,()->{});panel.setSize(GamePanel.WIDTH,GamePanel.HEIGHT);
        BufferedImage frame=new BufferedImage(GamePanel.WIDTH,GamePanel.HEIGHT,BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics=frame.createGraphics();panel.paint(graphics);graphics.dispose();
        ImageIO.write(frame,"png",Path.of("out/"+name+".png").toFile());
    }

    private static void step(GameModel game,double seconds){for(int i=0;i<Math.round(seconds/.02);i++){game.update(.02);}}
    private static void click(GamePanel panel,double x,double y){
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,
                GamePanel.lawnViewX(x),GamePanel.lawnViewY(y),1,false,MouseEvent.BUTTON1));
    }
    private static void check(boolean value,String text){if(!value){throw new AssertionError(text);}}
}

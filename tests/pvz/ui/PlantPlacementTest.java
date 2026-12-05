package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import javax.imageio.ImageIO;
import pvz.model.ActorGeometry;
import pvz.model.BalloonZombie;
import pvz.model.BobsledZombie;
import pvz.model.BungeeZombie;
import pvz.model.CatapultZombie;
import pvz.model.CobCannon;
import pvz.model.CobProjectile;
import pvz.model.Cattail;
import pvz.model.DiggerZombie;
import pvz.model.FootballZombie;
import pvz.model.GargantuarZombie;
import pvz.model.GameConfig;
import pvz.model.GameModel;
import pvz.model.ImpZombie;
import pvz.model.LobbedProjectile;
import pvz.model.NormalZombie;
import pvz.model.PlantType;
import pvz.model.PlantPlacement;
import pvz.model.PogoZombie;
import pvz.model.PoleVaultingZombie;
import pvz.model.VisualEffect;
import pvz.model.WaveManager;
import pvz.model.Zombie;
import pvz.model.Zomboni;

/** 用实际种植和游戏面板核对原背景上的位置与水上发射点。 */
public final class PlantPlacementTest {
    private PlantPlacementTest() { }

    public static void main(String[] args) throws Exception {
        GameAssets assets = new GameAssets();
        GameModel lawn = board(false);
        GameModel pool = board(true);
        compareWithReference(lawn, pool);
        plantLawn(lawn);
        plantPool(pool);
        checkCannon(pool);
        checkPult(pool);
        checkCattail(pool);
        checkActorDepth(assets);
        checkIntroLineup(assets);
        capture(lawn, assets, "lawn");
        capture(pool, assets, "pool");
        System.out.println("PASS: original background coordinates, pool lanes, floating supports, cannon/pult launch, planted layout, cross-row occlusion and intro lineup");
    }

    private static void compareWithReference(GameModel lawn, GameModel pool) {
        // 豌豆根部的参考位置：原背景第1列 X=300，陆地第1行 Y=156。
        near(PlantPlacement.LAWN_VIEW_LEFT + PlantPlacement.LAWN_VIEW_SCALE_X * (lawn.plantVisualX(PlantType.PEASHOOTER, 0) - 2), (300 - 190) * 1160.0 / 845, 1, "第一列参考点");
        near(PlantPlacement.LAWN_VIEW_LEFT + PlantPlacement.LAWN_VIEW_SCALE_X * (lawn.plantVisualX(PlantType.PEASHOOTER, 8) - 2), (940 - 190) * 1160.0 / 845, 1, "第九列参考点");
        near(rootY(lawn, PlantType.PEASHOOTER, 0, 0, 36), (156 - 85) * 410.0 / 490, 1, "陆地第一行根部");
        near(rootY(lawn, PlantType.PEASHOOTER, 4, 0, 36), (556 - 85) * 410.0 / 490, 1, "陆地第五行根部");
        for (int row : new int[]{2, 3}) {
            double leaf = rootY(pool, PlantType.LILY_PAD, row, 0, 35);
            double pea = rootY(pool, PlantType.PEASHOOTER, row, 0, 36);
            double expectedLeaf = 164 + (80 + row * 85 + 68 - 263) * 164.0 / 185;
            near(leaf, expectedLeaf, 1, "莲叶根部在原版水路");
            near(pea - leaf, 8 * 164.0 / 185, 1.1, "射手根部与叶面接触");
            check(leaf + 24 < (row + 1) * 82, "整片莲叶位于水路内");
        }
        near(rootY(pool, PlantType.PEASHOOTER, 0, 0, 36), (156 - 85) * 164.0 / 178, 1, "泳池上方草地");
        near(rootY(pool, PlantType.PEASHOOTER, 5, 0, 36), 328 + (581 - 448) * 164.0 / 152, 1, "泳池末排草地");
    }

    private static void plantLawn(GameModel game) throws Exception {
        PlantType[][] layout = {
            {PlantType.PEASHOOTER, PlantType.SUNFLOWER, PlantType.SNOW_PEA, PlantType.REPEATER, PlantType.GATLING_PEA, PlantType.TORCHWOOD, PlantType.MARIGOLD, PlantType.WALL_NUT, PlantType.TALL_NUT},
            {PlantType.POTATO_MINE, PlantType.CHOMPER, PlantType.SQUASH, PlantType.UMBRELLA_LEAF, PlantType.SUN_SHROOM, PlantType.PUFF_SHROOM, PlantType.FUME_SHROOM, PlantType.GLOOM_SHROOM, PlantType.ICE_SHROOM},
            {PlantType.KERNEL_PULT, PlantType.MELON_PULT, PlantType.WINTER_MELON, PlantType.PEASHOOTER, PlantType.PUMPKIN, PlantType.IMITATER, PlantType.COB_CANNON, null, PlantType.CHERRY_BOMB}
        };
        for (int row = 0; row < layout.length; row++) {
            for (int col = 0; col < layout[row].length; col++) {
                PlantType type = layout[row][col];
                if (type != null) { plant(game, type, row, col); }
            }
        }
        plant(game, PlantType.COFFEE_BEAN, 1, 4);
    }

    private static void plantPool(GameModel game) throws Exception {
        for (int col = 0; col < GameConfig.COLS; col++) {
            plant(game, PlantType.PEASHOOTER, 0, col);
            plant(game, PlantType.PEASHOOTER, 5, col);
        }
        PlantType[] upper = {PlantType.LILY_PAD, PlantType.PEASHOOTER, PlantType.TALL_NUT, PlantType.CATTAIL,
                PlantType.SUN_SHROOM, PlantType.FUME_SHROOM, PlantType.PUMPKIN, PlantType.KERNEL_PULT, PlantType.MELON_PULT};
        PlantType[] lower = {PlantType.PEASHOOTER, PlantType.PUFF_SHROOM, PlantType.COB_CANNON, null,
                PlantType.CHOMPER, PlantType.SUNFLOWER, PlantType.WINTER_MELON, PlantType.COB_CANNON, null};
        for (int col = 0; col < GameConfig.COLS; col++) {
            plant(game, upper[col], 2, col);
            if (lower[col] != null) { plant(game, lower[col], 3, col); }
        }
        plant(game, PlantType.COFFEE_BEAN, 2, 4);
        plant(game, PlantType.PUMPKIN, 3, 0);
        check(game.getLilyPad(2, 3) == null, "猫尾草自带叶片");
    }

    private static void checkCannon(GameModel game) throws Exception {
        CobCannon cannon = (CobCannon) game.getPlant(3, 7);
        check(cannon == game.getPlant(3, 8), "右格属于同一门炮");
        for (int frame = 0; frame < 100; frame++) {
            double left = rootY(game, PlantType.LILY_PAD, 3, 7, 35);
            double right = rootY(game, PlantType.LILY_PAD, 3, 8, 35);
            double wheels = rootY(game, PlantType.COB_CANNON, 3, 7, 34);
            near(left, right, 0, "两片莲叶同高");
            near(wheels - left, 13 * 164.0 / 185, 1, "车轮落在两片叶面上");
            set(game, "elapsed", frame * .02);
        }
        cannon.update(5, game);
        cannon.update(CobCannon.CHARGE_SECONDS, game);
        check(game.fireCobCannon(cannon, 500, 200), "炮可从水上瞄准");
        cannon.update(CobCannon.RELEASE_AT, game);
        CobProjectile shot = game.getCobProjectiles().get(0);
        near(shot.getX(), game.plantVisualX(PlantType.COB_CANNON, 7) + 47 + ActorGeometry.cobLaunch().x()*game.actorWidthScale(), .001, "炮弹随水上炮座发射");
        near(shot.getY(), rootY(game, PlantType.COB_CANNON, 3, 7, 0) + ActorGeometry.cobLaunch().y(), .001, "炮口高度与水面相位一致");
    }

    private static void checkPult(GameModel game) {
        var plant = game.getPlant(2, 7);
        game.addZombie(new NormalZombie(2, 850));
        plant.update(0, game);
        plant.update(.35, game);
        LobbedProjectile shot = game.getLobbedProjectiles().get(0);
        ActorGeometry.Offset basket = ActorGeometry.launch(shot.getKind());
        near(shot.getDrawX(), game.plantVisualX(PlantType.KERNEL_PULT, 7) + basket.x()*game.actorWidthScale(), .001, "玉米篮子和弹丸共用横坐标");
        near(shot.getX(), plant.getX() + basket.x(), .001, "落点预测仍以原格子坐标为准");
        near(205 - shot.getHeight(), rootY(game, PlantType.KERNEL_PULT, 2, 7, 0) + basket.y(), .001, "玉米篮子和弹丸共用高度");
    }

    private static void checkCattail(GameModel game) {
        Cattail cat = (Cattail) game.getPlant(2, 3);
        game.fireSpike(cat, game.getZombies().get(0));
        var spike = game.getSpikes().get(0);
        ActorGeometry.Offset tip = ActorGeometry.cattailLaunch();
        double scale = ActorGeometry.PLANT_SCALE * ActorGeometry.plantSize(PlantType.CATTAIL);
        near(spike.getDrawX(), game.plantVisualX(PlantType.CATTAIL, 3) + tip.x() * scale*game.actorWidthScale(), .001, "尾刺出现在尾尖");
        near(spike.getDrawY(), rootY(game, PlantType.CATTAIL, 2, 3, 35) + tip.y() * scale, .001, "尾刺随猫尾草浮动");
    }

    private static void checkActorDepth(GameAssets assets)throws Exception{
        GameModel game=board(false);
        int row=3,col=4;
        plant(game,PlantType.COB_CANNON,row,col);
        CobCannon cannon=(CobCannon)game.getPlant(row,col);
        cannon.update(CobCannon.FIRST_LOAD,game);
        cannon.update(CobCannon.CHARGE_SECONDS,game);
        check(game.fireCobCannon(cannon,650,200),"抬高炮身以覆盖后排角色");
        cannon.update(CobCannon.RELEASE_AT-.02,game);
        double x=game.plantVisualX(PlantType.COB_CANNON,col)+35;
        var digger=new DiggerZombie(row-1,x);
        field(DiggerZombie.class,"state").set(digger,DiggerZombie.State.WALKING);
        var bungee=new BungeeZombie(row-1,x);
        field(BungeeZombie.class,"state").set(bungee,BungeeZombie.State.HOVERING);
        field(BungeeZombie.class,"altitude").setDouble(bungee,0);
        field(BungeeZombie.class,"targetCol").setInt(bungee,col);
        var pogo=new PogoZombie(row-1,x);
        field(PogoZombie.class,"hopTime").setDouble(pogo,.18);
        Zombie[] actors={new ImpZombie(row-1,x),digger,new NormalZombie(row-1,x),
                new FootballZombie(row-1,x),new GargantuarZombie(row-1,x),pogo,new BalloonZombie(row-1,x),
                new PoleVaultingZombie(row-1,x),new Zomboni(row-1,x),new CatapultZombie(row-1,x),
                bungee,new ImpZombie(row,x),new GargantuarZombie(row+1,x+15)};
        var plants=(pvz.model.Plant[][])field(GameModel.class,"plants").get(game);
        var zombies=(List<?>)field(GameModel.class,"zombies").get(game);
        GamePanel panel=new GamePanel(game,assets,()->{});
        var draw=GamePanel.class.getDeclaredMethod("drawEntities",Graphics2D.class);
        draw.setAccessible(true);
        BufferedImage plantOnly=drawEntities(panel,draw);
        boolean nativeArt=!Boolean.getBoolean("pvz.assets.disabled");
        int measurableOverlaps=0;
        for(Zombie zombie:actors){
            game.addZombie(zombie);
            BufferedImage scene=drawEntities(panel,draw);
            plants[row][col]=null;
            BufferedImage actorOnly=drawEntities(panel,draw);
            plants[row][col]=cannon;
            int overlap=checkOverlap(plantOnly,actorOnly,scene,zombie.getRow()<row,zombie.getName()+"（第"+(zombie.getRow()+1)+"排）");
            if(nativeArt){check(overlap>40,"原角色遮挡样例应存在交叠："+zombie.getName());}
            if(overlap>40){measurableOverlaps++;}
            if(nativeArt && (zombie==digger || zombie==pogo)){
                panel.setSize(GamePanel.WIDTH,GamePanel.HEIGHT);
                var proof=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
                Graphics2D g=proof.createGraphics();
                panel.paint(g);g.dispose();
                Path directory=Path.of("out/proofs");
                Files.createDirectories(directory);
                String name=zombie==digger?"cannon-row-occlusion.png":"pogo-row-occlusion.png";
                ImageIO.write(proof,"png",directory.resolve(name).toFile());
            }
            zombies.clear();
        }
        @SuppressWarnings("unchecked")
        var effects=(List<VisualEffect>)field(GameModel.class,"effects").get(game);
        for(var effect:List.of(VisualEffect.zombieDeath(new FootballZombie(row-1,x),0),
                VisualEffect.charred(new NormalZombie(row-1,x)),
                new VisualEffect(VisualEffect.Kind.CONE_DROP,x,row-1,null))){
            if(!nativeArt && effect.getKind()==VisualEffect.Kind.CONE_DROP){continue;}
            effect.update(effect.getKind()==VisualEffect.Kind.ZOMBIE_DEATH?.34:.2);
            effects.add(effect);
            BufferedImage scene=drawEntities(panel,draw);
            plants[row][col]=null;
            BufferedImage effectOnly=drawEntities(panel,draw);
            plants[row][col]=cannon;
            checkOverlap(plantOnly,effectOnly,scene,true,effect.getKind().name());
            effects.clear();
        }
        // 无素材时的简笔小人更短，按新脚线放置后部分角色自然不与下一排炮身交叠。
        // 所有实际重叠像素仍逐一检查，且至少保留三种真实交叠样例。
        check(measurableOverlaps>=3,"仍覆盖多种实际交叠角色");
    }

    private static int checkOverlap(BufferedImage plant,BufferedImage actor,BufferedImage scene,
                                     boolean plantInFront,String name){
        int overlap=0;
        for(int y=0;y<scene.getHeight();y++){
            for(int x=0;x<scene.getWidth();x++){
                int plantPixel=plant.getRGB(x,y),actorPixel=actor.getRGB(x,y);
                if((plantPixel>>>24)!=255 || (actorPixel>>>24)!=255 || plantPixel==actorPixel){continue;}
                overlap++;
                // 多层半透明原素材在不同底图上合成时实测会产生1色阶舍入差；保持逐像素检查，容许最多2色阶。
                check(sameRenderedColor(scene.getRGB(x,y),plantInFront?plantPixel:actorPixel),"重叠处应显示前面的角色："+name+" xy="+x+","+y);
            }
        }
        return overlap;
    }

    private static boolean sameRenderedColor(int actual,int expected){
        for(int shift=0;shift<=24;shift+=8){if(Math.abs((actual>>>shift&255)-(expected>>>shift&255))>2){return false;}}
        return true;
    }
    private static BufferedImage drawEntities(GamePanel panel,java.lang.reflect.Method draw)throws Exception{
        var image=new BufferedImage(GameConfig.LAWN_WIDTH,GameConfig.LAWN_HEIGHT,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        g.clipRect(0,0,image.getWidth(),image.getHeight());
        draw.invoke(panel,g);
        g.dispose();
        return image;
    }

    private static void checkIntroLineup(GameAssets assets)throws Exception{
        var prepare=GameModel.class.getDeclaredMethod("preparePreview");
        prepare.setAccessible(true);
        for(boolean pool:new boolean[]{false,true}){
            GameModel game=pool?GameModel.poolSurvival(42):GameModel.survival(42);
            set(game,"survivalRound",pool?40:20);
            prepare.invoke(game);
            game.startIntro();
            @SuppressWarnings("unchecked")
            var lineup=(List<Zombie>)field(GameModel.class,"previewZombies").get(game);
            var roster=List.copyOf(lineup);
            check(roster.stream().anyMatch(BobsledZombie.class::isInstance),"候场阵容包含车头较宽的雪橇队");
            GamePanel panel=new GamePanel(game,assets,()->{});
            panel.setSize(GamePanel.WIDTH,GamePanel.HEIGHT);
            double grassRight=Math.max(GameConfig.LAWN_WIDTH,PlantPlacement.projectX(pool,GameConfig.COLS,0));
            for(double time:new double[]{0,1.85,3.5,5.82,6.1}){
                set(game,"introTime",time);
                BufferedImage withLineup=paint(panel);
                lineup.clear();
                BufferedImage empty=paint(panel);
                lineup.addAll(roster);
                int pan=(int)Math.round(game.getIntroPan());
                int boundary=pan==0?panel.getWidth():panel.fieldViewX(grassRight)+pan;
                int changed=0;
                for(int y=0;y<panel.getHeight();y++){
                    for(int x=0;x<panel.getWidth();x++){
                        if(withLineup.getRGB(x,y)==empty.getRGB(x,y)){continue;}
                        check(x>=boundary,"候场僵尸出现在场地内，pool="+pool+"，time="+time);
                        changed++;
                    }
                }
                if(time==3.5){check(changed>100,"镜头转向右侧时仍能看到候场僵尸");}
            }
        }
    }

    private static BufferedImage paint(GamePanel panel){
        var image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        panel.paint(g);
        g.dispose();
        return image;
    }

    private static GameModel board(boolean pool) throws Exception {
        GameModel game = pool ? GameModel.poolSurvival(42) : GameModel.survival(42);
        game.start();
        set(game, "seedDeck", new ArrayList<>(Arrays.asList(PlantType.values())));
        set(game, "sunshine", 50000);
        set(game, "imitaterTarget", PlantType.PEASHOOTER);
        field(WaveManager.class, "timer").set(game.getWaves(), 10000.0);
        return game;
    }

    private static void plant(GameModel game, PlantType type, int row, int col) throws Exception {
        if (game.isWaterRow(row) && game.getLilyPad(row, col) == null && type != PlantType.LILY_PAD) {
            plant(game, PlantType.LILY_PAD, row, col);
        }
        if (type.upgradeBase() != null && type != PlantType.CATTAIL) {
            plant(game, type.upgradeBase(), row, col);
        }
        if (type == PlantType.COB_CANNON) { plant(game, PlantType.KERNEL_PULT, row, col + 1); }
        @SuppressWarnings("unchecked")
        var cooldowns = (EnumMap<PlantType, Double>) field(GameModel.class, "plantCooldowns").get(game);
        cooldowns.put(type, 0.0);
        check(game.plant(type, row, col), "种植 " + type + " at " + row + "," + col);
    }

    private static double rootY(GameModel game, PlantType type, int row, int col, int spriteY) {
        return (row + .5) * GameConfig.CELL_HEIGHT + game.plantVisualOffset(type, row, col) + spriteY;
    }

    private static void capture(GameModel game, GameAssets assets, String name) throws Exception {
        set(game, "seedDeck", new ArrayList<>(List.of(PlantType.SUNFLOWER, PlantType.PEASHOOTER, PlantType.COB_CANNON)));
        GamePanel panel = new GamePanel(game, assets, () -> {});
        for (double scale : new double[]{.75, 1, 1.5}) {
            int width = (int) (GamePanel.WIDTH * scale), height = (int) (GamePanel.HEIGHT * scale);
            panel.setSize(width, height);
            BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = picture.createGraphics();
            panel.paint(g);
            g.dispose();
            Path output = Path.of("out/proofs");
            Files.createDirectories(output);
            String prefix = Boolean.getBoolean("pvz.assets.disabled") ? "fallback-" : "";
            ImageIO.write(picture, "png", output.resolve(prefix + "plant-placement-" + name + "-" + scale + ".png").toFile());
        }
    }

    private static Field field(Class<?> owner, String name) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void set(GameModel game, String name, Object value) throws Exception {
        field(GameModel.class, name).set(game, value);
    }

    private static void near(double actual, double expected, double tolerance, String message) {
        check(Math.abs(actual - expected) <= tolerance, message + ": " + actual + " != " + expected);
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}

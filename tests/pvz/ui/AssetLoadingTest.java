package pvz.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import javax.swing.SwingUtilities;
import pvz.model.GameConfig;
import pvz.model.GameModel;

/** 验证 GIF 解码、透明边裁剪、资源打包与暂停时画面不继续动画。 */
public final class AssetLoadingTest {
    private AssetLoadingTest() { }

    public static void main(String[] args) throws Exception {
        boolean disabled = Boolean.getBoolean("pvz.assets.disabled");
        GameAssets assets = new GameAssets();
        check(assets.nativeStateCount() == (disabled ? 0 : 20), "完整左臂/路障状态图集必须随项目打包");
        // 这些角色由原素材角色加载器提供，Key没有基础图片路径；验证实际图鉴入口而非旧sprites映射。
        Set<GameAssets.Key> characterAssets=java.util.EnumSet.of(GameAssets.Key.GARLIC,GameAssets.Key.SPIKEWEED,
                GameAssets.Key.SPIKEROCK,GameAssets.Key.CACTUS,GameAssets.Key.THREEPEATER,GameAssets.Key.STARFRUIT,
                GameAssets.Key.TWIN_SUNFLOWER,GameAssets.Key.SNORKEL);
        for (GameAssets.Key key : GameAssets.Key.values()) {
            boolean loaded=characterAssets.contains(key)?assets.characterPortrait(key)!=null:assets.has(key);
            check(loaded != disabled, "资源加载/禁用状态不正确：" + key);
        }
        if (!disabled) {
            verifyAnimation("Plants/Peashooter/1.gif", 13);
            verifyAnimation("Zombies/Zombie/Zombie.gif", 22);
            verifyAnimation("Zombies/Zombie/ZombieAttack.gif", 21);
            verifyAnimation("Screen/Sun.gif", 29);
            verifyAnimation("Plants/SunFlower/1.gif", 18);
            verifyAnimation("Zombies/ConeheadZombie/ConeheadZombie.gif", 21);
            verifyAnimation("Zombies/Zombie/ZombieDie.gif", 10);
            verifyAnimation("Zombies/FlagZombie/FlagZombie.gif", 12);
            verifyAnimation("Zombies/FlagZombie/FlagZombieAttack.gif", 11);
            verifyArmMask(assets);
            verifyGroundAnchor(assets);
            Sprite pea = Sprite.load(AssetLoadingTest.class.getResource("/graphics/Plants/PB00.gif"));
            check(pea.frameAt(0).getWidth() == 24 && pea.frameAt(0).getHeight() == 24,
                    "豌豆透明边应被去掉，绘制位置才与碰撞位置一致");
        }
        SwingUtilities.invokeAndWait(AssetLoadingTest::verifyPausedRendering);
        System.out.println(disabled ? "PASS: assets disabled, vector fallback, paused rendering"
                : "PASS: " + GameAssets.Key.values().length + " base assets + 20 native atlases, GIF/one-shot, left-arm state, paused effects");
    }

    private static void verifyAnimation(String path, int expectedFrames) throws Exception {
        Sprite sprite = Sprite.load(AssetLoadingTest.class.getResource("/graphics/" + path));
        check(sprite.frameCount() == expectedFrames, "GIF 帧数不正确：" + path);
        Set<BufferedImage> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        BufferedImage first = sprite.frameAt(0);
        for (int i = 0; i < 1000; i++) {
            BufferedImage frame = sprite.frameAt(i / 100.0);
            check(frame.getWidth() == first.getWidth() && frame.getHeight() == first.getHeight(), "帧尺寸不应跳动");
            check(hasVisiblePixel(frame), "GIF 帧不能为空白");
            seen.add(frame);
        }
        check(seen.size() == expectedFrames, "按时间选帧必须覆盖完整动画：" + path);
        check(sprite.frameAt(0) == sprite.frameAt(0), "同一游戏时间应使用同一帧");
        check(sprite.frameOnce(100) == sprite.frameOnce(1000), "一次性动画结束后不能从头循环");
    }

    private static boolean hasVisiblePixel(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) { return true; }
            }
        }
        return false;
    }

    private static void verifyPausedRendering() {
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L);
        game.start();
        game.plantPeashooter(0, 1);
        game.plantSunflower(2, 0);
        for (int i = 0; i < 460; i++) { game.update(GameConfig.TICK_SECONDS); }
        GamePanel panel = new GamePanel(game);
        panel.setSize(1160, 680);
        pvz.model.Zombie dead = new pvz.model.NormalZombie(3, 500);
        dead.takeDamage(100);
        game.addZombie(dead);
        pvz.model.Zombie hurt = new pvz.model.ConeheadZombie(1, 500);
        hurt.takeDamage(pvz.model.ConeheadZombie.ARMOR + 50);
        game.addZombie(hurt);
        game.update(GameConfig.TICK_SECONDS);
        game.togglePause();
        BufferedImage before = render(panel);
        for (int i = 0; i < 100; i++) { game.update(GameConfig.TICK_SECONDS); }
        BufferedImage after = render(panel);
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                check(before.getRGB(x, y) == after.getRGB(x, y), "暂停后动画或画面发生变化");
            }
        }
    }

    private static BufferedImage render(GamePanel panel) {
        BufferedImage image = new BufferedImage(1160, 680, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();
        return image;
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }

    private static void verifyArmMask(GameAssets assets) {
        BufferedImage intact = new BufferedImage(82, 112, BufferedImage.TYPE_INT_ARGB);
        BufferedImage hurt = new BufferedImage(82, 112, BufferedImage.TYPE_INT_ARGB);
        Graphics2D a = intact.createGraphics();
        Graphics2D b = hurt.createGraphics();
        assets.drawZombiePose(GameAssets.Key.ZOMBIE_WALK, a, 41, 112, 0.2, false, false, false);
        assets.drawZombiePose(GameAssets.Key.ZOMBIE_WALK, b, 41, 112, 0.2, true, false, false);
        a.dispose(); b.dispose();
        int changed = 0;
        for (int y = 0; y < 112; y++) {
            for (int x = 0; x < 82; x++) {
                if (intact.getRGB(x, y) != hurt.getRGB(x, y)) {
                    check(y >= 45, "断臂遮罩不能把头部删除");
                    changed++;
                }
            }
        }
        check(changed > 50, "半血外观应实际移除一段手臂");
    }

    private static void verifyGroundAnchor(GameAssets assets) {
        BufferedImage alive = new BufferedImage(240, 220, BufferedImage.TYPE_INT_ARGB);
        BufferedImage dead = new BufferedImage(240, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D a = alive.createGraphics();
        Graphics2D b = dead.createGraphics();
        assets.drawZombiePose(GameAssets.Key.ZOMBIE_WALK, a, 120, 190, 0, false, false, false);
        assets.drawDeathBody(b, 120, 190, 0);
        a.dispose(); b.dispose();
        check(Math.abs(lowestPixel(alive) - lowestPixel(dead)) <= 3, "活体和死亡首帧应落在同一地面，不能跳动");
        b = dead.createGraphics();
        b.setComposite(java.awt.AlphaComposite.Clear);
        b.fillRect(0, 0, 240, 220);
        b.setComposite(java.awt.AlphaComposite.SrcOver);
        assets.drawDeathBody(b, 120, 190, 5);
        b.dispose();
        int left = 240, right = -1;
        for (int y = 0; y < 220; y++) {
            for (int x = 0; x < 240; x++) {
                if ((dead.getRGB(x, y) >>> 24) != 0) { left = Math.min(left, x); right = Math.max(right, x); }
            }
        }
        check(right - left > 140, "倒地应保留原图比例，不能为了适配小方框缩小整具身体");
    }

    private static int lowestPixel(BufferedImage image) {
        for (int y = image.getHeight() - 1; y >= 0; y--) {
            for (int x = 0; x < image.getWidth(); x++) { if ((image.getRGB(x, y) >>> 24) != 0) { return y; } }
        }
        return -1;
    }
}


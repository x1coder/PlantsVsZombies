package pvz.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import pvz.model.*;

/** 验证完整原版状态、统一左臂、三张折弯破损路障图以及动作相位和位移同步。 */
public final class CharacterMotionTest {
    private CharacterMotionTest() { }
    public static void main(String[] args) throws Exception {
        ZombieArt art = new ZombieArt();
        check(art.stateCount() == 20, "必须加载14个完整角色、4个部件及2个持旗死亡图集");
        for (double phase : new double[]{0, .17, .38, .63, .91}) {
            for (String type : new String[]{"normal", "flag"}) {
                for (String action : new String[]{"walk", "eat"}) {
                    BufferedImage full = art.state(type + "-" + action).canvasPhase(phase);
                    BufferedImage lost = art.state(type + "-" + action + "-left-arm-lost").canvasPhase(phase);
                    BufferedImage headMask = art.state("normal-" + action).canvasPhase(phase);
                    int changed = 0;
                    for (int y = 0; y < ZombieArt.HEIGHT; y++) {
                        for (int x = 0; x < ZombieArt.WIDTH; x++) {
                            if (full.getRGB(x, y) != lost.getRGB(x, y)) { changed++; }
                            if (y >= 143) { check(full.getRGB(x, y) == lost.getRGB(x, y), "左臂状态切换不能破坏两只脚"); }
                            // 比较额头/眼睛的实心像素；进食的手原会挡住嘴，断臂后嘴部显露属于正常变化。
                            if (x >= 82 && x < 111 && y >= 37 && y < 55 && (headMask.getRGB(x, y) >>> 24) == 255) {
                                check(full.getRGB(x, y) == lost.getRGB(x, y), "断左臂不能修改头脸: " + type + "/" + action + "/" + phase + " at " + x + "," + y);
                            }
                        }
                    }
                    check(changed > 40, "断臂状态必须实际切换左臂断口/前臂，不是空标签");
                }
            }
            for (String action : new String[]{"walk", "eat"}) {
                BufferedImage first = art.state("cone1-" + action).canvasPhase(phase);
                for (int stage = 2; stage <= 3; stage++) {
                    BufferedImage damaged = art.state("cone" + stage + "-" + action).canvasPhase(phase);
                    int changes = 0, highOrange = 0;
                    for (int y = 0; y < ZombieArt.HEIGHT; y++) {
                        for (int x = 0; x < ZombieArt.WIDTH; x++) {
                            if (first.getRGB(x, y) != damaged.getRGB(x, y)) { changes++; check(y < 74, "换帽子不能切走僵尸身体"); }
                            int c = damaged.getRGB(x,y), red=c>>16&255, green=c>>8&255, blue=c&255;
                            if (y < 38 && (c>>>24)>0 && red>green+15 && green>blue+15) { highOrange++; }
                        }
                    }
                    check(changes > 80 && highOrange > 15, "原版帽子是折弯/破损的完整形状，不能裁成短底座");
                }
            }
        }
        motionCoupling();
        showcase();
        walkingGif();
        System.out.println("PASS: 20 original-state atlases, left-arm state, three real cone images, ground-track movement, pause");
    }

    private static void motionCoupling() {
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start();
        Zombie zombie = new NormalZombie(0, 500); game.addZombie(zombie);
        double min = Double.MAX_VALUE, max = 0;
        for (int i = 0; i < 150; i++) {
            double previous = zombie.getX(); game.update(.02);
            double moved = previous - zombie.getX();
            min = Math.min(min, moved); max = Math.max(max, moved);
            check(Math.abs(500 - zombie.getX() - WalkMotion.distance(zombie.getWalkPhase())) < 1e-7,
                    "动画相位与实际落地轨道必须同步");
        }
        check(max - min > .25, "走路应有推进与换脚停顿，不能仍是整层匀速平移");
        double before = zombie.getWalkPhase(), x = zombie.getX();
        game.togglePause(); for (int i = 0; i < 50; i++) { game.update(.02); }
        check(before == zombie.getWalkPhase() && x == zombie.getX(), "暂停冻结位置及动画相位");
    }

    private static void showcase() throws Exception {
        GameAssets assets = new GameAssets();
        BufferedImage sheet = new BufferedImage(1080, 650, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(235, 238, 215)); g.fillRect(0, 0, 1080, 650);
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 18)); g.setColor(new Color(33, 66, 39));
        g.drawString("外观对照：原版左臂断口 / 三张真实路障图 / 原版动作轨道", 24, 28);
        for (int i = 0; i < 4; i++) {
            FlagZombie flag = new FlagZombie(0, 100 + i * 225);
            if (i % 2 == 1) { flag.takeDamage(60); }
            if (i >= 2) { GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start(); game.plantPeashooter(0, 0); flag = new FlagZombie(0, game.getPlant(0, 0).getX() + 47); if (i == 3) { flag.takeDamage(60); } flag.update(.02, game); }
            Graphics2D a = (Graphics2D) g.create(); a.translate(100 + i * 225 - flag.getX(), 0);
            assets.drawZombie(a, flag, 192, .4); a.dispose();
            g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14)); g.setColor(new Color(33, 66, 39));
            g.drawString((i < 2 ? "行走" : "啃食") + (i % 2 == 0 ? "：完整" : "：原版左臂断口"), 46 + i * 225, 217);
        }
        int[] damages = {0, 60, 100, 140};
        for (int i = 0; i < 4; i++) {
            ConeheadZombie cone = new ConeheadZombie(0, 110 + i * 225); cone.takeDamage(damages[i]);
            assets.drawZombie(g, cone, 407, .4);
            g.drawString(new String[]{"完整路障", "折弯受损", "重度破损", "脱落后普通"}[i], 62 + i * 225, 433);
            if (i == 3) { VisualEffect part = VisualEffect.coneDrop(cone, .4); part.update(.35); assets.drawFallingPart(g, part, 472, false); }
        }
        for (int i = 0; i < 6; i++) {
            GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start();
            Zombie zombie = new NormalZombie(0, 100 + i * 170); zombie.update(i * .15, game);
            assets.drawZombie(g, zombie, 627, .4);
            g.setColor(new Color(72, 91, 55)); g.drawLine(i * 170 + 30, 628, i * 170 + 160, 628);
        }
        g.dispose(); ImageIO.write(sheet, "png", new File("out/character-motion-review.png"));
    }

    private static void check(boolean ok, String message) { if (!ok) { throw new AssertionError(message); } }

    private static void walkingGif() throws Exception {
        GameAssets assets = new GameAssets(); GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start();
        Zombie[] zombies = {new NormalZombie(0, 140), new ConeheadZombie(1, 300), new FlagZombie(2, 460)};
        javax.imageio.ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (var output = ImageIO.createImageOutputStream(new File("out/walking-demo.gif"))) {
            writer.setOutput(output); writer.prepareWriteSequence(null);
            for (int frame = 0; frame < 40; frame++) {
                BufferedImage image = new BufferedImage(960, 350, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(227, 234, 207)); g.fillRect(0, 0, 960, 350);
                g.setColor(new Color(42, 72, 39)); g.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
                g.drawString("原版动作轨道驱动行走，保留原腿和鞋（循环播放）", 25, 31);
                g.scale(1.8, 1.8);
                g.setColor(new Color(114, 139, 81)); g.drawLine(0, 161, 534, 161);
                for (int x = 0; x < 534; x += 15) { g.drawLine(x, 161, x, 166); }
                for (Zombie zombie : zombies) {
                    assets.drawZombie(g, zombie, 160, frame * .08);
                    zombie.update(.08, game);
                }
                g.dispose();
                var metadata = writer.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(image), null);
                String format = metadata.getNativeMetadataFormatName();
                var tree = (javax.imageio.metadata.IIOMetadataNode) metadata.getAsTree(format);
                var control = new javax.imageio.metadata.IIOMetadataNode("GraphicControlExtension");
                control.setAttribute("disposalMethod", "none"); control.setAttribute("userInputFlag", "FALSE");
                control.setAttribute("transparentColorFlag", "FALSE"); control.setAttribute("delayTime", "8");
                control.setAttribute("transparentColorIndex", "0"); tree.appendChild(control);
                if (frame == 0) {
                    var extensions = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtensions");
                    var loop = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID", "NETSCAPE"); loop.setAttribute("authenticationCode", "2.0");
                    loop.setUserObject(new byte[]{1, 0, 0}); extensions.appendChild(loop); tree.appendChild(extensions);
                }
                metadata.setFromTree(format, tree);
                writer.writeToSequence(new javax.imageio.IIOImage(image, null, metadata), null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
}


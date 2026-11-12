package pvz.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.imageio.metadata.IIOMetadataNode;
import pvz.model.*;

/** 使用真实受伤、特效对象和绘制入口，输出松脱→下坠→落地的专项对照，不是正常通关录像。 */
public final class DetachmentReviewTest {
    private DetachmentReviewTest() { }

    public static void main(String[] args) throws Exception {
        GameAssets assets = new GameAssets();
        GameModel game = new GameModel(pvz.model.LevelConfig.THIRD,42L); game.start();
        Zombie normal = new NormalZombie(0, 120), flag = new FlagZombie(2, 320);
        ConeheadZombie cone = new ConeheadZombie(4, 520);
        game.addZombie(normal); game.addZombie(flag); game.addZombie(cone);
        BufferedImage review = new BufferedImage(1200, 500, BufferedImage.TYPE_INT_RGB);
        Graphics2D strip = review.createGraphics();
        strip.setColor(new Color(241, 241, 222)); strip.fillRect(0, 0, 1200, 500);
        int[] samples = {3, 7, 13, 23, 43, 70};
        var writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (var output = ImageIO.createImageOutputStream(new File("out/detachment-demo.gif"))) {
            writer.setOutput(output); writer.prepareWriteSequence(null);
            for (int frame = 0; frame < 90; frame++) {
                if (frame == 3) { normal.takeDamage(50); flag.takeDamage(60); cone.takeDamage(60); }
                if (frame == 23 || frame == 43) { cone.takeDamage(40); }
                game.update(.04);
                if (frame == 10) {
                    double[] ages = game.getEffects().stream().mapToDouble(VisualEffect::getAge).toArray();
                    game.togglePause(); for (int i = 0; i < 50; i++) { game.update(.04); }
                    for (int i = 0; i < ages.length; i++) {
                        if (game.getEffects().get(i).getAge() != ages[i]) { throw new AssertionError("暂停必须冻结松脱/掉落过程"); }
                    }
                    game.togglePause();
                }
                BufferedImage image = new BufferedImage(960, 350, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(235, 238, 215)); g.fillRect(0, 0, 960, 350);
                g.setFont(new Font("Microsoft YaHei", Font.BOLD, 19)); g.setColor(new Color(39, 69, 40));
                g.drawString("原版断左臂状态 · 三张受损路障 · 护甲耗尽后整帽掉落（专项演示）", 20, 30);
                g.scale(1.5, 1.5);
                assets.drawLawn(g, 0, 34, 640, 174);
                for (Zombie zombie : game.getZombies()) { assets.drawZombie(g, zombie, 190, game.getElapsed()); }
                for (VisualEffect effect : game.getEffects()) {
                    Graphics2D fx = (Graphics2D) g.create();
                    double p = effect.getProgress();
                    fx.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                            (float) Math.max(0, p < .65 ? 1 : (1 - p) / .35)));
                    assets.drawFallingPart(fx, effect, 190, effect.getKind() == VisualEffect.Kind.ARM_DROP);
                    fx.dispose();
                }
                g.dispose();
                for (int i = 0; i < samples.length; i++) {
                    if (frame != samples[i]) { continue; }
                    strip.drawImage(image, i * 200, 30, i * 200 + 200, 235, 0, 58, 305, 310, null);
                    strip.drawImage(image, i * 200, 280, i * 200 + 200, 485, 650, 58, 955, 310, null);
                    strip.setColor(new Color(42, 65, 38)); strip.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
                    strip.drawString("前臂 " + String.format(java.util.Locale.ROOT, "%.2fs", game.getElapsed()), i * 200 + 12, 22);
                    strip.drawString("路障 " + String.format(java.util.Locale.ROOT, "%.2fs", game.getElapsed()), i * 200 + 12, 272);
                }
                var metadata = writer.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(image), null);
                String format = metadata.getNativeMetadataFormatName();
                var root = (IIOMetadataNode) metadata.getAsTree(format);
                var controls = root.getElementsByTagName("GraphicControlExtension");
                IIOMetadataNode control = controls.getLength() > 0 ? (IIOMetadataNode) controls.item(0)
                        : new IIOMetadataNode("GraphicControlExtension");
                control.setAttribute("disposalMethod", "none"); control.setAttribute("userInputFlag", "FALSE");
                control.setAttribute("transparentColorFlag", "FALSE"); control.setAttribute("delayTime", "4");
                control.setAttribute("transparentColorIndex", "0");
                if (controls.getLength() == 0) { root.appendChild(control); }
                if (frame == 0) {
                    var extensions = new IIOMetadataNode("ApplicationExtensions");
                    var loop = new IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID", "NETSCAPE"); loop.setAttribute("authenticationCode", "2.0");
                    loop.setUserObject(new byte[]{1, 0, 0}); extensions.appendChild(loop); root.appendChild(extensions);
                }
                metadata.setFromTree(format, root);
                writer.writeToSequence(new javax.imageio.IIOImage(image, null, metadata), null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); strip.dispose(); }
        if (!game.getEffects().isEmpty() || cone.hasCone() || !normal.isArmLost() || !flag.isArmLost()) {
            throw new AssertionError("掉落后必须移除特效，并保留正确的角色状态");
        }
        ImageIO.write(review, "png", new File("out/detachment-review.png"));
        Sprite playback = Sprite.load(new File("out/detachment-demo.gif").toURI().toURL());
        if (playback.frameCount() != 90 || Math.abs(playback.cycleSeconds() - 3.6) > .001) {
            throw new AssertionError("掉落演示的实际帧数/播放时长不正确");
        }
        System.out.println("PASS: detach/fall/land timeline, pause freeze, effect cleanup, 90-frame/3.6s GIF");
    }
}


package pvz.ui;

import java.lang.management.ManagementFactory;
import java.lang.ref.Reference;
import java.util.Locale;

/** 素材计时到准备完毕为止，单独估算回收后的堆占用。 */
public final class StartupMemoryProbe {
    private StartupMemoryProbe() { }

    public static void main(String[] args) throws InterruptedException {
        long start = System.nanoTime();
        GameAssets assets = new GameAssets();
        assets.prepareGameplay();
        double prepareMs = (System.nanoTime() - start) / 1e6;
        GamePanel.Art art = null;
        if (Boolean.getBoolean("pvz.perf.prewarm")) {
            art = new GamePanel.Art(assets);
            art.prepareLawnView(2320, 1360);
        }
        System.gc();
        Thread.sleep(250);
        long bytes = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        System.out.printf(Locale.ROOT,
                "MEMORY %s%s, retained heap %.2f MiB, prepare %.2f ms, heavy states %d%n",
                Boolean.getBoolean("pvz.atlas.full") ? "full atlas" : "compact atlas",
                art == null ? "" : " + lawn 2x", bytes / 1048576.0, prepareMs, assets.heavyStateCount());
        Reference.reachabilityFence(art);
        Reference.reachabilityFence(assets);
    }
}

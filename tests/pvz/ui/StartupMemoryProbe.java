package pvz.ui;
/** 开发期对照工具，限制堆内存时也实际加载全部角色；输出堆占用而非任务管理器虚拟内存。 */
public final class StartupMemoryProbe {
    private StartupMemoryProbe(){ }
    public static void main(String[] args)throws Exception{long at=System.nanoTime();GameAssets assets=new GameAssets();assets.prepareGameplay();System.gc();Thread.sleep(200);long bytes=java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();System.out.printf(java.util.Locale.ROOT,"MEMORY %s retained heap %.2f MiB, prepare %.2f ms, heavy states %d%n",Boolean.getBoolean("pvz.atlas.full")?"full atlas":"compact atlas",bytes/1048576.0,(System.nanoTime()-at)/1e6,assets.heavyStateCount());}
}

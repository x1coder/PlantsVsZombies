package pvz.ui;

import java.util.ArrayList;
import java.util.List;

public final class AssetLoaderTest {
    private AssetLoaderTest() { }

    public static void main(String[] args) {
        check(AssetLoader.parallelism(1, 8192, 4) == 1, "单核串行");
        check(AssetLoader.parallelism(12, 1300, 4) == 1, "小堆串行");
        check(AssetLoader.parallelism(12, 1600, 4) == 2, "中等堆控制并发");
        check(AssetLoader.parallelism(12, 1800, 64) == 4, "不允许无界并发");
        check(AssetLoader.parallelism(8, 2048, 1) == 1, "手动串行模式");
        Thread owner = Thread.currentThread();
        List<Integer> updates = new ArrayList<>();
        try (var loader = new AssetLoader(n -> {
            check(owner == Thread.currentThread(), "进度由调用线程发布");
            updates.add(n);
        })) {
            var first = loader.submit(() -> 8);
            var second = loader.submit(() -> "done");
            var failed = loader.submit(() -> { throw new IllegalArgumentException("bad image"); });
            check(loader.take(second).equals("done") && loader.take(first) == 8, "结果与取回顺序无关");
            try {
                loader.take(failed);
                throw new AssertionError("不能忽略解码异常");
            } catch (IllegalArgumentException expected) {
                check("bad image".equals(expected.getMessage()), "保留异常原因");
            }
        }
        check(updates.size() == 2 && updates.get(1) > updates.get(0), "仅成功后递增进度");
        System.out.println("PASS: bounded asset workers, owner-thread progress and original errors");
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}

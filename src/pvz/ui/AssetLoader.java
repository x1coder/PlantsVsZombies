package pvz.ui;

import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** 同一批独立图集可以并行解码。进度回调、组装和缓存预热始终留在调用线程。 */
final class AssetLoader implements AutoCloseable {
    private final ExecutorService workers;
    private final IntConsumer progress;
    private int submitted;
    private int completed;

    AssetLoader(IntConsumer progress) {
        this.progress = progress;
        int count = parallelism(Runtime.getRuntime().availableProcessors(),
                Runtime.getRuntime().maxMemory() >> 20, Integer.getInteger("pvz.assets.threads", 4));
        workers = count <= 1 || Boolean.getBoolean("pvz.assets.disabled") ? null
                : Executors.newFixedThreadPool(count, task -> {
                    Thread thread = new Thread(task, "pvz-atlas");
                    thread.setDaemon(true);
                    return thread;
                });
    }

    static int parallelism(int cores, long heapMiB, int requested) {
        // PNG 解码时需要暂时同时保留整张图集和裁过的帧。小堆优先控制峰值。
        int limit = heapMiB < 1400 ? 1 : heapMiB < 1700 ? 2 : 4;
        return Math.max(1, Math.min(Math.min(cores - 1, requested), limit));
    }

    <T> FutureTask<T> submit(Supplier<T> factory) {
        submitted++;
        FutureTask<T> task = new FutureTask<>(factory::get);
        if (workers != null) { workers.execute(task); }
        return task;
    }

    <T> T take(FutureTask<T> task) {
        try {
            if (Thread.currentThread().isInterrupted()) { throw new InterruptedException(); }
            if (workers == null) { task.run(); }
            T result = task.get();
            progress.accept(19 + 53 * ++completed / submitted);
            return result;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new CancellationException("已取消素材加载");
        } catch (ExecutionException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof RuntimeException error) { throw error; }
            if (cause instanceof Error error) { throw error; }
            throw new IllegalStateException(cause);
        }
    }

    @Override public void close() {
        if (workers != null) { workers.shutdownNow(); }
    }
}

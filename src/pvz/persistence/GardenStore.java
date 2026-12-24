package pvz.persistence;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.CRC32;
import pvz.garden.Garden;

/** 和冒险同目录、独立格式。读写均有长度限制，CRC 覆盖全部游戏数据。 */
public final class GardenStore implements AutoCloseable {
    private static final int MAGIC = 0x424c4f4d, VERSION = 1, LIMIT = 4096;
    private final Path file, backup;
    private final Garden garden;
    private final ExecutorService writer;
    private volatile String status = "";
    private volatile boolean retry;
    private byte[] lastGood;
    private boolean fromBackup, closed;
    private long queued;

    public GardenStore(GameSaveStore adventure) {
        Path main = adventure.getFile();
        file = main.resolveSibling("garden-" + main.getFileName());
        backup = file.resolveSibling(file.getFileName() + ".bak");
        boolean writable = adventure.isEnabled();
        Garden restored = null;
        if (writable) {
            for (Path candidate : new Path[]{file, backup}) {
                if (Files.notExists(candidate)) { continue; }
                try {
                    byte[] bytes;
                    try (var stream = Files.newInputStream(candidate)) { bytes = stream.readNBytes(LIMIT + 1); }
                    restored = decode(bytes);
                    lastGood = bytes;
                    fromBackup = candidate.equals(backup);
                    status = fromBackup ? "已恢复花房备份" : "花房进度已读取";
                    break;
                } catch (NewerFormat future) {
                    writable = false;
                    status = "存档版本较新，本次不存盘";
                    break;
                } catch (IOException invalid) {
                    status = "存档无法读取，本次不覆盖";
                }
            }
            if (restored == null && !status.isEmpty()) { writable = false; }
        } else { status = "本次不存盘"; }
        garden = restored == null ? new Garden() : restored;
        writer = writable ? Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "garden-save");
            thread.setDaemon(true);
            return thread;
        }) : null;
    }

    public Garden garden() { return garden; }
    public Path file() { return file; }
    public String status() { return status; }

    private static final class NewerFormat extends IOException {
        private static final long serialVersionUID = 1L;
    }

    private static Garden decode(byte[] bytes) throws IOException {
        if (bytes.length < 12 || bytes.length > LIMIT) { throw new IOException("花房存档长度无效"); }
        try (var in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readInt() != MAGIC) { throw new IOException("存档类型无效"); }
            int version = in.readInt();
            if (version > VERSION) { throw new NewerFormat(); }
            CRC32 crc = new CRC32();
            crc.update(bytes, 0, bytes.length - 4);
            if (version != VERSION) { throw new IOException("花房存档版本无效"); }
            Garden garden = Garden.read(in);
            if (in.readInt() != (int) crc.getValue() || in.read() != -1) { throw new IOException("花房校验失败"); }
            return garden;
        }
    }

    private byte[] snapshot() throws IOException {
        var bytes = new ByteArrayOutputStream(512);
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            garden.write(out);
            CRC32 crc = new CRC32();
            crc.update(bytes.toByteArray());
            out.writeInt((int) crc.getValue());
        }
        if (bytes.size() > LIMIT) { throw new IOException("花房记录过大"); }
        return bytes.toByteArray();
    }

    /** 事件线程只截取几百字节的不可变快照，不在战斗或点击事件里等待磁盘。 */
    public synchronized void save() {
        if (writer == null || closed || queued == garden.revision() && !retry) { return; }
        try {
            byte[] bytes = snapshot();
            queued = garden.revision();
            retry = false;
            writer.execute(() -> {
                try {
                    if (!fromBackup && Arrays.equals(lastGood, bytes)) { return; }
                    Files.createDirectories(file.getParent());
                    if (lastGood != null && !fromBackup) {
                        SaveFiles.replace(backup, out -> out.write(lastGood));
                    }
                    SaveFiles.replace(file, out -> out.write(bytes));
                    fromBackup = false;
                    lastGood = bytes;
                    status = "花房进度已保存";
                    retry = false;
                } catch (IOException | RuntimeException error) {
                    failed(error);
                }
            });
        } catch (IOException error) { failed(error); }
    }

    private void failed(Exception error) {
        status = "存档失败，下次操作重试";
        retry = true;
        System.err.println("花房存档失败：" + error.getMessage());
    }

    @Override public synchronized void close() {
        if (closed) { return; }
        save();
        closed = true;
        if (writer == null) { return; }
        writer.shutdown();
        try {
            if (!writer.awaitTermination(5, TimeUnit.SECONDS)) { status = "花房存档仍在写入"; }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}

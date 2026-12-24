package pvz;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import pvz.model.GameModel;
import pvz.model.LevelConfig;
import pvz.persistence.GameSaveStore;

/** 用临时目录模拟重复保存、中断及恢复，不访问玩家的实际进度。 */
public final class SaveReliabilityTest {
    private SaveReliabilityTest() { }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory(Path.of("out"), "save-recovery-");
        Path primary = root.resolve("progress.dat");
        Path backup = root.resolve("progress.dat.bak");
        GameModel game = new GameModel(LevelConfig.FIRST, 42L);
        game.start();
        save(primary, game, false);
        byte[] first = Files.readAllBytes(primary);
        game.update(.02);
        try (GameSaveStore store = new GameSaveStore(primary, true)) {
            store.save(game, false);
            store.save(game, false);
        }
        save(primary, game, false);
        check(Arrays.equals(first, Files.readAllBytes(backup)), "重复保存应保留上一个不同的局面");
        save(primary, game, true);
        check(Arrays.equals(first, Files.readAllBytes(backup)), "单独切换声音不应挤掉上一局面");
        try (GameSaveStore store = new GameSaveStore(primary, true)) {
            check(store.load().orElseThrow().muted(), "单独切换声音仍须写盘");
        }

        Files.write(primary, new byte[]{0, 1, 2});
        try (GameSaveStore store = new GameSaveStore(primary, true)) {
            check(store.load().orElseThrow().model().getElapsed() == 0, "损坏后可读上一个不同的局面");
            game.update(.02);
            store.save(game, false);
        }
        check(Arrays.equals(first, Files.readAllBytes(backup)), "损坏的主文件不能覆盖备份");
        byte[] recovered = Files.readAllBytes(primary);
        Files.move(backup, root.resolve("old.bak"));
        Files.createDirectory(backup);
        Files.writeString(backup.resolve("occupied"), "blocked");
        game.update(.02);
        GameSaveStore blocked = new GameSaveStore(primary, true);
        try (blocked) { blocked.save(game, false); }
        check(blocked.getStatus().contains("失败"), "备份不可写时应报告失败");
        check(Arrays.equals(recovered, Files.readAllBytes(primary)), "备份写失败仍能保留最近有效的主文件");
        blocked.save(game, false);
        try (var files = Files.list(root)) {
            check(files.noneMatch(path -> path.toString().endsWith(".tmp")), "失败后不留下暂存文件");
        }
        System.out.println("PASS: distinct checkpoints, mute-only saves, recovery, failed rotation and cleanup");
    }

    private static void save(Path path, GameModel model, boolean muted) {
        try (GameSaveStore store = new GameSaveStore(path, true)) { store.save(model, muted); }
    }

    private static void check(boolean valid, String message) {
        if (!valid) { throw new AssertionError(message); }
    }
}

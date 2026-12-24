package pvz.garden;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import pvz.persistence.GameSaveStore;
import pvz.persistence.GardenStore;
import static pvz.garden.Garden.*;

public final class GardenStoreTest {
    private GardenStoreTest() { }

    public static void main(String[] args) throws Exception {
        Path root=Files.createTempDirectory(Path.of("out"),"garden-save-");
        Path battle=root.resolve("adventure.dat");
        Files.writeString(battle,"independent combat data");
        try (GameSaveStore on=new GameSaveStore(battle,true); GameSaveStore off=new GameSaveStore(battle,false)) {
            Path file;
            try (GardenStore store=new GardenStore(off)) {
                file=store.file();
                store.garden().tend(0);
                store.save();
            }
            check(!Files.exists(file), "禁用存档后不能写入");
            try (GardenStore store=new GardenStore(on)) {
                check(store.garden().balance()==30, "新档");
                store.save();
            }
            check(!Files.exists(file), "仅查看菜单不新建进度文件");
            int total;
            try (GardenStore store=new GardenStore(on)) {
                Garden g=store.garden();
                g.tend(1); g.tend(0); g.claim(Badge.FIRST);
                g.clearPuzzle(Challenge.BOWLING);
                g.collectBowlingCoins(50);
                g.buy(Crop.CABBAGE); g.tend(2);
                store.save();
                for (int i=0;i<3;i++) {
                    g.chooseStage(i);
                    while(!g.canal().solved()) { g.hint(); store.save(); }
                }
                g.chooseStage(3);
                g.hint();
                total=g.balance();
            }
            Path backup=file.resolveSibling(file.getFileName()+".bak");
            check(Files.isRegularFile(backup), "相邻的两个进度分别保存");
            byte[] first=Files.readAllBytes(file);
            try (GardenStore store=new GardenStore(on)) {
                Garden g=store.garden();
                check(g.selected()==Crop.CABBAGE && g.plot(2).crop()==Crop.CABBAGE && g.watered(1), "种袋、盆栽、当日水量");
                check(g.claimed(Badge.FIRST) && g.balance()==total && g.harvested(Crop.DAISY)==1, "成就和收入");
                check(g.stage()==3 && g.sprinkler() && g.canal().helped() && g.canal().moves()==1, "关卡与提示自动保存");
                check(!g.clearPuzzle(Challenge.BOWLING) && g.acknowledgeBonus()==58, "旧奖励不会重复发放");
                g.nextDay();
                store.save();
                store.save();
            }
            check(Arrays.equals(first,Files.readAllBytes(backup)), "保存相同进度保留上一份快照");
            byte[] corrupt=Files.readAllBytes(file);
            corrupt[corrupt.length-2]^=1;
            Files.write(file,corrupt);
            try (GardenStore store=new GardenStore(on)) {
                check(store.status().contains("备份") && store.garden().day()==1, "损坏时读备份");
                store.garden().tend(2);
            }
            check(Arrays.equals(first,Files.readAllBytes(backup)), "损坏的主存档不能污染备份");
            byte[] repaired=Files.readAllBytes(file);
            try (GardenStore store=new GardenStore(on)) {
                check(store.garden().plot(2).growth()==1, "从备份继续后主存档恢复");
            }
            Files.delete(backup);
            Files.createDirectory(backup);
            try (GardenStore store=new GardenStore(on)) {
                store.garden().nextDay();
            }
            check(Arrays.equals(repaired,Files.readAllBytes(file)), "旋转失败时保留旧主存档");
            Files.delete(backup);
            Files.write(file,new byte[4097]);
            try (GardenStore store=new GardenStore(on)) {
                check(store.status().contains("不覆盖"), "超长文件只读");
                store.garden().nextDay();
            }
            check(Files.size(file)==4097, "不覆盖无法识别的进度");
            Files.write(file,repaired);
            try (GardenStore store=new GardenStore(off)) {
                check(store.garden().balance()==30,"禁用存档后不能读取个人花房");
            }
            check(Files.readString(battle).equals("independent combat data"),"战斗存档原样保留");
            try (var files=Files.list(root)) {
                check(files.noneMatch(f->f.getFileName().toString().endsWith(".tmp")), "无暂存文件残留");
            }
            System.out.println("PASS: isolated garden saves, input limits, 3 levels, claims, backup recovery, failed rotation, disabled mode");
        } finally {
            try (var files=Files.list(root)) {
                for (Path child : files.toList()) { Files.delete(child); }
            }
            Files.delete(root);
        }
    }

    private static void check(boolean ok,String message) { if(!ok){throw new AssertionError(message);} }
}

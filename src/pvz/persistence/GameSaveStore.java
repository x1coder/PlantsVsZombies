package pvz.persistence;

import java.io.*;
import java.nio.file.*;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.zip.CRC32;
import pvz.model.GameModel;
import pvz.model.GameState;

/** 只保存模型快照。序列化在事件线程取得一致数据，磁盘写入交给一个后台线程。 */
public final class GameSaveStore implements AutoCloseable {
    private static final int MAGIC=0x50565a53, VERSION=1, MAX_BYTES=2_000_000;
    public record SavedGame(GameModel model, boolean muted) { }
    private final Path file, backup;
    private final boolean enabled;
    private final ExecutorService worker;
    private volatile String status="";
    private boolean closed;
    private byte[] lastWrittenPayload;

    public static GameSaveStore defaultStore() {
        String override=System.getProperty("pvz.save.file");
        return new GameSaveStore(override==null?defaultPath():Path.of(override),
                !Boolean.getBoolean("pvz.save.disabled"));
    }
    /** 本机设置与存档放在同一目录；从IDE启动时不依赖当前工作目录。 */
    public static Path defaultDirectory(){return defaultPath().getParent();}
    private static Path defaultPath() {
        try {
            Path classes=Path.of(GameSaveStore.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path directory=Files.isDirectory(classes)?classes:classes.getParent();
            for(Path candidate=directory;candidate!=null;candidate=candidate.getParent()) {
                if(Files.isRegularFile(candidate.resolve("build.cmd")) && Files.isDirectory(candidate.resolve("resources"))) {
                    return candidate.resolve("save/adventure.dat");
                }
            }
            return directory.resolve("save/adventure.dat");
        } catch(java.net.URISyntaxException|RuntimeException error) {return Path.of("save/adventure.dat");}
    }
    public GameSaveStore(Path file, boolean enabled) {
        this.file=file.toAbsolutePath().normalize();backup=this.file.resolveSibling(this.file.getFileName()+".bak");
        this.enabled=enabled;
        worker=Executors.newSingleThreadExecutor(task->{Thread thread=new Thread(task,"pvz-save");thread.setDaemon(true);return thread;});
    }
    public Path getFile() { return file; }
    public String getStatus() { return status; }
    public Optional<SavedGame> load() {
        if(!enabled){return Optional.empty();}
        for(Path candidate:new Path[]{file,backup}) {
            if(!Files.isRegularFile(candidate)){continue;}
            try {
                SavedGame saved=read(candidate);saved.model().prepareToResume();
                status=candidate.equals(backup)?"主存档损坏，已恢复备份":"已读取存档，点击继续游戏";
                return Optional.of(saved);
            } catch(IOException|ClassNotFoundException|RuntimeException error) {status="存档无法读取，将从第一关开始";}
        }
        return Optional.empty();
    }
    public void save(GameModel model,boolean muted) {
        // 尚未开始冒险也可能先玩小游戏；此时仍需保存戴夫的已读/未读对话。
        if(!enabled || closed || model.getState()==GameState.READY && model.getDaveDialogue()==null && !model.isVasebreakerCompleted()){return;}
        try {
            // 此处不把仍会变化的model引用交给后台，而是先取得不可变字节快照。
            byte[] snapshot=encode(model);
            worker.execute(()->{try{write(snapshot,muted);status="进度已保存";}catch(IOException error){status="存档失败："+error.getMessage();System.err.println(status);}});
        } catch(IOException error) {status="存档失败："+error.getMessage();System.err.println(status);}
    }
    private static byte[] encode(GameModel model)throws IOException {
        ByteArrayOutputStream body=new ByteArrayOutputStream(8192);
        try(ObjectOutputStream out=new ObjectOutputStream(body)){out.writeObject(model);}
        if(body.size()>MAX_BYTES){throw new IOException("存档数据过大");}
        return body.toByteArray();
    }
    private record Payload(byte[] bytes,boolean muted){ }
    private static Payload readPayload(Path path)throws IOException {
        if(Files.size(path)>MAX_BYTES+32){throw new IOException("存档大小异常");}
        try(DataInputStream in=new DataInputStream(Files.newInputStream(path))) {
            if(in.readInt()!=MAGIC || in.readInt()!=VERSION){throw new IOException("存档版本不兼容");}
            boolean muted=in.readBoolean();int length=in.readInt();long expected=in.readLong();
            if(length<0 || length>MAX_BYTES){throw new IOException("存档长度异常");}
            byte[] payload=in.readNBytes(length);CRC32 crc=new CRC32();crc.update(payload);
            if(payload.length!=length || in.read()!=-1 || crc.getValue()!=expected){throw new IOException("存档校验失败");}
            return new Payload(payload,muted);
        }
    }
    private static SavedGame read(Path path)throws IOException,ClassNotFoundException {
        return decode(readPayload(path));
    }
    private static SavedGame decode(Payload payload)throws IOException,ClassNotFoundException {
        try(ObjectInputStream objects=new ObjectInputStream(new ByteArrayInputStream(payload.bytes()))) {
            objects.setObjectInputFilter(info->{
                if(info.depth()>40 || info.references()>100_000 || info.arrayLength()>20_000){return ObjectInputFilter.Status.REJECTED;}
                Class<?> type=info.serialClass();if(type==null){return ObjectInputFilter.Status.UNDECIDED;}
                while(type.isArray()){type=type.getComponentType();}
                String name=type.getName();return type.isPrimitive() || name.startsWith("pvz.model.") || name.startsWith("java.util.")
                        || name.startsWith("java.lang.") ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
            });
            Object object=objects.readObject();
            if(!(object instanceof GameModel model) || model.getLevel()==null || model.getState()==null){throw new IOException("存档内容异常");}
            return new SavedGame(model,payload.muted());
        }
    }
    private void write(byte[] snapshot,boolean muted)throws IOException {
        Files.createDirectories(file.getParent());Path temporary=file.resolveSibling(file.getFileName()+".tmp");
        // 界面线程只捕获一致快照。校验和封包写入由后台线程完成，文件格式与旧版相同。
        CRC32 crc=new CRC32();crc.update(snapshot);
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temporary)))) {
            out.writeInt(MAGIC);out.writeInt(VERSION);out.writeBoolean(muted);out.writeInt(snapshot.length);
            out.writeLong(crc.getValue());out.write(snapshot);
        }
        if(Files.isRegularFile(file)) {
            try{
                Payload previous=readPayload(file);
                // 对同一写入线程刚生成的快照复验校验和，避免每次存档都重建上一局的实体。
                if(!java.util.Arrays.equals(previous.bytes(),lastWrittenPayload)){decode(previous);}
                Files.copy(file,backup,StandardCopyOption.REPLACE_EXISTING);
            }
            catch(ClassNotFoundException|IOException ignored){/* 损坏的主文件不能覆盖完好的备份。 */}
        }
        try{Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException ignored){Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING);}
        lastWrittenPayload=snapshot;
    }
    /** 关闭窗口前先save，再close，保证最后一次快照落盘；不等待游戏计时器。 */
    @Override public void close() {
        if(closed){return;}closed=true;worker.shutdown();
        try{if(!worker.awaitTermination(5,TimeUnit.SECONDS)){status="存档写入仍未结束";}}
        catch(InterruptedException error){Thread.currentThread().interrupt();}
    }
}

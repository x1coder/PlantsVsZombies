package pvz.audio;

import java.io.BufferedInputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** 使用 JDK Java Sound 播放已转换好的 PCM WAV；所有声卡操作都在后台线程进行。 */
public final class AudioManager implements AutoCloseable {
    public enum Scene { MENU, BATTLE, NIGHT, POOL, CHOOSING, AWARD, PAUSED, STOPPED }

    public enum Cue {
        SQUASH_HMM("squash_hmm"),SQUASH_HMM2("squash_hmm2"),SQUASH_THUMP("squash_thump"),
        DOLPHIN_APPEAR("dolphin_appears"),DOLPHIN_JUMP("dolphin_before_jumping"),BONK("bonk"),
        BASKETBALL("basketball"),BUNGEE1("bungee_scream"),BUNGEE2("bungee_scream2"),BUNGEE3("bungee_scream3"),
        BUNGEE_GRAB("floop"),BUNGEE_BOUNCE("boing"),UMBRELLA_OPEN("throw2"),
        BALLOON_POP("balloonpop"),DIGGER_LOOP("diggerloop"),LADDER_PLACE("ladderplace"),
        CLICK("click"), GRAVE("gravebutton"), SELECT("select"), PLANT("plant"), PLANT_WATER("plant_water"), COLLECT("collect"),SHROOM_GROW("shroomgrow"),PUFF("puff"),FUME("fume"), GLOOM_HIT("gloom_pulse"), GRAVE_CHOMP("gravebusterchomp"), GRAVE_RUMBLE("gravestone_rumble"),COFFEE("coffee"),WAKEUP("wakeup"),
        SHOOT("shoot"), HIT("hit"), BITE("bite"), BITE2("bite2"), SWALLOW("swallow"), PAUSE("pause"),
        ARMOR_BREAK("armorbreak"), HUGE_WAVE("hugewave"), FINAL_WAVE("finalwave"),
        GROAN1("groan1"), GROAN2("groan2"), GROAN3("groan3"),
        GROAN4("groan4"), GROAN5("groan5"), GROAN6("groan6"), MOWER("mower"),
        ZOMBIE_SPLASH("zombie_entering_water"), POOL_CLEANER("pool_cleaner"), SHOVEL("shovel"),
        SHOVEL_PICK("shovelpick"), READY("ready"), WIN("win"), LOSE("lose"),
        BOMB_ARM("bombarm"), EXPLOSION("explosion"), JUICY("juicy"), DEFEAT("defeat"), BRAIN_BITE("brainbite"),
        MINE_ARM("dirt_rise"), MINE_EXPLOSION("potato_mine"), POLE_VAULT("polevault"), METAL_HIT("metalhit"), ICE_SHOOT("iceshoot"), CHILL("frozen"),
        BIG_CHOMP("bigchomp"), PAPER_HIT("paperhit"), PAPER_RIP("paperrip"), PAPER_RAGE("paperrage"),
        SEED_PICK("seedremove"), IGNITE("firepea"), LOB_THROW("lobthrow"), KERNEL_HIT("kernelhit"), BUTTER_HIT("butterhit"),
        MELON_HIT("melonhit"), ZAMBONI("zamboni"), CRUSH("crush"),
        VEHICLE_HIT1("vehiclehit1"), VEHICLE_HIT2("vehiclehit2"), VEHICLE_EXPLOSION("vehicleexplode"),
        HIT2("hit2"), HIT3("hit3"), PLASTIC_HIT("plastichit"), PLASTIC_HIT2("plastichit2"),
        FIRE_HIT("ignite"), FIRE_HIT2("ignite2"), THROW2("throw2"), KERNEL_HIT2("kernelhit2"), MELON_HIT2("melonhit2"), BITE_SOFT("bitesoft"),
        COB_LOAD("cobload"), COB_LAUNCH("coblaunch"), COB_BOOM("cobboom"),
        GARG_LIFT("garglift"), GARG_THUMP("gargthump"), GARG_SWING("gargswing"), GARG_DEATH("gargdeath"),
        IMP_THROW("impthrow"), IMP_THROW2("impthrow2"), JACK_POP("jackpop"), JACK_SURPRISE("jacksurprise"), JACK_SURPRISE2("jacksurprise2"), JACK_LOOP("jackloop"),DANCER("dancer"),DANCER_RISE("dancerrise");

        private final String file;
        Cue(String file) { this.file = file; }
    }

    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "pvz-audio");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean jackWanted;
    private volatile boolean diggerWanted;
    public void setDiggerLoop(boolean wanted){if(diggerWanted==wanted || closed){return;}diggerWanted=wanted;worker.execute(this::applyJackLoop);}
    /** 全场共用一条摇盒旋律，多只小丑不会叠出多条音乐；跟随暂停、静音与场景。 */
    public void setJackLoop(boolean wanted){if(jackWanted==wanted || closed){return;}jackWanted=wanted;worker.execute(this::applyJackLoop);}
    private void applyJackLoop(){
        List<Clip> digging=effects.get(Cue.DIGGER_LOOP);
        if(digging!=null && !digging.isEmpty()){
            Clip clip=digging.get(0);if(diggerWanted && !muted && isBattle(requestedScene) && !closed){if(!clip.isRunning()){clip.loop(Clip.LOOP_CONTINUOUSLY);}}else{clip.stop();}
        }
        List<Clip> pool=effects.get(Cue.JACK_LOOP);if(pool==null || pool.isEmpty()){return;}Clip clip=pool.get(0);
        if(jackWanted && !muted && isBattle(requestedScene) && !closed){if(!clip.isRunning()){clip.loop(Clip.LOOP_CONTINUOUSLY);}}
        else{clip.stop();}
    }
    private final Map<Scene, Clip> music = new EnumMap<>(Scene.class);
    private final Map<Cue, List<Clip>> effects = new EnumMap<>(Cue.class);
    private final Map<Cue, Integer> nextVoice = new EnumMap<>(Cue.class);
    private final Map<Cue,Integer> cannonStarts=new EnumMap<>(Cue.class);
    private volatile Scene requestedScene = Scene.STOPPED;
    private Scene activeScene = Scene.STOPPED;
    private volatile boolean muted = Boolean.getBoolean("pvz.audio.muted");
    private volatile boolean ready;
    private volatile boolean available;
    private volatile Clip currentMusic;
    private volatile boolean closed;
    private final java.util.Random voices = new java.util.Random();
    private volatile int biteStarts;
    private record Request(Cue cue,long time,boolean varied,long generation){ }
    private final Object combatLock=new Object();
    private final Map<CombatSound.Group,Request> pendingCombat=new EnumMap<>(CombatSound.Group.class);
    private final Map<CombatSound.Group,Long> lastCombat=new EnumMap<>(CombatSound.Group.class);
    private final Map<CombatSound.Group,Cue> lastVariant=new EnumMap<>(CombatSound.Group.class);
    private final Map<CombatSound.Group,Integer> combatStarts=new EnumMap<>(CombatSound.Group.class);
    private final Map<Clip,Long> busyUntil=new java.util.IdentityHashMap<>();
    private volatile long combatGeneration;
    private boolean combatScheduled;
    int biteStarts() { return biteStarts; }
    public void playGroan() {
        Cue[] choices = {Cue.GROAN1, Cue.GROAN2, Cue.GROAN3, Cue.GROAN4, Cue.GROAN5, Cue.GROAN6};
        play(choices[voices.nextInt(choices.length)]);
    }
    public void playVehicleHit(){playCombat(Cue.VEHICLE_HIT1);}
    public void playBungeeScream(){Cue[] cues={Cue.BUNGEE1,Cue.BUNGEE2,Cue.BUNGEE3};play(cues[voices.nextInt(cues.length)]);}
    public void playSquashHmm(){play(voices.nextInt(3)==2?Cue.SQUASH_HMM2:Cue.SQUASH_HMM);}

    public AudioManager() {
        if (Boolean.getBoolean("pvz.audio.disabled")) { ready = true; return; }
        worker.execute(() -> {
            loadMusic(Scene.MENU, "menu");
            loadMusic(Scene.BATTLE, "battle");
            loadMusic(Scene.NIGHT, "night");
            loadMusic(Scene.POOL, "pool");
            loadMusic(Scene.CHOOSING,"choose");
            // 领奖页使用禅境花园音乐，白光期间的 winmusic 不在这里重叠播放。
            loadMusic(Scene.AWARD, "unlock");
            for (Cue cue : Cue.values()) {
                List<Clip> pool = new ArrayList<>();
                // 石碑、种植和起跳各预加载8路，快速请求不截断上一声；啃食另做合并。
                int count = cue == Cue.GRAVE || cue==Cue.PLANT || cue==Cue.POLE_VAULT || cue==Cue.SEED_PICK ? 8 : cue == Cue.BITE || cue == Cue.BITE2 || cue==Cue.PLANT_WATER || cue==Cue.BALLOON_POP || cue==Cue.LADDER_PLACE || cue==Cue.BUNGEE1 || cue==Cue.BUNGEE2 || cue==Cue.BUNGEE3 || cue==Cue.SQUASH_HMM || cue==Cue.SQUASH_HMM2 || cue==Cue.SQUASH_THUMP || cue==Cue.BUNGEE_GRAB || cue==Cue.BUNGEE_BOUNCE || cue==Cue.UMBRELLA_OPEN || cue==Cue.BASKETBALL ? 4 : cue == Cue.COLLECT ? 4 : cue == Cue.HIT || cue == Cue.SHOOT
                        || cue == Cue.SWALLOW || cue == Cue.BRAIN_BITE || cue==Cue.METAL_HIT || cue==Cue.ICE_SHOOT || cue==Cue.CHILL
                        || cue==Cue.BIG_CHOMP || cue==Cue.PAPER_HIT || cue==Cue.PAPER_RIP || cue==Cue.PAPER_RAGE
                        || cue==Cue.VEHICLE_HIT1 || cue==Cue.VEHICLE_HIT2 || cue==Cue.VEHICLE_EXPLOSION ? 2 : 1;
                if(CombatSound.group(cue)!=null){count=cue==Cue.GLOOM_HIT?3:2;}
                if(cue==Cue.DOLPHIN_APPEAR || cue==Cue.DOLPHIN_JUMP || cue==Cue.BONK){count=4;}
                if(isCannon(cue)){count=cue==Cue.COB_BOOM?24:8;}
                for (int i = 0; i < count; i++) {
                    Clip clip = open(cue.file, cue == Cue.SWALLOW || cue == Cue.LOSE ? -3 : cue == Cue.COLLECT ? -6 : -10);
                    if (clip != null) { pool.add(clip); }
                }
                effects.put(cue, pool);
            }
            available = !music.isEmpty() || effects.values().stream().anyMatch(pool -> !pool.isEmpty());
            ready = true;
            if (!available) { System.err.println("音频设备或资源不可用，游戏将保持静音运行。"); }
            applyScene();
        });
    }

    private void loadMusic(Scene scene, String name) {
        Clip clip = open(name, -20);
        if (clip != null) { music.put(scene, clip); }
    }

    private Clip open(String name, float gain) {
        URL url = AudioManager.class.getResource("/audio/" + name + ".wav");
        if (url == null) { return null; }
        Clip clip = null;
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(url.openStream()))) {
            clip = AudioSystem.getClip();
            clip.open(stream);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                volume.setValue(Math.max(volume.getMinimum(), Math.min(volume.getMaximum(), gain)));
            }
            return clip;
        } catch (Exception e) {
            if (clip != null) { clip.close(); }
            System.err.println("音频未能打开：" + name + "（" + e.getMessage() + "）");
            return null; // 没有声卡或资源损坏时不影响战斗规则。
        }
    }

    public boolean isMuted() { return muted; }
    public boolean isReady() { return ready; }
    public boolean isAvailable() { return available; }
    public boolean isMusicPlaying() {
        Clip clip = currentMusic;
        return clip != null && clip.isRunning();
    }

    boolean isEffectPlaying(Cue cue) {
        List<Clip> pool = effects.get(cue);
        return pool != null && pool.stream().anyMatch(Clip::isRunning);
    }

    int activeVoices(Cue cue) {
        List<Clip> pool = effects.get(cue);
        return pool == null ? 0 : (int) pool.stream().filter(Clip::isRunning).count();
    }

    public String getStatus() {
        if (muted) { return "声音：关"; }
        if (!ready) { return "声音加载中"; }
        return available ? "声音：开" : "声音不可用";
    }

    public void setMuted(boolean value) {
        muted = value;
        cancelPendingCombat();
        if (!closed) { worker.execute(this::applyScene); }
    }

    public void setScene(Scene scene) {
        if (requestedScene == scene || closed) { return; }
        requestedScene = scene;
        cancelPendingCombat();
        worker.execute(this::applyScene);
    }
    private void cancelPendingCombat(){synchronized(combatLock){combatGeneration++;pendingCombat.clear();}}

    private void applyScene() {
        Scene next = requestedScene;
        Clip target = muted ? null : music.get(next);
        for (Clip clip : music.values()) {
            if (clip != target) { clip.stop(); }
        }
        if (next == Scene.AWARD) {
            // 即使换了更长的胜利音乐，也不能与新植物展示音乐重叠。
            for (Clip clip : effects.getOrDefault(Cue.WIN, List.of())) { clip.stop(); }
        }
        if (isBattle(next) || next == Scene.MENU) {
            // 提前重开或离开结果页时，不能把上一局的结束声音带进新场景。
            for (Cue cue : new Cue[]{Cue.WIN, Cue.DEFEAT, Cue.LOSE, Cue.BRAIN_BITE}) {
                for (Clip clip : effects.getOrDefault(cue, List.of())) { clip.stop(); }
            }
        }
        if (muted || next == Scene.PAUSED || next == Scene.STOPPED) {
            for (List<Clip> pool : effects.values()) { for (Clip clip : pool) { clip.stop(); } }
            busyUntil.clear();lastCombat.clear();
        }
        if(next!=activeScene && (next==Scene.MENU || next==Scene.CHOOSING || next==Scene.AWARD)){
            for(var entry:effects.entrySet()){if(CombatSound.group(entry.getKey())!=null){for(Clip clip:entry.getValue()){clip.stop();}}}
            busyUntil.clear();lastCombat.clear();
        }
        if (target != null && !target.isRunning()) {
            if (activeScene != next && activeScene != Scene.PAUSED) { target.setFramePosition(0); }
            target.loop(Clip.LOOP_CONTINUOUSLY);
        }
        currentMusic = target;
        activeScene = next;
        applyJackLoop();
    }

    private static boolean isBattle(Scene scene) {
        return scene == Scene.BATTLE || scene == Scene.NIGHT || scene == Scene.POOL;
    }

    public void play(Cue cue) {
        if(isCannon(cue)){playCannon(cue);return;}
        if (muted || closed) { return; }
        if(cue==Cue.BITE || cue==Cue.BITE2 || cue==Cue.BITE_SOFT){queueCombat(cue,true);return;}
        worker.execute(() -> {
            if (muted || (requestedScene == Scene.PAUSED && cue != Cue.PAUSE && cue != Cue.CLICK)) { return; }
            List<Clip> pool = effects.get(cue);
            if (pool == null || pool.isEmpty()) { return; }
            // 快速收集也轮换声道，不依赖异步isRunning标记，避免连续点击互相截断。
            int voice = nextVoice.getOrDefault(cue, 0) % pool.size();
            nextVoice.put(cue, voice + 1);
            Clip selected = pool.get(voice);
            selected.stop();
            selected.setFramePosition(0);
            selected.start();
        });
    }

    /** 正常游戏使用此入口；每组最多一个待播请求，不让密集攻击塞满音频任务队列。 */
    public void playCombat(Cue cue){if(CombatSound.group(cue)==null){play(cue);}else{queueCombat(cue,true);}}
    private static boolean isCannon(Cue cue){return cue==Cue.COB_LOAD || cue==Cue.COB_LAUNCH || cue==Cue.COB_BOOM;}
    /** 炮弹较少但每发都重要：保留每次请求，轮换空闲声道，不截掉之前的爆炸尾音。 */
    private void playCannon(Cue cue){
        if(muted || closed || !ready){return;}long generation=combatGeneration;
        worker.execute(()->{
            if(muted || closed || generation!=combatGeneration || !isBattle(requestedScene)){return;}
            List<Clip> pool=effects.get(cue);if(pool==null || pool.isEmpty()){return;}
            long now=System.nanoTime();int first=nextVoice.getOrDefault(cue,0)%pool.size(),index=first;
            for(int i=0;i<pool.size();i++){int candidate=(first+i)%pool.size();Clip clip=pool.get(candidate);if(!clip.isRunning() && now>=busyUntil.getOrDefault(clip,Long.MIN_VALUE)){index=candidate;break;}}
            Clip selected=pool.get(index);nextVoice.put(cue,(index+1)%pool.size());selected.stop();selected.setFramePosition(0);
            busyUntil.put(selected,now+selected.getMicrosecondLength()*1000);
            int active=0;for(Clip clip:pool){if(clip==selected || clip.isRunning() || now<busyUntil.getOrDefault(clip,Long.MIN_VALUE)){active++;}}
            // 同时引爆多枚时只降低叠加音量，不删掉第二、第三个爆炸。
            float level=(float)(-16-10*Math.log10(Math.max(1,active)));
            for(Clip clip:pool){if((clip==selected || clip.isRunning() || now<busyUntil.getOrDefault(clip,Long.MIN_VALUE)) && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)){
                FloatControl gain=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);gain.setValue(Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),level)));
            }}
            cannonStarts.merge(cue,1,Integer::sum);selected.start();
        });
    }
    int cannonStarts(Cue cue){return cannonStarts.getOrDefault(cue,0);}
    private void queueCombat(Cue cue,boolean varied){
        if(muted || closed || !ready){return;}
        synchronized(combatLock){
            pendingCombat.put(CombatSound.group(cue),new Request(cue,System.nanoTime(),varied,combatGeneration));
            if(combatScheduled){return;}combatScheduled=true;worker.execute(this::drainCombat);
        }
    }
    private void drainCombat(){
        while(true){
            List<Request> batch;
            synchronized(combatLock){if(pendingCombat.isEmpty()){combatScheduled=false;return;}batch=new ArrayList<>(pendingCombat.values());pendingCombat.clear();}
            for(Request request:batch){startCombat(request);}
        }
    }
    private void startCombat(Request request){
        if(muted || closed || request.generation()!=combatGeneration || requestedScene==Scene.PAUSED || requestedScene==Scene.STOPPED){return;}
        long now=System.nanoTime();CombatSound.Group group=CombatSound.group(request.cue());
        // 过时战斗声音不在卡顿后集中补播；玩家点击、种植和起跳仍走各自即时通道。
        if(now-request.time()>200_000_000L || request.time()-lastCombat.getOrDefault(group,Long.MIN_VALUE/2)<group.gapNanos){return;}
        int active=0;for(var entry:effects.entrySet()){if(CombatSound.group(entry.getKey())==group){for(Clip clip:entry.getValue()){if(now<busyUntil.getOrDefault(clip,Long.MIN_VALUE) || clip.isRunning()){active++;}}}}
        if(active>=group.voices){return;}
        Cue[] options=request.varied()?CombatSound.variants(request.cue()):new Cue[]{request.cue()};int first=voices.nextInt(options.length);
        if(options.length>1 && options.length<=3 && options[first]==lastVariant.get(group)){first=(first+1)%options.length;}
        for(int i=0;i<options.length;i++){
            Cue selected=options[(first+i)%options.length];for(Clip clip:effects.getOrDefault(selected,List.of())){
                if(clip.isRunning() || now<busyUntil.getOrDefault(clip,Long.MIN_VALUE)){continue;}
                // 只启动空闲声道，保留上一次命中的尾音；少量音量变化配合原版变体。
                if(clip.isControlSupported(FloatControl.Type.MASTER_GAIN)){FloatControl gain=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);float level=group.gain+(voices.nextFloat()-.5f)*2;gain.setValue(Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),level)));}
                busyUntil.put(clip,now+clip.getMicrosecondLength()*1000);lastCombat.put(group,request.time());lastVariant.put(group,selected);
                combatStarts.merge(group,1,Integer::sum);
                if(group==CombatSound.Group.BITE){biteStarts++;}clip.setFramePosition(0);clip.start();return;
            }
        }
    }
    int combatStarts(Cue cue){return combatStarts.getOrDefault(CombatSound.group(cue),0);}
    int pendingCombatGroups(){synchronized(combatLock){return pendingCombat.size();}}
    int activeCombatVoices(Cue cue){CombatSound.Group group=CombatSound.group(cue);int count=0;for(var entry:effects.entrySet()){if(CombatSound.group(entry.getKey())==group){for(Clip clip:entry.getValue()){if(clip.isRunning()){count++;}}}}return count;}

    // 检查程序等待后台完成操作；游戏界面不调用它，避免阻塞界面线程。
    void awaitIdle() throws Exception {
        if (worker.isShutdown()) { worker.awaitTermination(10, TimeUnit.SECONDS); }
        else { worker.submit(() -> { }).get(10, TimeUnit.SECONDS); }
    }

    @Override
    public void close() {
        if (closed) { return; }
        closed = true;
        worker.execute(() -> {
            for (Clip clip : music.values()) { clip.stop(); clip.close(); }
            for (List<Clip> pool : effects.values()) { for (Clip clip : pool) { clip.stop(); clip.close(); } }
            currentMusic = null;
        });
        worker.shutdown();
    }
}

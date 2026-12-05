package pvz.audio;

import java.io.BufferedInputStream;
import java.net.URL;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** 默认只验证音频可由纯 JDK 解码；加 play 参数还会验证本机实际播放线路。 */
public final class AudioManagerTest {
    private AudioManagerTest() { }

    public static void main(String[] args) throws Exception {
        String[] names = {"plantern", "menu", "battle", "click", "select", "plant", "collect", "shoot", "hit",
                "bite", "swallow", "pause", "ready", "win", "lose", "armorbreak", "hugewave", "finalwave", "gravebutton",
                "groan1", "groan2", "groan3", "groan4", "groan5", "groan6", "mower", "shovel", "shovelpick", "unlock",
                "bombarm", "explosion", "juicy", "defeat", "brainbite", "bite2", "dirt_rise", "potato_mine", "polevault","metalhit","iceshoot","frozen","bigchomp","paperhit","paperrip","paperrage","choose","seedremove","lobthrow","kernelhit","butterhit","melonhit","zamboni","crush","vehiclehit1","vehiclehit2","vehicleexplode",
                "hit2","hit3","plastichit","plastichit2","ignite","ignite2","firepea","throw2","kernelhit2","melonhit2","bitesoft","cobload","coblaunch","cobboom","garglift","gargthump","gargswing","gargdeath","impthrow","impthrow2","jackpop","jacksurprise","jacksurprise2","jackloop","dancer","dancerrise"};
        names=java.util.stream.Stream.concat(java.util.Arrays.stream(names),java.util.stream.Stream.of(
                "rain","thunder","diamond","lightfill","tap2","seedlift","shroomgrow","night","puff","pool","plant_water","zombie_entering_water","pool_cleaner",
                "title","title_flower","title_zombie","adventure_laugh","bowling_music","bowling","bowlingimpact","bowlingimpact2",
                "coin","moneyfalls","column_music","magnetshroom","siren","yuck","yuck2","blover","mindcontrolled",
                "crazydaveshort1","crazydaveshort2","crazydaveshort3","crazydavelong1","crazydavelong2","crazydavelong3",
                "crazydaveextralong1","crazydaveextralong2","crazydaveextralong3","crazydavecrazy")).toArray(String[]::new);
        for (String name : names) {
            URL url = AudioManagerTest.class.getResource("/audio/" + name + ".wav");
            check(url != null, "音频资源缺失：" + name);
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(url.openStream()))) {
                check(stream.getFormat().getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED), "必须是 PCM WAV");
                check(stream.getFormat().getSampleSizeInBits() == 16, "使用16位PCM");
                check(stream.getFrameLength() > 100, "音频内容不能为空");
            }
        }
        check(!java.util.Arrays.equals(digest("shovelpick"), digest("shovel")), "拿铲子与铲植物必须是不同声音");
        // 不只检查两个文件不同，还要防止把 seedlift 等其他素材误配到铲子。
        check(java.util.HexFormat.of().formatHex(digest("shovelpick")).equals(
                "4d7f5f5183ac5e443de9cf136e267080903b43cff3726e1d0459a0ec82f66391"),
                "拿起铲子必须保留用户指定的原 shovel 声音");
        check(java.util.HexFormat.of().formatHex(digest("shovel")).equals(
                "6427cd07f8b6b008d2ceaa5986c62a1ac3ad165e9f9afc6437ff673b09c2765a"),
                "铲除植物必须使用原版 FOLEY_USE_SHOVEL 对应的 plant2");
        check(!java.util.Arrays.equals(digest("unlock"), digest("win")), "解锁声必须与获胜声不同");
        check(java.util.HexFormat.of().formatHex(digest("lose")).equals(
                "bf040ddcdd1204363e177d50c26fb30ab7f9a373cf3632a432dcd5148b6c6a20"),
                "失败时必须使用原版 scream 喊声");
        check(java.util.HexFormat.of().formatHex(digest("unlock")).equals(
                "167cb8485a4cdff6d9b6ffc6755fd1dadd7d6e7c63be8272d3827f61b9449ecc"),
                "新植物展示必须使用禅境花园音乐，不能误用 plantgrow");
        check(!java.util.Arrays.equals(digest("menu"), digest("battle")), "菜单音乐与战斗音乐不能是同一份音频");
        check(!java.util.Arrays.equals(digest("title"),digest("menu")), "开场曲独立于石碑菜单音乐");
        check(!java.util.Arrays.equals(digest("title_flower"),digest("title_zombie")), "草皮上的小花和僵尸头使用不同音效");
        check(!java.util.Arrays.equals(digest("pool"),digest("battle")) && !java.util.Arrays.equals(digest("pool"),digest("night")),
                "泳池使用独立的 Watery Graves");
        check(!java.util.Arrays.equals(digest("column_music"),digest("bowling_music")),"排山倒海用 Ultimate Battle，保龄球用 Loonboon");
        check(!java.util.Arrays.equals(digest("plant_water"),digest("zombie_entering_water")), "僵尸入水声与种植声分开");
        check(!java.util.Arrays.equals(digest("bite"), digest("bite2")), "两种啃食样本不同");
        check(java.util.HexFormat.of().formatHex(digest("yuck")).equals(
                "6292c026d5d23f858f74e95ae1033993d8b809832cb18cf9329c5677f17f537b")
                && java.util.HexFormat.of().formatHex(digest("yuck2")).equals(
                "4465b858b7819205347f4b30b3f025c0179b536ba01f8a1e14dbcaebd7220649"),
                "大蒜嫌弃声保留核对过的两段原始样本，不可误用吞咽或普通啃咬");
        check(java.util.Arrays.equals(digest("shoot"),digest("lobthrow")) && !java.util.Arrays.equals(digest("shoot"),digest("firepea")),"豌豆使用throw吐射，经过树桩才用firepea");
        check(!java.util.Arrays.equals(digest("bitesoft"),digest("swallow")),"啃坚果的软咬声不同于吃完吞咽");
        check(!java.util.Arrays.equals(digest("vehiclehit1"),digest("vehiclehit2")),"车辆受击有两段原版shieldhit变体");
        check(java.util.HexFormat.of().formatHex(digest("vehiclehit1")).equals("7202e894f863b65e3f892bbacda7c78753773645e1953b7ce44e29a5ac5b6bb2")
                && java.util.HexFormat.of().formatHex(digest("vehiclehit2")).equals("5adc3698bead60ba5b2ad597be5f01d55d53011d7bf56b133abe75a570676ce9"),"车辆命中必须使用核对过的原版shieldhit/2 PCM");
        check(!java.util.Arrays.equals(digest("vehicleexplode"),digest("explosion")),"冰车爆炸不同于樱桃炸弹");
        check(java.util.HexFormat.of().formatHex(digest("vehicleexplode")).equals("845a5601e6311c0834976eaf8448b0bc734da7eb30d98c1f9a1d865d881fb51e"),"车辆销毁使用原版explosion而非cherrybomb");
        System.out.println("PASS: " + names.length + " WAV resources, metal armor/bites/mine/vault/cherry/loss, JDK decoding");
        if (args.length == 0 || !args[0].equals("play")) { return; }
        try (AudioManager title = new AudioManager(AudioManager.Scene.TITLE,false)) {
            waitFor(title::isMusicPlaying);
            check(title.isMusicPlaying(),"开场曲可播放");
            title.awaitIdle();
            title.play(AudioManager.Cue.TITLE_FLOWER);
            title.play(AudioManager.Cue.TITLE_ZOMBIE);
            title.awaitIdle();
            check(title.isEffectPlaying(AudioManager.Cue.TITLE_FLOWER) &&
                    title.isEffectPlaying(AudioManager.Cue.TITLE_ZOMBIE),"两种出土声可同时播放");
            title.setScene(AudioManager.Scene.MENU);
            title.awaitIdle();
            waitFor(title::isMusicPlaying);
            check(title.isMusicPlaying() && !title.isEffectPlaying(AudioManager.Cue.TITLE_ZOMBIE),
                    "切至石碑菜单后停止播放开场出土声");
            title.setScene(AudioManager.Scene.ADVENTURE_OPENING);
            title.play(AudioManager.Cue.DEFEAT);
            title.play(AudioManager.Cue.MINE_ARM);
            title.awaitIdle();
            check(!title.isMusicPlaying() && title.isEffectPlaying(AudioManager.Cue.DEFEAT),
                    "冒险开场停止菜单曲，播放原版开场短曲");
            title.play(AudioManager.Cue.ADVENTURE_LAUGH);title.awaitIdle();
            check(title.isEffectPlaying(AudioManager.Cue.ADVENTURE_LAUGH),"冒险开场独立笑声");
            title.setScene(AudioManager.Scene.BATTLE);title.awaitIdle();
            waitFor(title::isMusicPlaying);
            check(title.isMusicPlaying() && !title.isEffectPlaying(AudioManager.Cue.ADVENTURE_LAUGH),"进入草坪切至战斗曲");
            System.out.println("PASS: title and menu music, adventure dirt/score/laugh, clean handoff to battle music");
        }
        AudioManager audio = new AudioManager();
        try {
            audio.awaitIdle();
            check(audio.isAvailable(), "本机没有可用音频线路，游戏可静音运行，但无法确认实际播放");
            audio.play(AudioManager.Cue.GARLIC_YUCK);
            audio.play(AudioManager.Cue.GARLIC_YUCK2);
            audio.awaitIdle();
            check(audio.isEffectPlaying(AudioManager.Cue.GARLIC_YUCK)
                    && audio.isEffectPlaying(AudioManager.Cue.GARLIC_YUCK2),"两段大蒜原声可通过本机音频线路播放");
            audio.playGarlicDisgust();audio.awaitIdle();
            audio.setScene(AudioManager.Scene.MENU);
            audio.awaitIdle();
            waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(), "菜单音乐线路应启动");
            audio.setScene(AudioManager.Scene.STOPPED);audio.awaitIdle();
            audio.play(AudioManager.Cue.GARG_THUMP);audio.awaitIdle();
            waitFor(()->audio.isEffectPlaying(AudioManager.Cue.GARG_THUMP));
            check(audio.isEffectPlaying(AudioManager.Cue.GARG_THUMP) && !audio.isMusicPlaying(),"博士入场未开音乐时，机甲脚步仍然能响");
            audio.setScene(AudioManager.Scene.BOSS);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(),"博士战 Brainiac Maniac 可实际播放");
            for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.BOSS_HYDRAULIC,AudioManager.Cue.BOSS_BALL,
                    AudioManager.Cue.BOSS_RV,AudioManager.Cue.BOSS_DEATH,AudioManager.Cue.POGO_BOUNCE}){
                audio.play(cue);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(cue));
                check(audio.isEffectPlaying(cue),"博士战独立音效："+cue);
            }
            audio.prepareCredits();audio.awaitIdle();
            audio.restartCredits();audio.awaitIdle();waitFor(()->audio.creditsSeconds()>0);
            check(audio.creditsSeconds()>0,"初代向日葵片尾原唱可实际播放");
            audio.seekCredits(70);audio.awaitIdle();waitFor(()->audio.creditsSeconds()>=70);
            check(audio.creditsSeconds()>=70,"恢复片尾声音时可跳到当前镜头");
            audio.setScene(AudioManager.Scene.MENU);
            audio.restartCredits();audio.awaitIdle();waitFor(()->audio.creditsSeconds()>0);
            check(audio.creditsSeconds()>0 && audio.creditsSeconds()<2,"快速返回大厅并重新打开后从头播放片尾曲");
            audio.setScene(AudioManager.Scene.BOWLING);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(),"保龄球 Loonboon 可实际播放");
            audio.play(AudioManager.Cue.BOWLING_ROLL);audio.play(AudioManager.Cue.BOWLING_IMPACT);audio.awaitIdle();
            check(audio.isEffectPlaying(AudioManager.Cue.BOWLING_ROLL) && audio.isEffectPlaying(AudioManager.Cue.BOWLING_IMPACT),
                    "滚动和保龄球撞击有各自的音效");
            audio.setScene(AudioManager.Scene.POOL);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(),"泳池音乐实际播放");
            for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.ZOMBIE_SPLASH,AudioManager.Cue.POOL_CLEANER}){
                audio.play(cue);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(cue));
                check(audio.isEffectPlaying(cue),"独立水路音效："+cue);
            }
            audio.setScene(AudioManager.Scene.CHOOSING);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(),"选卡音乐线路应启动");
            for(int i=0;i<3;i++){audio.play(AudioManager.Cue.SEED_PICK);}audio.awaitIdle();
            waitFor(()->audio.isEffectPlaying(AudioManager.Cue.SEED_PICK));check(audio.isEffectPlaying(AudioManager.Cue.SEED_PICK),"选卡tap原声可播放");
            audio.setScene(AudioManager.Scene.MENU);audio.awaitIdle();
            for(AudioManager.Cue cue:new AudioManager.Cue[]{AudioManager.Cue.LOB_THROW,AudioManager.Cue.KERNEL_HIT,AudioManager.Cue.BUTTER_HIT,AudioManager.Cue.MELON_HIT,AudioManager.Cue.ZAMBONI,AudioManager.Cue.CRUSH,AudioManager.Cue.VEHICLE_HIT1,AudioManager.Cue.VEHICLE_HIT2,AudioManager.Cue.VEHICLE_EXPLOSION}){
                audio.play(cue);audio.awaitIdle();waitFor(()->audio.isEffectPlaying(cue));check(audio.isEffectPlaying(cue),"新增投手/车辆音效线路 "+cue);
            }
            audio.play(AudioManager.Cue.GRAVE);
            audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.GRAVE));
            check(audio.isEffectPlaying(AudioManager.Cue.GRAVE), "石碑点击必须能播放专用gravebutton音效");
            Thread.sleep(250);
            audio.setMuted(true);
            audio.awaitIdle();
            check(!audio.isMusicPlaying(), "静音时音乐应停止");
            audio.setMuted(false);
            audio.awaitIdle();
            waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(), "取消静音恢复音乐");
            audio.setScene(AudioManager.Scene.PAUSED);
            audio.awaitIdle();
            check(!audio.isMusicPlaying(), "暂停应停止背景音乐");
            audio.setScene(AudioManager.Scene.BATTLE);
            audio.awaitIdle();
            waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(), "战斗音乐线路应启动");
            for(int i=0;i<8;i++){audio.play(AudioManager.Cue.GRAVE);}audio.awaitIdle();
            waitFor(()->audio.activeVoices(AudioManager.Cue.GRAVE)==8);
            check(audio.activeVoices(AudioManager.Cue.GRAVE)==8,"快速点击多个石碑，每次都使用独立声音通道");
            for(AudioManager.Cue action:new AudioManager.Cue[]{AudioManager.Cue.PLANT,AudioManager.Cue.POLE_VAULT}){
                for(int i=0;i<8;i++){audio.play(action);}audio.awaitIdle();waitFor(()->audio.activeVoices(action)==8);
                check(audio.activeVoices(action)==8,"快速多次操作不能吞声音："+action);
            }
            int starts = audio.biteStarts();
            for(int i=0;i<24;i++){audio.play(AudioManager.Cue.BITE);}audio.awaitIdle();
            check(audio.biteStarts() == starts + 1, "同时24口合并为一口，不逐次重启声道");
            Thread.sleep(125);audio.play(AudioManager.Cue.BITE);audio.awaitIdle();
            check(audio.biteStarts() == starts + 2, "相隔0.1秒后可以自然叠加下一口");
            check(audio.activeVoices(AudioManager.Cue.BITE) + audio.activeVoices(AudioManager.Cue.BITE2) == 2, "第二口保留第一口尾音");
            audio.play(AudioManager.Cue.HIT);
            audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.HIT));
            check(audio.isEffectPlaying(AudioManager.Cue.HIT), "命中音效线路应启动");
            audio.play(AudioManager.Cue.SWALLOW);
            audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.SWALLOW));
            check(audio.isEffectPlaying(AudioManager.Cue.SWALLOW), "吞噬完成音效应能独立播放");
            audio.playGroan();audio.awaitIdle();
            waitFor(() -> java.util.Arrays.stream(AudioManager.Cue.values()).filter(c -> c.name().startsWith("GROAN")).anyMatch(audio::isEffectPlaying));
            check(java.util.Arrays.stream(AudioManager.Cue.values()).filter(c -> c.name().startsWith("GROAN")).anyMatch(audio::isEffectPlaying), "随机嘶吼实际启动");
            audio.play(AudioManager.Cue.MOWER);audio.play(AudioManager.Cue.SHOVEL);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.MOWER) && audio.isEffectPlaying(AudioManager.Cue.SHOVEL));
            check(audio.isEffectPlaying(AudioManager.Cue.MOWER) && audio.isEffectPlaying(AudioManager.Cue.SHOVEL), "小推车与铲子使用独立声音");
            audio.play(AudioManager.Cue.SHOVEL_PICK);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.SHOVEL_PICK));
            check(audio.isEffectPlaying(AudioManager.Cue.SHOVEL_PICK), "拿起铲子应单独播放");
            audio.play(AudioManager.Cue.WIN);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.WIN));
            check(audio.isEffectPlaying(AudioManager.Cue.WIN), "第一关胜利音效应播放");
            audio.setScene(AudioManager.Scene.AWARD);audio.awaitIdle();
            waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying() && !audio.isEffectPlaying(AudioManager.Cue.WIN), "奖励音乐接替胜利音乐，不能叠在一起");
            audio.setMuted(true);audio.awaitIdle();check(!audio.isMusicPlaying(), "奖励音乐支持静音");
            audio.setMuted(false);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(), "取消静音恢复奖励音乐");
            audio.setScene(AudioManager.Scene.STOPPED);audio.awaitIdle();
            check(!audio.isMusicPlaying(), "离开奖励页必须停止领奖音乐");
            audio.play(AudioManager.Cue.LOSE);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.LOSE));
            check(audio.isEffectPlaying(AudioManager.Cue.LOSE), "失败 NO 喊声线路应启动");
            audio.play(AudioManager.Cue.HUGE_WAVE);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.HUGE_WAVE));
            check(audio.isEffectPlaying(AudioManager.Cue.HUGE_WAVE), "大波预警音效线路应启动");
            audio.play(AudioManager.Cue.FINAL_WAVE);audio.awaitIdle();
            waitFor(() -> audio.isEffectPlaying(AudioManager.Cue.FINAL_WAVE));
            check(audio.isEffectPlaying(AudioManager.Cue.FINAL_WAVE), "最后一波使用自己的音效线路");
            for (AudioManager.Cue cue : new AudioManager.Cue[]{AudioManager.Cue.BOMB_ARM, AudioManager.Cue.EXPLOSION,
                    AudioManager.Cue.JUICY, AudioManager.Cue.DEFEAT, AudioManager.Cue.BRAIN_BITE,
                    AudioManager.Cue.MINE_ARM, AudioManager.Cue.MINE_EXPLOSION, AudioManager.Cue.POLE_VAULT,AudioManager.Cue.ICE_SHOOT,AudioManager.Cue.CHILL,
                    AudioManager.Cue.BIG_CHOMP,AudioManager.Cue.PAPER_HIT,AudioManager.Cue.PAPER_RIP,AudioManager.Cue.PAPER_RAGE}) {
                audio.play(cue);audio.awaitIdle();waitFor(() -> audio.isEffectPlaying(cue));
                check(audio.isEffectPlaying(cue), "新声音实际线路应启动：" + cue);
            }
            audio.play(AudioManager.Cue.BRAIN_BITE);audio.awaitIdle();
            waitFor(() -> audio.activeVoices(AudioManager.Cue.BRAIN_BITE) == 2);
            check(audio.activeVoices(AudioManager.Cue.BRAIN_BITE) == 2, "两次吃脑声独立通道，不截断第一口");
            audio.setScene(AudioManager.Scene.BATTLE);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(!audio.isEffectPlaying(AudioManager.Cue.DEFEAT) && !audio.isEffectPlaying(AudioManager.Cue.LOSE)
                    && !audio.isEffectPlaying(AudioManager.Cue.BRAIN_BITE), "进入新一局停止上一局的失败音乐、NO及吃脑声音");
            for (int i = 0; i < 4; i++) { audio.play(AudioManager.Cue.COLLECT); }
            audio.awaitIdle();
            waitFor(() -> audio.activeVoices(AudioManager.Cue.COLLECT) == 4);
            check(audio.activeVoices(AudioManager.Cue.COLLECT) == 4, "快速四次收集应启动四条独立声道");
            Thread.sleep(250);
            audio.setScene(AudioManager.Scene.COLUMN);audio.awaitIdle();waitFor(audio::isMusicPlaying);
            check(audio.isMusicPlaying(),"屋顶小游戏的独立曲目可播放");
            var musicField=AudioManager.class.getDeclaredField("music");musicField.setAccessible(true);
            var music=(java.util.Map<?,?>)musicField.get(audio);
            var roof=(javax.sound.sampled.Clip)music.get(AudioManager.Scene.COLUMN);
            var battle=(javax.sound.sampled.Clip)music.get(AudioManager.Scene.BATTLE);
            var gain=javax.sound.sampled.FloatControl.Type.MASTER_GAIN;
            if(roof.isControlSupported(gain) && battle.isControlSupported(gain)){
                var roofGain=(javax.sound.sampled.FloatControl)roof.getControl(gain);
                var battleGain=(javax.sound.sampled.FloatControl)battle.getControl(gain);
                check(Math.abs(roofGain.getValue()-battleGain.getValue()-6)<.1,"屋顶曲目比普通战斗提高6 dB");
            }
            audio.play(AudioManager.Cue.PLANT);audio.awaitIdle();
            var effectsField=AudioManager.class.getDeclaredField("effects");effectsField.setAccessible(true);
            var voicesField=AudioManager.class.getDeclaredField("nextVoice");voicesField.setAccessible(true);
            var pools=(java.util.Map<?,?>)effectsField.get(audio);
            var voices=(java.util.Map<?,?>)voicesField.get(audio);
            var plants=(java.util.List<?>)pools.get(AudioManager.Cue.PLANT);
            var roofPlant=(javax.sound.sampled.Clip)plants.get(((int)voices.get(AudioManager.Cue.PLANT)-1)%plants.size());
            if(roofPlant.isControlSupported(gain)){
                var roofPlantGain=(javax.sound.sampled.FloatControl)roofPlant.getControl(gain);
                check(Math.abs(roofPlantGain.getValue()+13)<.1,"屋顶种植声降低3 dB");
            }
            audio.play(AudioManager.Cue.MAGNET_PULL);audio.awaitIdle();
            waitFor(()->audio.isEffectPlaying(AudioManager.Cue.MAGNET_PULL));
            check(audio.isEffectPlaying(AudioManager.Cue.MAGNET_PULL),"磁力菇有独立吸附音效");
            System.out.println("PASS: real audio lines, 8 simultaneous plant/vault/grave voices, bite debounce/tails, shovel lift/dig, win -> award, NO, mute/pause, collect voices");
        } finally {
            audio.close();
            audio.awaitIdle();
        }
        check(!audio.isMusicPlaying(), "关闭窗口后应释放播放线路");
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }

    private static void waitFor(java.util.function.BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 50 && !condition.getAsBoolean(); i++) { Thread.sleep(10); }
    }

    private static byte[] digest(String name) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (java.io.InputStream stream = AudioManagerTest.class.getResourceAsStream("/audio/" + name + ".wav")) {
            byte[] buffer = new byte[8192];
            int size;
            while ((size = stream.read(buffer)) != -1) { digest.update(buffer, 0, size); }
        }
        return digest.digest();
    }
}

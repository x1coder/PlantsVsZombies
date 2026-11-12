package pvz.model;

/** 前奏之后按关卡安排1至4次旗帜大波；最后一波只触发一次专用提示。 */
public final class WaveManager implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_HUGE_WAVES = 4;
    private final LevelConfig level;
    private final int[] counts;
    private final int totalZombies;
    private int wave;
    private int inWave;
    private int spawned;
    private int currentWave;
    private double timer = 8;
    private double warningRemaining;
    private double finalBanner;
    private int warnedWave = -1;
    private double progress;
    private java.util.Random spawnRandom;
    private int[] rowBag;
    private int rowIndex;
    private double batchStartedAt, age;
    private double survivalRestAge;
    private boolean survivalRest;
    public static final double SURVIVAL_CLEAR_REST=6,SURVIVAL_MAX_REST=12;
    public static final double FIRST_HORDE_EARLIEST=90, BETWEEN_HORDES_MINIMUM=75;
    public WaveManager() { this(LevelConfig.THIRD); }
    public WaveManager(LevelConfig level) {
        this(level,new java.util.Random().nextLong());
    }
    public WaveManager(LevelConfig level,long seed) {
        this(level,seed,level.getWaveCounts());
    }
    /** 生存一轮一旗；复用相同的预警、出怪、随机位置与碰撞规则。 */
    public WaveManager(LevelConfig level,long seed,int[] waveCounts){
        spawnRandom=new java.util.Random(seed);
        this.level = level;counts = waveCounts.clone();totalZombies = java.util.Arrays.stream(counts).sum();
    }
    public int getTotalZombies() { return totalZombies; }
    public int getWaveCount() { return counts.length; }
    public int getHugeWaveCount() { return counts.length-1; }

    public int getSpawned() { return spawned; }
    public int getCurrentWave() { return currentWave; }
    public boolean isFinished() { return spawned == totalZombies; }
    public boolean isHugeWaveWarning() { return warningRemaining > 0; }
    public boolean isFinalBanner() { return finalBanner > 0; }
    public int getHugeWaveNumber() { return Math.max(0, Math.max(warnedWave, currentWave - 1)); }
    public int getWarningWaveNumber() { return isHugeWaveWarning() ? wave : 0; }
    public double getProgress() { return progress; }
    /** 每面旗帜标记一次大波预警开始，头像和旗杆使用相同里程点。 */
    public double waveStartProgress(int number) { return (number - 1) / (double) counts.length; }
    public double waveEndProgress(int number) {
        int sum = 0;
        for (int i = 0; i < number; i++) { sum += counts[i]; }
        return sum / (double) totalZombies;
    }

    public void update(double seconds, GameModel game) {
        age+=seconds;warningRemaining = Math.max(0, warningRemaining - seconds);
        finalBanner = Math.max(0, finalBanner - seconds);
        if (isFinished()) { return; }
        if(game.isSurvival() && wave>=1 && inWave==0 && warnedWave!=wave){
            // 旧存档可能正处在原来的长等待中，也把剩余时间收敛到新的上限。
            if(!survivalRest){survivalRest=true;survivalRestAge=0;timer=Math.min(timer,SURVIVAL_MAX_REST);}
            survivalRestAge+=seconds;
            if(survivalRestAge>=SURVIVAL_CLEAR_REST && game.getZombies().stream().filter(Zombie::isAlive).limit(3).count()<=2){timer=0;}
        }
        timer -= seconds;
        if (timer > 0) { return; }
        if (wave >= 1 && inWave == 0 && warnedWave != wave) {
            warnedWave = wave;
            survivalRest=false;
            warningRemaining = 4;
            progress = wave / (double) counts.length;
            timer += 4;
            game.recordEvent(GameEvent.HUGE_WAVE);
            return;
        }
        // 一面旗帜先行2秒；随后同一帧投放一群，群间留出攻击、瞄准和补种的时间。
        int group=game.isSurvival() && wave>=1 && inWave>0?Math.min(counts[wave]-inWave,burstSize(game)):1;
        Class<?> firstType=null;boolean mixed=false;
        if(wave>=1 && inWave==0){batchStartedAt=age;}
        for(int member=0;member<group;member++){
            int row=nextRow(game.isPool());
            double x=GameConfig.LAWN_WIDTH+24+spawnRandom.nextDouble()*48;
            Zombie zombie=chooseZombie(game,row,x);
            // 保留有放回随机，允许重复；一群的末尾尽量补另一种，避免整群碰巧同型。
            boolean canMix=game.isSurvival() || level.hasConeheads() || level.hasPoleVaulters();
            if(group>1 && member==group-1 && !mixed && canMix){
                for(int retry=0;retry<12 && zombie.getClass()==firstType;retry++){zombie=chooseZombie(game,row,x);}
            }
            if(firstType==null){firstType=zombie.getClass();}else{mixed|=zombie.getClass()!=firstType;}
            game.spawnZombie(zombie);
            currentWave = wave + 1;
            spawned++;
            inWave++;
            // 留出旗帜前的一小段路程，预警开始才真正抵达旗杆，避免提前显示已到大波。
            progress = spawned == totalZombies ? 1 : level.hasHugeWaves()
                    ? (wave + .92 * inWave / counts[wave]) / counts.length : spawned / (double) totalZombies;
        }
        if (inWave == counts[wave]) {
            if (wave < counts.length - 1) {
                // 不再几只前奏出完就立刻大波：首波至少90秒，后续旗帜至少留75秒建设时间。
                double earliest=batchStartedAt+(wave==0?FIRST_HORDE_EARLIEST:BETWEEN_HORDES_MINIMUM);
                wave++;inWave=0;
                if(game.isSurvival()){timer+=SURVIVAL_MAX_REST;survivalRest=true;survivalRestAge=0;}
                else{timer+=Math.max(wave>=2?18:25,earliest-age);}
            }
        } else {
            double interval=game.isSurvival() && wave>=1?(inWave==1?2:burstInterval(game)):
                    level==LevelConfig.FIRST?5:wave==0?4:inWave==1?2:wave==1?
                    level==LevelConfig.SECOND?3:2.5:level==LevelConfig.SECOND?4:level.getNumber()>=11?1.8:1.1;
            timer+=wave>=1 && inWave==1?2:interval*(.9+.2*spawnRandom.nextDouble());
        }
    }
    private Zombie chooseZombie(GameModel game,int row,double x){
        Zombie zombie;
        if (wave >= 1 && inWave == 0) {
            zombie = game.isSurvival() && game.getSurvivalRound()==1?new NormalZombie(row,x):new FlagZombie(row, x);
            if (wave == counts.length - 1 && (!game.isSurvival() || game.getSurvivalRound()==game.getSurvivalRounds())) {
                finalBanner = 2.8;
                game.recordEvent(GameEvent.FINAL_WAVE);
                game.scheduleGraveRise();
            }
        } else if(game.isSurvival()){
            zombie=SurvivalRoster.spawn(game.getSurvivalRound(),wave,inWave,row,x,spawnRandom,game.isWaterRow(row),game.isPool());
            if(zombie instanceof BobsledZombie){
                // 原版只在冰车留下的冰面上出车队；没有冰道时先安排冰车，不生成悬空滑行的雪橇。
                int iceRow=game.chooseSledRow(spawnRandom);
                zombie=iceRow<0?new Zomboni(zombie.getRow(),x+30):new BobsledZombie(iceRow,x);
            }
          } else if(wave>=1){
              java.util.ArrayList<SurvivalRoster.Kind> choices=new java.util.ArrayList<>();
              choices.add(SurvivalRoster.Kind.NORMAL);choices.add(SurvivalRoster.Kind.NORMAL);choices.add(SurvivalRoster.Kind.NORMAL);
              if(level.hasConeheads()){choices.add(SurvivalRoster.Kind.CONE);choices.add(SurvivalRoster.Kind.CONE);}
              if(level.hasPoleVaulters()){choices.add(SurvivalRoster.Kind.POLE);}
              if(level.hasBucketheads()){choices.add(SurvivalRoster.Kind.BUCKET);}
              if(level.hasScreenDoors()){choices.add(SurvivalRoster.Kind.DOOR);}
              if(level.hasFootballZombies()){choices.add(SurvivalRoster.Kind.FOOTBALL);}
              if(level.hasNewspaperZombies()){choices.add(SurvivalRoster.Kind.PAPER);}
              zombie=SurvivalRoster.create(choices.get(spawnRandom.nextInt(choices.size())),row,x,spawnRandom);
          } else {
            // 第一轮与后续轮复用两种混编。只有一大波时直接用最终混编，新增大波也不能全变成普通僵尸。
            int patternWave=wave==1 && counts.length==2?2:Math.min(wave,2);
            boolean cone = level.hasConeheads() && (patternWave == 1 ? inWave == 1 || inWave == 3 || inWave == 6
                    : patternWave == 2 && (inWave == 2 || inWave == 4 || inWave == 6 || inWave == 9
                    || inWave == 11 || inWave == 14 || inWave == 17));
            boolean pole = level.hasPoleVaulters() && (patternWave == 0 && inWave == 4
                    || patternWave == 1 && (inWave == 2 || inWave == 7)
                    || patternWave == 2 && (inWave == 3 || inWave == 8 || inWave == 13 || inWave == 18));
            boolean bucket=level.hasBucketheads() && (patternWave==0 && inWave==5 || patternWave==1 && inWave==4 || patternWave==2 && (inWave==7 || inWave==15 || inWave==19));
            boolean door=level.hasScreenDoors() && (patternWave==0 && inWave==3 || patternWave==1 && (inWave==5 || inWave==9)
                    || patternWave==2 && (inWave==5 || inWave==10 || inWave==16 || inWave==21));
            // 夜间旗帜更多，分开安排重甲与快攻，最后一波才放两只橄榄球。
            boolean football=level.hasFootballZombies() && wave>=1 && (inWave==counts[wave]-1
                    || (!level.isNight() || wave==counts.length-1) && inWave==counts[wave]-3);
            boolean paper=level.hasNewspaperZombies() && (wave==0 && inWave==6
                    || wave>=1 && (inWave==1 || !level.isNight() && inWave==counts[wave]/2));
            if(level.isNight() && wave>=2){
                pole &= inWave==3;
                bucket &= wave==counts.length-1 || wave%2==0;
                door &= inWave==5;
            }
            zombie=football?new FootballZombie(row,x):paper?new NewspaperZombie(row,x):door?new ScreenDoorZombie(row,x):bucket?new BucketheadZombie(row,x):pole ? new PoleVaultingZombie(row, x) : cone ? new ConeheadZombie(row, x) : new NormalZombie(row, x);
        }
        return zombie;
    }
    private int burstSize(GameModel game){
        if(game.isSurvival()){
            // 首批形成明显的“大波”；后续仍成组增援，避免整波一次耗光所有防守技能。
            return inWave==1?Math.min(12,3+(game.getSurvivalRound()-1)/3):Math.min(4,2+(game.getSurvivalRound()-1)/10);
        }
        return inWave==1?Math.min(8,3+(level.getNumber()-1)/3):3;
    }
    private double burstInterval(GameModel game){return game.isSurvival()?Math.max(3.2,6-game.getSurvivalRound()*.05):2.4;}
    private int nextRow(boolean pool){
        // 旧存档没有随机字段时延迟初始化，不重置已经进行的波次。
        if(spawnRandom==null){spawnRandom=new java.util.Random();}
        if(rowBag==null || rowIndex>=rowBag.length){
            rowBag=new int[pool?GameConfig.POOL_ROWS:level.getRowCount()];for(int i=0;i<rowBag.length;i++){rowBag[i]=(pool?0:level.getFirstRow())+i;}
            for(int i=rowBag.length-1;i>0;i--){int other=spawnRandom.nextInt(i+1),swap=rowBag[i];rowBag[i]=rowBag[other];rowBag[other]=swap;}
            rowIndex=0;
        }
        return rowBag[rowIndex++];
    }
}

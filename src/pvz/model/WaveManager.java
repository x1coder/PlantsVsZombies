package pvz.model;

/** 负责预警、出怪批次和进度。冒险最多四面旗，生存按天数增加。 */
public final class WaveManager implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_HUGE_WAVES = 4;
    public static final int CONTINUOUS_HORDE_DAY=25;
    private final LevelConfig level;
    private int[] counts;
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
    private double batchStartedAt, lastBurstAt, age;
    private double survivalRestAge;
    private boolean survivalRest;
    private boolean redGiantSpawned;
    private boolean developmentTimingStarted;
    private static final int DEVELOPMENT_DAYS=7;
    private int redGiantBackupSlot = -1;
    public static final double SURVIVAL_CLEAR_REST=12,SURVIVAL_MAX_REST=18;
    private static final double DENSE_CROWDED_REST=SURVIVAL_MAX_REST;
    private static final double SURVIVAL_BATCH_INTERVAL_SCALE=1.5;
    private static final double SURVIVAL_FAST_FORWARD_AFTER=5;
    public static final double FIRST_HORDE_EARLIEST=90, BETWEEN_HORDES_MINIMUM=75;
    public WaveManager() { this(LevelConfig.THIRD); }
    public WaveManager(LevelConfig level) {
        this(level,new java.util.Random().nextLong());
    }
    public WaveManager(LevelConfig level,long seed) {
        this(level,seed,level.getWaveCounts());
    }
    /** 生存使用每天的波次表，复用预警、进度与碰撞规则。 */
    public WaveManager(LevelConfig level,long seed,int[] waveCounts){
        spawnRandom=new java.util.Random(seed);
        this.level = level;counts = waveCounts.clone();totalZombies = java.util.Arrays.stream(counts).sum();
    }
    public int getTotalZombies() { return totalZombies; }
    public int getWaveCount() { return counts.length; }
    public int getHugeWaveCount() { return counts.length-1; }
    /** 合并旧存档多出的旗帜波；保留已生成僵尸、剩余预算和当前计时。 */
    void capHugeWaves(int maximum){
        if(counts.length<=maximum+1){return;}
        int[] compact=java.util.Arrays.copyOf(counts,maximum+1);
        for(int i=maximum+1;i<counts.length;i++){compact[maximum]+=counts[i];}
        counts=compact;wave=Math.min(wave,maximum);warnedWave=Math.min(warnedWave,maximum);
        currentWave=Math.min(currentWave,maximum+1);
        int before=0;for(int i=0;i<wave;i++){before+=counts[i];}inWave=spawned-before;
    }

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
        if(spawnRandom==null){spawnRandom=new java.util.Random();}
        boolean survival=game.isSurvival();
        int day=game.getSurvivalRound();
        boolean developing=survival && day<=DEVELOPMENT_DAYS;
        // 仅前七天延长开局和零散前奏，后期混编、大波首批以及地图总量保持原规则。
        if(!developmentTimingStarted){
            developmentTimingStarted=true;
            if(developing && spawned==0){timer=Math.max(timer,18);}
        }
        boolean dense=survival && day>=CONTINUOUS_HORDE_DAY;
        int reserve=survival && !dense && wave<counts.length-1
                ?Math.min(counts[wave]/(wave==0?2:4),3+(day-1)/9):0;
        int mainEnd=counts[wave]-reserve;
        if(survival && wave>=1 && inWave==0 && warnedWave!=wave){
            // 清场后仍留出补种和玉米炮装填的时间；读档也按已休整时长继续。
            if(!survivalRest){survivalRest=true;survivalRestAge=0;}
            int remaining=game.liveZombiesUpTo(15);
            double rest=remaining<=3?SURVIVAL_CLEAR_REST:remaining<=8?14:remaining<=14?16:SURVIVAL_MAX_REST;
            // 场上压力大时再多留几秒，但不改变波数、僵尸总量和旗帜领队规则。
            if(dense && remaining>=13){rest=DENSE_CROWDED_REST;}
            timer=Math.max(0,rest-survivalRestAge);
            survivalRestAge+=seconds;
        }
        if(survival && inWave>1 && age-lastBurstAt>=SURVIVAL_FAST_FORWARD_AFTER){
            if(reserve>0 && inWave>=mainEnd && game.liveZombiesUpTo(5)<=4){timer=Math.min(timer,1);}
            else if(wave>=1 && age-lastBurstAt>=2 && game.liveZombiesUpTo(3)<=2){timer=Math.min(timer,1);}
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
            game.growGrave();
            return;
        }
        // 一面旗帜先行2秒；随后同一帧投放一群，群间留出攻击、瞄准和补种的时间。
        int group=1;
        boolean reinforcement=reserve>0 && inWave>=mainEnd;
        if(survival){
            // 保留本批尾部的一小队，让它在下一次预警前到场。原有总数和旗帜首批仍保留。
            if(dense && (wave==0 || inWave>0)){
                int buildup=9+(day-CONTINUOUS_HORDE_DAY)/3+spawnRandom.nextInt(4);
                int target=wave==0?buildup:inWave==1
                        ?Math.max(buildup*2+6,(counts[wave]*2+2)/3):Math.max(buildup+3,counts[wave]/2);
                int remaining=counts[wave]-inWave;
                if(wave>0 && inWave==1 && remaining>=18){
                    group=Math.min(target,remaining-Math.min(8,remaining/4));
                }else{group=remaining-target<5?remaining:target;}
            }else if(reinforcement){group=counts[wave]-inWave;}
            else if(wave==0 && day>=6){group=Math.min(mainEnd-inWave,2+(day-1)/8+spawnRandom.nextInt(2));}
            else if(wave>=1 && inWave>0){group=Math.min(mainEnd-inWave,burstSize(game));}
        }
        if(wave>=1 && inWave==0){batchStartedAt=age;}
        boolean iceReady=survival && day>=13 && game.hasSledLane();
        var used=reinforcement?java.util.EnumSet.noneOf(SurvivalRoster.Kind.class):null;
        var varied=survival && group>1 && !reinforcement?java.util.EnumSet.noneOf(SurvivalRoster.Kind.class):null;
        int lanes=game.getBoardRows();
        boolean spreadBatch=survival && group>1;
        java.util.Map<Class<? extends Zombie>,double[]> behindSameType=spreadBatch?new java.util.HashMap<>():null;
        if(spreadBatch){
            for(Zombie standing:game.getZombies()){
                if(!standing.isAlive() || standing.getX()<GameConfig.LAWN_WIDTH+8
                        || standing.getX()>GameConfig.LAWN_WIDTH+96){continue;}
                int lane=standing.getRow();
                double[] afterType=behindSameType.computeIfAbsent(standing.getClass(),type->new double[lanes]);
                afterType[lane]=Math.max(afterType[lane],standing.getX()+spawnSeparation(standing));
            }
        }
        for(int member=0;member<group;member++){
            int row=nextRow(game.isPool());
            double jitter=spawnRandom.nextDouble();
            double depth=spreadBatch?Math.min(45,(member/lanes)*6):0;
            double x=GameConfig.LAWN_WIDTH+(reinforcement?14+jitter*25:24+jitter*48)+depth;
            Zombie zombie=reinforcement?SurvivalRoster.reinforcement(day,row,x,spawnRandom,
                    game.isWaterRow(row),game.isPool(),used):chooseZombie(game,row,x,iceReady,varied);
            if(spreadBatch){
                int lane=zombie.getRow();
                double[] afterType=behindSameType.computeIfAbsent(zombie.getClass(),type->new double[lanes]);
                // 不同类型同时挤入入口；只把同路同类拉开，避免整群在屏幕外排成长队。
                double entry=Math.max(zombie.getX(),afterType[lane]);
                zombie.setX(entry);
                afterType[lane]=entry+spawnSeparation(zombie);
            }
            game.spawnZombie(zombie);
            currentWave = wave + 1;
            spawned++;
            inWave++;
            // 留出旗帜前的一小段路程，预警开始才真正抵达旗杆，避免提前显示已到大波。
            progress = spawned == totalZombies ? 1 : level.hasHugeWaves()
                    ? (wave + .92 * inWave / counts[wave]) / counts.length : spawned / (double) totalZombies;
        }
        if(survival){lastBurstAt=age;}
        if (inWave == counts[wave]) {
            if (wave < counts.length - 1) {
                // 不再几只前奏出完就立刻大波：首波至少90秒，后续旗帜至少留75秒建设时间。
                double earliest=batchStartedAt+(wave==0?FIRST_HORDE_EARLIEST:BETWEEN_HORDES_MINIMUM);
                wave++;inWave=0;
                if(survival){timer+=dense?DENSE_CROWDED_REST:SURVIVAL_MAX_REST;survivalRest=true;survivalRestAge=0;}
                else{timer+=Math.max(wave>=2?18:25,earliest-age);}
            }
        } else {
            double interval=dense?(wave==0?3.2:game.liveZombiesUpTo(35)>=30?6.2:4.0):
                    survival?(reserve>0 && inWave==mainEnd?2.8:wave==0?(developing?6:4):inWave==1?2:burstInterval(game)):
                    level==LevelConfig.FIRST?5:wave==0?4:inWave==1?2:wave==1?
                    level==LevelConfig.SECOND?3:2.5:level==LevelConfig.SECOND?4:level.getNumber()>=11?1.8:1.1;
            // 旗帜仍单独领先两秒；后续混编批次间隔延长一半，避免连续催出下一群。
            if(survival && (wave>0 || dense)){interval*=SURVIVAL_BATCH_INTERVAL_SCALE;}
            timer+=wave>=1 && inWave==1?2:interval*(.9+.2*spawnRandom.nextDouble());
        }
    }
    private static double spawnSeparation(Zombie zombie){
        return Math.max(40,zombie.getProjectileRadius()+15);
    }

    private Zombie chooseZombie(GameModel game,int row,double x,boolean iceReady,java.util.EnumSet<SurvivalRoster.Kind> varied){
        Zombie zombie;
        if (wave >= 1 && inWave == 0) {
            zombie = game.isSurvival() && game.getSurvivalRound()==1?new NormalZombie(row,x):new FlagZombie(row, x);
            game.scheduleGraveRise(wave == counts.length - 1);
            if (wave == counts.length - 1 && (!game.isSurvival() || game.getSurvivalRound()==game.getSurvivalRounds())) {
                finalBanner = 2.8;
                game.recordEvent(GameEvent.FINAL_WAVE);
            }
        } else if(game.isSurvival()){
            int day = game.getSurvivalRound();
            // 最后一波中途仍没抽到时补一只，位置随机，避免总在队尾出现。
            if (wave == counts.length - 1 && inWave == 1 && day >= SurvivalRoster.unlockDay(SurvivalRoster.Kind.RED_GARGANTUAR)) {
                redGiantBackupSlot = 1 + spawnRandom.nextInt(counts[wave] - 1);
            }
            if (!redGiantSpawned && day >= SurvivalRoster.unlockDay(SurvivalRoster.Kind.RED_GARGANTUAR)
                    && wave == counts.length - 1 && (inWave == redGiantBackupSlot || inWave == counts[wave] - 1)) {
                int landRow = game.isWaterRow(row) ? SurvivalRoster.landLane(spawnRandom) : row;
                zombie = SurvivalRoster.create(SurvivalRoster.Kind.RED_GARGANTUAR,landRow,x,spawnRandom);
            } else {
                zombie=SurvivalRoster.spawn(day,wave,inWave,row,x,spawnRandom,game.isWaterRow(row),game.isPool(),iceReady,varied);
            }
            if (zombie instanceof RedEyeGargantuarZombie) { redGiantSpawned = true; }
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
        int day = game.getSurvivalRound();
        // 旗帜后同时出大部分僵尸，余下的再以小群跟进。
        return inWave == 1 ? counts[wave]* (55+spawnRandom.nextInt(16))/100
                : 4 + (day - 1)/9 + spawnRandom.nextInt(4);
    }
    private double burstInterval(GameModel game){
        boolean crowded=game.liveZombiesUpTo(15)==15;
        return crowded?7+Math.min(3,game.getSurvivalRound()*.03):4.2;
    }
    private int nextRow(boolean pool){
        if(rowBag==null || rowIndex>=rowBag.length){
            rowBag=new int[pool?GameConfig.POOL_ROWS:level.getRowCount()];for(int i=0;i<rowBag.length;i++){rowBag[i]=(pool?0:level.getFirstRow())+i;}
            for(int i=rowBag.length-1;i>0;i--){int other=spawnRandom.nextInt(i+1),swap=rowBag[i];rowBag[i]=rowBag[other];rowBag[other]=swap;}
            rowIndex=0;
        }
        return rowBag[rowIndex++];
    }
}

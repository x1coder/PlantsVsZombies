package pvz.model;

/** 僵尸基类：负责公共的移动、啃食和受伤规则。 */
public abstract class Zombie implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final double RADIUS = 23;
    private int row;
    // 初代以100次更新为一秒：先咬一口，0.7秒嫌弃，1.7秒起步，2.7秒完成换道。
    private static final double GARLIC_SHIFT_SECONDS=2.7, GARLIC_STEP_SECONDS=1.0;
    private static final double GARLIC_SOUND_REMAINING=2.0;
    private int garlicDestination;
    private double garlicShift;
    private final double maxHealth;
    private final double speed;
    private static final double ORIGINAL_BITE_DAMAGE = 24, PREVIOUS_BITE_DAMAGE = 27;
    private final double biteDamage;
    /** 早期存档把每口伤害写进了实体，读档时统一跟随新的普通啃咬数值。 */
    public final double getBiteDamage(){return biteDamage==ORIGINAL_BITE_DAMAGE || biteDamage==PREVIOUS_BITE_DAMAGE || biteDamage==28?NormalZombie.BITE_DAMAGE:biteDamage;}
    private PlacedLadder climbingLadder;
    private double ladderAge,ladderStartX,ladderEndX,ladderAltitude,ladderFallRemaining;
    public static final double LADDER_CLIMB_SECONDS=2.4;
    public final boolean isClimbingLadder(){return climbingLadder!=null || ladderFallRemaining>0;}
    public final double getLadderAltitude(){return ladderAltitude;}
    /** 钻地、车辆、巨人不使用梯子；撑杆和普通地面僵尸都能沿现成梯子翻越。 */
    public boolean canClimbLadders(){
        return !isHypnotized() && !isAirborne() && !isWalkingRight() && !(this instanceof DiggerZombie)
                && !(this instanceof GargantuarZombie) && !(this instanceof Zomboni)
                && !(this instanceof PoleVaultingZombie pole && pole.isJumping())
                && !(this instanceof ImpZombie imp && imp.isLanding())
                && !(this instanceof JackInTheBoxZombie jack && jack.isOpening())
                && !(this instanceof BobsledZombie sled && sled.getSledState()!=BobsledZombie.State.WALKING);
    }
    protected final double probeWalkingX(double seconds){
        String profile=movementProfile();double speed=getSpeed();
        // 与advanceChill相同，但只预估、不扣计时；覆盖寒冷恰在本帧结束的情况。
        double movingSeconds=seconds-Math.min(seconds,chillSeconds)*.5;
        double phase=walkPhase+speed*movingSeconds/WalkMotion.stride(profile);
        double distance=WalkMotion.distance(phase,profile)-WalkMotion.distance(walkPhase,profile);
        return x-Math.max(speed*movingSeconds,distance);
    }
    final boolean advanceLadderClimb(double seconds,GameModel game){
        if(!isClimbingLadder()){
            // 没有任何已架梯子时，不为每只僵尸额外扫描草坪。
            if(!game.hasPlacedLadders()){return false;}
            if(!canClimbLadders()){return false;}
            // 换脚时的瞬时推进可能大于平均速度，必须覆盖同一帧真正走到的位置。
            Plant target=game.findBlockingPlant(this,probeWalkingX(seconds));
            PlacedLadder ladder=target==null?null:game.getLadderAt(row,target.getCol());
            if(ladder==null){return false;}
            climbingLadder=ladder;ladderAge=0;ladderStartX=x;ladderEndX=target.getX()-53;stopEating();
        }
        seconds=advanceChill(seconds);stopEating();
        if(climbingLadder!=null && game.getLadderAt(row,climbingLadder.getCol())!=climbingLadder){climbingLadder=null;ladderFallRemaining=.4;}
        if(ladderFallRemaining>0){
            double before=ladderFallRemaining;ladderFallRemaining=Math.max(0,before-seconds);
            ladderAltitude*=Math.pow(ladderFallRemaining/before,2);return true;
        }
        ladderAge+=seconds;double p=Math.min(1,ladderAge/LADDER_CLIMB_SECONDS);
        double previous=x;x=ladderStartX+(ladderEndX-ladderStartX)*p;
        walkPhase+=Math.abs(previous-x)/WalkMotion.stride(movementProfile());
        ladderAltitude=72*Math.sin(Math.PI*p);
        if(p>=1){climbingLadder=null;ladderAltitude=0;}return true;
    }
    private double swimTime;
    private double waterEntryAge;
    private boolean enteringWater;
    private double waterExitAge;
    private boolean leavingWater;
    private static final double WATER_TRANSITION = .4;

    public final double getSwimTime() { return swimTime; }
    private transient double previousDrawX;
    private transient boolean drawPositionKnown;
    final void rememberDrawPosition() { previousDrawX=x; drawPositionKnown=true; }
    public final double drawX(double fraction) { return drawPositionKnown ? previousDrawX+(x-previousDrawX)*fraction : x; }
    public final double getSwimPhase() { return swimTime*getSpeed()/WalkMotion.STRIDE; }
    final boolean isEnteringWater() { return enteringWater; }
    public final double getWaterEntryAge() { return enteringWater ? waterEntryAge : WATER_TRANSITION; }
    public final double getWaterDepth(boolean swimming) {
        double depth = swimming ? getWaterEntryAge()/WATER_TRANSITION : leavingWater ? 1-waterExitAge/WATER_TRANSITION : 0;
        return depth*depth*(3-2*depth);
    }

    final void advanceWaterTransition(double seconds, boolean before, boolean swimming) {
        if (swimming) {
            if (!before) { swimTime = waterEntryAge = 0; enteringWater = true; leavingWater = false; }
            if (enteringWater) {
                if ((waterEntryAge += seconds) >= WATER_TRANSITION) { enteringWater = false; }
            }
        } else {
            if (before) { waterExitAge = 0; leavingWater = true; enteringWater = false; }
            if (leavingWater && (waterExitAge += seconds) >= WATER_TRANSITION) { leavingWater = false; }
        }
    }
    private double health;
    private double x;
    private double biteTimer;
    private boolean eating;
    private boolean armDropShown;
    private double walkPhase;
    private double eatingTime;
    private boolean burned;
    private double chillSeconds;
    private double butterSeconds;
    private double freezeSeconds;
    private boolean hypnotized,blownAway,leftField;
    private boolean tirePopped,tireFlipped;
    public final boolean isTirePopped(){return tirePopped;}
    public final boolean isTireFlipped(){return tireFlipped;}
    final void popTires(boolean flipped){
        if(!isAlive()){return;}
        // 扎胎直接进入死亡过程，不能调用车辆的子弹扣血入口，否则会凭空多播金属受击声。
        tirePopped=true;tireFlipped=flipped;health=0;
    }
    final void leaveIZombieField(){leftField=true;}
    private double blowAge;
    private TangleKelp kelp;
    public final TangleKelp getKelp(){return kelp;}
    final void entangle(TangleKelp plant){kelp=plant;stopEating();}
    public final boolean isEntangled(){return kelp!=null && kelp.isGrabbing() && !kelp.hasFinished();}
    /** 啃脑子沿用啃食姿态与受寒计时，不再向房屋推进。 */
    final double eatBrainPose(double seconds){double acting=advanceChill(seconds);eating=true;eatingTime+=acting;return acting;}
    public final double getKelpSink(){return isEntangled()?Math.max(0,kelp.getGrabAge()-TangleKelp.DRAG_AT)*100:0;}
    public final boolean isHypnotized(){return hypnotized;}
    public final boolean isBlownAway(){return blownAway;}
    public final boolean hasLeftField(){return leftField;}
    public final double getBlowAge(){return blowAge;}
    public final boolean isEnemy(){return isAlive() && !hypnotized && !blownAway && !leftField;}
    final void becomeHypnotized(){
        hypnotized=true;stopEating();garlicShift=0;climbingLadder=null;ladderAltitude=0;ladderFallRemaining=0;
        onHypnotized();
    }
    protected void onHypnotized(){ }
    final void beginBlowAway(){blownAway=true;blowAge=0;stopEating();}
    final void updateBlowAway(double seconds){
        blowAge+=seconds;x+=(180+blowAge*220)*seconds;
        if(blowAge>=1.6 || x>GameConfig.LAWN_WIDTH+200){leftField=true;}
    }
    /** 双方沿用各自护甲与攻击节拍，普通咬击不伤害同阵营对象。 */
    void fightZombie(double seconds,Zombie target,GameModel game){
        eatingTime=eating?eatingTime+seconds:0;eating=true;biteTimer-=seconds;
        if(biteTimer<=0 && isReadyToBite()){
            target.hitByProjectile(getBiteDamage(),false);biteTimer=1;game.recordEvent(GameEvent.BITE);
        }
    }
    public boolean canBeButtered(){return true;}
    public boolean canBeDevoured(){return true;}
    public final boolean isButtered(){return butterSeconds>0;}
    public final double getButterSeconds(){return butterSeconds;}
    public final void applyButter(){if(isAlive() && canBeButtered()){butterSeconds=4;}}
    public final boolean isFrozen(){return freezeSeconds>0;}
    public final double getFreezeSeconds(){return freezeSeconds;}
    final boolean isImmobilized(){return isButtered() || isFrozen();}

    /** 冻结和黄油可以同时计时，只扣掉一次暂停的时间。 */
    public final double advanceButter(double seconds){
        double frozen=Math.min(seconds,Math.max(butterSeconds,freezeSeconds));
        butterSeconds=Math.max(0,butterSeconds-seconds);
        freezeSeconds=Math.max(0,freezeSeconds-seconds);
        if(frozen>0){advanceChill(frozen);}return seconds-frozen;
    }
    /** 寒冰菇穿透手持盾，空中目标只减速，冰车和完整雪橇免疫。 */
    final void hitByIceShroom(double roll){hitByIceShroom(roll,false);}
    final void hitByIceShroom(double roll,boolean swimming){
        if(!isAlive() || isUnderground() || isRisingFromGrave() || this instanceof Zomboni
                || this instanceof BackupDancerZombie dancer && dancer.isRising()
                || this instanceof BobsledZombie sled && sled.hasSled()){return;}
        boolean cold=isChilled();
        chillSeconds=Math.max(chillSeconds,20);
        if(isAirborne() || this instanceof PogoZombie pogo && pogo.hasPogo()
                || this instanceof PoleVaultingZombie pole && pole.isJumping()
                || this instanceof ImpZombie imp && imp.isLanding()
                || this instanceof BobsledZombie sled && sled.getSledState()==BobsledZombie.State.CRASHING
                || this instanceof JackInTheBoxZombie jack && jack.isOpening()){return;}
        freezeSeconds=swimming?3:(cold?3:4)+roll*(cold?1:2);
        hitByFumes(20);
    }
    /** 穿透烟雾绕过手持盾，头盔等仍按各自的护甲规则吸收伤害。 */
    public void hitByFumes(double damage){takeDamage(damage);}
    /** 投掷物越过铁门/报纸；西瓜溅射的特殊盾牌规则由子类重写。 */
    public void hitByLobbed(double damage,boolean splash){takeDamage(damage);}
    public final boolean isChilled() { return chillSeconds > 0; }
    public final double getChillSeconds() { return chillSeconds; }
    public final void removeChill(){chillSeconds=0;freezeSeconds=0;}
    public boolean isFireResistant(){return false;}
    public void hitByFireball(double damage){takeDamage(damage);removeChill();}
    public final double getMovementSpeed() { return isImmobilized()?0:getSpeed() * (isChilled() ? .5 : 1); }
    public double getProjectileRadius(){return RADIUS;}
    public double getAttackReach(){return 47;}
    protected final void inheritChill(Zombie source){chillSeconds=source.chillSeconds;}
    /** 特殊僵尸只走路、不啃食时复用同一地面推进曲线。seconds已经过减速换算。 */
    protected final void walkWithoutBiting(double seconds){
        stopEating();String profile=movementProfile();double next=walkPhase+getSpeed()*seconds/WalkMotion.stride(profile);
        x-=WalkMotion.distance(next,profile)-WalkMotion.distance(walkPhase,profile);walkPhase=next;
    }
    /** 普通、路障和铁桶都会被冰豌豆减速；铁门子类重写命中规则。 */
    public boolean hitByProjectile(double damage, boolean ice) {
        takeDamage(damage);
        return ice && isAlive() && applyChill();
    }
    protected final boolean applyChill() {
        boolean first = !isChilled();chillSeconds = Math.max(chillSeconds,10);return first;
    }
    /** 冰西瓜的抛投从上方命中身体，不受正面报纸/铁门阻挡；冰车仍免疫。 */
    public boolean chillFromAbove(){return isAlive() && !(this instanceof Zomboni) && applyChill();}
    /** 减速持续时间按真实游戏秒减少；动作时间减半，同时影响走路和啃食。 */
    protected final double advanceChill(double seconds) {
        double chilled = Math.min(seconds, chillSeconds);
        chillSeconds = Math.max(0, chillSeconds - seconds);
        return seconds - chilled * .5;
    }
    public enum DeathCause { NORMAL, MINE, MOWER, EATEN, SQUASH, DROWN }
    final void drown(){health=0;deathCause=DeathCause.DROWN;stopEating();}
    public final void devour(){health=0;deathCause=DeathCause.EATEN;}
    protected final void stopEating(){eating=false;biteTimer=0;eatingTime=0;}
    private DeathCause deathCause;
    private int mowedConeStage=3;
    private int mowedBucketStage=3;
    private int mowedDoorStage=3;
    private int mowedFootballStage=3;
    public final int getMowedFootballStage(){return this instanceof FootballZombie?mowedFootballStage:3;}
    public final int getMowedDoorStage(){return this instanceof ScreenDoorZombie?mowedDoorStage:3;}
    public final int getMowedBucketStage(){return mowedBucketStage;}
    public final int getMowedConeStage() { return mowedConeStage; }
    /** null来自旧存档，按普通受伤继续处理。 */
    public final DeathCause getDeathCause() { return deathCause == null ? DeathCause.NORMAL : deathCause; }
    public final boolean hasLostArm() { return armDropShown; }
    public void hitByMine(double damage) { takeDamage(damage);if(!isAlive()){deathCause=DeathCause.MINE;} }
    public final void hitBySquash(double damage){hitByLobbed(damage,true);if(!isAlive()){deathCause=DeathCause.SQUASH;}}
    public void mowDown() { mowedConeStage=this instanceof ConeheadZombie cone?cone.getConeStage():3;mowedBucketStage=this instanceof BucketheadZombie bucket?bucket.getBucketStage():3;mowedDoorStage=this instanceof ScreenDoorZombie door?door.getDoorStage():3;mowedFootballStage=this instanceof FootballZombie football?football.getHelmetStage():3;takeDamage(Double.MAX_VALUE);deathCause=DeathCause.MOWER; }
    public final boolean isBurned() { return burned; }
    public void burn(double damage) { takeDamage(damage);burned = !isAlive(); }

    protected Zombie(int row, double x, double health, double speed, double biteDamage) {
        this.row = row;
        this.x = x;
        this.health = health;
        this.maxHealth = health;
        this.speed = speed;
        this.biteDamage = biteDamage;
    }

    public final int getRow() { return row; }
    public final double getX() { return x; }
    public final double getHealth() { return health; }
    public final double getMaxHealth() { return maxHealth; }
    public double getSpeed() { return speed; }
    private double graveRiseRemaining;
    public static final double GRAVE_RISE_SECONDS=1.5;
    final void startGraveRise(){graveRiseRemaining=GRAVE_RISE_SECONDS;}
    public final boolean isRisingFromGrave(){return graveRiseRemaining>0;}
    public final double getGraveRiseProgress(){return 1-graveRiseRemaining/GRAVE_RISE_SECONDS;}
    final boolean advanceGraveRise(double seconds){
        if(!isRisingFromGrave()){return false;}
        graveRiseRemaining=Math.max(0,graveRiseRemaining-seconds);
        return true;
    }
    public boolean isAirborne() { return isRisingFromGrave(); }
    public boolean isUnderground(){return false;}
    public boolean canBeHitByStraightShot(){return true;}
    public boolean isWalkingRight(){return hypnotized;}
    public boolean isFacingRight(){return isWalkingRight();}
    public boolean canBeMowed(){return !isUnderground();}
    protected final void setX(double value) { x = value; }
    /** 新角色初始化步态时可错开相位；只换姿态，不挪动实体坐标。 */
    protected final void setWalkingPhase(double phase){walkPhase=Math.max(0,phase)%1;}
    public final boolean isAlive() { return health > 0; }
    public final boolean isEating() { return eating; }
    public boolean isArmLost() { return health <= maxHealth * 0.5; }
    public final double getWalkPhase() { return walkPhase; }
    public final double getAnimationPhase() { return eating ? eatingTime / WalkMotion.EAT_SECONDS : walkPhase; }

    /** 半血只报告一次掉落，不会每帧重复创建一只手臂。 */
    public final boolean consumeArmDrop() {
        if (isAlive() && isArmLost() && !armDropShown) { armDropShown = true; return true; }
        return false;
    }
    public abstract String getName();
    protected String movementProfile(){return null;}
    protected boolean isReadyToBite(){return true;}

    void beginGarlicShift(int destination){
        garlicDestination=destination;
        garlicShift=GARLIC_SHIFT_SECONDS;
    }
    boolean advanceGarlicShift(double seconds,GameModel game){
        if(garlicShift<=0){return false;}
        double before=garlicShift;
        garlicShift=Math.max(0,garlicShift-advanceChill(seconds));
        if(before>GARLIC_SOUND_REMAINING){
            eatingTime+=Math.min(before-GARLIC_SOUND_REMAINING,before-garlicShift);
        }
        if(before>GARLIC_SOUND_REMAINING && garlicShift<=GARLIC_SOUND_REMAINING){
            stopEating();
            game.recordEvent(GameEvent.GARLIC_DISGUST);
        }
        double stepping=Math.min(before,GARLIC_STEP_SECONDS)-Math.min(garlicShift,GARLIC_STEP_SECONDS);
        // 换道时继续迈步，但不继续伤害原来的大蒜。
        if(stepping>0){walkWithoutBiting(stepping);}
        if(garlicShift==0){
            row=garlicDestination;
            game.invalidateZombieLanes();
        }
        return true;
    }
    public double getLaneDrawOffset(){
        if(garlicShift<=0){return 0;}
        double p=Math.max(0,1-garlicShift/GARLIC_STEP_SECONDS);
        return (garlicDestination-row)*GameConfig.CELL_HEIGHT*p*p*(3-2*p);
    }

    public void takeDamage(double damage) {
        if (damage < 0) { throw new IllegalArgumentException("伤害不能为负数"); }
        health = Math.max(0, health - damage);
    }

    void hitByBowlingNut(){takeDamage(1800);}

    public void update(double seconds, GameModel game) {
        seconds = advanceChill(seconds);
        advanceWalkingAndBiting(seconds,game);
    }
    /** 舞蹈类先判断队伍节拍，再复用相同的碰撞和啃食，避免减速计时扣两次。 */
    protected final void advanceWalkingAndBiting(double seconds,GameModel game){
        if(game.tryZombieCombat(this,seconds,false)){return;}
        if(hypnotized){
            stopEating();
            if(game.isSwimming(this) && !enteringWater){
                double phase=getSwimPhase();x+=WalkMotion.swimDistance(phase+17*seconds/WalkMotion.STRIDE)-WalkMotion.swimDistance(phase);swimTime+=seconds;
            }else{
                String motion=movementProfile();double next=walkPhase+17*seconds/WalkMotion.stride(motion);
                x+=WalkMotion.distance(next,motion)-WalkMotion.distance(walkPhase,motion);walkPhase=next;
            }
            if(x>GameConfig.LAWN_WIDTH+140){leftField=true;}
            return;
        }
        // 模型和画面共用动作相位；实际推进跟随原版地面曲线，换脚时减速、停顿。
        // speed表示整个步行周期的平均速度，而不是每帧都匀速拖动图片。
        String profile=movementProfile();
        boolean swimming = game.isSwimming(this) && !enteringWater;
        double nextPhase = walkPhase + getSpeed() * seconds / WalkMotion.stride(profile);
        // 水路推进与划水动作共用原骨骼的位移轨道，避免摆动和位移各跑各的。
        double swimPhase = swimming ? getSwimPhase() : 0;
        double plannedDistance = swimming ? WalkMotion.swimDistance(swimPhase+getSpeed()*seconds/WalkMotion.STRIDE)-WalkMotion.swimDistance(swimPhase)
                : WalkMotion.distance(nextPhase,profile) - WalkMotion.distance(walkPhase,profile);
        double nextX = x + (isWalkingRight()?plannedDistance:-plannedDistance);
        Plant target = game.findBlockingPlant(this, nextX);
        boolean wasEating = eating;
        eating = target != null;
        if (target == null) {
            x = nextX;
            if (swimming) { swimTime += seconds; }
            else { walkPhase = nextPhase; }
            eatingTime = 0;
            biteTimer = 0;
        } else {
            // 停在植物右边，每秒啃食一次。第一次接触会立即造成伤害。
            // 允许在僵尸经过的格子临时种植物；重叠时原地啃食，不能向右瞬移。
            double previousX = x;
            x = isWalkingRight()?Math.max(x,Math.min(nextX,target.getX()-getAttackReach())):Math.min(x, Math.max(nextX, target.getContactX() + getAttackReach()));
            if (!swimming && previousX != x) {
                walkPhase = WalkMotion.phaseAtDistance(WalkMotion.distance(walkPhase,profile) + Math.abs(previousX - x),profile);
            }
            eatingTime = wasEating ? eatingTime + seconds : 0;
            biteTimer -= seconds;
            if (biteTimer <= 0 && isReadyToBite() && !(target instanceof Squash && !target.isTransforming()) && !target.protectsFuse(game)) {
                if(target instanceof HypnoShroom shroom && shroom.eatenBy(this,game)){stopEating();return;}
                // 旧存档中的普通啃咬也采用新的力度，保留特殊僵尸各自的攻击数值。
                // “我是僵尸”的纸板按原版100伤害/秒啃食，普通战场仍用现有数值。
                target.takeDamage(game.getIZombieChallenge()!=null?100:getBiteDamage());
                // 最后一口用吞噬完成音效替代普通咬击，避免同一口叠两种声音。
                game.recordEvent(!target.isAlive()?GameEvent.PLANT_EATEN:target instanceof WallNut || target instanceof TallNut || target instanceof Pumpkin?GameEvent.BITE_SOFT:GameEvent.BITE);
                biteTimer = 1.0;
                if(target instanceof Garlic && !target.isTransforming()){game.redirectAfterGarlic(this);}
            }
        }
    }
}

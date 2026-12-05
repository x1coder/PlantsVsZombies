package pvz.model;

/** 临时显示对象不参与碰撞或占格，暂停时也不计时。 */
public final class VisualEffect implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public enum Kind { LADDER_DROP, ARM_DROP, CONE_DROP, ZOMBIE_DEATH, PLANT_DEATH, EXPLOSION, CHARRED, MINE_DEATH, MOWED, MOWER_PUFF, BUCKET_DROP, DOOR_DROP, ICE_HIT, SWALLOWED, FOOTBALL_HELMET, ZAMBONI_DEATH, CRUSHED_PLANT, MELON_HIT, COB_EXPLOSION, BLAST_MARK, JACK_EXPLOSION, BLASTED_PLANT,NUT_DROP,FUME_CLOUD,GLOOM_CLOUD,GRAVE_DUST,GRAVE_CRUMBLE,ICE_BURST,SQUASH_DUST,VANISHED,ICE_RELEASE,POGO_DROP,KELP_SPLASH,PLANTING_DIRT,PLANTING_WATER }
    private int plantingVariant;
    public int getPlantingVariant(){return plantingVariant;}
    static VisualEffect planting(Plant plant,GameModel game){
        int row=plant.getRow(),col=plant.getCol();PlantType type=plant.getType();
        boolean water=game.isWaterRow(row);int offset=type==PlantType.LILY_PAD?15:type==PlantType.FLOWER_POT?30:0;
        double x=game.isRoof()?plant.getX():PlantPlacement.projectX(game.isPool(),col,41);
        double y=game.isRoof()?(row+.5)*GameConfig.CELL_HEIGHT+PlantPlacement.roofTileTop(row,col)+74+offset
                -(PlantPlacement.roofGroundY(row,PlantPlacement.roofX(x))-40):PlantPlacement.projectRowY(game.isPool(),row,74+offset);
        VisualEffect effect=new VisualEffect(water?Kind.PLANTING_WATER:Kind.PLANTING_DIRT,x,row,type).atY(y);
        effect.plantingVariant=Math.floorMod((int)Math.round(game.getElapsed()*100)+row*13+col*7+type.ordinal(),4);
        return effect;
    }
    private double ladderAltitude;
    public double getLadderFallOffset(){return Math.max(0,ladderAltitude-220*age*age);}
    public static VisualEffect ladderDrop(LadderZombie z){VisualEffect e=new VisualEffect(Kind.LADDER_DROP,z.getX(),z.getRow(),null);e.captureMonster(z);e.monsterDamage=Math.min(2,z.getLadderStage());return e;}
    private String monsterKind,monsterAction;
    private double actorSize;
    public double getActorSize(){
        // 上版存档中的普通身体残影也撤去多余放大，避免恢复游戏后死亡/掉臂突然变大。
        if(actorSize==1.20 && monsterKind==null && advancedKind==null && !pole){return 1;}
        return actorSize>0?actorSize:1;
    }
    private boolean hypnotized;
    public boolean wasHypnotized(){return hypnotized;}
    public VisualEffect withActor(Zombie zombie){actorSize=ActorGeometry.zombieSize(zombie);hypnotized=zombie.isHypnotized();signGargantuar=zombie instanceof SignGargantuarZombie || zombie instanceof RedEyeSignGargantuarZombie;return this;}
    public static VisualEffect nutDrop(WallNutZombie zombie) {
        PlantType shell = zombie instanceof TallNutZombie?PlantType.TALL_NUT:PlantType.WALL_NUT;
        VisualEffect effect=new VisualEffect(Kind.NUT_DROP,zombie.getX(),zombie.getRow(),shell).withActor(zombie);
        effect.eating=zombie.isEating();
        effect.posePhase=zombie.getAnimationPhase();
        return effect;
    }
    private boolean facingRight;
    private double monsterAltitude;
    public boolean wasFacingRight(){return facingRight;}
    public double getMonsterAltitude(){return monsterAltitude;}
    private double monsterHeadX,monsterHeadY;
    public ActorGeometry.Offset getMonsterHead(){return new ActorGeometry.Offset(monsterHeadX,monsterHeadY);}
    private boolean impCarried,redGargantuar;
    private boolean signGargantuar;
    public boolean isSignGargantuar(){return signGargantuar;}
    private boolean tirePopped,tireFlipped;
    public boolean wasTirePopped(){return tirePopped;}
    public boolean wasTireFlipped(){return tireFlipped;}
    public double getVehicleExplosionAge(){return age-(tirePopped?VehicleGeometry.TIRE_DELAY:0);}
    public static VisualEffect vehicleTireDeath(Zombie z){VisualEffect effect=new VisualEffect(Kind.ZAMBONI_DEATH,z.getX(),z.getRow(),null).withActor(z);effect.monsterKind=VehicleGeometry.type(z);effect.tirePopped=true;effect.tireFlipped=z.isTireFlipped();effect.duration=VehicleGeometry.TIRE_DELAY+1;return effect;}
    public boolean isRedGargantuar(){return redGargantuar;}
    private int monsterDamage;
    public String getMonsterKind(){return monsterKind;}
    public String getMonsterAction(){return monsterAction;}
    public boolean wasImpCarried(){return impCarried;}
    public int getMonsterDamage(){return monsterDamage;}
    private boolean redPaper,customY;
    private double worldY;
    public boolean isRedPaper(){return redPaper;}
    public VisualEffect atY(double y){customY=true;worldY=y;return this;}
    public double getWorldY(){return customY?worldY:(row+.5)*GameConfig.CELL_HEIGHT;}
    private boolean blackFootball;
    public boolean isBlackFootball(){return blackFootball;}
    public VisualEffect withBlackFootball(boolean value){blackFootball=value;return this;}
    private final Kind kind;
    private final double x;
    private final int row;
    private final PlantType plantType;
    private double duration;
    private double age;
    private boolean eating;
    private boolean armLost;
    private double poseTime;
    private boolean flag;
    private double posePhase;
    private boolean pole;
    private boolean carriedPole;
    private double jumpProgress = -1;
    private int mowedConeStage=3;
    private int mowedBucketStage=3;
    private boolean bucket;
    private boolean door;
    private String advancedKind;
    private int advancedState;
    private boolean chilledTarget;
    public boolean isChilledTarget(){return chilledTarget;}
    public static VisualEffect iceHit(Zombie zombie){
        VisualEffect effect=new VisualEffect(Kind.ICE_HIT,zombie.getX()-Zombie.RADIUS,zombie.getRow(),null);
        effect.chilledTarget=zombie.isChilled();return effect;
    }
    private int mowedFootballStage;
    public int getMowedFootballStage(){return "football".equals(advancedKind)?mowedFootballStage:3;}
    public String getAdvancedKind(){return advancedKind;}
    public int getAdvancedState(){return advancedState;}
    private int mowedDoorStage;
    public int getMowedDoorStage(){return door?mowedDoorStage:3;}
    // 旧存档没有新增字段时int会默认0；用boolean标记避免给旧普通尸体画上铁桶。
    public int getMowedBucketStage(){return bucket?mowedBucketStage:3;}
    public int getMowedConeStage() { return mowedConeStage; }

    public VisualEffect(Kind kind, double x, int row, PlantType plantType) {
        this.kind = kind;
        this.x = x;
        this.row = row;
        this.plantType = plantType;
        duration = kind==Kind.GRAVE_DUST?1.5:kind==Kind.GRAVE_CRUMBLE?.45:kind==Kind.FUME_CLOUD?1:kind==Kind.GLOOM_CLOUD?.36:kind==Kind.JACK_EXPLOSION?.85:kind==Kind.BLASTED_PLANT?.45:kind==Kind.BLAST_MARK?1:kind==Kind.COB_EXPLOSION?.6:kind==Kind.ZAMBONI_DEATH?1.0:kind==Kind.CRUSHED_PLANT?5:kind==Kind.MELON_HIT?.55:kind==Kind.SWALLOWED ? .2 : kind==Kind.ICE_HIT ? .26 : kind == Kind.MOWED ? 2.8 : kind == Kind.MOWER_PUFF ? 1.8 : kind == Kind.MINE_DEATH ? .15
                : kind == Kind.EXPLOSION ? (plantType == PlantType.POTATO_MINE ? 2 : plantType == PlantType.DOOM_SHROOM ? 1.35 : .75) : kind == Kind.CHARRED ? 43.0 / 15 + .2
                : kind == Kind.ZOMBIE_DEATH ? 2.0 : kind == Kind.PLANT_DEATH ? 0.58
                : kind == Kind.ARM_DROP ? 1.45 : 1.65;
        if(kind==Kind.ICE_BURST){duration=.4;}
        if(kind==Kind.KELP_SPLASH){duration=14.0/18;}
        if(kind==Kind.PLANTING_DIRT){duration=.3;}
        if(kind==Kind.PLANTING_WATER){duration=.4;}
        if(kind==Kind.ICE_RELEASE){duration=.5;}
        if(kind==Kind.POGO_DROP){duration=1;}
        if(kind==Kind.EXPLOSION && plantType==PlantType.JALAPENO){duration=1.65;}
        if(kind==Kind.VANISHED){duration=.02;}
    }
    public Kind getKind() { return kind; }
    public double getX() { return x; }
    public int getRow() { return row; }
    public PlantType getPlantType() { return plantType; }
    public double getAge() { return age; }
    public double getDuration() { return duration; }
    public boolean isZombieDeath() { return kind==Kind.VANISHED || kind==Kind.JACK_EXPLOSION || kind==Kind.ZAMBONI_DEATH || kind==Kind.SWALLOWED || kind==Kind.ZOMBIE_DEATH || kind==Kind.CHARRED || kind==Kind.MINE_DEATH || kind==Kind.MOWED || kind==Kind.MOWER_PUFF; }
    /** 无尸体也保留一个逻辑帧的位置，让奖励仍落在最后结束的敌人处。 */
    public static VisualEffect vanished(Zombie zombie){return new VisualEffect(Kind.VANISHED,zombie.getX(),zombie.getRow(),null);}
    static VisualEffect pogoDrop(PogoZombie zombie){
        var effect=new VisualEffect(Kind.POGO_DROP,zombie.getX(),zombie.getRow(),null);
        effect.monsterAltitude=zombie.getAltitude();
        effect.monsterDamage=zombie.isArmLost()?2:0;
        return effect;
    }
    public boolean wasEating() { return eating; }
    public boolean wasArmLost() { return armLost; }
    public double getPoseTime() { return poseTime; }
    public boolean wasFlag() { return flag; }
    public double getPosePhase() { return posePhase; }
    public boolean wasPoleVaulter() { return pole; }
    public boolean carriedPole() { return carriedPole; }
    public double getJumpProgress() { return jumpProgress; }

    /** 保存死亡瞬间的姿态数据，让界面能从最后一帧平滑过渡，不把图片放入模型。 */
    public static VisualEffect zombieDeath(Zombie zombie, double time) {
        Kind kind = zombie.getDeathCause()==Zombie.DeathCause.MINE ? Kind.MINE_DEATH
                : zombie.getDeathCause()==Zombie.DeathCause.MOWER ? zombie instanceof PoleVaultingZombie pole && pole.isJumping() ? Kind.MOWER_PUFF : Kind.MOWED : Kind.ZOMBIE_DEATH;
        VisualEffect effect = new VisualEffect(kind, zombie.getX(), zombie.getRow(), null).withActor(zombie);
        effect.blackFootball=zombie instanceof BlackFootballZombie;effect.ladderAltitude=zombie.getLadderAltitude();
        effect.redPaper=zombie instanceof RedEyeNewspaperZombie;
        effect.eating = zombie.isEating();
        effect.armLost = zombie.getDeathCause()==Zombie.DeathCause.MOWER ? zombie.hasLostArm() : zombie.isArmLost();
        effect.poseTime = time;
        effect.flag = zombie instanceof FlagZombie;
        effect.posePhase = zombie.getAnimationPhase();
        effect.captureMonster(zombie);
        effect.mowedConeStage=zombie.getMowedConeStage();
        effect.mowedBucketStage=zombie.getMowedBucketStage();
        effect.bucket=zombie instanceof BucketheadZombie;
        effect.door=zombie instanceof ScreenDoorZombie;effect.mowedDoorStage=zombie.getMowedDoorStage();
        if(zombie instanceof FootballZombie football){effect.advancedKind="football";effect.advancedState=football.getHelmetStage()<3?football.getHelmetStage():effect.armLost?4:3;effect.mowedFootballStage=zombie.getMowedFootballStage();}
        if(zombie instanceof NewspaperZombie paper){effect.advancedKind="paper";effect.advancedState=paper.getPaperStage()<3?paper.getPaperStage():effect.armLost?4:3;}
        if (zombie instanceof PoleVaultingZombie vaulter) {
            effect.pole = true;effect.carriedPole = vaulter.hasPole();
            effect.jumpProgress = vaulter.isJumping() ? vaulter.getJumpProgress() : -1;
        }
        return effect;
    }
    private void captureMonster(Zombie zombie){
        if(zombie instanceof SnorkelZombie){monsterKind="snorkel";return;}
        actorSize=ActorGeometry.zombieSize(zombie);
        if(zombie instanceof CatapultZombie car){monsterKind="catapult";monsterDamage=car.getDamageStage();monsterAction=car.getPoseAction();posePhase=car.getPosePhase();duration=kind==Kind.CHARRED?2.5:1.2;return;}
        if(zombie instanceof DolphinRiderZombie dolphin){monsterKind="dolphin";monsterAction=dolphin.getPoseAction();monsterDamage=dolphin.isArmLost()?1:0;posePhase=dolphin.getPosePhase();monsterAltitude=ActorGeometry.dolphinSurfaceShift(dolphin);if(kind==Kind.ZOMBIE_DEATH){duration=2.2;}return;}
        if(zombie instanceof BungeeZombie bungee){monsterKind="bungee";monsterAction=bungee.getPoseAction();posePhase=bungee.getPosePhase();monsterAltitude=bungee.getAltitude();return;}
        if(zombie instanceof PogoZombie pogo){
            monsterKind="pogo";monsterAction=pogo.hasPogo()?"pogo":pogo.isEating()?"eat":"walk";
            posePhase=pogo.hasPogo()?pogo.getSpringPose():pogo.getAnimationPhase();
            monsterAltitude=pogo.getAltitude();return;
        }
        ladderAltitude=zombie.getLadderAltitude();
        if(zombie instanceof LadderZombie ladder){var head=ActorGeometry.unscaledHead(zombie);monsterHeadX=head.x();monsterHeadY=head.y();monsterKind="ladder";monsterDamage=ladder.getLadderStage();monsterAction=ladder.getPoseAction();posePhase=ladder.getPosePhase();return;}
        if(zombie instanceof BalloonZombie || zombie instanceof DiggerZombie){
            ActorGeometry.Offset head=ActorGeometry.unscaledHead(zombie);monsterHeadX=head.x();monsterHeadY=head.y();
            monsterKind=zombie instanceof BalloonZombie?"balloon":"digger";
            facingRight=zombie.isFacingRight();monsterAction=zombie instanceof BalloonZombie b?b.getPoseAction():((DiggerZombie)zombie).getPoseAction();
            monsterDamage=zombie instanceof DiggerZombie d?d.getHelmetStage():0;
            monsterAltitude=zombie instanceof BalloonZombie b?b.getAltitude():0;
            posePhase=zombie instanceof BalloonZombie b?b.getPosePhase():((DiggerZombie)zombie).getPosePhase();return;
        }
        if(zombie instanceof BobsledZombie sled){ActorGeometry.Offset head=ActorGeometry.unscaledHead(zombie);monsterHeadX=head.x();monsterHeadY=head.y();monsterKind=sled.isSledDestroyed()?"sled-team":"bobsled";monsterAction=sled.isSledDestroyed()?sled.wasDestroyedSeated()?"ride":"push":sled.isEating()?"eat":"walk";posePhase=zombie.getAnimationPhase();return;}
        if(zombie instanceof DancingZombie || zombie instanceof BackupDancerZombie){ActorGeometry.Offset head=ActorGeometry.unscaledHead(zombie);monsterHeadX=head.x();monsterHeadY=head.y();}
        if(zombie instanceof DancingZombie dancer){monsterKind="dancer";monsterAction=dancer.isEating()?"eat":switch(dancer.getDanceState()){case ENTERING->"moonwalk";case POINTING,HOLDING->"point";case DANCING->dancer.isRaisingArms()?"armraise":"walk";};posePhase=dancer.isEating()?dancer.getAnimationPhase():dancer.getDanceState()==DancingZombie.State.ENTERING?dancer.getActionAge()/(27.0/24):dancer.getPoseProgress();return;}
        if(zombie instanceof BackupDancerZombie dancer){monsterKind="backup";monsterAction=dancer.isEating()?"eat":dancer.isRaisingArms()?"armraise":"walk";posePhase=dancer.isRaisingArms()?((dancer.getDanceClock()%DancingZombie.CYCLE_SECONDS-2.4)/.6)%1:dancer.getAnimationPhase();return;}
        if(zombie instanceof GargantuarZombie garg){monsterKind="garg";redGargantuar=garg instanceof RedEyeGargantuarZombie;impCarried=garg.carriesImp();monsterDamage=garg.getDamageStage();monsterAction=garg.getGargantuarState()==GargantuarZombie.State.SMASHING?"smash":garg.getGargantuarState()==GargantuarZombie.State.THROWING?"throw":"walk";posePhase=monsterAction.equals("walk")?garg.getAnimationPhase():garg.getActionProgress();if(kind==Kind.ZOMBIE_DEATH){duration=2.6;}}
        else if(zombie instanceof JackInTheBoxZombie jack){monsterKind=jack.hasBox()?"jack":"jack-empty";monsterAction=jack.isOpening()?"pop":jack.isEating()?"eat":"walk";posePhase=jack.isOpening()?jack.getOpeningProgress():jack.getAnimationPhase();}
        else if(zombie instanceof ImpZombie imp){monsterKind="imp";monsterAction=imp.isAirborne()?"thrown":imp.isLanding()?"land":imp.isEating()?"eat":"walk";posePhase=imp.isAirborne()?imp.getFlightProgress():imp.isLanding()?imp.getLandProgress():imp.getAnimationPhase();}
    }
    public static VisualEffect charred(Zombie zombie){VisualEffect effect=new VisualEffect(Kind.CHARRED,zombie.getX(),zombie.getRow(),null).withActor(zombie);effect.captureMonster(zombie);return effect;}

    public static VisualEffect plantDeath(Plant plant, double time) {
        VisualEffect effect = new VisualEffect(Kind.PLANT_DEATH, plant.getX(), plant.getRow(), plant.isTransforming()?PlantType.IMITATER:plant.getType());
        effect.poseTime = time;
        return effect;
    }

    public static VisualEffect armDrop(Zombie zombie, double time) {
        VisualEffect effect = new VisualEffect(Kind.ARM_DROP, zombie.getX(), zombie.getRow(), null).withActor(zombie);
        effect.blackFootball=zombie instanceof BlackFootballZombie;effect.ladderAltitude=zombie.getLadderAltitude();
        effect.advancedKind=zombie instanceof FootballZombie?"football":zombie instanceof NewspaperZombie?"paper":null;
        effect.flag = zombie instanceof FlagZombie;
        effect.eating = zombie.isEating();
        effect.poseTime = time;
        effect.posePhase = zombie.getAnimationPhase();
        if(zombie instanceof PogoZombie){
            effect.captureMonster(zombie);
            effect.chilledTarget=zombie.isChilled();
            effect.duration=.65;
        }
        if(zombie instanceof DancingZombie || zombie instanceof BackupDancerZombie || zombie instanceof BobsledZombie || zombie instanceof BalloonZombie || zombie instanceof DiggerZombie || zombie instanceof LadderZombie || zombie instanceof DolphinRiderZombie){effect.captureMonster(zombie);}
        return effect;
    }

    public static VisualEffect coneDrop(Zombie zombie, double time) {
        VisualEffect effect = new VisualEffect(Kind.CONE_DROP, zombie.getX(), zombie.getRow(), null).withActor(zombie);
        effect.eating = zombie.isEating();
        effect.poseTime = time;
        effect.posePhase = zombie.getAnimationPhase();
        return effect;
    }
    public double getProgress() { return Math.min(1, age / duration); }
    public static VisualEffect bucketDrop(Zombie zombie,double time){
        VisualEffect effect=new VisualEffect(Kind.BUCKET_DROP,zombie.getX(),zombie.getRow(),null).withActor(zombie);
        effect.eating=zombie.isEating();effect.posePhase=zombie.getAnimationPhase();effect.poseTime=time;return effect;
    }
    public static VisualEffect doorDrop(Zombie zombie,double time){
        VisualEffect effect=new VisualEffect(Kind.DOOR_DROP,zombie.getX(),zombie.getRow(),null).withActor(zombie);
        effect.eating=zombie.isEating();effect.posePhase=zombie.getAnimationPhase();effect.poseTime=time;return effect;
    }
    public boolean isFinished() { return age >= duration; }
    public void update(double seconds) { age += seconds; }
}

package pvz.model;

/** 白天需要咖啡豆。每次吸走一个可拆金属部件，保留僵尸本体血量。 */
public final class MagnetShroom extends Plant {
    private static final long serialVersionUID=1L;
    public enum Metal { BUCKET, HELMET, LADDER, BOX, POGO }
    private Metal metal;
    private double pullAge,sourceX;
    private int sourceRow;

    MagnetShroom(int row,int col){super(row,col,300);}
    @Override public String getName(){return getType().getName();}
    @Override public PlantType getType(){return PlantType.MAGNET_SHROOM;}
    public Metal getMetal(){return metal;}
    public double getPullAge(){return pullAge;}
    public int getSourceRow(){return sourceRow;}
    public double getSourceX(){return sourceX;}

    @Override public void update(double seconds,GameModel game){
        if(shouldSleep(game)){return;}
        if(metal!=null){
            pullAge+=seconds;
            if(pullAge<15){return;}
            metal=null;
        }
        Zombie target=null;
        double best=Double.POSITIVE_INFINITY;
        for(Zombie zombie:game.getZombies()){
            int rows=Math.abs(zombie.getRow()-getRow());
            if(rows>2 || !zombie.isAlive() || zombie.isAirborne() && !(zombie instanceof PogoZombie)
                    || zombie.getX()>GameConfig.LAWN_WIDTH || carriedMetal(zombie)==null){continue;}
            double distance=Math.hypot((zombie.getX()-getX())*80/GameConfig.CELL_WIDTH,rows*85);
            if(distance>(zombie.isEating()?320:270) || distance+rows*80>=best){continue;}
            target=zombie;best=distance+rows*80;
        }
        if(target!=null){
            metal=carriedMetal(target);sourceX=target.getX();sourceRow=target.getRow();pullAge=0;
            if(target instanceof BucketheadZombie bucket){bucket.stripBucket();}
            else if(target instanceof FootballZombie football){football.stripHelmet();}
            else if(target instanceof LadderZombie ladder){ladder.stripLadder();}
            else if(target instanceof JackInTheBoxZombie jack){jack.stripBox();}
            else if(target instanceof PogoZombie pogo){pogo.losePogo();}
        }else{
            // 没有可吸的僵尸时，也可回收附近已经架好的梯子。
            PlacedLadder ladder=game.findMetalLadder(getRow(),getX());
            if(ladder==null){return;}
            metal=Metal.LADDER;sourceX=ladder.getX();sourceRow=ladder.getRow();pullAge=0;
            game.removeLadderAt(ladder.getRow(),ladder.getCol());
        }
        game.recordEvent(GameEvent.MAGNET_PULL);
    }

    private static Metal carriedMetal(Zombie zombie){
        if(zombie instanceof BucketheadZombie bucket && bucket.getArmor()>0){return Metal.BUCKET;}
        if(zombie instanceof FootballZombie football && football.getArmor()>0){return Metal.HELMET;}
        if(zombie instanceof LadderZombie ladder && ladder.hasLadder()){return Metal.LADDER;}
        if(zombie instanceof JackInTheBoxZombie jack && jack.hasBox() && !jack.isOpening()){return Metal.BOX;}
        if(zombie instanceof PogoZombie pogo && pogo.hasPogo()){return Metal.POGO;}
        return null;
    }
}

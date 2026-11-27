package pvz.model;

/** 同一轮前头单发、后头双发；两头分别检查目标，身体持续沿自己的摆动时间播放。 */
public final class SplitPea extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=125;
    public static final double COOLDOWN=7.5,HEALTH=300,INTERVAL=1.5,GAP=.25;
    private double timer,cycle=-1,frontAge=-1,rearAge=-1;
    private boolean rearFirst,frontPending,rearSecond;
    private int rearShots;
    public SplitPea(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.SPLIT_PEA;}
    @Override public String getName(){return "裂荚射手";}
    public double getFrontAge(){return frontAge;}public double getRearAge(){return rearAge;}public boolean isRearBurst(){return rearShots==2;}
    private boolean target(GameModel game,boolean rear){for(Zombie z:game.zombiesInRow(getRow())){
        if(z.isEnemy() && !z.isAirborne() && z.canBeHitByStraightShot() && (rear?z.getX()<getX()-8:z.getX()>=getX()-8)){return true;}
    }return false;}
    @Override public void update(double seconds,GameModel game){
        timer=Math.max(0,timer-seconds);advancePose(seconds);
        if(cycle>=0){double previous=cycle;cycle+=seconds;
            if(previous<GAP && cycle>=GAP){
                if(rearFirst){game.addProjectile(Projectile.fromSplit(this,true));}
                frontPending=target(game,false);if(frontPending){frontAge=0;}
                rearSecond=target(game,true);if(rearSecond){if(!rearFirst){rearAge=0;}rearShots=rearFirst?2:1;}
            }
            if(previous<2*GAP && cycle>=2*GAP){
                if(frontPending){game.addProjectile(Projectile.fromSplit(this,false));}
                if(rearSecond){game.addProjectile(Projectile.fromSplit(this,true));}
            }
            if(cycle>=SurvivalPlantGeometry.seconds("split-rear-burst",1.2)){cycle=-1;}
        }
        if(cycle<0 && timer<=0 && (target(game,false) || target(game,true))){cycle=0;timer=INTERVAL;rearFirst=target(game,true);rearSecond=false;frontPending=false;rearShots=rearFirst?1:0;if(rearFirst){rearAge=0;}}
    }
    private void advancePose(double seconds){if(frontAge>=0){frontAge+=seconds;if(frontAge>=SurvivalPlantGeometry.seconds("split-front-shooting",1)){frontAge=-1;}}
        if(rearAge>=0){rearAge+=seconds;if(rearAge>=SurvivalPlantGeometry.seconds(isRearBurst()?"split-rear-burst":"split-rear-shooting",1.2)){rearAge=-1;}}
    }
    @Override public void updateAmbient(double seconds,GameModel game){advancePose(seconds);}
}

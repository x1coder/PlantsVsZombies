package pvz.model;

/** 同路气球出现时伸高；尖刺沿直线飞行，不会像猫尾草一样追踪。 */
public final class Cactus extends Plant {
    private static final long serialVersionUID=1L;
    public static final int DAMAGE=40;
    private double cooldown,extension,actionAge=-1;
    private boolean highWanted;
    private boolean pending,pendingHigh;
    public boolean isRising(){return highWanted;}
    public Cactus(int row,int col){super(row,col,300);}
    @Override public String getName(){return "仙人掌";}
    @Override public PlantType getType(){return PlantType.CACTUS;}
    public double getExtension(){return extension;}
    public double getActionAge(){return actionAge;}
    @Override public void update(double seconds,GameModel game){
        boolean balloon=false,ground=false;
        for(Zombie zombie:game.zombiesInRow(getRow())){
            if(!zombie.isAlive() || zombie.getX()<getX() || zombie.getX()>GameConfig.LAWN_WIDTH+50){continue;}
            if(zombie instanceof BalloonZombie flying && flying.hasBalloon()){balloon=true;}
            else if(!zombie.isAirborne() && zombie.canBeHitByStraightShot()){ground=true;}
        }
        highWanted=balloon;
        extension=Math.max(0,Math.min(1,extension+(balloon?seconds*2:-seconds*2)));
        cooldown=Math.max(0,cooldown-seconds);
        updateAmbient(seconds,game);
        if(pending && actionAge>=.16){pending=false;game.addProjectile(Projectile.fromCactus(this,pendingHigh));game.recordEvent(GameEvent.SHOOT);}
        if(cooldown==0 && (balloon?extension==1:extension==0 && ground)){
            pending=true;pendingHigh=balloon;cooldown=1.5;actionAge=0;
        }
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0 && (actionAge+=seconds)>.4){actionAge=-1;}}
}

package pvz.model;

/** 大喷菇与忧郁菇共用蓄力和分段命中的计时，子类决定范围。 */
public abstract class FumePlant extends Plant {
    private static final long serialVersionUID=1L;
    public static final int DAMAGE_PER_PULSE=35, GLOOM_PULSES=4;
    public static final double FORWARD_CLOUD_START=.35, FORWARD_SHOT_DURATION=29.0/35;
    private final double interval, duration;
    private final boolean radial;
    private double cooldown, actionAge=-1;
    private int pulses, clouds;

    protected FumePlant(int row,int col,boolean radial) {
        super(row,col,300);
        this.radial=radial;
        interval=radial?2:1.5;
        duration=radial?2:FORWARD_SHOT_DURATION;
    }
    public final double getActionAge(){return actionAge;}
    public final double getActionDuration(){return duration;}
    public final boolean isRadial(){return radial;}

    private boolean reaches(Zombie zombie) {
        if(!zombie.isAlive() || zombie.isAirborne() || !zombie.canBeHitByStraightShot()){return false;}
        double dx=zombie.getX()-getX(),radius=zombie.getProjectileRadius();
        return radial
                ?Math.abs(zombie.getRow()-getRow())<=1 && Math.abs(dx)<GameConfig.CELL_WIDTH*1.5+radius
                :zombie.getRow()==getRow() && dx+radius>0 && dx-radius<GameConfig.CELL_WIDTH*4;
    }

    @Override public final void update(double seconds,GameModel game) {
        if(shouldSleep(game)){actionAge=-1;return;}
        cooldown=Math.max(0,cooldown-seconds);
        if(actionAge>=0){
            actionAge+=seconds;
            // 初代先冒出烟团，随后才结算这一段伤害；忧郁菇四段相隔0.28秒。
            while(clouds<(radial?GLOOM_PULSES:1) && actionAge>=(radial?.64+clouds*.28:FORWARD_CLOUD_START)){
                game.addFumeCloud(this);
                clouds++;
            }
            while(pulses<(radial?GLOOM_PULSES:1) && actionAge>=(radial?.74+pulses*.28:.50)){
                boolean hit=false;
                for(Zombie zombie:radial?game.getZombies():game.zombiesInRow(getRow())){
                    if(reaches(zombie)){
                        zombie.hitByFumes(DAMAGE_PER_PULSE);
                        hit=true;
                    }
                }
                if(!radial){game.recordEvent(GameEvent.FUME_SHOOT);}
                else if(hit){game.recordEvent(GameEvent.GLOOM_HIT);}
                pulses++;
            }
            if(actionAge>=duration){actionAge=-1;}
        }
        if(actionAge<0 && cooldown<=0){
            for(Zombie zombie:radial?game.getZombies():game.zombiesInRow(getRow())){
                if(reaches(zombie)){actionAge=0;cooldown=interval;pulses=0;clouds=0;break;}
            }
        }
    }
    @Override public final void updateAmbient(double seconds,GameModel game){
        if(actionAge>=0 && (actionAge+=seconds)>=duration){actionAge=-1;}
    }
}

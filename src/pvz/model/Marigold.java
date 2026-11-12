package pvz.model;
/** 本项目的金盏花不产金币：只收集已经存在的阳光，不增加每份阳光的价值。 */
public final class Marigold extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=50;
    public static final double COOLDOWN=30,HEALTH=300;
    private double timer=.4,glow;
    public Marigold(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.MARIGOLD;}
    @Override public String getName(){return "金盏花";}
    public double getGlow(){return Math.max(0,glow/.3);}
    @Override public void update(double seconds,GameModel game){glow=Math.max(0,glow-seconds);timer-=seconds;if(timer<=0){timer+=.4;if(game.collectSunAutomatically(this)){glow=.3;}}}
    @Override public void updateAmbient(double seconds,GameModel game){glow=Math.max(0,glow-seconds);}
}

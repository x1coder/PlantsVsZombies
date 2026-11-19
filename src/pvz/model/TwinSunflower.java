package pvz.model;

/** 紫卡升级，两个花盘各掉一份阳光。 */
public final class TwinSunflower extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=150, HEALTH=300;
    public static final double COOLDOWN=50;
    public static final double PRODUCTION_INTERVAL=Sunflower.PRODUCE_INTERVAL;
    private double timer=6;
    private double afterglow;

    public TwinSunflower(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "双子向日葵";}
    @Override public PlantType getType(){return PlantType.TWIN_SUNFLOWER;}

    public double getGlow(){
        double p=Math.max(afterglow/Sunflower.GLOW_FADE,
                timer<Sunflower.GLOW_LEAD?1-timer/Sunflower.GLOW_LEAD:0);
        p=Math.max(0,Math.min(1,p));
        return .78*p*p*(3-2*p);
    }

    @Override public void updateAmbient(double seconds,GameModel game){
        // 胜利后仍退光，不再产出新阳光，也不会一直停在最亮一帧。
        if(timer<Sunflower.GLOW_LEAD){
            afterglow=Math.max(afterglow,Sunflower.GLOW_FADE*(1-timer/Sunflower.GLOW_LEAD));
            timer=PRODUCTION_INTERVAL;
        }
        afterglow=Math.max(0,afterglow-seconds);
    }

    @Override public void update(double seconds,GameModel game){
        afterglow=Math.max(0,afterglow-seconds);
        timer-=seconds;
        if(timer<=0){
            game.addPlantSun(this,-26);
            game.addPlantSun(this,36);
            afterglow=Sunflower.GLOW_FADE;
            timer+=PRODUCTION_INTERVAL;
        }
    }
}

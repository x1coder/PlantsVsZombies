package pvz.model;
/** 阳光菇：夜间先产15小阳光，约120秒后长大产25；白天睡眠，不推进生产/成长。 */
public final class SunShroom extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=25;
    public static final double COOLDOWN=7.5,HEALTH=300,MATURE_SECONDS=120,GROW_SECONDS=1,INTERVAL=24;
    private double age,produceTimer=6;
    public SunShroom(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.SUN_SHROOM;}
    @Override public String getName(){return "阳光菇";}
    public boolean isGrowing(){return age>=MATURE_SECONDS && age<MATURE_SECONDS+GROW_SECONDS;}
    public boolean isMature(){return age>=MATURE_SECONDS+GROW_SECONDS;}
    public double getGrowthProgress(){return Math.max(0,Math.min(.999999,(age-MATURE_SECONDS)/GROW_SECONDS));}
    public double getAge(){return age;}
    @Override public void update(double seconds,GameModel game){
        // 夜间规则来自关卡，睡眠时两只时钟都停住，不能白天提前养大。
        if(shouldSleep(game)){return;}
        boolean growing=isGrowing();double previous=age;age+=seconds;
        if(previous<MATURE_SECONDS && age>=MATURE_SECONDS){game.recordEvent(GameEvent.SHROOM_GROW);}
        // 原生长大动作只播放一遍，动作期间不同时弹出阳光。
        if(growing || isGrowing()){return;}
        produceTimer-=seconds;if(produceTimer<=0){game.addShroomSun(this,isMature()?25:15);produceTimer+=INTERVAL;}
    }
    @Override public void updateAmbient(double seconds,GameModel game){shouldSleep(game);}
}

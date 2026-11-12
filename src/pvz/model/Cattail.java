package pvz.model;

/** 猫尾草是莲叶的紫卡升级：尾刺跨行追踪，优先扎破气球。 */
public final class Cattail extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=225;
    public static final double COOLDOWN=50, HEALTH=300, CYCLE=1.425, RELEASE=.31;
    private double cycle, actionAge=-1;
    private boolean secondPending, released;
    public Cattail(int row,int col){super(row,col,HEALTH);}
    @Override public String getName(){return "猫尾草";}
    @Override public PlantType getType(){return PlantType.CATTAIL;}
    public double getActionAge(){return actionAge;}
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0 && (actionAge+=seconds)>=.5){actionAge=-1;}}
    @Override public void update(double seconds,GameModel game){
        if(actionAge>=0){
            actionAge+=seconds;
            if(!released && actionAge>=RELEASE){released=true;Zombie target=game.findSpikeTarget(getX(),(getRow()+.5)*GameConfig.CELL_HEIGHT);if(target!=null){game.fireSpike(this,target);}}
            if(actionAge>=.5){actionAge=-1;}
        }
        cycle-=seconds;
        if(secondPending && cycle<=.5){secondPending=false;begin(game);}
        if(cycle<=0 && game.findSpikeTarget(getX(),(getRow()+.5)*GameConfig.CELL_HEIGHT)!=null){cycle=CYCLE;secondPending=true;begin(game);}
    }
    private void begin(GameModel game){if(game.findSpikeTarget(getX(),(getRow()+.5)*GameConfig.CELL_HEIGHT)!=null){actionAge=0;released=false;}}
}

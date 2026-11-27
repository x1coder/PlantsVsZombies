package pvz.model;

/** 胆小菇：长射程孢子；三排内120原像素警戒圈有敌人时缩下，安全后再站起。 */
public final class ScaredyShroom extends Plant {
    private static final long serialVersionUID=1L;
    public static final int COST=25;
    public static final double COOLDOWN=7.5,HEALTH=300,INTERVAL=1.5,FIRE_AT=.25;
    public enum State { READY,LOWERING,HIDDEN,RAISING }
    private State state=State.READY;
    private double stateAge,timer,actionAge=-1;
    private boolean fired;
    public ScaredyShroom(int row,int col){super(row,col,HEALTH);}
    @Override public PlantType getType(){return PlantType.SCAREDY_SHROOM;}
    @Override public String getName(){return "胆小菇";}
    public State getScaredState(){return state;}public double getStateAge(){return stateAge;}public double getActionAge(){return actionAge;}
    public String getPoseAction(){return isAsleep()?"sleep":state==State.LOWERING?"scared":state==State.HIDDEN?"scaredidle":state==State.RAISING?"grow":actionAge>=0?"shooting":"idle";}
    private boolean danger(GameModel game){
        for(int row=Math.max(0,getRow()-1);row<=Math.min(game.getBoardRows()-1,getRow()+1);row++){
            double dy=Math.max(0,Math.abs(row-getRow())*(game.isPool()?85:100)-40);
            for(Zombie z:game.zombiesInRow(row)){if(!z.isEnemy()){continue;}
                double dx=Math.max(0,Math.abs(z.getX()-getX())-z.getProjectileRadius())*80/GameConfig.CELL_WIDTH;
                if(dx*dx+dy*dy<=120*120){return true;}
            }
        }return false;
    }
    @Override public void update(double seconds,GameModel game){
        if(shouldSleep(game)){state=State.READY;stateAge=0;actionAge=-1;return;}
        timer=Math.max(0,timer-seconds);
        if(actionAge>=0){actionAge+=seconds;if(!fired && actionAge>=FIRE_AT){game.addProjectile(Projectile.fromScaredy(this));fired=true;}
            if(actionAge>=SurvivalPlantGeometry.seconds("scaredy-shooting",.75)){actionAge=-1;}
            // 原版先完成已开始的这一发，再进入躲藏，不凭空取消已吐出的孢子。
            if(actionAge>=0 && !fired){return;}
        }
        boolean near=danger(game);stateAge+=seconds;
        if(state==State.READY && near){state=State.LOWERING;stateAge=0;actionAge=-1;}
        else if(state==State.LOWERING && stateAge>=SurvivalPlantGeometry.seconds("scaredy-scared",.6)){state=State.HIDDEN;stateAge=0;}
        else if(state==State.HIDDEN && !near){state=State.RAISING;stateAge=0;}
        else if(state==State.RAISING && stateAge>=SurvivalPlantGeometry.seconds("scaredy-grow",.6)){state=State.READY;stateAge=0;}
        if(state!=State.READY){timer=INTERVAL;return;}
        if(actionAge<0 && timer<=0 && game.hasZombieAhead(getRow(),getX())){actionAge=0;fired=false;timer=INTERVAL;}
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0){actionAge+=seconds;if(actionAge>=SurvivalPlantGeometry.seconds("scaredy-shooting",.75)){actionAge=-1;}}stateAge+=seconds;
        if(state==State.LOWERING && stateAge>=SurvivalPlantGeometry.seconds("scaredy-scared",.6) || state==State.HIDDEN){state=State.RAISING;stateAge=0;}
        else if(state==State.RAISING && stateAge>=SurvivalPlantGeometry.seconds("scaredy-grow",.6)){state=State.READY;stateAge=0;}
    }
}

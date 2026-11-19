package pvz.model;

/** 五向直线射击，没有正右方向；任一射线有目标才开始一轮攻击。 */
public final class Starfruit extends Plant {
    private static final long serialVersionUID=1L;
    private double cooldown,actionAge=-1;
    private boolean fired;
    public Starfruit(int row,int col){super(row,col,300);}
    @Override public String getName(){return "杨桃";}
    @Override public PlantType getType(){return PlantType.STARFRUIT;}
    public double getActionAge(){return actionAge;}
    @Override public void update(double seconds,GameModel game){
        cooldown=Math.max(0,cooldown-seconds);
        if(actionAge>=0){actionAge+=seconds;
            if(!fired && actionAge>=.24){fired=true;game.fireStars(this);}
            if(actionAge>=.64){actionAge=-1;}
        }
        if(actionAge<0 && cooldown==0){
            if(StarProjectile.hasTarget(this,game)){actionAge=0;fired=false;cooldown=1.425;}
            else{cooldown=.1;}
        }
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0 && (actionAge+=seconds)>=.64){actionAge=-1;}}
}

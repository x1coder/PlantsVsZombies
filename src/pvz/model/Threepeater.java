package pvz.model;

/** 任一相邻有效路线出现目标，就同时向三条路线发射；边界只发射两颗。 */
public final class Threepeater extends Plant {
    private static final long serialVersionUID=1L;
    private double cooldown,actionAge=-1;
    private boolean fired;
    public Threepeater(int row,int col){super(row,col,300);}
    @Override public String getName(){return "三线射手";}
    @Override public PlantType getType(){return PlantType.THREEPEATER;}
    public double getActionAge(){return actionAge;}
    @Override public void update(double seconds,GameModel game){
        cooldown=Math.max(0,cooldown-seconds);
        if(actionAge>=0){
            actionAge+=seconds;
            if(!fired && actionAge>=.24){
                fired=true;
                for(int row=getRow()-1;row<=getRow()+1;row++){
                    if(game.isRowActive(row)){game.addProjectile(Projectile.fromThreepeater(this,row,game));}
                }
            }
            if(actionAge>=.64){actionAge=-1;}
        }
        if(actionAge<0 && cooldown==0){
            for(int row=getRow()-1;row<=getRow()+1;row++){
                if(game.isRowActive(row) && game.hasZombieAhead(row,getX())){actionAge=0;fired=false;cooldown=1.425;break;}
            }
        }
    }
    @Override public void updateAmbient(double seconds,GameModel game){if(actionAge>=0 && (actionAge+=seconds)>=.64){actionAge=-1;}}
}
